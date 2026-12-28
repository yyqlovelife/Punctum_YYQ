import Photos
import XCTest
@testable import Punctum

@MainActor
final class PhotoFavoritesTests: XCTestCase {
    func testInitialAssetAndExternalChangesOverridePinnedPhoto() async {
        var system = ["A": true, "B": false]
        let favorites = PhotoFavorites(read: { system[$0] }, write: { _, _ in XCTFail() })
        XCTAssertTrue(favorites.value(for: "A", fallback: true))
        await favorites.refresh("A")
        XCTAssertTrue(favorites.value(for: "A", fallback: false))
        system = ["A": false, "B": true]
        favorites.libraryDidChange()
        await favorites.refresh("A")
        await favorites.refresh("B")
        XCTAssertFalse(favorites.value(for: "A", fallback: true))
        XCTAssertTrue(favorites.value(for: "B", fallback: false))
    }

    func testRoundTripTargetsOriginalIdentifier() async {
        var system = ["A": false, "B": true]
        let favorites = PhotoFavorites(read: { system[$0] }, write: { system[$1] = $0 })
        for value in [true, false] {
            let error = await favorites.set(value, for: "A")
            XCTAssertNil(error)
            XCTAssertEqual(system, ["A": value, "B": true])
            XCTAssertEqual(favorites.value(for: "A", fallback: !value), value)
            XCTAssertFalse(favorites.isUpdating("A"))
        }
    }

    func testCancelledChangeRollsBackSilently() async {
        let favorites = PhotoFavorites(read: { _ in true }, write: { _, _ in
            throw NSError(domain: PHPhotosErrorDomain, code: PHPhotosError.userCancelled.rawValue)
        })
        let error = await favorites.set(false, for: "A")
        XCTAssertNil(error)
        XCTAssertTrue(favorites.value(for: "A", fallback: false))
        XCTAssertFalse(favorites.isUpdating("A"))
    }

    func testLossOfPhotoAccessDoesNotLeaveAPendingFavorite() async {
        let favorites = PhotoFavorites(read: { _ in nil }, write: { _, _ in
            throw PhotoLibraryError.favoriteUnavailable
        })
        let error = await favorites.set(true, for: "removed")
        XCTAssertEqual(error, PhotoLibraryError.favoriteUnavailable.localizedDescription)
        XCTAssertFalse(favorites.value(for: "removed", fallback: false))
        XCTAssertFalse(favorites.isUpdating("removed"))
    }

    func testFailedOrUnconfirmedWriteDoesNotLeaveAFalseHeart() async {
        let readOnly = PhotoFavorites(read: { _ in false }, write: { _, _ in
            throw PhotoLibraryError.favoriteReadOnly
        })
        let failure = await readOnly.set(true, for: "A")
        XCTAssertEqual(failure, PhotoLibraryError.favoriteReadOnly.localizedDescription)
        XCTAssertFalse(readOnly.value(for: "A", fallback: true))
        let unchanged = PhotoFavorites(read: { _ in false }, write: { _, _ in })
        let mismatch = await unchanged.set(true, for: "A")
        XCTAssertNotNil(mismatch)
        XCTAssertFalse(unchanged.value(for: "A", fallback: true))
    }

    func testLateReadCannotUndoAnAlreadyCompletedWrite() async {
        var held: CheckedContinuation<Bool?, Never>?
        var first = true
        let started = expectation(description: "initial snapshot")
        let favorites = PhotoFavorites(read: { _ in
            if first {
                first = false
                return await withCheckedContinuation { held = $0; started.fulfill() }
            }
            return true
        }, write: { _, _ in })
        let old = Task { await favorites.refresh("A") }
        await fulfillment(of: [started], timeout: 2)
        let error = await favorites.set(true, for: "A")
        XCTAssertNil(error)
        held?.resume(returning: false)
        await old.value
        XCTAssertTrue(favorites.value(for: "A", fallback: false))
    }

    func testSystemChangeSupersedesReadAlreadyInFlight() async {
        var held: CheckedContinuation<Bool?, Never>?
        let started = expectation(description: "snapshot before changing in Photos")
        let favorites = PhotoFavorites(read: { _ in
            guard held == nil else { return true }
            return await withCheckedContinuation { held = $0; started.fulfill() }
        }, write: { _, _ in XCTFail("A read must not modify the library") })
        let stale = Task { await favorites.refresh("A") }
        await fulfillment(of: [started], timeout: 2)
        favorites.libraryDidChange()
        await favorites.refresh("A")
        held?.resume(returning: false)
        await stale.value
        XCTAssertTrue(favorites.value(for: "A", fallback: false))
        favorites.endVisit()
        XCTAssertFalse(favorites.value(for: "A", fallback: false))
    }

    func testWriteSurvivesQuickPagingAndDoesNotBlockOrMarkAnotherPhoto() async {
        var held: CheckedContinuation<Void, Never>?
        var system = ["A": false, "B": true]
        var writes: [String] = []
        let started = expectation(description: "writing A")
        let favorites = PhotoFavorites(read: { system[$0] }, write: { value, id in
            writes.append(id)
            if id == "A" { await withCheckedContinuation { held = $0; started.fulfill() } }
            system[id] = value
        })
        let a = Task { await favorites.set(true, for: "A") }
        await fulfillment(of: [started], timeout: 2)
        XCTAssertTrue(favorites.isUpdating("A"))
        XCTAssertTrue(favorites.value(for: "A", fallback: false))
        XCTAssertFalse(favorites.isUpdating("B"))
        XCTAssertFalse(favorites.value(for: "B", fallback: false))
        _ = await favorites.set(false, for: "A")
        favorites.libraryDidChange()
        await favorites.refresh("A")
        XCTAssertTrue(favorites.value(for: "A", fallback: false))
        _ = await favorites.set(false, for: "B")
        favorites.endVisit()
        XCTAssertTrue(favorites.isUpdating("A"))
        held?.resume()
        let error = await a.value
        XCTAssertNil(error)
        XCTAssertEqual(writes, ["A", "B"])
        XCTAssertEqual(system, ["A": true, "B": false])
        XCTAssertFalse(favorites.value(for: "B", fallback: false))
    }
}
