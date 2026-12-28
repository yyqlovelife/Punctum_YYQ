import Photos
import UIKit

/// Two photos share the same row height. Both layout and warming use the same
/// calculation in physical pixels, including the empty slot of an odd last row.
struct GalleryRowLayout {
    let left: CGFloat
    let right: CGFloat
    var aspect: CGFloat { left + right }

    init(_ first: PhotoItem, _ second: PhotoItem?) {
        left = Self.aspect(first)
        right = second.map(Self.aspect) ?? left
    }

    private static func aspect(_ photo: PhotoItem) -> CGFloat {
        photo.hasKnownSize ? min(max(photo.aspectRatio, 0.45), 2.4) : 1.5
    }

    func target(_ photo: PhotoItem, column: Int, pixelWidth: CGFloat) -> CGSize {
        let h = max(1, pixelWidth / aspect)
        let w = h * (column == 0 ? left : right)
        // Never request a full-size panorama or upscale a tiny source.
        let scale = min(1, 1_536 / max(w, h),
                        photo.hasKnownSize ? CGFloat(photo.width) / w : 1,
                        photo.hasKnownSize ? CGFloat(photo.height) / h : 1)
        return CGSize(width: max(1, ceil(w * scale)), height: max(1, ceil(h * scale)))
    }
}

/// Only local work may run ahead of the viewport. A cell joins its in-flight
/// request, then can fetch from iCloud if the local representation is missing.
@MainActor
final class GalleryThumbnails {
    static let shared = GalleryThumbnails()
    static let lookAhead = 24
    static let warmLimit = 8

    // A single LazyVStack layout pass can report several different first
    // rows. Keep their union warm without cancelling the queue on a retraction.
    struct Direction {
        // Less than one frame even at 120 Hz. A real jump still takes effect
        // immediately, e.g. double-tapping to return to the header.
        private static let layoutInterval: TimeInterval = 1.0 / 240
        private static let layoutOverlap = 6
        private var edge: Int?
        private var samples: [(index: Int, time: TimeInterval)] = []
        private(set) var backwards = false

        @discardableResult
        mutating func update(first: Int, time: TimeInterval = CACurrentMediaTime()) -> Bool {
            let delta = first - (edge ?? first)
            let jump = abs(delta) > Self.layoutOverlap
            let samePass = samples.last.map { time - $0.time < Self.layoutInterval } ?? false
            let reversing = backwards ? delta >= 4 : delta <= -4
            if reversing && (jump || !samePass) { backwards.toggle() }
            if edge == nil || (backwards ? delta < 0 : delta > 0) { edge = first }
            // Three rows in under 90 ms. Ignore one-off jumps such as
            // scroll-to-top and the initial placement after a sort.
            if jump { samples.removeAll(keepingCapacity: true) }
            samples.removeAll { time - $0.time > 0.09 }
            guard let edge, samples.last?.index != edge else { return false }
            samples.append((edge, time))
            return samples.count >= 3 && abs(edge - samples[0].index) >= 6
        }

        func covering(_ visible: ClosedRange<Int>) -> ClosedRange<Int> {
            guard let edge, edge != visible.lowerBound,
                  abs(edge - visible.lowerBound) <= Self.layoutOverlap else { return visible }
            // A transient layout pass must not cancel the row just requested.
            return min(edge, visible.lowerBound)...max(visible.upperBound, edge + 1)
        }
    }

    struct Token {
        fileprivate let key: String
        fileprivate let id: UUID
    }

    struct Tile {
        let asset: PHAsset
        let size: CGSize
        let version: String
        let key: String

        init(_ asset: PHAsset, size: CGSize) {
            self.asset = asset
            self.size = size
            version = PhotoThumbnailCache.version(of: asset)
            key = PhotoThumbnailCache.key(version, size)
        }
    }

    private final class Job {
        let tile: Tile
        var callbacks: [UUID: (UIImage) -> Void] = [:]
        var requestID = PHInvalidImageRequestID
        var attempt = 0
        var waitingForRest = false
        var network = false
        var preview: UIImage?
        init(_ tile: Tile) { self.tile = tile }
    }

    private let manager: PHImageManager
    private let cache: PhotoThumbnailCache
    private var jobs: [String: Job] = [:]
    private var scheduled: [Tile] = []
    private var wanted: Set<String> = []
    private var localMisses: Set<String> = []
    private var movingUntil: ContinuousClock.Instant?
    private var settleTask: Task<Void, Never>?

    init(manager: PHImageManager = PHImageManager.default(), cache: PhotoThumbnailCache? = nil) {
        self.manager = manager
        self.cache = cache ?? .shared
    }

    // The plan is bounded regardless of the number of items in the collection.
    // Keep one row behind for reversals and stop scheduling obsolete work.
    static func window(count: Int, visible: ClosedRange<Int>, backwards: Bool) -> [Int] {
        guard count > 0, visible.lowerBound >= 0, visible.lowerBound < count else { return [] }
        let first = visible.lowerBound / 2 * 2
        let end = min(count, (min(visible.upperBound, count - 1) / 2 + 1) * 2)
        let forward = end..<min(end + (backwards ? 2 : lookAhead), count)
        let reverse = (max(0, first - (backwards ? lookAhead : 2))..<first).reversed()
        var result = Array(first..<min(end, first + 24))
        if backwards { result.append(contentsOf: reverse); result.append(contentsOf: forward) }
        else { result.append(contentsOf: forward); result.append(contentsOf: reverse) }
        return result
    }

    func prime(_ photos: [PhotoItem], pixelWidth: CGFloat) {
        preheat(photos, indices: 0..<min(photos.count, 12), pixelWidth: pixelWidth)
    }

    func preheat(_ photos: [PhotoItem], indices: some Sequence<Int>, pixelWidth: CGFloat) {
        guard pixelWidth > 0 else { return }
        var tiles: [Tile] = []
        for index in indices where photos.indices.contains(index) {
            let row = index / 2 * 2
            let layout = GalleryRowLayout(photos[row], row + 1 < photos.count ? photos[row + 1] : nil)
            let photo = photos[index]
            let size = layout.target(photo, column: index % 2, pixelWidth: pixelWidth)
            tiles.append(Tile(photo.asset, size: size))
        }
        wanted = Set(tiles.map(\.key))
        // Don't probe an iCloud-only asset on every row change. A visible
        // subscriber can still request it, and exiting the window permits retry.
        localMisses.formIntersection(wanted)
        scheduled = tiles.filter {
            jobs[$0.key] == nil && !localMisses.contains($0.key)
            && cache.gridImage(for: $0.version, size: $0.size) == nil
        }
        cancelObsolete()
        if !scheduled.isEmpty {
            Task { await CaptureDateIndex.shared.prioritizeThumbnails() }
        }
        pump()
    }

    func stopPreheating() {
        wanted.removeAll()
        localMisses.removeAll()
        scheduled.removeAll()
        cancelObsolete()
        resumeFullSize()
    }

    func didScrollRapidly() {
        movingUntil = .now.advanced(by: .milliseconds(90))
        guard settleTask == nil else { return }
        settleTask = Task { [weak self] in
            while let deadline = self?.movingUntil, deadline > .now {
                do { try await Task.sleep(until: deadline, clock: .continuous) }
                catch { return }
            }
            self?.resumeFullSize()
        }
    }

    // A moving cell and a stationary cell share one subscription. Only
    // upgrade cells still on screen, then replenish the local window.
    private func resumeFullSize() {
        guard movingUntil != nil else { return }
        movingUntil = nil
        settleTask?.cancel()
        settleTask = nil
        for job in jobs.values where job.waitingForRest {
            if !job.callbacks.isEmpty {
                start(job, network: true)
            } else {
                jobs[job.tile.key] = nil
                if wanted.contains(job.tile.key) { scheduled.append(job.tile) }
            }
        }
        pump()
    }

    private func cancelObsolete() {
        for (key, job) in jobs where job.callbacks.isEmpty && !wanted.contains(key) {
            discard(job)
        }
    }

    private func pump() {
        var available = Self.warmLimit
        for job in jobs.values where !job.waitingForRest && !job.network { available -= 1 }
        while available > 0, !scheduled.isEmpty {
            let tile = scheduled.removeFirst()
            guard jobs[tile.key] == nil, cache.gridImage(for: tile.version, size: tile.size) == nil else { continue }
            let job = Job(tile)
            start(job, network: false)
            if !job.waitingForRest { available -= 1 }
        }
    }

    func load(_ tile: Tile, receive: @escaping (UIImage) -> Void) -> Token? {
        if let cached = cache.gridImage(for: tile.version, size: tile.size) {
            receive(cached)
            return nil
        }
        let token = Token(key: tile.key, id: UUID())
        let job = jobs[tile.key] ?? Job(tile)
        job.callbacks[token.id] = receive
        if let preview = job.preview { receive(preview) }
        if jobs[tile.key] == nil {
            scheduled.removeAll { $0.key == tile.key }
            start(job, network: movingUntil == nil || localMisses.contains(tile.key))
        }
        return token
    }

    func cancel(_ token: Token) {
        guard let job = jobs[token.key], job.callbacks.removeValue(forKey: token.id) != nil,
              job.callbacks.isEmpty, job.network || !wanted.contains(token.key) else { return }
        discard(job)
        pump()
    }

    private func discard(_ job: Job) {
        jobs.removeValue(forKey: job.tile.key)
        if !job.waitingForRest { manager.cancelImageRequest(job.requestID) }
    }

    private func start(_ job: Job, network: Bool, exact: Bool = false) {
        let tile = job.tile
        job.attempt += 1
        let attempt = job.attempt
        job.waitingForRest = false
        job.network = network
        jobs[tile.key] = job
        // At very high velocity avoid asking Photos for two successive
        // representations per passing tile. Keep the actual aspect ratio.
        let needsHelp = !job.callbacks.isEmpty || scheduled.count >= 5
        let inMotion = movingUntil != nil && !network && needsHelp && max(tile.size.width, tile.size.height) > 440
        let target = inMotion
            ? CGSize(width: ceil(tile.size.width * 0.76), height: ceil(tile.size.height * 0.76))
            : tile.size
        if inMotion, let preview = cache.gridImage(for: tile.version, size: target) {
            job.preview = preview
            job.waitingForRest = true
            job.callbacks.values.forEach { $0(preview) }
            return
        }
        let options = PHImageRequestOptions()
        options.deliveryMode = .opportunistic
        options.allowSecondaryDegradedImage = !inMotion
        // A fast aspect-fill response for a panorama can be much wider than
        // the cell. Have Photos crop out-of-range aspect ratios at the source.
        let ratio = CGFloat(tile.asset.pixelWidth) / CGFloat(max(1, tile.asset.pixelHeight))
        options.resizeMode = exact || (ratio > 0 && !(0.45...2.4).contains(ratio)) ? .exact : .fast
        options.isNetworkAccessAllowed = network
        job.requestID = manager.requestImage(for: tile.asset, targetSize: target,
                                             contentMode: .aspectFill, options: options) { [weak self, weak job] image, info in
            let degraded = info?[PHImageResultIsDegradedKey] as? Bool == true
            let cloud = info?[PHImageResultIsInCloudKey] as? Bool == true
            let failed = info?[PHImageCancelledKey] as? Bool == true || info?[PHImageErrorKey] != nil
            Task { @MainActor in
                guard let self, let job, self.jobs[tile.key] === job,
                      job.attempt == attempt, !job.waitingForRest else { return }
                if let image, !failed {
                    // Low-resolution local stand-ins for cloud originals are
                    // never ready, even if Photos omits its degraded flag.
                    let sufficient = PhotoThumbnailCache.coverage(image, target: target) >= 0.9
                    if !degraded && sufficient {
                        self.cache.store(image, for: tile.version, size: target)
                        if inMotion {
                            job.preview = image
                            job.waitingForRest = true
                        } else {
                            self.jobs[tile.key] = nil
                        }
                        job.callbacks.values.forEach { $0(image) }
                        if inMotion, self.movingUntil == nil, self.jobs[tile.key] === job {
                            self.start(job, network: !job.callbacks.isEmpty)
                        }
                        self.pump()
                        return
                    }
                    // Never promote the tiny first response into the ready cache.
                    if PhotoThumbnailCache.isBetter(image, than: job.preview, target: tile.size) {
                        job.preview = image
                        job.callbacks.values.forEach { $0(image) }
                    }
                    // Some assets finish a fast request with an undersized
                    // bitmap. Give a visible tile one exact retry, never a loop.
                    if !degraded, !exact, !job.callbacks.isEmpty, self.jobs[tile.key] === job {
                        self.start(job, network: true, exact: true)
                        return
                    }
                }
                guard failed || !degraded || (!network && cloud) else { return }
                if !network {
                    if self.wanted.contains(tile.key) { self.localMisses.insert(tile.key) }
                    if !job.callbacks.isEmpty {
                        self.start(job, network: true)
                        return
                    }
                }
                self.jobs[tile.key] = nil
                self.pump()
            }
        }
    }
}
