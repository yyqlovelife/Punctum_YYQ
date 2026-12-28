import ImageIO
import Photos
import SwiftUI
import UIKit

@MainActor
final class PhotoThumbnailCache {
    static let shared = PhotoThumbnailCache()
    private let cache = NSCache<NSString, UIImage>()
    private let previewCache = NSCache<NSString, UIImage>()

    init() {
        cache.countLimit = 180
        cache.totalCostLimit = 64 * 1024 * 1024
        previewCache.countLimit = 120
        previewCache.totalCostLimit = 96 * 1024 * 1024
    }

    func image(for id: String, size: CGSize) -> UIImage? {
        cache.object(forKey: Self.key(id, size) as NSString)
    }

    func store(_ image: UIImage, for id: String, size: CGSize) {
        let cost = image.cgImage.map { $0.bytesPerRow * $0.height }
            ?? Int(image.size.width * image.size.height * image.scale * image.scale * 4)
        if let current = self.image(for: id, size: size),
           !Self.isBetter(image, than: current, target: size) { return }
        cache.setObject(image, forKey: Self.key(id, size) as NSString, cost: max(cost, 1))
        let previous = previewCache.object(forKey: id as NSString)
        if Self.isBetter(image, than: previous, target: size) {
            previewCache.setObject(image, forKey: id as NSString, cost: max(cost, 1))
        }
    }

    func previewImage(for id: String) -> UIImage? {
        previewCache.object(forKey: id as NSString)
    }

    func gridImage(for id: String, size: CGSize) -> UIImage? {
        if let exact = image(for: id, size: size), Self.coverage(exact, target: size) >= 0.9 { return exact }
        // A previous layout or the home cover may already have enough real
        // pixels. Do not reuse a square crop as a full rectangular cell.
        guard let image = previewImage(for: id), Self.coverage(image, target: size) >= 1,
              Self.sameRatio(image, target: size)
        else { return nil }
        return image
    }

    nonisolated static func version(of asset: PHAsset) -> String {
        guard let date = asset.modificationDate else { return asset.localIdentifier }
        return "\(asset.localIdentifier)@\(date.timeIntervalSinceReferenceDate.bitPattern)"
    }

    nonisolated static func coverage(_ image: UIImage, target: CGSize) -> CGFloat {
        min(image.size.width / max(1, target.width), image.size.height / max(1, target.height)) * image.scale
    }

    nonisolated static func sameRatio(_ image: UIImage, target: CGSize) -> Bool {
        abs((image.size.width * target.height) / max(1, image.size.height * target.width) - 1) < 0.03
    }

    nonisolated static func isBetter(_ candidate: UIImage, than current: UIImage?, target: CGSize) -> Bool {
        coverage(candidate, target: target) > (current.map { coverage($0, target: target) } ?? 0)
    }

    nonisolated static func key(_ id: String, _ size: CGSize) -> String {
        "\(id)-\(Int(size.width))x\(Int(size.height))"
    }
}

@MainActor
final class PhotoImageLoader: ObservableObject {
    @Published var image: UIImage?
    private(set) var still: DetailStill?
    private var requestID: PHImageRequestID = PHInvalidImageRequestID
    private var loadingID: String?
    private var loadingVersion: String?
    private let gridRequests: GalleryThumbnails
    private var gridToken: GalleryThumbnails.Token?
    private var fullFrameToken: FullFrameImageRequests.Token?
    private var generation = 0

    init(gridRequests: GalleryThumbnails? = nil) {
        self.gridRequests = gridRequests ?? .shared
    }

    func load(
        asset: PHAsset,
        targetSize: CGSize,
        contentMode: PHImageContentMode = .aspectFill,
        skipDegraded: Bool = false,
        localPreviewOnly: Bool = false,
        grid: Bool = false
    ) {
        let id = asset.localIdentifier
        if skipDegraded, loadingID == id, still?.key == DetailStill.key(asset, targetSize) {
            return
        }
        cancelRequest()
        still = nil
        let version = PhotoThumbnailCache.version(of: asset)
        let retained = grid ? image(for: id, version: version) : nil
        loadingID = id
        loadingVersion = version
        // A reused view must never display the previous asset while a new request runs.
        let ready = localPreviewOnly ? nil : (grid
            ? PhotoThumbnailCache.shared.gridImage(for: version, size: targetSize)
            : PhotoThumbnailCache.shared.image(for: version, size: targetSize))
        let initial = localPreviewOnly ? nil : (ready ?? PhotoThumbnailCache.shared.previewImage(for: version))
        let first = initial ?? retained
        if image !== first { image = first }
        let expectedGeneration = generation
        if skipDegraded {
            loadFullFrame(asset: asset, targetSize: targetSize)
            return
        }
        if ready != nil { return }
        if grid {
            let tile = GalleryThumbnails.Tile(asset, size: targetSize)
            gridToken = gridRequests.load(tile) { [weak self] result in
                guard let self, self.generation == expectedGeneration else { return }
                // The request already orders its previews. Protect only a prior
                // finished image. A final bitmap may have the same pixel size as
                // an interim one and still contain far more detail.
                if let initial, PhotoThumbnailCache.sameRatio(initial, target: targetSize),
                   !PhotoThumbnailCache.isBetter(result, than: initial, target: targetSize) { return }
                self.image = result
            }
            return
        }

        let options = PHImageRequestOptions()
        options.deliveryMode = localPreviewOnly ? .fastFormat : .opportunistic
        options.resizeMode = .fast
        options.isNetworkAccessAllowed = !localPreviewOnly
        let expectedAspect = asset.pixelWidth > 0 && asset.pixelHeight > 0
            ? CGFloat(asset.pixelWidth) / CGFloat(asset.pixelHeight)
            : 0
        requestID = PHImageManager.default().requestImage(
            for: asset,
            targetSize: targetSize,
            contentMode: contentMode,
            options: options
        ) { [weak self] image, info in
            guard info?[PHImageCancelledKey] as? Bool != true else { return }
            let degraded = info?[PHImageResultIsDegradedKey] as? Bool == true
            if let image, degraded, !localPreviewOnly, expectedAspect > 0 {
                let imageAspect = image.size.width / max(image.size.height, 0.01)
                let looksSquare = abs(imageAspect - 1) < 0.08
                let assetNotSquare = abs(expectedAspect - 1) > 0.12
                if looksSquare && assetNotSquare { return }
            }
            if let image {
                Task { @MainActor in
                    guard let self, self.loadingID == id, self.generation == expectedGeneration else { return }
                    if !localPreviewOnly, !degraded {
                        PhotoThumbnailCache.shared.store(image, for: version, size: targetSize)
                    }
                    guard PhotoThumbnailCache.isBetter(image, than: self.image, target: targetSize) else { return }
                    self.image = image
                }
            }
        }
    }

    func image(for photoID: String, version: String? = nil) -> UIImage? {
        loadingID == photoID && (version == nil || version == loadingVersion) ? image : nil
    }

    /// Keep the image through a transition but release the request. Becoming
    /// active again also retries interrupted downloads for visible cells.
    func pause() {
        cancelRequest()
    }

    func cancel(releaseImage: Bool = false) {
        cancelRequest()
        loadingID = nil
        loadingVersion = nil
        if releaseImage, image != nil { image = nil }
    }

    private func cancelRequest() {
        generation += 1
        if let gridToken { gridRequests.cancel(gridToken) }
        gridToken = nil
        if let fullFrameToken { FullFrameImageRequests.shared.cancel(fullFrameToken) }
        fullFrameToken = nil
        guard requestID != PHInvalidImageRequestID else { return }
        PHImageManager.default().cancelImageRequest(requestID)
        requestID = PHInvalidImageRequestID
    }

    /// Decode the still JPEG/HEIC itself. Photos' opportunistic thumbnails are often
    /// square center-crops, which chops VIVO-style white-bar watermarks.
    private func loadFullFrame(asset: PHAsset, targetSize: CGSize) {
        let id = asset.localIdentifier
        let expectedGeneration = generation
        fullFrameToken = FullFrameImageRequests.shared.load(asset: asset, targetSize: targetSize) { [weak self] frame in
            guard let self, self.loadingID == id, self.generation == expectedGeneration else { return }
            if let frame {
                self.still = frame
                self.image = frame.base
            }
        }
    }
}

/// HDR is a display-only companion. Never write it to the thumbnail or export caches.
@MainActor
final class DetailStill: ObservableObject {
    let key: String
    let base: UIImage
    @Published private(set) var highlights: UIImage?
    private static let queue = DispatchQueue(label: "punctum.still.highlights", qos: .userInitiated)
    static let target = CGSize(width: 2200, height: 2200)

    static func hasHighlights(_ asset: PHAsset?) -> Bool {
        guard let asset else { return false }
        return FullFrameImageRequests.shared.hasHighlights(key(asset, target))
    }

    static func key(_ asset: PHAsset, _ target: CGSize) -> String {
        "\(asset.localIdentifier)|\(asset.modificationDate?.timeIntervalSince1970 ?? 0)|\(Int(target.width))x\(Int(target.height))"
    }

    init(key: String, base: UIImage) {
        self.key = key
        self.base = base
    }

    func prepareHighlights(from data: Data, potentialHeadroom: CGFloat) {
        guard potentialHeadroom > 1 else { return }
        let size = base.size
        Self.queue.async { [weak self] in
            guard self != nil else { return }
            let image = autoreleasepool { PhotoHDR.decode(data, matching: size) }
            guard let image else { return }
            Task { @MainActor [weak self] in
                guard let self else { return }
                self.highlights = image
                FullFrameImageRequests.shared.updateCostIfCached(self)
            }
        }
    }
}

/// One Photos request and one bounded background decode for all consumers of an image.
@MainActor
private final class FullFrameImageRequests {
    static let shared = FullFrameImageRequests()
    struct Token { let key: String; let subscriber: UUID }
    private final class Request {
        let identity = UUID()
        var photoRequest = PHInvalidImageRequestID
        var callbacks: [UUID: (DetailStill?) -> Void] = [:]
    }
    private let cache: NSCache<NSString, DetailStill> = {
        let cache = NSCache<NSString, DetailStill>()
        cache.countLimit = 5
        cache.totalCostLimit = 112 * 1024 * 1024
        return cache
    }()
    private var requests: [String: Request] = [:]
    private static let decodeQueue = DispatchQueue(label: "punctum.full-frame-decode", qos: .userInitiated)

    func hasHighlights(_ key: String) -> Bool {
        cache.object(forKey: key as NSString)?.highlights != nil
    }

    // Ordinary photos only pay for their SDR surface. Late HDR work must never
    // put an obsolete or evicted frame back in the cache.
    func updateCostIfCached(_ frame: DetailStill) {
        guard cache.object(forKey: frame.key as NSString) === frame else { return }
        store(frame)
    }

    private func store(_ frame: DetailStill) {
        let bytes = [frame.base.cgImage, frame.highlights?.cgImage].compactMap { $0 }
            .reduce(0) { $0 + $1.bytesPerRow * $1.height }
        cache.setObject(frame, forKey: frame.key as NSString, cost: bytes)
    }

    func load(asset: PHAsset, targetSize: CGSize, completion: @escaping (DetailStill?) -> Void) -> Token {
        let key = DetailStill.key(asset, targetSize)
        let token = Token(key: key, subscriber: UUID())
        if let frame = cache.object(forKey: key as NSString) {
            completion(frame)
            return token
        }
        if let existing = requests[key] {
            existing.callbacks[token.subscriber] = completion
            return token
        }
        let request = Request()
        request.callbacks[token.subscriber] = completion
        requests[key] = request
        let identity = request.identity
        let options = PHImageRequestOptions()
        options.deliveryMode = .highQualityFormat
        options.version = .current
        options.resizeMode = .none
        options.isNetworkAccessAllowed = true
        let maxPixel = max(targetSize.width, targetSize.height, 1)
        request.photoRequest = PHImageManager.default().requestImageDataAndOrientation(for: asset, options: options) { data, _, _, info in
            let cancelled = info?[PHImageCancelledKey] as? Bool == true
            Task { @MainActor in
                guard self.requests[key]?.identity == identity else { return }
                guard !cancelled, let data else {
                    self.finish(key: key, identity: identity, image: nil, data: nil)
                    return
                }
                Self.decodeQueue.async {
                    let image = autoreleasepool { FullFrameImageDecoder.downsample(data, maxPixel: maxPixel) }
                    Task { @MainActor in
                        self.finish(key: key, identity: identity, image: image, data: data)
                    }
                }
            }
        }
        return token
    }

    func cancel(_ token: Token) {
        guard let request = requests[token.key] else { return }
        request.callbacks.removeValue(forKey: token.subscriber)
        guard request.callbacks.isEmpty else { return }
        requests.removeValue(forKey: token.key)
        PHImageManager.default().cancelImageRequest(request.photoRequest)
    }

    private func finish(key: String, identity: UUID, image: UIImage?, data: Data?) {
        guard let request = requests[key], request.identity == identity else { return }
        requests.removeValue(forKey: key)
        let frame = image.map { DetailStill(key: key, base: $0) }
        if let frame { store(frame) }
        request.callbacks.values.forEach { $0(frame) }
        if let data { frame?.prepareHighlights(from: data, potentialHeadroom: UIScreen.main.potentialEDRHeadroom) }
    }
}

enum FullFrameImageDecoder {
    nonisolated static func downsample(_ data: Data, maxPixel: CGFloat) -> UIImage? {
        let sourceOptions = [kCGImageSourceShouldCache: false] as CFDictionary
        guard var source = CGImageSourceCreateWithData(data as CFData, sourceOptions) else { return nil }
        if CGImageSourceGetCount(source) == 0, let parts = SupplementalGain.jpegParts(data),
           let base = CGImageSourceCreateWithData(parts.base as CFData, sourceOptions) { source = base }
        let options: [CFString: Any] = [
            kCGImageSourceCreateThumbnailFromImageAlways: true,
            kCGImageSourceCreateThumbnailWithTransform: true,
            kCGImageSourceThumbnailMaxPixelSize: maxPixel,
            kCGImageSourceShouldCacheImmediately: true,
        ]
        guard let cgImage = CGImageSourceCreateThumbnailAtIndex(source, 0, options as CFDictionary) else { return nil }
        return UIImage(cgImage: cgImage)
    }
}

// The home styles and grid stay mounted for scroll restoration. Only the
// frontmost, active screen should issue thumbnail requests.
private struct ThumbnailRequestsActiveKey: EnvironmentKey {
    static let defaultValue = true
}

extension EnvironmentValues {
    var thumbnailRequestsActive: Bool {
        get { self[ThumbnailRequestsActiveKey.self] }
        set { self[ThumbnailRequestsActiveKey.self] = newValue }
    }
}

struct PhotoAssetImage: View {
    @Environment(\.thumbnailRequestsActive) private var requestsActive
    let photo: PhotoItem
    var targetSize: CGSize = CGSize(width: 900, height: 900)
    var contentMode: ContentMode = .fill
    var skipDegraded: Bool = false
    var grid: Bool = false
    var highlights: DetailHighlightPresentation?
    var onReady: () -> Void = {}

    @StateObject private var loader = PhotoImageLoader()

    var body: some View {
        let version = PhotoThumbnailCache.version(of: photo.asset)
        let displayed = loader.image(for: photo.id, version: version)
            ?? PhotoThumbnailCache.shared.image(for: version, size: targetSize)
            ?? PhotoThumbnailCache.shared.previewImage(for: version)
        ZStack {
            if let image = displayed {
                Image(uiImage: image)
                    .resizable()
                    .aspectRatio(contentMode: contentMode)
                    .allowedDynamicRange(.standard)
                    .onAppear(perform: onReady)
                    .overlay {
                        if let highlights, let still = loader.still, still.base === image {
                            DetailHighlightLayer(still: still, presentation: highlights)
                                .allowsHitTesting(false)
                                .accessibilityHidden(true)
                        }
                    }
            } else {
                PunctumTheme.surface
            }
        }
        .clipped()
        .onAppear(perform: startLoad)
        .onChange(of: requestsActive) { _, enabled in
            if enabled { startLoad() } else { loader.pause() }
        }
        .onChange(of: PhotoThumbnailCache.key(version, targetSize)) { _, _ in startLoad() }
        .onDisappear { loader.cancel(releaseImage: grid) }
        .transaction { $0.animation = nil }
    }

    private func startLoad() {
        guard requestsActive else { return }
        loader.load(
            asset: photo.asset,
            targetSize: targetSize,
            contentMode: contentMode == .fill ? .aspectFill : .aspectFit,
            skipDegraded: skipDegraded,
            grid: grid
        )
    }
}
