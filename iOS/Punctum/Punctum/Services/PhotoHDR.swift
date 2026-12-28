import CoreImage
import ImageIO
import Metal
import UIKit

/// Only used by full-frame stills. Core Image interprets the gain and orientation
/// in the original Photos representation, never a thumbnail or Live Photo movie.
enum PhotoHDR {
    static let linear = CGColorSpace(name: CGColorSpace.extendedLinearSRGB)!
    static let context: CIContext = {
        let options: [CIContextOption: Any] = [.workingColorSpace: linear, .cacheIntermediates: false]
        if let device = GainMapKernel.device { return CIContext(mtlDevice: device, options: options) }
        return CIContext(options: options)
    }()

    static func visibility(offset: CGFloat) -> CGFloat {
        let t = min(1, max(0, (abs(offset) - 0.08) / 0.84))
        return 1 - t * t * (3 - 2 * t)
    }

    static func decode(_ data: Data, matching size: CGSize) -> UIImage? {
        guard !data.isEmpty, size.width > 0, size.height > 0,
              let source = CGImageSourceCreateWithData(data as CFData, [kCGImageSourceShouldCache: false] as CFDictionary)
        else { return nil }
        let parts = CGImageSourceGetCount(source) == 0 ? SupplementalGain.jpegParts(data) : nil
        guard let image = CIImage(data: parts?.base ?? data, options: [.expandToHDR: true, .applyOrientationProperty: true]),
              image.extent.width > 0, image.extent.height > 0 else { return nil }

        var headroom: Float = 0
        if #available(iOS 18.0, *) { headroom = image.contentHeadroom }
        let extendedTransfer = image.colorSpace.map { CGColorSpaceUsesITUR_2100TF($0) } ?? false
        let hasNativeHDR = headroom > 1 || extendedTransfer
        guard hasNativeHDR || parts != nil || hasGainMap(source) else { return nil }

        // Prefer the system rendition, including its color profile and headroom.
        // UIImageView adapts it to the current display. No exposure adjustment.
        if parts == nil, let native = nativeImage(source, matching: size) { return native }

        var gain: SupplementalGain?
        if !hasNativeHDR {
            if let parts {
                gain = SupplementalGain.jpeg(parts)
            } else if #available(iOS 18, *), headroom == 1 {
                gain = SupplementalGain.heif(data) ?? SupplementalGain.jpegParts(data).flatMap(SupplementalGain.jpeg)
            }
            if let gain { headroom = gain.peak }
            else if parts != nil || headroom == 1 { return nil }
        }

        // Both layers have exactly the same orientation, aspect and pixel bounds.
        let sx = size.width / image.extent.width
        let sy = size.height / image.extent.height
        guard abs(sx - sy) * min(image.extent.width, image.extent.height) < 2 else { return nil }
        let fitted = image.transformed(by: CGAffineTransform(translationX: -image.extent.minX, y: -image.extent.minY))
            .transformed(by: CGAffineTransform(scaleX: sx, y: sy))
        // The auto-oriented CIImage may have reset its EXIF orientation to 1.
        // The separate, raw map still needs the primary image's original rotation.
        var orientation: Int32 = 1
        if gain != nil {
            let primary = parts.flatMap { CGImageSourceCreateWithData($0.base as CFData, nil) } ?? source
            let properties = CGImageSourceCopyPropertiesAtIndex(primary, 0, nil) as? [CFString: Any]
            orientation = (properties?[kCGImagePropertyOrientation] as? NSNumber)?.int32Value ?? 1
            guard (1...8).contains(orientation) else { return nil }
        }
        return render(fitted, bounds: CGRect(origin: .zero, size: size), headroom: headroom,
                      gain: gain, orientation: orientation)
    }

    private static func nativeImage(_ source: CGImageSource, matching size: CGSize) -> UIImage? {
        let options: [CFString: Any] = [
            kCGImageSourceDecodeRequest: kCGImageSourceDecodeToHDR,
            kCGImageSourceCreateThumbnailFromImageAlways: true,
            kCGImageSourceCreateThumbnailWithTransform: true,
            kCGImageSourceThumbnailMaxPixelSize: max(size.width, size.height),
            kCGImageSourceShouldAllowFloat: true,
            kCGImageSourceShouldCacheImmediately: true
        ]
        guard let image = CGImageSourceCreateThumbnailAtIndex(source, 0, options as CFDictionary),
              image.width == Int(size.width), image.height == Int(size.height) else { return nil }
        if #available(iOS 18.0, *), image.contentHeadroom > 1 { return UIImage(cgImage: image) }
        guard let space = image.colorSpace, CGColorSpaceUsesITUR_2100TF(space) else { return nil }
        return UIImage(cgImage: image)
    }

    private static func hasGainMap(_ source: CGImageSource) -> Bool {
        if #available(iOS 18.0, *),
           CGImageSourceCopyAuxiliaryDataInfoAtIndex(source, 0, kCGImageAuxiliaryDataTypeISOGainMap) != nil {
            return true
        }
        return CGImageSourceCopyAuxiliaryDataInfoAtIndex(source, 0, kCGImageAuxiliaryDataTypeHDRGainMap) != nil
    }

    static func render(_ input: CIImage, bounds: CGRect, headroom: Float,
                       gain: SupplementalGain? = nil, orientation: Int32 = 1) -> UIImage? {
        var image = input
        if let gain {
            // Only for a recognized map that ImageIO returned as SDR. Decode its
            // own gain once, never amplify or substitute the camera's headroom.
            guard let map = gain.fitted(to: bounds.size, orientation: orientation),
                  GainMapKernel.pipeline != nil,
                  let result = try? GainMapKernel.apply(withExtent: bounds, inputs: [input, map],
                      arguments: ["gain": [gain.parameters.x, gain.parameters.y,
                                           gain.parameters.z, gain.parameters.w],
                                  "offset": gain.offsetHDR]) else { return nil }
            image = result
        }
        guard var output = context.createCGImage(image, from: bounds, format: .RGBAh,
                                                 colorSpace: linear, deferred: false) else { return nil }
        if #available(iOS 18.0, *), headroom.isFinite, headroom > 1 {
            output = CGImageCreateCopyWithContentHeadroom(headroom, output) ?? output
        }
        return UIImage(cgImage: output)
    }
}

/// Compatibility decoder for SDR-base, single-channel gain maps only.
private final class GainMapKernel: CIImageProcessorKernel {
    static let device = MTLCreateSystemDefaultDevice()
    static let pipeline: MTLComputePipelineState? = {
        let shader = """
        #include <metal_stdlib>
        using namespace metal;
        kernel void reconstruct(texture2d<float, access::read> photo [[texture(0)]],
                               texture2d<float, access::write> outImage [[texture(1)]],
                               texture2d<float, access::read> map [[texture(2)]],
                               constant float& offsetHDR [[buffer(0)]],
                               constant uint4& origin [[buffer(1)]],
                               constant float4& gain [[buffer(2)]],
                               uint2 xy [[thread_position_in_grid]]) {
            if (xy.x >= outImage.get_width() || xy.y >= outImage.get_height()) return;
            float4 c = photo.read(xy + origin.xy);
            float v = pow(saturate(map.read(xy + origin.zw).r), gain.z);
            float factor = exp2(mix(gain.x, gain.y, v));
            c.rgb = (c.rgb + c.a * gain.w) * factor - c.a * offsetHDR;
            outImage.write(c, xy);
        }
        """
        guard let device, let library = try? device.makeLibrary(source: shader, options: nil),
              let function = library.makeFunction(name: "reconstruct") else { return nil }
        return try? device.makeComputePipelineState(function: function)
    }()

    override class var synchronizeInputs: Bool { false }
    override class var outputFormat: CIFormat { .RGBAh }
    override class func formatForInput(at index: Int32) -> CIFormat { .RGBAh }

    override class func process(with inputs: [CIImageProcessorInput]?, arguments: [String: Any]?,
                                output: CIImageProcessorOutput) throws {
        guard let pipeline, let inputs, inputs.count == 2,
              let source = inputs[0].metalTexture, let map = inputs[1].metalTexture,
              let target = output.metalTexture,
              let params = arguments?["gain"] as? [Float], params.count == 4,
              var offsetHDR = arguments?["offset"] as? Float,
              let encoder = output.metalCommandBuffer?.makeComputeCommandEncoder() else {
            throw CocoaError(.coderInvalidValue)
        }
        let input = inputs[0]
        let gainRegion = inputs[1].region
        var gain = SIMD4<Float>(params)
        var origin = SIMD4<UInt32>(UInt32(max(0, output.region.minX - input.region.minX)),
                                   UInt32(max(0, input.region.maxY - output.region.maxY)),
                                   UInt32(max(0, output.region.minX - gainRegion.minX)),
                                   UInt32(max(0, gainRegion.maxY - output.region.maxY)))
        encoder.setComputePipelineState(pipeline)
        encoder.setTexture(source, index: 0)
        encoder.setTexture(target, index: 1)
        encoder.setTexture(map, index: 2)
        encoder.setBytes(&offsetHDR, length: MemoryLayout<Float>.size, index: 0)
        encoder.setBytes(&origin, length: MemoryLayout.size(ofValue: origin), index: 1)
        encoder.setBytes(&gain, length: MemoryLayout.size(ofValue: gain), index: 2)
        let w = pipeline.threadExecutionWidth
        let h = min(8, pipeline.maxTotalThreadsPerThreadgroup / w)
        encoder.dispatchThreadgroups(MTLSize(width: (target.width + w - 1) / w, height: (target.height + h - 1) / h, depth: 1),
                                     threadsPerThreadgroup: MTLSize(width: w, height: h, depth: 1))
        encoder.endEncoding()
    }
}
