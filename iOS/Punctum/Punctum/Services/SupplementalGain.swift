import CoreImage
import Foundation
import ImageIO

/// Compatibility path for systems that return only the base rendition for
/// a recognized single-channel gain map. All other formats stay with ImageIO.
struct SupplementalGain {
    let map: CIImage
    let peak: Float
    let parameters: SIMD4<Float>
    let offsetHDR: Float

    // Some ImageIO versions fail to open the entire Apple multi-picture JPEG.
    // Split at the second SOI so the primary JPEG can still supply an SDR frame.
    static func jpegParts(_ data: Data) -> (base: Data, auxiliary: Data)? {
        guard data.starts(with: [0xff, 0xd8, 0xff, 0xe0]),
              data.prefix(64).range(of: Data("AMPF".utf8)) != nil,
              let split = data.range(of: Data([0xff, 0xd9, 0xff, 0xd8, 0xff]), options: .backwards)
        else { return nil }
        let middle = split.lowerBound + 2
        return (Data(data[..<middle]), Data(data[middle...]))
    }

    static func jpeg(_ parts: (base: Data, auxiliary: Data)) -> SupplementalGain? {
        guard let source = CGImageSourceCreateWithData(parts.auxiliary as CFData, nil),
              let metadata = CGImageSourceCopyMetadataAtIndex(source, 0, nil) else { return nil }
        func number(_ field: String) -> Float? {
            let path = "HDRToneMap:\(field)" as CFString
            return (CGImageMetadataCopyStringValueWithPath(metadata, nil, path) as String?).flatMap(Float.init)
        }
        guard number("Version") == 1, number("BaseRenditionIsHDR") == 0,
              let maxGain = number("GainMapMax"), let capacity = number("AlternateHeadroom"),
              let map = CIImage(data: parts.auxiliary, options: [.colorSpace: NSNull()]) else { return nil }
        return SupplementalGain(map, min: number("GainMapMin") ?? 0, max: maxGain, capacity: capacity,
                                gamma: number("Gamma") ?? 1, sdr: number("OffsetSDR") ?? 0,
                                hdr: number("OffsetHDR") ?? 0)
    }

    // ISO 21496-1, single-channel tmap with an SDR primary and base color space.
    // Read only an exact, self-contained v0 descriptor. ImageIO supplies the pixels.
    static func heif(_ data: Data) -> SupplementalGain? {
        let header = data.prefix(1 << 20)
        guard header.range(of: Data("tmap".utf8)) != nil,
              let box = header.range(of: Data("idat".utf8)),
              box.lowerBound >= header.startIndex + 4 else { return nil }
        let length = header[(box.lowerBound - 4)..<box.lowerBound].reduce(0) { $0 << 8 | Int($1) }
        // Tiled HEIF can prefix its tmap with one or more 8-byte grid descriptors.
        guard length >= 70, length <= header.endIndex - box.lowerBound + 4, (length - 70) % 8 == 0 else { return nil }
        let start = box.upperBound + length - 70
        guard header[start..<(start + 6)].elementsEqual([0, 0, 0, 0, 0, 0x40]) else { return nil }
        func fraction(_ field: Int) -> Float {
            let index = start + 6 + field * 8
            let numerator = header[index..<(index + 4)].reduce(UInt32(0)) { $0 << 8 | UInt32($1) }
            let denominator = header[(index + 4)..<(index + 8)].reduce(UInt32(0)) { $0 << 8 | UInt32($1) }
            return Float(Int32(bitPattern: numerator)) / Float(denominator)
        }
        guard fraction(0) == 0,
              let map = CIImage(data: data, options: [.auxiliaryHDRGainMap: true, .colorSpace: NSNull()])
        else { return nil }
        return SupplementalGain(map, min: fraction(2), max: fraction(3), capacity: fraction(1),
                                gamma: fraction(4), sdr: fraction(5), hdr: fraction(6))
    }

    private init?(_ map: CIImage, min: Float, max: Float, capacity: Float,
                  gamma: Float, sdr: Float, hdr: Float) {
        guard (-16...16).contains(min), (0...16).contains(max), max > min,
              capacity > 0, capacity <= 16, (0.01...100).contains(gamma),
              (0...1).contains(sdr), (0...1).contains(hdr),
              map.extent.width > 0, map.extent.height > 0 else { return nil }
        self.map = map
        peak = exp2(capacity)
        parameters = SIMD4(min, max, 1 / gamma, sdr)
        offsetHDR = hdr
    }

    func fitted(to size: CGSize, orientation: Int32) -> CIImage? {
        let oriented = map.oriented(forExifOrientation: orientation)
        let x = size.width / oriented.extent.width
        let y = size.height / oriented.extent.height
        guard abs(x - y) * min(oriented.extent.width, oriented.extent.height) <= 3 else { return nil }
        return oriented.transformed(by: CGAffineTransform(translationX: -oriented.extent.minX, y: -oriented.extent.minY))
            .clampedToExtent().transformed(by: CGAffineTransform(scaleX: x, y: y))
            .cropped(to: CGRect(origin: .zero, size: size))
    }
}
