import CoreImage
import ImageIO
import SwiftUI
import XCTest
@testable import Punctum

final class PhotoHDRTests: XCTestCase {
    @MainActor
    func testInteractionBetweenTwoHDRPagesDoesNotDimEitherOne() {
        let position = DetailPagePosition()
        let selected = DetailHighlightPresentation(position: position, enabled: true, selected: true,
                                                   previous: nil, next: nil)
        let adjacent = DetailHighlightPresentation(position: position, enabled: true, selected: false,
                                                   previous: nil, next: nil)
        XCTAssertEqual(adjacent.amount(at: 1, neighborIsHDR: true), 0)
        XCTAssertEqual(selected.amount(at: 0, neighborIsHDR: false), 1)
        for x: CGFloat in [0.1, 0.25, 0.5, 0.75, 0.9] {
            XCTAssertEqual(selected.amount(at: -x, neighborIsHDR: true), 1)
            XCTAssertEqual(adjacent.amount(at: 1-x, neighborIsHDR: true), 1)
            XCTAssertEqual(selected.amount(at: -x, neighborIsHDR: false) +
                           adjacent.amount(at: 1-x, neighborIsHDR: false), 1, accuracy: 0.001)
        }
    }

    @available(iOS 18, *)
    @MainActor
    func testSurfaceTracksSwipeCancelAndDismissalWithoutChangingBase() async throws {
        let url = try XCTUnwrap(Bundle(for: type(of: self)).url(forResource: "GrayGain", withExtension: "heic"))
        let data = try Data(contentsOf: url)
        let sdr = try XCTUnwrap(FullFrameImageDecoder.downsample(data, maxPixel: 64))
        let still = DetailStill(key: "surface", base: sdr)
        let standard = DetailStill(key: "standard", base: sdr)
        let position = DetailPagePosition()
        func layer(_ enabled: Bool) -> DetailHighlightLayer {
            DetailHighlightLayer(still: still, presentation: DetailHighlightPresentation(
                position: position, enabled: enabled, selected: true, previous: nil, next: nil))
        }
        func findSurface(_ view: UIView) -> UIImageView? {
            if let image = view as? UIImageView, image.image === still.highlights { return image }
            for subview in view.subviews {
                if let surface = findSurface(subview) { return surface }
            }
            return nil
        }
        let host = UIHostingController(rootView: layer(true))
        let window = UIWindow(frame: CGRect(x: 0, y: 0, width: 320, height: 160))
        window.rootViewController = host
        window.makeKeyAndVisible()
        defer { window.isHidden = true }
        standard.prepareHighlights(from: data, potentialHeadroom: 1)
        still.prepareHighlights(from: data, potentialHeadroom: 3)
        for _ in 0..<120 where still.highlights == nil { try await Task.sleep(for: .milliseconds(25)) }
        try await Task.sleep(for: .milliseconds(420))
        host.view.layoutIfNeeded()
        XCTAssertNil(standard.highlights)
        XCTAssertTrue(still.base === sdr)
        XCTAssertNotNil(still.highlights)
        let view = try XCTUnwrap(findSurface(host.view))
        XCTAssertEqual(view.preferredImageDynamicRange, .high)
        XCTAssertFalse(view.isUserInteractionEnabled)
        XCTAssertEqual(view.alpha, 1)
        for (offset, alpha): (CGFloat, CGFloat) in [(-0.5, 0.5), (-0.95, 0), (0, 1), (0.5, 0.5), (0, 1)] {
            position.offset = offset
            try await Task.sleep(for: .milliseconds(110))
            XCTAssertEqual(view.alpha, alpha, accuracy: 0.01)
        }
        host.rootView = layer(false)
        try await Task.sleep(for: .milliseconds(260))
        XCTAssertEqual(view.alpha, 0)
    }

    func testHighlightPagingCurve() {
        XCTAssertEqual(PhotoHDR.visibility(offset: 0.08), 1)
        XCTAssertEqual(PhotoHDR.visibility(offset: -0.5), 0.5, accuracy: 0.0001)
        XCTAssertEqual(PhotoHDR.visibility(offset: 0.92), 0)
    }

    private let bounds = CGRect(x: 0, y: 0, width: 128, height: 64)
    private func patch(_ value: CGFloat) -> CIImage {
        let color = CIColor(red: value, green: value, blue: value, alpha: 1, colorSpace: PhotoHDR.linear)!
        return CIImage(color: color).cropped(to: bounds)
    }

    private func level(_ image: CGImage, x: Int = 0, y: Int = 0) -> Float {
        var result = SIMD4<Float>(repeating: 0)
        PhotoHDR.context.render(CIImage(cgImage: image), toBitmap: &result, rowBytes: 16,
                                bounds: CGRect(x: x, y: y, width: 1, height: 1), format: .RGBAf,
                                colorSpace: PhotoHDR.linear)
        return result.x
    }

    func testRenderedPixelsPreserveTheOriginalHighlightsWithoutBoostOrHardCap() throws {
        for (input, expected): (CGFloat, Float) in [(0.25, 0.25), (1, 1), (1.5, 1.5), (2, 2), (4, 4), (6.5, 6.5)] {
            let peak = max(2, Float(input))
            let result = try XCTUnwrap(PhotoHDR.render(patch(input), bounds: bounds, headroom: peak)?.cgImage)
            XCTAssertEqual(level(result), expected, accuracy: 0.01, "input \(input)")
            if #available(iOS 18, *) { XCTAssertEqual(result.contentHeadroom, peak, accuracy: 0.01) }
        }
    }

    // A native 10-bit PQ image, no secondary gain map. Compare against ImageIO
    // on this OS, including the color-space and content-headroom metadata.
    @available(iOS 18, *)
    func testPQMatchesSystemDecodeWithoutExtraToneMapping() throws {
        let url = try XCTUnwrap(Bundle(for: type(of: self)).url(forResource: "NativePQ", withExtension: "heic"))
        let data = try Data(contentsOf: url)
        let source = try XCTUnwrap(CGImageSourceCreateWithData(data as CFData, nil))
        let options: [CFString: Any] = [
            kCGImageSourceDecodeRequest: kCGImageSourceDecodeToHDR,
            kCGImageSourceCreateThumbnailFromImageAlways: true,
            kCGImageSourceShouldAllowFloat: true,
            kCGImageSourceCreateThumbnailWithTransform: true,
            kCGImageSourceThumbnailMaxPixelSize: 64
        ]
        let native = try XCTUnwrap(CGImageSourceCreateThumbnailAtIndex(source, 0, options as CFDictionary))
        let actual = try XCTUnwrap(PhotoHDR.decode(data, matching: CGSize(width: 64, height: 32))?.cgImage)
        let nativeWhite = level(native, x: 54, y: 16)
        let renderedWhite = level(actual, x: 54, y: 16)
        print("PQ ImageIO \(nativeWhite), displayed \(renderedWhite), headroom \(actual.contentHeadroom)")
        XCTAssertGreaterThan(nativeWhite, 1.5)
        XCTAssertEqual(level(actual, x: 10, y: 16), level(native, x: 10, y: 16), accuracy: 0.01)
        XCTAssertEqual(renderedWhite, nativeWhite, accuracy: 0.01)
        XCTAssertEqual(actual.contentHeadroom, native.contentHeadroom, accuracy: 0.01)
        XCTAssertEqual(actual.colorSpace?.name as String?, native.colorSpace?.name as String?)
    }

    func testDecodeRejectsOrdinaryJPEGAndInvalidData() throws {
        let jpeg = try XCTUnwrap(PhotoHDR.context.jpegRepresentation(of: patch(0.8),
                                     colorSpace: CGColorSpace(name: CGColorSpace.sRGB)!))
        XCTAssertNil(PhotoHDR.decode(jpeg, matching: bounds.size))
        XCTAssertNil(PhotoHDR.decode(Data(), matching: bounds.size))
    }

    func testTruncatedAndUnknownMapDescriptorsAreIgnored() throws {
        let url = try XCTUnwrap(Bundle(for: type(of: self)).url(forResource: "GrayGain", withExtension: "heic"))
        let data = try Data(contentsOf: url)
        let box = try XCTUnwrap(data.range(of: Data("idat".utf8)))
        for n in [0, box.lowerBound, box.upperBound, box.upperBound + 60] {
            XCTAssertNil(SupplementalGain.heif(data.prefix(n)))
        }
        var invalid = data
        invalid[box.upperBound + 5] = 0xff
        XCTAssertNil(SupplementalGain.heif(invalid))
        XCTAssertNil(SupplementalGain.jpegParts(Data([0xff, 0xd8, 0xff, 0xe0])))
    }

    @available(iOS 18, *)
    func testRotatedJPEGAppliesItsGainToTheSameSideAsTheSDRBase() throws {
        let url = try XCTUnwrap(Bundle(for: type(of: self)).url(forResource: "GrayGain", withExtension: "jpg"))
        var data = try Data(contentsOf: url)
        // Reuse the first, fixed-size big-endian EXIF entry for orientation 6.
        let entry = try XCTUnwrap(data.range(of: Data([1, 26, 0, 5, 0, 0, 0, 1, 0, 0, 0, 74])))
        data.replaceSubrange(entry, with: [1, 18, 0, 3, 0, 0, 0, 1, 0, 6, 0, 0])
        let base = try XCTUnwrap(FullFrameImageDecoder.downsample(data, maxPixel: 64))
        XCTAssertEqual(base.size, CGSize(width: 32, height: 64))
        let result = try XCTUnwrap(PhotoHDR.decode(data, matching: base.size)?.cgImage)
        XCTAssertEqual(level(result, x: 16, y: 12), 2, accuracy: 0.06)
        XCTAssertEqual(level(result, x: 16, y: 55), 0.25, accuracy: 0.06)
    }

    // Two synthetic gray patches. A simulator JPEG encoder may silently drop the
    // auxiliary image, so keep the encoded files (not screenshots) in the test bundle.
    @available(iOS 18, *)
    func testJPEGAndHEICGainMapDecoding() throws {
        for (name, ext) in [("GrayGain", "jpg"), ("GrayGain", "heic"), ("TiledGain", "heic")] {
            let url = try XCTUnwrap(Bundle(for: type(of: self)).url(forResource: name, withExtension: ext))
            let data = try Data(contentsOf: url)
            let source = try XCTUnwrap(CGImageSourceCreateWithData(data as CFData, nil))
            let iso = CGImageSourceCopyAuxiliaryDataInfoAtIndex(source, 0, kCGImageAuxiliaryDataTypeISOGainMap)
            let apple = CGImageSourceCopyAuxiliaryDataInfoAtIndex(source, 0, kCGImageAuxiliaryDataTypeHDRGainMap)
            XCTAssertTrue(iso != nil || apple != nil || SupplementalGain.jpegParts(data) != nil, ext)
            let base = try XCTUnwrap(FullFrameImageDecoder.downsample(data, maxPixel: 64))
            let frame = try XCTUnwrap(PhotoHDR.decode(data, matching: base.size)?.cgImage, ext)
            XCTAssertEqual(frame.width, 64)
            XCTAssertEqual(frame.height, 32)
            let dark = level(frame, x: 12)
            let bright = level(frame, x: 55)
            print("HDR \(ext) base \(base.size) dark \(dark) bright \(bright) headroom \(frame.contentHeadroom)")
            XCTAssertEqual(dark, 0.25, accuracy: 0.06, ext)
            XCTAssertEqual(bright, 2, accuracy: 0.06, ext)
            XCTAssertEqual(frame.contentHeadroom, 2, accuracy: 0.02)
            XCTAssertNil(PhotoHDR.decode(data, matching: CGSize(width: 64, height: 64)))
        }
    }
}
