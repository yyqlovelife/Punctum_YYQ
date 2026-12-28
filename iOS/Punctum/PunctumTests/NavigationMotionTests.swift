import XCTest
import SwiftUI
import UIKit
@testable import Punctum

final class NavigationMotionTests: XCTestCase {
    func testShortTapCompletesDownstrokeAndReboundsOnce() throws {
        var press = PressCycle()
        let action = try XCTUnwrap(press.begin())
        XCTAssertTrue(press.end())
        XCTAssertEqual(press.step, .releasing)
        XCTAssertNil(press.begin())
        XCTAssertFalse(press.finish(action))
        press.downFinished(action)
        XCTAssertEqual(press.step, .bouncing)
        XCTAssertFalse(press.end())
        XCTAssertTrue(press.finish(action))
        XCTAssertFalse(press.finish(action))
        XCTAssertEqual(press.step, .idle)
    }

    func testHoldDoesNotTriggerUntilLift() throws {
        var press = PressCycle()
        let action = try XCTUnwrap(press.begin())
        press.downFinished(action)
        XCTAssertEqual(press.step, .holding)
        XCTAssertFalse(press.finish(action))
        XCTAssertTrue(press.end())
        XCTAssertEqual(press.step, .bouncing)
        XCTAssertTrue(press.finish(action))
    }

    func testCancellationRejectsPendingCompletionsAndAllowsFreshTap() throws {
        var press = PressCycle()
        let dragged = try XCTUnwrap(press.begin())
        press.cancel()
        XCTAssertFalse(press.end())
        let next = try XCTUnwrap(press.begin())
        press.downFinished(dragged)
        XCTAssertTrue(press.end())
        XCTAssertEqual(press.step, .releasing)
        press.downFinished(next)
        press.cancel()
        XCTAssertFalse(press.finish(next))
        XCTAssertNotNil(press.begin())
    }

    private func assertRect(_ actual: CGRect, _ target: CGRect,
                            file: StaticString = #filePath, line: UInt = #line) {
        for (a, b) in [(actual.minX, target.minX), (actual.minY, target.minY),
                       (actual.maxX, target.maxX), (actual.maxY, target.maxY)] {
            XCTAssertEqual(a, b, accuracy: 0.001, file: file, line: line)
        }
    }

    func testHomeCardMapsSafeAreaAndPartiallyScrolledCards() {
        let page = CGRect(x: 0, y: -59, width: 393, height: 852)
        for card in [CGRect(x: 24, y: 254, width: 345, height: 200),
                     CGRect(x: 0, y: -46, width: 393, height: 164)] {
            let fit = NavigationFit(expanded: page, collapsed: card, progress: 0)
            assertRect(page.applying(fit.transform), card)
        }
    }

    func testPhotoAndCaptionStayTogetherForPortraitLandscapeAndPanorama() {
        let page = CGRect(x: 0, y: 0, width: 393, height: 852)
        for photo in [CGRect(x: 0, y: 220, width: 393, height: 260),
                      CGRect(x: 60, y: 56, width: 273, height: 570),
                      CGRect(x: 0, y: 306, width: 393, height: 80)] {
            let grid = CGRect(x: 105, y: 328, width: 288, height: 288 * photo.height / photo.width)
            let start = NavigationFit(expanded: photo, collapsed: grid, progress: 0)
            assertRect(photo.applying(start.transform), grid)
            let middle = NavigationFit(expanded: photo, collapsed: grid, progress: 0.5)
            let halfway = photo.applying(middle.transform)
            XCTAssertEqual(halfway.midX, (grid.midX + photo.midX) / 2, accuracy: 0.001)
            XCTAssertEqual(halfway.midY, (grid.midY + photo.midY) / 2, accuracy: 0.001)
            let end = NavigationFit(expanded: photo, collapsed: grid, progress: 1)
            XCTAssertEqual(end.transform, .identity)
            assertRect(PhotoEnvelope(image: photo, progress: 1).path(in: page).boundingRect, page)
            let closed = PhotoEnvelope(image: photo, progress: 0).path(in: page).boundingRect
            assertRect(closed.applying(start.transform), grid)
        }
    }

    func testSolidBackdropOnEntryAndStationaryFadeOnReturn() {
        let image = CGRect(x: 0, y: 148, width: 393, height: 260)
        let cell = CGRect(x: 196, y: 460, width: 197, height: 130)
        var path = PhotoFlight(image: image, thumbnail: cell, progress: 0.25, moving: true, opening: true)
        XCTAssertEqual(path.backdropOpacity, 1)
        path.opening = false
        XCTAssertEqual(path.backdropOpacity, 0.25)
        path.image = .zero
        path.opening = true
        XCTAssertFalse(path.solidEntry)
        XCTAssertEqual(path.backdropOpacity, 0.25)
        XCTAssertEqual(PhotoFlight().backdropOpacity, 1)
    }

    @MainActor func testAnchorsUseCurrentCellAndRejectFullyOffscreenOrInvalidRect() {
        let window = UIWindow(frame: CGRect(x: 0, y: 0, width: 393, height: 852))
        let anchors = NavigationAnchors()
        let original = UIView(frame: CGRect(x: 0, y: 380, width: 200, height: 120))
        let replacement = UIView(frame: CGRect(x: 200, y: -30, width: 193, height: 160))
        window.addSubview(original)
        window.addSubview(replacement)
        anchors.attach(original, to: .grid("x"))
        anchors.attach(replacement, to: .grid("x"))
        anchors.detach(original, from: .grid("x"))
        XCTAssertEqual(anchors.frame(.grid("x")), replacement.frame)
        XCTAssertNil(anchors.frame(.detail("x")))
        replacement.frame.origin.y = 900
        XCTAssertNil(anchors.frame(.grid("x")))
        XCTAssertFalse(NavigationAnchors.usable(.null, in: window.bounds))
        XCTAssertFalse(NavigationAnchors.usable(.zero, in: window.bounds))
        replacement.removeFromSuperview()
        XCTAssertNil(anchors.frame(.grid("x")))
    }

    @MainActor func testDetailRemainsMountedUntilAnimationFinishesAndIgnoresDuplicateClose() throws {
        let domain = "NavigationMotionTests.\(UUID().uuidString)"
        let defaults = try XCTUnwrap(UserDefaults(suiteName: domain))
        defer { defaults.removePersistentDomain(forName: domain) }
        let model = GalleryViewModel(store: GalleryStore(defaults: defaults), library: PhotoLibraryService(),
                                     imageCache: .shared, startLibraryUpdates: false)
        model.detailIndex = 0
        model.revealDetail()
        var completion: (() -> Void)?
        model.closeDetail(pendingPhotos: [], viewedID: nil, fallbackIndex: 0) { destination, finish in
            XCTAssertNil(destination)
            completion = finish
        }
        XCTAssertFalse(model.detailVisible)
        XCTAssertEqual(model.detailIndex, 0)
        model.closeDetail(pendingPhotos: [], viewedID: nil, fallbackIndex: 0) { _, _ in XCTFail() }
        try XCTUnwrap(completion)()
        XCTAssertNil(model.detailIndex)
    }
}
