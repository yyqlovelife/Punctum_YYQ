import SwiftUI
import UIKit

/// Same reference coordinates and sprite sheet as Android's Film120Geometry.
enum Film120 {
    static let width: CGFloat = 672
    static let height: CGFloat = 220
    static let labelHeight: CGFloat = 76
    static let scale = height / 1538
    static let tile = 1519 * scale
    static let photoSide = 1420 * scale

    static func frame(_ slot: Int) -> CGRect {
        CGRect(x: -58 + CGFloat(slot) * tile, y: 0, width: tile, height: height)
    }

    static func aperture(_ slot: Int) -> CGRect {
        CGRect(x: frame(slot).minX + 51 * scale, y: 64 * scale, width: photoSide, height: photoSide)
    }

    static func code(_ identity: String) -> Int {
        let hash = identity.utf16.reduce(UInt32(0)) { $0 &* 31 &+ UInt32($1) }
        return 10 + Int(hash % 90)
    }

    static let rollGap: CGFloat = 20

    fileprivate static let frameImage = UIImage(named: "film120_frame")
    private static let digits: [UIImage] = {
        guard let sheet = UIImage(named: "film120_digits")?.cgImage else { return [] }
        return (0..<10).compactMap { i in
            sheet.cropping(to: CGRect(x: 34 * i, y: 0, width: 34, height: 56)).map { UIImage(cgImage: $0) }
        }
    }()

    // Render once off the main thread from the four postcard inputs. Two pixels per
    // reference unit cover a 1320px display without decoding four full-size photos.
    static func render(images: [UIImage?], ids: [String]) -> UIImage {
        let format = UIGraphicsImageRendererFormat()
        format.opaque = true
        format.scale = 2
        format.preferredRange = .standard
        return UIGraphicsImageRenderer(size: CGSize(width: width, height: height), format: format).image { renderer in
            UIColor(white: 23 / 255, alpha: 1).setFill()
            renderer.fill(CGRect(x: 0, y: 0, width: width, height: height))
            let ctx = renderer.cgContext
            ctx.interpolationQuality = .high
            for slot in 0..<4 {
                let bounds = frame(slot)
                if images.indices.contains(slot), let image = images[slot] {
                    GalleryImageCache.drawCenterCrop(image, in: aperture(slot), context: ctx)
                }
                frameImage?.draw(in: bounds)
                guard ids.indices.contains(slot), digits.count == 10 else { continue }
                let emulsion = code(ids[slot])
                for (number, left, top) in [(emulsion / 10, 830, 0), (emulsion % 10, 864, 0), (slot + 1, 1130, 1483)] {
                    digits[number].draw(in: CGRect(x: bounds.minX + CGFloat(left) * scale,
                                                   y: CGFloat(top) * scale, width: 34 * scale, height: 56 * scale))
                }
            }
        }
    }
}

struct FilmStripHome: View {
    let galleries: [PunctumGallery]
    let overviews: [String: GalleryOverview]
    let availableWidth: CGFloat
    let isActive: Bool
    let scrollToGalleryID: Binding<String?>
    let onSelect: (String) -> Void

    var body: some View {
        ScrollViewReader { reader in
            ScrollView(showsIndicators: false) {
                LazyVStack(spacing: Film120.rollGap) {
                    ForEach(galleries) { gallery in
                        Button { onSelect(gallery.id) } label: {
                            FilmRoll(gallery: gallery, overview: overviews[gallery.id], width: availableWidth,
                                     isActive: isActive)
                        }
                        .buttonStyle(InvitationCardButtonStyle())
                        .background(NavigationMarker(.card(.reversalFilm, gallery.id)))
                        .accessibilityIdentifier("gallery-card-film120-\(gallery.id)")
                        .accessibilityValue(overviews[gallery.id]?.covers.first?.id ?? "")
                        .id(gallery.id)
                    }
                }
                .padding(.bottom, Film120.rollGap)
            }
            .onTapGesture(count: 2) {
                if let first = galleries.first { withAnimation { reader.scrollTo(first.id, anchor: .top) } }
            }
            .onChange(of: scrollToGalleryID.wrappedValue) { _, id in
                guard isActive, let id else { return }
                DispatchQueue.main.async {
                    withAnimation { reader.scrollTo(id, anchor: .top) }
                    scrollToGalleryID.wrappedValue = nil
                }
            }
        }
    }
}

private struct FilmRoll: View {
    let gallery: PunctumGallery
    let overview: GalleryOverview?
    let width: CGFloat
    let isActive: Bool
    private var s: CGFloat { width / Film120.width }
    private static let empty = Film120.render(images: [], ids: [])

    private func filmText(_ value: String, size: CGFloat) -> Text {
        var text = AttributedString(value)
        text.font = Font(PunctumTheme.uiFont(named: "AveriaSerifLibre-Regular", size: size * s))
        for index in text.characters.indices where text.characters[index].unicodeScalars.contains(where: {
            (0x2E80...0x9FFF).contains($0.value)
        }) {
            let end = text.characters.index(after: index)
            text[index..<end].font = PunctumTheme.serifSC(size * s)
        }
        return Text(text)
    }

    var body: some View {
        let date = PunctumFormatting.compactSpan(overview?.timeSpan ?? "")
        let story = overview.map { PunctumFormatting.homeStory($0.count) } ?? "正在读取图集"
        VStack(spacing: 0) {
            Group {
                if let image = overview?.filmCoverPath.flatMap(FilmRollCache.shared.image) {
                    Image(uiImage: image).resizable()
                } else if isActive, let covers = overview?.covers, !covers.isEmpty {
                    FilmPreview(covers: covers, scale: s)
                } else {
                    Image(uiImage: Self.empty).resizable()
                }
            }
            .frame(width: width, height: Film120.height * s)
            .clipped()
            .accessibilityHidden(true)
            HStack(spacing: 14 * s) {
                filmText(gallery.displayName, size: 38)
                    .foregroundStyle(.black)
                    .frame(maxWidth: .infinity, alignment: .leading)
                VStack(alignment: .trailing, spacing: 0) {
                    filmText(date.isEmpty ? "时间未知" : date, size: 16)
                        .tracking(0.6 * s)
                        .frame(height: 20 * s)
                    filmText(story, size: 16)
                        .frame(height: 22 * s)
                }
                .foregroundStyle(Color(white: 96 / 255))
                .fixedSize()
            }
            .lineLimit(1)
            .padding(.horizontal, 20 * s)
            .frame(width: width, height: Film120.labelHeight * s)
            .background { PaperTextureFill(name: "film_label_paper_texture", fallback: .white) }
            .clipped()
        }
        .contentShape(Rectangle())
    }
}

// The full strip is composed offscreen. Use only locally available previews
// until then, so a single iCloud-only photo cannot blank the other three.
private struct FilmPreview: View {
    let covers: [PhotoItem]
    let scale: CGFloat

    var body: some View {
        Color(white: 23 / 255).overlay(alignment: .topLeading) {
            ZStack(alignment: .topLeading) {
                ForEach(0..<4, id: \.self) { slot in
                    let frame = Film120.frame(slot)
                    if covers.indices.contains(slot) {
                        let photo = covers[slot]
                        let aperture = Film120.aperture(slot)
                        LocalFilmFrame(photo: photo)
                            .id(DetailStill.key(photo.asset, LocalFilmFrame.size))
                            .frame(width: aperture.width * scale, height: aperture.height * scale)
                            .clipped()
                            .offset(x: aperture.minX * scale, y: aperture.minY * scale)
                    }
                    if let border = Film120.frameImage {
                        Image(uiImage: border).resizable()
                            .frame(width: frame.width * scale, height: frame.height * scale)
                            .offset(x: frame.minX * scale)
                    }
                }
            }
        }
    }
}

private struct LocalFilmFrame: View {
    static let size = CGSize(width: 430, height: 430)
    let photo: PhotoItem
    @Environment(\.thumbnailRequestsActive) private var requestsActive
    @StateObject private var loader = PhotoImageLoader()

    var body: some View {
        Color.clear.overlay {
            if let image = loader.image(for: photo.id) {
                Image(uiImage: image).resizable().scaledToFill().allowedDynamicRange(.standard)
            }
        }
        .onChange(of: requestsActive, initial: true) { _, active in
            if !active { loader.pause() }
            else if loader.image(for: photo.id) == nil {
                loader.load(asset: photo.asset, targetSize: Self.size, localPreviewOnly: true)
            }
        }
        .onDisappear { loader.cancel() }
    }
}

@MainActor
private final class FilmRollCache {
    static let shared = FilmRollCache()
    private let cache = NSCache<NSString, UIImage>()
    private init() { cache.countLimit = 10 }

    func image(_ path: String) -> UIImage? {
        if let value = cache.object(forKey: path as NSString) { return value }
        guard let value = UIImage(contentsOfFile: path) else { return nil }
        cache.setObject(value, forKey: path as NSString)
        return value
    }
}
