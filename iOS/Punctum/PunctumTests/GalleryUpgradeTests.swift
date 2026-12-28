import Photos
import XCTest
@testable import Punctum

final class GalleryUpgradeTests: XCTestCase {
    private let suite = "GalleryUpgrade.\(UUID().uuidString)"
    private lazy var defaults = UserDefaults(suiteName: suite)!
    private lazy var backup = FileManager.default.temporaryDirectory.appendingPathComponent(suite)
        .appendingPathComponent("manifest.json")
    private var store: GalleryStore { GalleryStore(defaults: defaults, backupURL: backup) }

    override func tearDownWithError() throws {
        defaults.removePersistentDomain(forName: suite)
        try? FileManager.default.removeItem(at: backup.deletingLastPathComponent())
    }

    func testLegacySelectionSurvivesLossOfPreferencesOrOfMirror() throws {
        let json = #"[{"id":"b","displayName":"我的哈苏","sortOrder":"sync","styleID":"light"},{"id":"a","displayName":"OPPO"}]"#
        defaults.set(Data(json.utf8), forKey: "punctum.galleries")
        let list = [PunctumGallery(id: "b", displayName: "我的哈苏", styleID: "light", sortOrder: .sync),
                    PunctumGallery(id: "a", displayName: "OPPO")]
        XCTAssertEqual(store.loadGalleries(), list)
        XCTAssertEqual(try JSONDecoder().decode([PunctumGallery].self, from: Data(contentsOf: backup)), list)
        defaults.removeObject(forKey: "punctum.galleries")
        XCTAssertEqual(store.loadGalleries(), list)
        try Data("damaged".utf8).write(to: backup)
        XCTAssertEqual(store.loadGalleries(), list)
        defaults.set(Data("damaged".utf8), forKey: "punctum.galleries")
        XCTAssertEqual(store.loadGalleries(), list)
        defaults.set(Data("[]".utf8), forKey: "punctum.galleries")
        XCTAssertEqual(store.loadGalleries(), list)
        store.saveGalleries([])
        defaults.set(Data(json.utf8), forKey: "punctum.galleries")
        XCTAssertEqual(store.loadGalleries(), [])
        defaults.removeObject(forKey: "punctum.galleries")
        XCTAssertEqual(store.loadGalleries(), [])
    }

    func testBadEntryCannotEraseOtherAlbumsOrDuplicateIDs() {
        let json = #"[{"id":"x","displayName":"X"},null,{"id":123},{"id":"x","displayName":"Y"},{"id":"a","displayName":"A","sortOrder":"modified"}]"#
        defaults.set(Data(json.utf8), forKey: "punctum.galleries")
        XCTAssertEqual(store.loadGalleries(), [PunctumGallery(id: "x", displayName: "X"),
                                              PunctumGallery(id: "a", displayName: "A", sortOrder: .modified)])
    }

    func testLateSnapshotCannotUndoManualRemoval() {
        let album = PunctumGallery(id: "a", displayName: "A")
        store.saveGalleries([album])
        store.saveGalleries([])
        store.saveOverviewSnapshots(["a": snapshot("a")])
        XCTAssertTrue(store.loadGalleries().isEmpty)
        XCTAssertTrue(store.unresolvedGalleryIDs.isEmpty)
    }

    private func snapshot(_ id: String) -> GalleryOverviewSnapshot {
        GalleryOverviewSnapshot(galleryID: id, count: 8, timeSpan: "2026.01", coverAssetIDs: [],
                                postcardCoverPath: nil, filmCoverPath: nil, ticketCoverPath: nil,
                                ticketDominantColorARGB: nil, ticketColorVersion: 5, updatedAt: Date())
    }

    @MainActor
    func testRefreshRestoresOnlyMatchingLegacyIDsAndNeverPrunesMissingOnes() async throws {
        #if targetEnvironment(simulator)
        guard PHPhotoLibrary.authorizationStatus(for: .readWrite) == .authorized else {
            throw XCTSkip("Needs the simulator's test photo library")
        }
        let album = try XCTUnwrap(PHAssetCollection.fetchAssetCollections(with: .smartAlbum,
                                            subtype: .smartAlbumUserLibrary, options: nil).firstObject)
        let id = album.localIdentifier
        let saved = PunctumGallery(id: UUID().uuidString + "/L0/040", displayName: "已有的别名", sortOrder: .modified)
        let missing = UUID().uuidString + "/L0/040"
        defaults.set(try JSONEncoder().encode([saved]), forKey: "punctum.galleries")
        store.saveOverviewSnapshots([id: snapshot(id), missing: snapshot(missing)])
        let model = GalleryViewModel(store: store, library: PhotoLibraryService(), imageCache: .shared,
                                     startLibraryUpdates: false)
        model.refreshAll()
        for _ in 0..<100 where model.galleries.count == 1 { try await Task.sleep(for: .milliseconds(40)) }
        XCTAssertEqual(model.galleries.first, saved)
        XCTAssertEqual(model.galleries.map(\.id), [saved.id, id])
        XCTAssertEqual(model.galleries.last?.displayName, album.localizedTitle)
        XCTAssertEqual(store.unresolvedGalleryIDs, [missing])
        XCTAssertEqual(store.loadGalleries(), model.galleries)
        model.removeGallery(at: 1)
        model.refreshAll()
        try await Task.sleep(for: .milliseconds(350))
        XCTAssertEqual(model.galleries, [saved])
        XCTAssertEqual(store.loadGalleries(), [saved])
        XCTAssertEqual(store.unresolvedGalleryIDs, [missing])
        #endif
    }
}
