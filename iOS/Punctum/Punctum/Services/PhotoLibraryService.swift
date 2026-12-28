import Foundation
import Photos
import UIKit

@MainActor
final class PhotoLibraryService {
    static let shared = PhotoLibraryService()

    private var pinGeneration = 0
    private var orderGeneration = 0
    private var pinnedOrder: [String: GalleryVisitOrder] = [:]
    private var captureOrder: [String: [PHAsset]] = [:]
    private var indexing: [String: (id: UUID, task: Task<[PHAsset]?, Never>)] = [:]

    @discardableResult
    func prepareCaptureOrder(for gallery: PunctumGallery) async -> Bool {
        if captureOrder[gallery.id] != nil { return false }
        let generation = orderGeneration
        let job: (id: UUID, task: Task<[PHAsset]?, Never>)
        if let existing = indexing[gallery.id] {
            job = existing
        } else {
            var capture = gallery
            capture.sortOrder = .capture
            let query = capture
            job = (UUID(), Task.detached(priority: .utility) {
                guard await CaptureDateIndex.shared.waitForGrid() else { return nil }
                // A large, unindexed album can take many sessions to finish.
                // Resolve assets as they are read, not all before the first one.
                let assets = GalleryVisitOrder.fetched(Self.backgroundPhotoResult(for: query))
                guard !Task.isCancelled else { return nil }
                await CaptureDateIndex.shared.prepare(assets)
                guard !Task.isCancelled else { return nil }
                let dates = await CaptureDateIndex.shared.snapshot()
                return await assets.ordered(by: .capture, dates: dates)
            })
            indexing[gallery.id] = job
        }
        let result = await job.task.value
        guard generation == orderGeneration, indexing[gallery.id]?.id == job.id else {
            return generation == orderGeneration && captureOrder[gallery.id] != nil
        }
        indexing[gallery.id] = nil
        guard let result else { return false }
        captureOrder[gallery.id] = result
        return true
    }

    private func orderedAssets(for gallery: PunctumGallery) -> GalleryVisitOrder {
        if let pinned = pinnedOrder[gallery.id] { return pinned }
        if gallery.sortOrder != .sync, let ordered = captureOrder[gallery.id] { return .sorted(ordered) }
        return .fetched(photoResult(for: gallery))
    }

    func pinCaptureOrder(for gallery: PunctumGallery) {
        pinnedOrder[gallery.id] = orderedAssets(for: gallery)
    }

    func visitOrder(for gallery: PunctumGallery) async -> GalleryVisitOrder? {
        if gallery.sortOrder == .capture, let ordered = captureOrder[gallery.id] {
            return .sorted(ordered)
        }
        let source = await Self.fetchVisit(for: gallery)
        guard !Task.isCancelled else { return nil }
        guard gallery.sortOrder == .modified else { return source }
        return await source.refiningModificationTies(dates: CaptureDateIndex.shared.snapshot())
    }

    func pin(_ visit: GalleryVisitOrder, for gallery: PunctumGallery) {
        pinnedOrder[gallery.id] = visit
    }

    func pinCaptureOrderAsync(for gallery: PunctumGallery) async {
        pinGeneration += 1
        let generation = pinGeneration
        guard let visit = await visitOrder(for: gallery),
              !Task.isCancelled, generation == pinGeneration else { return }
        pin(visit, for: gallery)
    }

    func unpinCaptureOrder() { pinGeneration += 1; pinnedOrder.removeAll() }

    nonisolated private static func fetchVisit(for gallery: PunctumGallery) async -> GalleryVisitOrder {
        .fetched(backgroundPhotoResult(for: gallery))
    }

    func pauseIndexing(except activeID: String? = nil) {
        for id in Array(indexing.keys) where id != activeID {
            indexing.removeValue(forKey: id)?.task.cancel()
        }
    }

    func invalidateCaptureOrder() {
        orderGeneration += 1
        pauseIndexing()
        // The currently browsed snapshot stays pinned until its replacement is ready.
        // Drop large, unpinned PHAsset arrays away from the foreground frame.
        let stale = captureOrder
        captureOrder = [:]
        if !stale.isEmpty {
            Task.detached(priority: .utility) { withExtendedLifetime(stale) {} }
        }
    }

    // Retain only an in-process history cursor. If Photos cannot validate it,
    // prefer a fresh read to showing stale photos after missed notifications.
    nonisolated static func changeCheckpoint(since token: PHPersistentChangeToken?) async
        -> (token: PHPersistentChangeToken, needsRefresh: Bool) {
        let library = PHPhotoLibrary.shared()
        let current = library.currentChangeToken
        guard let token, let changes = try? library.fetchPersistentChanges(since: token) else {
            return (current, true)
        }
        return (current, changes.makeIterator().next() != nil)
    }

    var authorizationStatus: PHAuthorizationStatus {
        PHPhotoLibrary.authorizationStatus(for: .readWrite)
    }

    func requestAuthorization() async -> PHAuthorizationStatus {
        await withCheckedContinuation { continuation in
            PHPhotoLibrary.requestAuthorization(for: .readWrite) { status in
                continuation.resume(returning: status)
            }
        }
    }

    func fetchAlbums(includingEmpty: Bool = false) -> [AlbumOption] {
        var collections: [PHAssetCollection] = []
        var seen = Set<String>()

        func append(_ result: PHFetchResult<PHAssetCollection>) {
            result.enumerateObjects { collection, _, _ in
                guard seen.insert(collection.localIdentifier).inserted else { return }
                guard Self.shouldOffer(collection) else { return }
                collections.append(collection)
            }
        }

        append(PHAssetCollection.fetchAssetCollections(with: .album, subtype: .any, options: nil))
        append(PHAssetCollection.fetchAssetCollections(with: .smartAlbum, subtype: .any, options: nil))

        return collections.compactMap { collection in
            let result = fetchResult(in: collection)
            guard includingEmpty || result.count > 0 else { return nil }
            return AlbumOption(collection: collection, count: result.count, cover: result.firstObject)
        }
        .sorted { lhs, rhs in
            lhs.title.localizedStandardCompare(rhs.title) == .orderedAscending
        }
    }

    func collection(localIdentifier: String) -> PHAssetCollection? {
        PHAssetCollection.fetchAssetCollections(
            withLocalIdentifiers: [localIdentifier],
            options: nil
        ).firstObject
    }

    func resolvedCollection(for gallery: PunctumGallery) -> PHAssetCollection? {
        let stored = collection(localIdentifier: gallery.id)
        if let stored, fetchResult(in: stored).count > 0 {
            return stored
        }
        let wantsLibrary = gallery.displayName.compare("Recents", options: .caseInsensitive) == .orderedSame
            || stored?.assetCollectionSubtype == .smartAlbumUserLibrary
            || stored?.assetCollectionSubtype == .smartAlbumRecentlyAdded
        if wantsLibrary, let library = userLibraryCollection() {
            return library
        }
        return stored
    }

    private func userLibraryCollection() -> PHAssetCollection? {
        PHAssetCollection.fetchAssetCollections(
            with: .smartAlbum,
            subtype: .smartAlbumUserLibrary,
            options: nil
        ).firstObject
    }

    func galleryExists(_ gallery: PunctumGallery) -> Bool {
        collection(localIdentifier: gallery.id) != nil
    }

    func fetchPhotos(in gallery: PunctumGallery, excluding excludedIDs: Set<String> = [], limit: Int? = nil) -> [PhotoItem] {
        fetchPhotoPage(in: gallery, excluding: excludedIDs, startIndex: 0, limit: limit ?? .max).photos
    }

    func fetchPhotoPage(
        in gallery: PunctumGallery,
        excluding excludedIDs: Set<String> = [],
        startIndex: Int,
        limit: Int
    ) -> PhotoPage {
        orderedAssets(for: gallery).page(excluding: excludedIDs, start: startIndex, limit: limit)
    }

    func ensureKnownSizes(_ photos: [PhotoItem]) -> [PhotoItem] {
        photos.map { photo in
            guard !photo.hasKnownSize else { return photo }
            var copy = photo
            copy.resolvedWidth = max(photo.asset.pixelWidth, 0)
            copy.resolvedHeight = max(photo.asset.pixelHeight, 0)
            return copy
        }
    }

    func resolveMissingSizes(_ photos: [PhotoItem]) async -> [PhotoItem] {
        var result = photos
        for index in result.indices where !result[index].hasKnownSize {
            if let size = await requestPixelSize(for: result[index].asset) {
                result[index].resolvedWidth = Int(size.width.rounded())
                result[index].resolvedHeight = Int(size.height.rounded())
            }
        }
        return result
    }

    func latestPhotos(
        in gallery: PunctumGallery,
        limit: Int = 4,
        excluding excludedIDs: Set<String> = []
    ) -> [PhotoItem] {
        var capture = gallery
        capture.sortOrder = .capture
        let assets = captureOrder[gallery.id].map(GalleryVisitOrder.sorted)
            ?? .fetched(photoResult(for: capture))
        return assets.page(excluding: excludedIDs, start: 0, limit: limit).photos
    }

    func photoItems(localIdentifiers: [String]) -> [PhotoItem] {
        guard !localIdentifiers.isEmpty else { return [] }
        let result = PHAsset.fetchAssets(withLocalIdentifiers: localIdentifiers, options: nil)
        var byID: [String: PhotoItem] = [:]
        result.enumerateObjects { asset, _, _ in
            byID[asset.localIdentifier] = PhotoItem(asset: asset, name: "Photo")
        }
        return localIdentifiers.compactMap { byID[$0] }
    }

    func photoItemsAsync(localIdentifiers: [String]) async -> [PhotoItem] {
        guard !localIdentifiers.isEmpty else { return [] }
        return await Task.detached(priority: .utility) {
            let result = PHAsset.fetchAssets(withLocalIdentifiers: localIdentifiers, options: nil)
            var byID: [String: PhotoItem] = [:]
            result.enumerateObjects { asset, _, _ in
                byID[asset.localIdentifier] = PhotoItem(asset: asset, name: "Photo")
            }
            return localIdentifiers.compactMap { byID[$0] }
        }.value
    }

    func overview(
        for gallery: PunctumGallery,
        excluding excludedIDs: Set<String> = [],
        visit: GalleryVisitOrder? = nil
    ) async -> GalleryOverview? {
        let assets: GalleryVisitOrder
        if let ordered = captureOrder[gallery.id] {
            assets = .sorted(ordered)
        } else if gallery.sortOrder == .capture, let visit {
            assets = visit
        } else {
            var capture = gallery
            capture.sortOrder = .capture
            assets = await Self.fetchVisit(for: capture)
        }
        let dates = await CaptureDateIndex.shared.snapshot()
        return await assets.overview(for: gallery, excluding: excludedIDs, dates: dates)
    }

    // Gallery visits pin immutable PHAssets. Fetch only the requested identifier
    // to see edits made in Photos without reloading the photo or the album.
    func favoriteValue(for id: String) async -> Bool? {
        guard authorizationStatus == .authorized || authorizationStatus == .limited else { return nil }
        return await photoItemsAsync(localIdentifiers: [id]).first?.asset.isFavorite
    }

    func setFavorite(_ value: Bool, for id: String) async throws {
        guard authorizationStatus == .authorized || authorizationStatus == .limited,
              let asset = await photoItemsAsync(localIdentifiers: [id]).first?.asset else {
            throw PhotoLibraryError.favoriteUnavailable
        }
        guard asset.isFavorite != value else { return }
        guard asset.canPerform(.properties) else { throw PhotoLibraryError.favoriteReadOnly }
        try await performChanges(fallback: .favoriteFailed) {
            PHAssetChangeRequest(for: asset).isFavorite = value
        }
    }

    func delete(_ photo: PhotoItem) async throws {
        try await delete([photo])
    }

    func delete(_ photos: [PhotoItem]) async throws {
        guard !photos.isEmpty else { return }
        // Resolve current objects by identity after a suspended library session.
        let ids = Array(Set(photos.map(\.id)))
        let assets = await photoItemsAsync(localIdentifiers: ids).map(\.asset)
        guard !assets.isEmpty else { return }
        // Fetching may have yielded while the user switched apps. Do not begin
        // a system confirmation in a background scene; retain the commit task.
        if UIApplication.shared.applicationState != .active {
            for await _ in NotificationCenter.default.notifications(named: UIApplication.didBecomeActiveNotification) {
                if UIApplication.shared.applicationState == .active { break }
            }
        }
        try await performChanges(fallback: .deleteFailed) {
            PHAssetChangeRequest.deleteAssets(assets as NSArray)
        }
        // Only report a successful deletion after Photos has removed the assets.
        guard await photoItemsAsync(localIdentifiers: ids).isEmpty else {
            throw PhotoLibraryError.deleteFailed
        }
        invalidateCaptureOrder()
    }

    func move(_ photo: PhotoItem, from source: PunctumGallery, to destination: PHAssetCollection) async throws {
        try await performChanges(fallback: .moveFailed) {
            PHAssetCollectionChangeRequest(for: destination)?
                .addAssets([photo.asset] as NSArray)
        }
        guard let sourceCollection = resolvedCollection(for: source),
              sourceCollection.localIdentifier != destination.localIdentifier,
              sourceCollection.assetCollectionType == .album else { return }
        try? await performChanges(fallback: .moveFailed) {
            PHAssetCollectionChangeRequest(for: sourceCollection)?
                .removeAssets([photo.asset] as NSArray)
        }
    }

    private func performChanges(
        fallback: PhotoLibraryError,
        _ changes: @escaping () -> Void
    ) async throws {
        try await withCheckedThrowingContinuation { continuation in
            PHPhotoLibrary.shared().performChanges(changes) { success, error in
                if success {
                    continuation.resume()
                } else {
                    continuation.resume(throwing: error ?? fallback)
                }
            }
        }
    }

    func requestLivePhoto(for asset: PHAsset, targetSize: CGSize) async -> PHLivePhoto? {
        guard asset.mediaSubtypes.contains(.photoLive) else { return nil }
        if let livePhoto = await requestLivePhotoFromManager(asset, targetSize: targetSize, version: .current) {
            return livePhoto
        }
        if let livePhoto = await requestLivePhotoFromManager(asset, targetSize: targetSize, version: .original) {
            return livePhoto
        }
        return await requestLivePhotoFromPairedFiles(asset, targetSize: targetSize)
    }

    private func requestLivePhotoFromManager(
        _ asset: PHAsset,
        targetSize: CGSize,
        version: PHImageRequestOptionsVersion
    ) async -> PHLivePhoto? {
        await withCheckedContinuation { continuation in
            let options = PHLivePhotoRequestOptions()
            options.deliveryMode = .highQualityFormat
            options.version = version
            options.isNetworkAccessAllowed = true
            let gate = LivePhotoContinuationGate(continuation)
            PHImageManager.default().requestLivePhoto(
                for: asset,
                targetSize: targetSize,
                contentMode: .aspectFit,
                options: options
            ) { livePhoto, info in
                let degraded = info?[PHImageResultIsDegradedKey] as? Bool == true
                if info?[PHImageCancelledKey] as? Bool == true {
                    gate.resume(nil)
                    return
                }
                // A degraded PHLivePhoto is only a still-image preview. It has
                // no playable motion/audio payload, so wait for the final result.
                if degraded { return }
                if let livePhoto {
                    gate.resume(livePhoto)
                    return
                }
                gate.resume(nil)
            }
        }
    }

    private func requestLivePhotoFromPairedFiles(_ asset: PHAsset, targetSize: CGSize) async -> PHLivePhoto? {
        let resources = PHAssetResource.assetResources(for: asset)
        guard let photoResource = resources.first(where: { $0.type == .fullSizePhoto })
                ?? resources.first(where: { $0.type == .photo }),
              let videoResource = resources.first(where: { $0.type == .fullSizePairedVideo })
                ?? resources.first(where: { $0.type == .pairedVideo }) else {
            return nil
        }
        let folder = FileManager.default.temporaryDirectory.appendingPathComponent("punctum-live-\(UUID().uuidString)")
        do {
            try FileManager.default.createDirectory(at: folder, withIntermediateDirectories: true)
            let photoURL = folder.appendingPathComponent("still.JPG")
            let videoURL = folder.appendingPathComponent("video.MOV")
            try await writeResource(photoResource, to: photoURL)
            try await writeResource(videoResource, to: videoURL)
            return await withCheckedContinuation { continuation in
                let gate = LivePhotoContinuationGate(continuation)
                PHLivePhoto.request(
                    withResourceFileURLs: [photoURL, videoURL],
                    placeholderImage: nil,
                    targetSize: targetSize,
                    contentMode: .aspectFit
                ) { livePhoto, info in
                    if info[PHLivePhotoInfoCancelledKey] as? Bool == true ||
                        info[PHLivePhotoInfoErrorKey] != nil {
                        gate.resume(nil)
                        return
                    }
                    if info[PHLivePhotoInfoIsDegradedKey] as? Bool == true { return }
                    if let livePhoto {
                        gate.resume(livePhoto)
                        return
                    }
                    gate.resume(nil)
                }
            }
        } catch {
            return nil
        }
    }

    private func writeResource(_ resource: PHAssetResource, to url: URL) async throws {
        try await withCheckedThrowingContinuation { (continuation: CheckedContinuation<Void, Error>) in
            let options = PHAssetResourceRequestOptions()
            options.isNetworkAccessAllowed = true
            PHAssetResourceManager.default().writeData(for: resource, toFile: url, options: options) { error in
                if let error {
                    continuation.resume(throwing: error)
                } else {
                    continuation.resume()
                }
            }
        }
    }

    private func requestPixelSize(for asset: PHAsset) async -> CGSize? {
        if asset.pixelWidth > 0, asset.pixelHeight > 0 {
            return CGSize(width: asset.pixelWidth, height: asset.pixelHeight)
        }
        return await withCheckedContinuation { continuation in
            let options = PHImageRequestOptions()
            options.deliveryMode = .fastFormat
            options.resizeMode = .fast
            options.isNetworkAccessAllowed = true
            let gate = SizeContinuationGate(continuation)
            PHImageManager.default().requestImage(
                for: asset,
                targetSize: CGSize(width: 64, height: 64),
                contentMode: .aspectFit,
                options: options
            ) { image, info in
                if info?[PHImageCancelledKey] as? Bool == true {
                    gate.resume(nil)
                    return
                }
                guard let image else {
                    if info?[PHImageResultIsDegradedKey] as? Bool != true {
                        gate.resume(nil)
                    }
                    return
                }
                let size = CGSize(
                    width: image.size.width * image.scale,
                    height: image.size.height * image.scale
                )
                gate.resume(size)
            }
        }
    }

    private static func shouldOffer(_ collection: PHAssetCollection) -> Bool {
        if collection.assetCollectionType == .album { return true }
        switch collection.assetCollectionSubtype {
        case .smartAlbumUserLibrary, .smartAlbumScreenshots, .smartAlbumSelfPortraits, .smartAlbumPanoramas:
            return true
        default:
            return false
        }
    }

    private func photoResult(for gallery: PunctumGallery, limit: Int? = nil) -> PHFetchResult<PHAsset> {
        if let collection = resolvedCollection(for: gallery) {
            let result = PHAsset.fetchAssets(in: collection, options: imageFetchOptions(
                limit: limit, preserveCollectionOrder: gallery.sortOrder == .sync
            ))
            if result.count > 0 { return result }
            if isLibraryGallery(gallery, collection) {
                return fetchAllImages(limit: limit)
            }
            return result
        }
        if gallery.displayName.compare("Recents", options: .caseInsensitive) == .orderedSame {
            return fetchAllImages(limit: limit)
        }
        return PHAsset.fetchAssets(withLocalIdentifiers: [], options: nil)
    }

    // Initial home refresh must not make PhotoKit resolve a large collection on the UI actor.
    nonisolated private static func backgroundPhotoResult(for gallery: PunctumGallery) -> PHFetchResult<PHAsset> {
        let options = PHFetchOptions()
        options.predicate = NSPredicate(format: "mediaType == %d", PHAssetMediaType.image.rawValue)
        options.includeHiddenAssets = false
        // With no sort descriptors, regular albums retain their stored custom order.
        if gallery.sortOrder == .modified {
            options.sortDescriptors = [NSSortDescriptor(key: "modificationDate", ascending: false)]
        } else if gallery.sortOrder == .capture {
            options.sortDescriptors = [
                NSSortDescriptor(key: "creationDate", ascending: false),
                NSSortDescriptor(key: "modificationDate", ascending: false),
            ]
        }
        let stored = PHAssetCollection.fetchAssetCollections(
            withLocalIdentifiers: [gallery.id], options: nil
        ).firstObject
        let storedResult = stored.map { PHAsset.fetchAssets(in: $0, options: options) }
        let wantsLibrary = gallery.displayName.compare("Recents", options: .caseInsensitive) == .orderedSame
            || stored?.assetCollectionSubtype == .smartAlbumUserLibrary
            || stored?.assetCollectionSubtype == .smartAlbumRecentlyAdded
        if let storedResult, storedResult.count > 0 { return storedResult }
        if wantsLibrary {
            let library = PHAssetCollection.fetchAssetCollections(
                with: .smartAlbum, subtype: .smartAlbumUserLibrary, options: nil
            ).firstObject
            if let library {
                let result = PHAsset.fetchAssets(in: library, options: options)
                if result.count > 0 { return result }
            }
            return PHAsset.fetchAssets(with: .image, options: options)
        }
        return storedResult ?? PHAsset.fetchAssets(withLocalIdentifiers: [], options: nil)
    }

    private func isLibraryGallery(_ gallery: PunctumGallery, _ collection: PHAssetCollection) -> Bool {
        gallery.displayName.compare("Recents", options: .caseInsensitive) == .orderedSame
            || collection.assetCollectionSubtype == .smartAlbumUserLibrary
            || collection.assetCollectionSubtype == .smartAlbumRecentlyAdded
    }

    private func fetchAllImages(limit: Int?) -> PHFetchResult<PHAsset> {
        PHAsset.fetchAssets(with: .image, options: imageFetchOptions(limit: limit))
    }

    private func fetchResult(in collection: PHAssetCollection, limit: Int? = nil) -> PHFetchResult<PHAsset> {
        PHAsset.fetchAssets(in: collection, options: imageFetchOptions(limit: limit))
    }

    private func imageFetchOptions(limit: Int?, preserveCollectionOrder: Bool = false) -> PHFetchOptions {
        let options = PHFetchOptions()
        options.predicate = NSPredicate(format: "mediaType == %d", PHAssetMediaType.image.rawValue)
        options.includeHiddenAssets = false
        if !preserveCollectionOrder {
            options.sortDescriptors = [
                NSSortDescriptor(key: "creationDate", ascending: false),
                NSSortDescriptor(key: "modificationDate", ascending: false),
            ]
        }
        if let limit { options.fetchLimit = max(limit, 0) }
        return options
    }

    private func newestFirst(_ lhs: PhotoItem, _ rhs: PhotoItem) -> Bool {
        let lhsCreated = lhs.asset.creationDate ?? .distantPast
        let rhsCreated = rhs.asset.creationDate ?? .distantPast
        if lhsCreated != rhsCreated { return lhsCreated > rhsCreated }

        let lhsModified = lhs.asset.modificationDate ?? .distantPast
        let rhsModified = rhs.asset.modificationDate ?? .distantPast
        if lhsModified != rhsModified { return lhsModified > rhsModified }
        return lhs.id > rhs.id
    }
}

private final class SizeContinuationGate: @unchecked Sendable {
    private let lock = NSLock()
    private var continuation: CheckedContinuation<CGSize?, Never>?

    init(_ continuation: CheckedContinuation<CGSize?, Never>) {
        self.continuation = continuation
    }

    func resume(_ value: CGSize?) {
        lock.lock()
        let continuation = continuation
        self.continuation = nil
        lock.unlock()
        continuation?.resume(returning: value)
    }
}

private final class LivePhotoContinuationGate: @unchecked Sendable {
    private let lock = NSLock()
    private var continuation: CheckedContinuation<PHLivePhoto?, Never>?

    init(_ continuation: CheckedContinuation<PHLivePhoto?, Never>) {
        self.continuation = continuation
    }

    func resume(_ value: PHLivePhoto?) {
        lock.lock()
        let continuation = continuation
        self.continuation = nil
        lock.unlock()
        continuation?.resume(returning: value)
    }
}

// A PhotoKit result is an immutable snapshot. Only resolve the current page
// and any group of equal modification dates that crosses its boundary.
enum GalleryVisitOrder: RandomAccessCollection {
    case fetched(PHFetchResult<PHAsset>)
    case sorted([PHAsset])
    case modified(ModificationOrder)

    var startIndex: Int { 0 }
    var endIndex: Int {
        switch self {
        case .fetched(let result): return result.count
        case .sorted(let items): return items.count
        case .modified(let order): return order.source.count
        }
    }
    subscript(index: Int) -> PHAsset {
        switch self {
        case .fetched(let result): return result.object(at: index)
        case .sorted(let items): return items[index]
        case .modified(let order): return order[index]
        }
    }

    /// The source is fetched in descending modification order. Nil dates sort
    /// together at an end, but our fallback (capture date) can place them anywhere.
    func refiningModificationTies(dates: CaptureDateIndex.Snapshot) async -> GalleryVisitOrder? {
        guard !Task.isCancelled else { return nil }
        guard !isEmpty else { return self }
        if first?.modificationDate == nil || last?.modificationDate == nil {
            guard let all = await ordered(by: .modified, dates: dates) else { return nil }
            return .sorted(all)
        }
        return .modified(ModificationOrder(source: self, dates: dates))
    }

    // Photos sets a shared modification time on some batch imports. Resolve
    // ties with the same EXIF snapshot and ID rule as the full sort. Cache
    // just the current group so paging through it does not repeatedly sort it.
    final class ModificationOrder {
        fileprivate let source: GalleryVisitOrder
        private let dates: CaptureDateIndex.Snapshot
        private let lock = NSLock()
        private var range = 0..<0
        private var group: [PHAsset] = []

        fileprivate init(source: GalleryVisitOrder, dates: CaptureDateIndex.Snapshot) {
            self.source = source
            self.dates = dates
        }

        subscript(index: Int) -> PHAsset {
            lock.withLock {
                if range.contains(index) { return group[index - range.lowerBound] }
                let item = source[index]
                let stamp = item.modificationDate
                var start = index, end = index + 1
                while start > 0 && source[start - 1].modificationDate == stamp { start -= 1 }
                while end < source.endIndex && source[end].modificationDate == stamp { end += 1 }
                guard end - start > 1 else { return item }
                range = start..<end
                group = source[range].map { ($0, dates.date(for: $0), $0.localIdentifier) }
                    .sorted {
                        PhotoSortOrder.modified.precedes(capture: $0.1, modified: stamp, id: $0.2,
                                                         capture: $1.1, modified: stamp, id: $1.2)
                    }.map(\.0)
                return group[index - start]
            }
        }
    }

    func page(excluding excluded: Set<String>, start: Int, limit: Int) -> PhotoPage {
        var result: [PhotoItem] = []
        var cursor = Swift.max(0, start)
        let total = endIndex
        result.reserveCapacity(Swift.min(Swift.max(0, limit), Swift.max(0, total - cursor)))
        while cursor < total, result.count < limit {
            let asset = self[cursor]
            cursor += 1
            if !excluded.isEmpty, excluded.contains(asset.localIdentifier) { continue }
            result.append(PhotoItem(asset: asset, name: "Photo"))
        }
        return PhotoPage(photos: result, nextIndex: cursor, total: total)
    }

    // Match the loaded prefix on a background executor. Keep the exact visible
    // array if only the unloaded tail changed. Still commit the new paging cursor.
    func comparing(_ current: [PhotoItem], excluding excluded: Set<String>, limit: Int) async -> PageUpdate? {
        let total = endIndex
        var cursor = 0
        var matched = 0
        while cursor < total, matched < limit {
            if cursor.isMultiple(of: 128), Task.isCancelled { return nil }
            let asset = self[cursor]
            cursor += 1
            if !excluded.isEmpty, excluded.contains(asset.localIdentifier) { continue }
            guard matched < current.count, Self.sameVersion(current[matched].asset, asset) else {
                return replacement(current, excluding: excluded, limit: limit)
            }
            matched += 1
        }
        if matched != current.count { return replacement(current, excluding: excluded, limit: limit) }
        return PageUpdate(replacement: nil, nextIndex: cursor, total: total)
    }

    static func sameVersion(_ old: PHAsset, _ new: PHAsset) -> Bool {
        old === new || (old.localIdentifier == new.localIdentifier &&
            old.modificationDate == new.modificationDate && old.creationDate == new.creationDate &&
            old.pixelWidth == new.pixelWidth && old.pixelHeight == new.pixelHeight)
    }

    private func replacement(_ current: [PhotoItem], excluding excluded: Set<String>, limit: Int) -> PageUpdate? {
        guard !Task.isCancelled else { return nil }
        let fresh = page(excluding: excluded, start: 0, limit: limit)
        guard !Task.isCancelled else { return nil }
        // Only a locally resolved dimension must survive a new PhotoKit snapshot.
        // Normal assets need no second dictionary of every previously loaded item.
        var resolved: [String: PhotoItem] = [:]
        for item in current where item.resolvedWidth != nil || item.resolvedHeight != nil {
            resolved[item.id] = item
        }
        var items = fresh.photos
        if !resolved.isEmpty {
            for index in items.indices {
                if let old = resolved[items[index].id], Self.sameVersion(old.asset, items[index].asset) {
                    items[index] = old
                }
            }
        }
        return PageUpdate(replacement: items, nextIndex: fresh.nextIndex, total: fresh.total)
    }

    struct PageUpdate {
        let replacement: [PhotoItem]?
        let nextIndex: Int
        let total: Int
    }

    func ordered(by sort: PhotoSortOrder, dates: CaptureDateIndex.Snapshot) async -> [PHAsset]? {
        var keys: [(asset: PHAsset, capture: Date, modified: Date?, id: String)] = []
        keys.reserveCapacity(count)
        for index in indices {
            if index.isMultiple(of: 128), Task.isCancelled { return nil }
            let asset = self[index]
            keys.append((asset, dates.date(for: asset), asset.modificationDate, asset.localIdentifier))
        }
        guard !Task.isCancelled else { return nil }
        keys.sort {
            sort.precedes(capture: $0.capture, modified: $0.modified, id: $0.id,
                          capture: $1.capture, modified: $1.modified, id: $1.id)
        }
        return Task.isCancelled ? nil : keys.map(\.asset)
    }

    // Overview fetches are always in capture order. A fresh library with no
    // EXIF overrides can use the two ends of the creation-date sort directly.
    // Missing dates, pending overrides or exclusions still require a scan.
    func overview(for gallery: PunctumGallery, excluding excluded: Set<String>,
                  dates: CaptureDateIndex.Snapshot) async -> GalleryOverview? {
        guard !Task.isCancelled else { return nil }
        if excluded.isEmpty {
            let ordered: Bool
            switch self {
            case .sorted: ordered = true
            case .modified: ordered = false
            case .fetched(let result):
                ordered = dates.entries.isEmpty && result.lastObject?.creationDate != nil
                    && result.firstObject?.creationDate != nil
            }
            if ordered {
                return GalleryOverview(gallery: gallery, count: self.count,
                    timeSpan: PunctumFormatting.timeSpan(oldest: last.map(dates.date),
                                                         newest: first.map(dates.date)),
                    covers: prefix(4).map { PhotoItem(asset: $0, name: "Photo") })
            }
        }
        var count = 0
        var covers: [PhotoItem] = []
        var oldest: Date?
        var newest: Date?
        let largeAlbum = self.count > 1_024
        for index in indices {
            if index.isMultiple(of: 128), Task.isCancelled { return nil }
            if largeAlbum, index.isMultiple(of: 512),
               !(await CaptureDateIndex.shared.waitForGrid()) { return nil }
            let asset = self[index]
            if !excluded.isEmpty, excluded.contains(asset.localIdentifier) { continue }
            count += 1
            let date = dates.date(for: asset)
            oldest = Swift.min(oldest ?? date, date)
            newest = Swift.max(newest ?? date, date)
            if covers.count < 4 { covers.append(PhotoItem(asset: asset, name: "Photo")) }
        }
        return GalleryOverview(gallery: gallery, count: count,
            timeSpan: PunctumFormatting.timeSpan(oldest: oldest, newest: newest), covers: covers)
    }
}

struct PhotoPage {
    let photos: [PhotoItem]
    let nextIndex: Int
    let total: Int
}

enum PhotoLibraryError: LocalizedError {
    case deleteFailed
    case moveFailed
    case favoriteUnavailable
    case favoriteReadOnly
    case favoriteFailed
    case dataUnavailable
    case imageUnavailable
    case saveFailed

    var errorDescription: String? {
        switch self {
        case .deleteFailed: return "照片未能移入系统相册的最近删除"
        case .moveFailed: return "照片未能移动到目标图集"
        case .favoriteUnavailable: return "无法访问这张照片，请检查相册权限"
        case .favoriteReadOnly: return "这张照片不支持修改收藏"
        case .favoriteFailed: return "未能更新收藏，请稍后重试"
        case .dataUnavailable: return "无法读取照片原始文件"
        case .imageUnavailable: return "无法读取照片画面"
        case .saveFailed: return "无法保存到系统相册"
        }
    }
}
