import XCTest
import UIKit
@testable import Punctum

final class HomeParityTests: XCTestCase {
    @MainActor
    func testQuotePoolAndShuffle() {
        XCTAssertEqual(GalleryViewModel.homeSubtitles.count, 32)
        let quotes = Set(GalleryViewModel.homeSubtitles)
        XCTAssertEqual(quotes.count, 32)
        let model = GalleryViewModel(store: GalleryStore(), library: .shared, imageCache: .shared, startLibraryUpdates: false)
        for _ in 0..<100 {
            let before = model.homeSubtitle
            model.shuffleHomeSubtitle()
            XCTAssertNotEqual(before, model.homeSubtitle)
            XCTAssertTrue(quotes.contains(model.homeSubtitle))
        }
    }

    @MainActor
    func testTopDoubleTapIsLimitedToTheScrolledViewportEdge() {
        XCTAssertFalse(GalleryTopTapView.accepts(y: 22, safeTop: 59, offset: 0))
        XCTAssertFalse(GalleryTopTapView.accepts(y: 22, safeTop: 20, offset: -14))
        XCTAssertTrue(GalleryTopTapView.accepts(y: 44, safeTop: 20, offset: 1))
        XCTAssertTrue(GalleryTopTapView.accepts(y: 64, safeTop: 59, offset: 12000))
        XCTAssertFalse(GalleryTopTapView.accepts(y: 64, safeTop: 20, offset: 12000))
        XCTAssertFalse(GalleryTopTapView.accepts(y: 90, safeTop: 59, offset: 12000))
    }

    @MainActor
    func testOnlyOneDoubleTapFollowsTheGalleryScrollView() {
        let window = UIWindow(frame: CGRect(x: 0, y: 0, width: 390, height: 844))
        let scroll = UIScrollView(frame: window.bounds)
        window.addSubview(scroll)
        let anchor = GalleryTopTapView()
        scroll.addSubview(anchor)
        let recognizers = { scroll.gestureRecognizers?.compactMap { $0 as? UITapGestureRecognizer }
                .filter { $0.numberOfTapsRequired == 2 } ?? [] }
        anchor.attachIfNeeded()
        anchor.attachIfNeeded()
        XCTAssertEqual(recognizers().count, 1)
        XCTAssertTrue(scroll.panGestureRecognizer.isEnabled)
        anchor.removeFromSuperview()
        XCTAssertTrue(recognizers().isEmpty)
    }

    @MainActor
    func testHeaderActionWaitsOnlyForATopEdgeSingleTap() {
        let gate = GalleryHeaderActions()
        var triggered = 0
        gate.perform { triggered += 1 }
        XCTAssertEqual(triggered, 1)
        gate.begin(atEdge: true)
        gate.perform { triggered += 1 }
        XCTAssertEqual(triggered, 1)
        gate.confirm()
        gate.confirm()
        XCTAssertEqual(triggered, 2)

        gate.begin(atEdge: true)
        gate.perform { XCTFail("The first tap must not exit the gallery") }
        gate.begin(atEdge: true)
        gate.perform { XCTFail("The second tap must not launch another action") }
        gate.cancel()
        gate.confirm()
        gate.begin(atEdge: false)
        gate.perform { triggered += 1 }
        XCTAssertEqual(triggered, 3)
    }

    func testStatusBarOwnership() {
        func hidden(home: Bool = false, detail: Bool = false, scrolled: String? = nil) -> Bool {
            GalleryStatusBar.hidden(home: home, detail: detail, galleryID: "one", scrolledID: scrolled)
        }
        XCTAssertFalse(hidden(home: true, scrolled: "one"))
        XCTAssertFalse(hidden())
        XCTAssertTrue(hidden(detail: true))
        XCTAssertTrue(hidden(detail: true, scrolled: "one"))
        XCTAssertTrue(hidden(scrolled: "one"))
        XCTAssertFalse(hidden(scrolled: "previous"))
    }

    func testFilmResourcesAndGeometry() throws {
        for name in ["film120_frame", "film120_digits", "film_label_paper_texture"] {
            XCTAssertNotNil(UIImage(named: name))
        }
        XCTAssertNotNil(UIFont(name: "AveriaSerifLibre-Regular", size: 16))
        XCTAssertEqual(Film120.frame(0).minX, -58)
        XCTAssertGreaterThan(Film120.frame(3).maxX, Film120.width)
        XCTAssertEqual(Film120.aperture(1).width, Film120.aperture(2).height)
        XCTAssertEqual(Film120.rollGap, 20)
        XCTAssertEqual(PunctumFormatting.homeStory(42011), "Stories Behind 42011 Photographs")
        XCTAssertEqual(PunctumFormatting.compactSpan("2024年1月 - 2026年9月"), "2024.01-2026.09")
        let blank = Film120.render(images: [], ids: [])
        XCTAssertEqual(blank.cgImage?.width, 1344)
        XCTAssertEqual(blank.cgImage?.height, 440)
    }

    func testMissingCloudFrameDoesNotMoveOtherPhotos() throws {
        func solid(_ color: UIColor) -> UIImage {
            UIGraphicsImageRenderer(size: CGSize(width: 12, height: 16)).image { ctx in
                color.setFill()
                ctx.fill(CGRect(x: 0, y: 0, width: 12, height: 16))
            }
        }
        let roll = Film120.render(images: [solid(.red), nil, solid(.green), solid(.blue)],
                                  ids: ["1","2","3","4"])
        let source = try XCTUnwrap(roll.cgImage)
        for index in 0..<4 {
            let x = min(Film120.width - 12, Film120.aperture(index).midX)
            let pixel = try XCTUnwrap(source.cropping(to: CGRect(x: (x * roll.scale).rounded(), y: 200,
                                                                  width: 1, height: 1)))
            var rgba = [UInt8](repeating: 0, count: 4)
            rgba.withUnsafeMutableBytes { bytes in
                let context = CGContext(data: bytes.baseAddress, width: 1, height: 1, bitsPerComponent: 8,
                                        bytesPerRow: 4, space: CGColorSpaceCreateDeviceRGB(),
                                        bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue)
                context?.draw(pixel, in: CGRect(x: 0, y: 0, width: 1, height: 1))
            }
            if index == 1 {
                XCTAssertLessThan(rgba.prefix(3).max() ?? 255, 50)
            } else {
                XCTAssertGreaterThan(rgba[[0, 0, 1, 2][index]], 220)
            }
        }
    }
}
