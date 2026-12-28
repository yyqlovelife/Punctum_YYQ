import Photos
import XCTest
@testable import Punctum

private final class GridAsset: PHAsset, @unchecked Sendable {
    let identifier: String
    let dimensions: (Int, Int)
    let modified: Date?
    let captured: Date?
    init(_ id: String, _ width: Int = 3000, _ height: Int = 4000, date: Date? = nil, capture: Date? = nil) {
        identifier = id
        dimensions = (width, height)
        modified = date
        captured = capture
        super.init()
    }
    override var localIdentifier: String { identifier }
    override var pixelWidth: Int { dimensions.0 }
    override var pixelHeight: Int { dimensions.1 }
    override var modificationDate: Date? { modified }
    override var creationDate: Date? { captured }
}

private final class ControlledPhotos: PHCachingImageManager, @unchecked Sendable {
    struct Request {
        let id: String
        let size: CGSize
        let mode: PHImageContentMode
        let resize: PHImageRequestOptionsResizeMode?
        let network: Bool
        let send: (UIImage?, [AnyHashable: Any]?) -> Void
    }
    var calls: [Request] = []
    var cancelled: [PHImageRequestID] = []

    override func requestImage(for asset: PHAsset, targetSize: CGSize, contentMode: PHImageContentMode,
                               options: PHImageRequestOptions?,
                               resultHandler: @escaping (UIImage?, [AnyHashable: Any]?) -> Void) -> PHImageRequestID {
        calls.append(Request(id: asset.localIdentifier, size: targetSize, mode: contentMode, resize: options?.resizeMode,
                             network: options?.isNetworkAccessAllowed == true, send: resultHandler))
        return PHImageRequestID(calls.count)
    }

    override func cancelImageRequest(_ requestID: PHImageRequestID) { cancelled.append(requestID) }
}

@MainActor
final class GalleryThumbnailTests: XCTestCase {
    private func item(_ id: String, _ w: Int = 3000, _ h: Int = 4000) -> PhotoItem {
        PhotoItem(asset: GridAsset(id, w, h), name: id)
    }

    private func image(_ edge: CGFloat, scale: CGFloat = 1) -> UIImage {
        let format = UIGraphicsImageRendererFormat()
        format.scale = scale
        return UIGraphicsImageRenderer(size: CGSize(width: edge, height: edge), format: format).image {
            UIColor.red.setFill()
            $0.fill(CGRect(x: 0, y: 0, width: edge, height: edge))
        }
    }

    private func settle() async {
        await withCheckedContinuation { continuation in
            DispatchQueue.main.async { continuation.resume() }
        }
    }

    func testModifiedPagingResolvesCrossPageTiesWithEXIFAndStableIDs() async throws {
        let edit = Date(timeIntervalSince1970: 900)
        let batch = (0..<183).map { i in
            GridAsset("item-\(i)", date: edit, capture: Date(timeIntervalSince1970: Double(i % 18)))
        }
        let source = GalleryVisitOrder.sorted(
            [GridAsset("first", date: edit.addingTimeInterval(1))] + batch +
            [GridAsset("last", date: edit.addingTimeInterval(-1))]
        )
        let dates = CaptureDateIndex.Snapshot(entries: [
            "item-5": .init(modification: edit, capture: Date(timeIntervalSince1970: 650)),
            "item-4": .init(modification: .distantPast, capture: .distantFuture)
        ])
        let lazy = await source.refiningModificationTies(dates: dates)
        let order = try XCTUnwrap(lazy)
        guard case .modified = order else { return XCTFail("Materialized the entire visit") }
        let reference = await source.ordered(by: .modified, dates: dates)
        let expected = try XCTUnwrap(reference).map(\.localIdentifier)
        XCTAssertEqual(order[110].localIdentifier, expected[110])
        XCTAssertEqual(order[1].localIdentifier, "item-5")
        let excluded: Set<String> = ["item-6", "item-112", "first"]
        var ids: [String] = [], cursor = 0
        while cursor < order.count {
            let page = order.page(excluding: excluded, start: cursor, limit: 80)
            ids.append(contentsOf: page.photos.map(\.id))
            XCTAssertGreaterThan(page.nextIndex, cursor)
            cursor = page.nextIndex
        }
        XCTAssertEqual(ids, expected.filter { !excluded.contains($0) })
        XCTAssertEqual(order.map(\.localIdentifier), expected)
    }

    func testNilModificationUsesCaptureDateAcrossTheWholeVisit() async throws {
        let a = GridAsset("a", date: Date(timeIntervalSince1970: 200))
        let b = GridAsset("b", date: Date(timeIntervalSince1970: 100))
        let c = GridAsset("c", capture: Date(timeIntervalSince1970: 150))
        for list in [[a,b,c], [c,a,b], [a], []] {
            let dates = CaptureDateIndex.Snapshot(entries: [:])
            let result = await GalleryVisitOrder.sorted(list).refiningModificationTies(dates: dates)
            let actual = try XCTUnwrap(result).map(\.localIdentifier)
            XCTAssertEqual(actual, list.count == 3 ? ["a","c","b"] : list.map(\.localIdentifier))
        }
    }

    #if targetEnvironment(simulator)
    func testModifiedPhotoKitMatchesFullSortAcrossAllPages() async throws {
        guard PHPhotoLibrary.authorizationStatus(for: .readWrite) == .authorized,
              let library = PHAssetCollection.fetchAssetCollections(
                  with: .smartAlbum, subtype: .smartAlbumUserLibrary, options: nil
              ).firstObject else { throw XCTSkip("Requires an authorized simulator library") }
        let gallery = PunctumGallery(id: library.localIdentifier, displayName: "Recents", sortOrder: .modified)
        let photos = PhotoLibraryService()
        let result = await photos.visitOrder(for: gallery)
        let visit = try XCTUnwrap(result)
        let options = PHFetchOptions()
        options.predicate = NSPredicate(format: "mediaType == %d", PHAssetMediaType.image.rawValue)
        options.includeHiddenAssets = false
        let all = GalleryVisitOrder.fetched(PHAsset.fetchAssets(in: library, options: options))
        let dates = await CaptureDateIndex.shared.snapshot()
        let reference = await all.ordered(by: .modified, dates: dates)
        let expected = try XCTUnwrap(reference)
        XCTAssertEqual(visit.count, expected.count)
        var cursor = 0
        while cursor < visit.count {
            let page = visit.page(excluding: [], start: cursor, limit: 80)
            guard page.nextIndex > cursor else { return XCTFail("Stalled at \(cursor)") }
            XCTAssertEqual(page.photos.map(\.id), expected[cursor..<page.nextIndex].map(\.localIdentifier))
            cursor = page.nextIndex
        }
        print("PunctumBench modified PhotoKit order matched \(cursor) items")
    }
    #endif

    func testMatchesPhysicalPixelsForPortraitLandscapeSquareAndUnevenPairs() {
        let vertical = item("portrait"), horizontal = item("landscape", 4000, 3000)
        let square = item("square", 3000, 3000)
        for (p, expected) in [(vertical, CGSize(width: 590, height: 786)),
                              (horizontal, CGSize(width: 590, height: 443)),
                              (square, CGSize(width: 590, height: 590))] {
            let layout = GalleryRowLayout(p, p)
            XCTAssertEqual(layout.target(p, column: 0, pixelWidth: 1179), expected)
            XCTAssertEqual(GalleryRowLayout(p, nil).target(p, column: 0, pixelWidth: 1179), expected)
        }
        let wide = item("wide", 4032, 2268), narrow = item("narrow", 2268, 4032)
        let mixed = GalleryRowLayout(wide, narrow)
        XCTAssertEqual(mixed.target(wide, column: 0, pixelWidth: 1179), CGSize(width: 896, height: 504))
        XCTAssertEqual(mixed.target(narrow, column: 1, pixelWidth: 1179), CGSize(width: 284, height: 504))
    }

    func testTinyPanoramaAndMissingDimensionsHaveBoundedTargets() {
        let small = item("tiny", 80, 60), pano = item("pano", 30000, 2200), unknown = item("unknown", 0, 0)
        let tiny = GalleryRowLayout(small, nil).target(small, column: 0, pixelWidth: 1179)
        XCTAssertEqual(tiny.width, 80)
        XCTAssertEqual(tiny.height, 60)
        for photo in [pano, unknown, item("tall", 3000, 24000)] {
            let size = GalleryRowLayout(photo, nil).target(photo, column: 0, pixelWidth: 6000)
            XCTAssertGreaterThan(min(size.width, size.height), 0)
            XCTAssertLessThanOrEqual(max(size.width, size.height), 1536)
        }
    }

    func testFiftyThousandPhotoWindowIsBoundedAndFollowsDirection() {
        for start in stride(from: 0, to: 50_000, by: 17) {
            let end = min(49_999, start + 9)
            for backwards in [true, false] {
                let window = GalleryThumbnails.window(count: 50_000, visible: start...end, backwards: backwards)
                XCTAssertLessThanOrEqual(window.count, 38)
                XCTAssertEqual(window.count, Set(window).count)
                XCTAssertTrue(window.allSatisfy { (0..<50_000).contains($0) })
                XCTAssertTrue(Set(start...end).isSubset(of: window))
            }
        }
        let down = GalleryThumbnails.window(count: 50_000, visible: 78...85, backwards: false)
        let up = GalleryThumbnails.window(count: 50_000, visible: 78...85, backwards: true)
        XCTAssertEqual(Array(down.prefix(10)), Array(78...87))
        XCTAssertEqual(Array(up.prefix(10)), Array(78...85) + [77, 76])
        XCTAssertEqual(GalleryThumbnails.window(count: 0, visible: 0...1, backwards: false), [])
    }

    func testVisibleCellSharesLocalWarmRequestAndReopeningIsACacheHit() async throws {
        let photos = [item("a"), item("b")]
        let source = ControlledPhotos(), cache = PhotoThumbnailCache()
        let pipeline = GalleryThumbnails(manager: source, cache: cache)
        pipeline.prime(photos, pixelWidth: 1179)
        XCTAssertEqual(source.calls.count, 2)
        XCTAssertTrue(source.calls.allSatisfy { !$0.network && $0.mode == .aspectFill })
        let tile = GalleryThumbnails.Tile(photos[0].asset, size: CGSize(width: 590, height: 786))
        var frames: [UIImage] = []
        _ = pipeline.load(tile) { frames.append($0) }
        _ = pipeline.load(tile) { frames.append($0) }
        XCTAssertEqual(source.calls.count, 2)
        let result = image(800)
        source.calls[0].send(result, nil)
        await settle()
        XCTAssertEqual(frames.count, 2)
        XCTAssertTrue(cache.image(for: tile.version, size: tile.size) === result)
        XCTAssertNil(pipeline.load(tile) { frames.append($0) })
        XCTAssertTrue(frames.last === result)
        XCTAssertEqual(source.calls.count, 2)
    }

    func testBouncingLazyRowsDoNotKeepReversingTheWarmQueue() {
        var direction = GalleryThumbnails.Direction()
        for (step, index) in [0, 2, 4, 6, 8, 6, 8, 6].enumerated() {
            direction.update(first: index, time: Double(step) / 60)
            XCTAssertFalse(direction.backwards)
        }
        for (step, index) in [4, 6, 4, 2, 4, 2, 0, 2].enumerated() {
            direction.update(first: index, time: Double(step + 8) / 60)
            XCTAssertTrue(direction.backwards)
        }
        direction.update(first: 4, time: 16.0 / 60)
        XCTAssertFalse(direction.backwards)
    }

    func testSameFrameRetractionsKeepBothRowsAndDoNotReverseFling() {
        var direction = GalleryThumbnails.Direction()
        // Real trace from a return fling in a 50,006-photo library.
        direction.update(first: 280, time: 7.6)
        direction.update(first: 274, time: 7.64)
        direction.update(first: 270, time: 7.656)
        direction.update(first: 274, time: 7.657)
        XCTAssertTrue(direction.backwards)
        let visible = direction.covering(274...283)
        XCTAssertEqual(visible, 270...283)
        let keep = GalleryThumbnails.window(count: 50_006, visible: visible, backwards: true)
        XCTAssertTrue(keep.contains(246))
        XCTAssertTrue(keep.contains(267))
        direction.update(first: 268, time: 7.673)
        direction.update(first: 274, time: 7.674)
        XCTAssertTrue(direction.backwards)
        // Reversing on the next 120 Hz frame must still respond.
        direction.update(first: 272, time: 7.682)
        XCTAssertFalse(direction.backwards)
        direction.update(first: 268, time: 7.683)
        XCTAssertFalse(direction.backwards)
        direction.update(first: 0, time: 7.684)
        XCTAssertTrue(direction.backwards)
    }

    func testBurstDetectionIgnoresPlacementJumpsAndOrdinaryScroll() {
        var direction = GalleryThumbnails.Direction()
        XCTAssertFalse(direction.update(first: 0, time: 0))
        XCTAssertFalse(direction.update(first: 300, time: 0.01))
        for i in 1...12 {
            XCTAssertFalse(direction.update(first: 300 + 2 * i, time: 0.04 * Double(i)))
        }
        XCTAssertFalse(direction.update(first: 326, time: 1))
        XCTAssertFalse(direction.update(first: 328, time: 1.02))
        XCTAssertFalse(direction.update(first: 330, time: 1.04))
        XCTAssertTrue(direction.update(first: 332, time: 1.06))
        XCTAssertFalse(direction.update(first: 330, time: 1.07))
        XCTAssertFalse(direction.update(first: 332, time: 1.08))
        XCTAssertFalse(direction.update(first: 334, time: 2.0))
    }

    func testFlingPromotesVisiblePhotosAtRestAndIgnoresLateMovingImage() async throws {
        let source = ControlledPhotos(), cache = PhotoThumbnailCache()
        let pipeline = GalleryThumbnails(manager: source, cache: cache)
        let tile = GalleryThumbnails.Tile(GridAsset("fast"), size: CGSize(width: 600, height: 800))
        pipeline.didScrollRapidly()
        var frames: [UIImage] = []
        _ = pipeline.load(tile) { frames.append($0) }
        let during = try XCTUnwrap(source.calls.first)
        XCTAssertFalse(during.network)
        XCTAssertLessThan(during.size.width, tile.size.width)
        XCTAssertGreaterThanOrEqual(during.size.width, tile.size.width * 0.75)
        let moving = image(608)
        during.send(moving, nil)
        await settle()
        XCTAssertTrue(frames.last === moving)
        XCTAssertNil(cache.image(for: tile.version, size: tile.size))
        try await Task.sleep(for: .milliseconds(180))
        XCTAssertEqual(source.calls.count, 2)
        let final = try XCTUnwrap(source.calls.last)
        XCTAssertEqual(final.size, tile.size)
        during.send(image(40), [PHImageResultIsDegradedKey: true])
        final.send(image(70), [PHImageResultIsDegradedKey: true])
        await settle()
        XCTAssertEqual(frames.count, 1)
        let clear = image(800)
        final.send(clear, nil)
        await settle()
        XCTAssertTrue(frames.last === clear)
        XCTAssertTrue(cache.image(for: tile.version, size: tile.size) === clear)
    }

    func testFlingThatOutrunsPhotosDoesNotStrandOrReloadDiscardedTiles() async throws {
        let source = ControlledPhotos(), cache = PhotoThumbnailCache()
        let pipeline = GalleryThumbnails(manager: source, cache: cache)
        let size = CGSize(width: 590, height: 786)
        pipeline.didScrollRapidly()
        let keep = GalleryThumbnails.Tile(GridAsset("keep"), size: size)
        var frames: [UIImage] = []
        _ = pipeline.load(keep) { frames.append($0) }
        let gone = GalleryThumbnails.Tile(GridAsset("gone"), size: size)
        let token = try XCTUnwrap(pipeline.load(gone) { _ in XCTFail("offscreen callback") })
        pipeline.cancel(token)
        try await Task.sleep(for: .milliseconds(180))
        source.calls[0].send(image(600), nil)
        source.calls[1].send(image(600), nil)
        await settle()
        XCTAssertEqual(source.calls.map(\.id), ["keep", "gone", "keep"])
        let request = try XCTUnwrap(source.calls.last)
        XCTAssertEqual(request.size, size)
        request.send(image(800), nil)
        await settle()
        XCTAssertEqual(frames.count, 2)
        XCTAssertNil(cache.previewImage(for: "gone"))
    }

    func testFinalOfEqualSizeReplacesBlurryPreviewEvenAfterCellReuse() async throws {
        let source = ControlledPhotos()
        let loader = PhotoImageLoader(gridRequests: GalleryThumbnails(manager: source))
        let a = GridAsset(UUID().uuidString)
        let b = GridAsset(UUID().uuidString)
        let size = CGSize(width: 240, height: 320)
        loader.load(asset: a, targetSize: size, grid: true)
        let preview = image(320), final = image(320)
        source.calls[0].send(preview, [PHImageResultIsDegradedKey: true])
        await settle()
        XCTAssertTrue(loader.image === preview)
        XCTAssertNil(PhotoThumbnailCache.shared.image(for: a.localIdentifier, size: size))
        loader.load(asset: b, targetSize: size, grid: true)
        XCTAssertNil(loader.image)
        source.calls[0].send(image(600), nil)
        source.calls[1].send(preview, [PHImageResultIsDegradedKey: true])
        await settle()
        XCTAssertTrue(loader.image === preview)
        source.calls[1].send(final, nil)
        await settle()
        XCTAssertTrue(loader.image === final)
        loader.cancel(releaseImage: true)
        XCTAssertNil(loader.image)
        loader.load(asset: b, targetSize: size, grid: true)
        XCTAssertTrue(loader.image === final)
        XCTAssertEqual(source.calls.count, 2)
    }

    func testMovingWindowDoesNotRepeatedlyProbeCloudOnlyPhotos() async {
        let source = ControlledPhotos()
        let pipeline = GalleryThumbnails(manager: source, cache: PhotoThumbnailCache())
        let photos = (0..<24).map { item("cloud-\($0)") }
        pipeline.prime(photos, pixelWidth: 1179)
        let unavailable: [AnyHashable: Any] = [PHImageResultIsInCloudKey: true]
        let first = source.calls[0]
        first.send(nil, unavailable)
        await settle()
        for end in 12...20 {
            pipeline.preheat(photos, indices: 0..<end, pixelWidth: 1179)
        }
        for _ in 0..<4 {
            source.calls.forEach { $0.send(nil, unavailable) }
            await settle()
        }
        pipeline.preheat(photos, indices: 0..<20, pixelWidth: 1179)
        XCTAssertEqual(source.calls.filter { $0.id == first.id }.count, 1)
        XCTAssertTrue(source.calls.allSatisfy { !$0.network })
        _ = pipeline.load(.init(photos[0].asset, size: first.size)) { _ in }
        XCTAssertEqual(source.calls.last?.id, first.id)
        XCTAssertEqual(source.calls.last?.network, true)
        pipeline.stopPreheating()
    }

    func testDegradedNeverBecomesReadyOrReplacesFinishedImage() async throws {
        let source = ControlledPhotos(), cache = PhotoThumbnailCache()
        let pipeline = GalleryThumbnails(manager: source, cache: cache)
        let tile = GalleryThumbnails.Tile(GridAsset("a", 900, 900), size: CGSize(width: 600, height: 600))
        var frames: [UIImage] = []
        _ = pipeline.load(tile) { frames.append($0) }
        let send = try XCTUnwrap(source.calls.first).send
        let low = image(90), intermediate = image(200, scale: 2), high = image(600)
        let degraded: [AnyHashable: Any] = [PHImageResultIsDegradedKey: true]
        send(low, degraded)
        await settle()
        XCTAssertNil(cache.image(for: tile.version, size: tile.size))
        XCTAssertNil(cache.previewImage(for: tile.version))
        send(intermediate, degraded)
        await settle()
        send(low, degraded)
        await settle()
        XCTAssertTrue(frames.last === intermediate)
        send(high, nil)
        await settle()
        send(low, degraded)
        await settle()
        XCTAssertTrue(frames.last === high)
        XCTAssertTrue(cache.image(for: tile.version, size: tile.size) === high)
        XCTAssertTrue(cache.previewImage(for: tile.version) === high)
        XCTAssertFalse(PhotoThumbnailCache.isBetter(low, than: high, target: tile.size))
    }

    func testFastScrollCancelsDepartedWorkButRetainsVisibleAndSharedJobs() async throws {
        let source = ControlledPhotos(), cache = PhotoThumbnailCache()
        let pipeline = GalleryThumbnails(manager: source, cache: cache)
        let photos = (0..<240).map { item(String($0)) }
        pipeline.prime(photos, pixelWidth: 1179)
        XCTAssertEqual(source.calls.count, GalleryThumbnails.warmLimit)
        let tile = GalleryThumbnails.Tile(photos[0].asset, size: source.calls[0].size)
        var deliveries = 0
        let first = try XCTUnwrap(pipeline.load(tile) { _ in XCTFail("Cancelled cell received an image") })
        _ = pipeline.load(tile) { _ in deliveries += 1 }
        pipeline.cancel(first)
        pipeline.preheat(photos, indices: 190..<210, pixelWidth: 1179)
        XCTAssertEqual(source.cancelled.count, GalleryThumbnails.warmLimit - 1)
        XCTAssertFalse(source.cancelled.contains(1))
        let before = source.calls.count
        pipeline.stopPreheating()
        XCTAssertEqual(source.cancelled.count, before - 1)
        source.calls[1].send(image(700), nil)
        source.calls[0].send(image(800), nil)
        await settle()
        XCTAssertEqual(deliveries, 1)
        XCTAssertNil(cache.previewImage(for: photos[1].id))
        XCTAssertEqual(source.calls.count, before)
    }

    func testLateCallbackFromCancelledLoadCannotReplaceNewRequestForSameID() async throws {
        let source = ControlledPhotos(), cache = PhotoThumbnailCache()
        let pipeline = GalleryThumbnails(manager: source, cache: cache)
        let tile = GalleryThumbnails.Tile(GridAsset("edit"), size: CGSize(width: 540, height: 720))
        let old = try XCTUnwrap(pipeline.load(tile) { _ in XCTFail() })
        pipeline.cancel(old)
        var current: UIImage?
        _ = pipeline.load(tile) { current = $0 }
        let a = image(120), b = image(720)
        source.calls[0].send(a, nil)
        await settle()
        XCTAssertNil(current)
        source.calls[1].send(b, nil)
        await settle()
        XCTAssertTrue(current === b)
        XCTAssertTrue(cache.previewImage(for: tile.version) === b)
    }

    func testCloudAccessOnlyForRequestedTilesAndNoPoisonedFailure() async throws {
        let source = ControlledPhotos(), cache = PhotoThumbnailCache()
        let pipeline = GalleryThumbnails(manager: source, cache: cache)
        let photos = [item("a"), item("b")]
        pipeline.prime(photos, pixelWidth: 1179)
        let tile = GalleryThumbnails.Tile(photos[0].asset, size: source.calls[0].size)
        var value: UIImage?
        _ = pipeline.load(tile) { value = $0 }
        let unavailable: [AnyHashable: Any] = [PHImageResultIsInCloudKey: true]
        source.calls[0].send(nil, unavailable)
        source.calls[1].send(nil, unavailable)
        await settle()
        XCTAssertEqual(source.calls.count, 3)
        XCTAssertEqual(source.calls[2].id, "a")
        XCTAssertTrue(source.calls[2].network)
        source.calls[2].send(nil, [PHImageErrorKey: NSError(domain: "offline", code: 1)])
        await settle()
        XCTAssertNil(value)
        XCTAssertNil(cache.previewImage(for: tile.version))
        _ = pipeline.load(tile) { value = $0 }
        let final = image(800)
        source.calls[3].send(final, nil)
        await settle()
        XCTAssertTrue(value === final)
    }

    func testSmallCloudStandInWithoutDegradedFlagCannotBlockFullRequest() async {
        let source = ControlledPhotos(), cache = PhotoThumbnailCache()
        let pipeline = GalleryThumbnails(manager: source, cache: cache)
        let photos = [item("cloud")]
        pipeline.prime(photos, pixelWidth: 1179)
        let tile = GalleryThumbnails.Tile(photos[0].asset, size: source.calls[0].size)
        var value: UIImage?
        _ = pipeline.load(tile) { value = $0 }
        let tiny = image(80), full = image(800)
        source.calls[0].send(tiny, [PHImageResultIsInCloudKey: true])
        await settle()
        XCTAssertTrue(value === tiny)
        XCTAssertNil(cache.image(for: tile.version, size: tile.size))
        XCTAssertNil(cache.previewImage(for: tile.version))
        XCTAssertEqual(source.calls.count, 2)
        XCTAssertTrue(source.calls.last?.network == true)
        XCTAssertEqual(source.calls.last?.resize, .exact)
        source.calls.last?.send(full, nil)
        await settle()
        XCTAssertTrue(value === full)
        XCTAssertTrue(cache.image(for: tile.version, size: tile.size) === full)
    }

    func testUndersizedFinalHasOnlyOneRetryAndNeverBecomesReady() async {
        let source = ControlledPhotos(), cache = PhotoThumbnailCache()
        let pipeline = GalleryThumbnails(manager: source, cache: cache)
        let tile = GalleryThumbnails.Tile(GridAsset("approx"), size: CGSize(width: 560, height: 700))
        var frames: [UIImage] = []
        _ = pipeline.load(tile) { frames.append($0) }
        let tiny = image(60)
        source.calls[0].send(tiny, nil)
        await settle()
        XCTAssertEqual(source.calls.last?.resize, .exact)
        source.calls.last?.send(tiny, nil)
        await settle()
        XCTAssertEqual(source.calls.count, 2)
        XCTAssertEqual(frames.count, 1)
        XCTAssertNil(cache.gridImage(for: tile.version, size: tile.size))
    }

    func testPausedCellRetainsFrameButRestartsAnInterruptedCloudDownload() async {
        let asset = GridAsset(UUID().uuidString)
        let source = ControlledPhotos()
        let loader = PhotoImageLoader(gridRequests: .init(manager: source))
        let preview = image(100), clear = image(800)
        let size = CGSize(width: 590, height: 786)
        loader.load(asset: asset, targetSize: size, grid: true)
        source.calls[0].send(preview, [PHImageResultIsDegradedKey: true])
        await settle()
        loader.pause()
        XCTAssertTrue(loader.image === preview)
        loader.load(asset: asset, targetSize: size, grid: true)
        XCTAssertTrue(loader.image === preview)
        XCTAssertEqual(source.calls.count, 2)
        source.calls[0].send(image(1000), nil)
        source.calls[1].send(clear, nil)
        await settle()
        XCTAssertTrue(loader.image === clear)
    }

    func testLargerCompletePreviewCanBeReusedButSquareCropCannot() {
        let cache = PhotoThumbnailCache()
        let cover = image(850)
        cache.store(cover, for: "same", size: CGSize(width: 850, height: 850))
        XCTAssertTrue(cache.gridImage(for: "same", size: CGSize(width: 590, height: 590)) === cover)
        XCTAssertNil(cache.gridImage(for: "same", size: CGSize(width: 590, height: 786)))
        XCTAssertNil(cache.gridImage(for: "same", size: CGSize(width: 900, height: 900)))
    }

    func testEditWithSameIdentifierAndDimensionsGetsNewCacheKey() async {
        let source = ControlledPhotos(), cache = PhotoThumbnailCache()
        let pipeline = GalleryThumbnails(manager: source, cache: cache)
        let size = CGSize(width: 590, height: 786)
        let first = GalleryThumbnails.Tile(GridAsset("A", date: Date(timeIntervalSince1970: 1)), size: size)
        let edited = GalleryThumbnails.Tile(GridAsset("A", date: Date(timeIntervalSince1970: 2)), size: size)
        let prior = image(800)
        cache.store(prior, for: first.version, size: size)
        XCTAssertNotEqual(first.key, edited.key)
        var observed: UIImage?
        _ = pipeline.load(edited) { observed = $0 }
        XCTAssertNil(observed)
        XCTAssertEqual(source.calls.count, 1)
        let new = image(800)
        source.calls[0].send(new, nil)
        await settle()
        XCTAssertTrue(observed === new)
        XCTAssertTrue(cache.previewImage(for: edited.version) === new)
    }
}
