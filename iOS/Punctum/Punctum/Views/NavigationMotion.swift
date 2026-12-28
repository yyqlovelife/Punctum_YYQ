import SwiftUI
import UIKit

/// These are the two different transitions used on Android. A press applies
/// only to the label. Navigation measures the untransformed control.
enum PunctumMotion {
    static let galleryDuration = 0.28
    static let photoDuration = 0.35
    static let gallery = Animation.timingCurve(0.23, 1, 0.32, 1, duration: galleryDuration)
    static let photo = Animation.timingCurve(0.32, 0.72, 0, 1, duration: photoDuration)
    static let down = Animation.timingCurve(0, 0, 0.2, 1, duration: 0.11)
    // Unit mass and stiffness 900 give a period of 2π / 30. Finish at the
    // perceptual duration instead of waiting for the invisible spring tail.
    static let release = Animation.spring(response: 2 * .pi / 30, dampingFraction: 0.72, blendDuration: 0)
    static let cancel = Animation.spring(response: 2 * .pi / 30, dampingFraction: 0.76, blendDuration: 0)
}

/// Read actual window coordinates at the instant of navigation. No frame
/// preferences or per-scroll updates are needed for thousands of thumbnails.
@MainActor @Observable
final class NavigationAnchors {
    enum Key: Hashable {
        case card(InvitationCardStyle, String)
        case grid(String)
        case detail(String)
    }

    private struct WeakView { weak var view: UIView? }
    @ObservationIgnored private var views: [Key: WeakView] = [:]
    var hiddenThumbnail: String?

    func attach(_ view: UIView, to key: Key) {
        if views[key]?.view === view { return }
        views[key] = WeakView(view: view)
    }

    func detach(_ view: UIView, from key: Key) {
        if views[key]?.view === view { views[key] = nil }
    }

    func frame(_ key: Key) -> CGRect? {
        guard let view = views[key]?.view, let window = view.window else { return nil }
        let frame = view.convert(view.bounds, to: window)
        return Self.usable(frame, in: window.bounds) ? frame : nil
    }

    static func usable(_ rect: CGRect, in viewport: CGRect) -> Bool {
        rect.minX.isFinite && rect.minY.isFinite && rect.width.isFinite && rect.height.isFinite &&
            rect.width > 1 && rect.height > 1 && !rect.intersection(viewport).isEmpty
    }
}

private struct NavigationAnchorsKey: EnvironmentKey {
    static let defaultValue: NavigationAnchors? = nil
}

extension EnvironmentValues {
    var navigationAnchors: NavigationAnchors? {
        get { self[NavigationAnchorsKey.self] }
        set { self[NavigationAnchorsKey.self] = newValue }
    }
}

struct NavigationMarker: UIViewRepresentable {
    let key: NavigationAnchors.Key
    @Environment(\.navigationAnchors) private var anchors

    init(_ key: NavigationAnchors.Key) { self.key = key }

    final class Marker: UIView {
        weak var owner: NavigationAnchors?
        var key: NavigationAnchors.Key?
        func detach() {
            if let key { owner?.detach(self, from: key) }
            key = nil
            owner = nil
        }
    }
    func makeUIView(context: Context) -> Marker {
        let view = Marker()
        view.isUserInteractionEnabled = false
        view.accessibilityElementsHidden = true
        return view
    }
    func updateUIView(_ view: Marker, context: Context) {
        if view.key != key || view.owner !== anchors { view.detach() }
        view.key = key
        view.owner = anchors
        anchors?.attach(view, to: key)
    }
    static func dismantleUIView(_ view: Marker, coordinator: ()) { view.detach() }
}

/// Both rects are measured in the same space. Animate only the transform;
/// gallery layout, photo decoding and text wrapping stay at their final sizes.
struct NavigationFit: GeometryEffect {
    let expanded: CGRect
    let collapsed: CGRect
    var progress: CGFloat
    var animatableData: CGFloat {
        get { progress }
        set { progress = newValue }
    }

    var transform: CGAffineTransform {
        guard expanded.width > 0, expanded.height > 0 else { return .identity }
        let t = 1 - min(max(progress, 0), 1)
        return CGAffineTransform(a: 1 + (collapsed.width / expanded.width - 1) * t,
                                 b: 0, c: 0,
                                 d: 1 + (collapsed.height / expanded.height - 1) * t,
                                 tx: (collapsed.minX - expanded.minX * collapsed.width / expanded.width) * t,
                                 ty: (collapsed.minY - expanded.minY * collapsed.height / expanded.height) * t)
    }

    func effectValue(size: CGSize) -> ProjectionTransform { ProjectionTransform(transform) }
}

/// Reveal the caption together with its photograph. No black letterbox,
/// metadata or adjacent page may extend past the thumbnail at touchdown.
struct PhotoEnvelope: Shape {
    let image: CGRect
    var progress: CGFloat
    var animatableData: CGFloat {
        get { progress }
        set { progress = newValue }
    }
    func path(in rect: CGRect) -> Path {
        guard !image.isEmpty, progress < 1 else { return Path(rect) }
        let t = max(0, progress)
        return Path(CGRect(x: image.minX * (1 - t), y: image.minY * (1 - t),
                           width: image.width + (rect.width - image.width) * t,
                           height: image.height + (rect.height - image.height) * t))
    }
}

struct PhotoFlight: ViewModifier {
    var image = CGRect.zero
    var thumbnail = CGRect.zero
    var progress: CGFloat = 1
    var moving = false
    var opening = false

    // As on Android, the entering photo moves over solid black. On the
    // way back only the stationary backdrop fades, not the photograph.
    var solidEntry: Bool { opening && !image.isEmpty }
    var backdropOpacity: Double { solidEntry ? 1 : progress }

    func body(content: Content) -> some View {
        content
            .clipShape(PhotoEnvelope(image: image, progress: solidEntry ? 1 : progress))
            .modifier(NavigationFit(expanded: image, collapsed: thumbnail, progress: progress))
            .opacity(image.isEmpty ? progress : 1)
    }
}

struct GalleryFlight<Content: View>: View {
    let card: CGRect?
    let progress: CGFloat
    @ViewBuilder var content: () -> Content

    var body: some View {
        GeometryReader { proxy in
            let origin = proxy.frame(in: .global).origin
            let safe = proxy.safeAreaInsets
            let full = CGRect(x: -safe.leading, y: -safe.top,
                              width: proxy.size.width + safe.leading + safe.trailing,
                              height: proxy.size.height + safe.top + safe.bottom)
            let target = card?.offsetBy(dx: -origin.x, dy: -origin.y) ?? full.offsetBy(dx: 0, dy: 8)
            content()
                .frame(width: proxy.size.width, height: proxy.size.height)
                .background(PunctumTheme.ink.ignoresSafeArea())
                .modifier(NavigationFit(expanded: full, collapsed: target, progress: progress))
                .opacity(progress)
        }
    }
}

/// Model identity, not the entry index, determines both endpoints. Returning
/// after paging waits until the original grid has positioned the correct row.
struct PhotoNavigation: View {
    @EnvironmentObject private var model: GalleryViewModel
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @Environment(\.scenePhase) private var scenePhase
    let anchors: NavigationAnchors
    let index: Int
    @State private var flight = PhotoFlight(progress: 0, moving: true)
    @State private var exiting = false

    var body: some View {
        DetailScreen(
            photos: model.photos, startIndex: index,
            initialMetadata: model.detailInitialMetadata,
            currentGalleryID: model.currentGalleryID ?? "",
            onClose: close, onMoveInLibrary: model.movePhotoInLibrary,
            onCommitMove: model.commitMovedPhoto, hasMorePhotos: !model.galleryFetchExhausted,
            onLoadMore: model.loadMorePhotos, onCommitComparisonDelete: model.commitComparisonDeletion,
            flight: flight
        )
        .environmentObject(model.favorites)
        .allowsHitTesting(!flight.moving && !exiting)
        .task { await enter() }
        .onDisappear { anchors.hiddenThumbnail = nil }
    }

    @MainActor private func enter() async {
        guard model.photos.indices.contains(index) else { return }
        let id = model.photos[index].id
        let session = model.detailSession
        model.revealDetail()
        if !reduceMotion, anchors.frame(.grid(id)) != nil {
            // The UIPageViewController installs its current page asynchronously.
            // Keep the original thumbnail visible while waiting for its frame.
            for _ in 0..<15 {
                if anchors.frame(.detail(id)) != nil { break }
                do { try await Task.sleep(for: .milliseconds(10)) } catch { return }
            }
        }
        guard !Task.isCancelled, !exiting, model.detailSession == session, model.detailVisible else { return }
        animate(id, entering: true) {}
    }

    private func close(_ pending: [PhotoItem], _ viewed: String?, _ fallback: Int) {
        guard !exiting else { return }
        exiting = true
        model.closeDetail(pendingPhotos: pending, viewedID: viewed, fallbackIndex: fallback) { destination, finish in
            animate(viewed == destination ? viewed : nil, entering: false, completion: finish)
        }
    }

    private func animate(_ id: String?, entering: Bool, completion: @escaping () -> Void) {
        let session = model.detailSession
        let end: CGFloat = entering ? 1 : 0
        guard !reduceMotion, scenePhase == .active else {
            flight = PhotoFlight(progress: end)
            anchors.hiddenThumbnail = nil
            completion()
            return
        }
        var path = PhotoFlight(progress: 1 - end, moving: true, opening: entering)
        if let id, let grid = anchors.frame(.grid(id)), let detail = anchors.frame(.detail(id)) {
            path.image = detail
            path.thumbnail = grid
            anchors.hiddenThumbnail = id
        }
        flight = path
        withAnimation(PunctumMotion.photo, completionCriteria: .removed) {
            flight.progress = end
        } completion: {
            guard model.detailSession == session, !(entering && exiting) else { return }
            anchors.hiddenThumbnail = nil
            flight = PhotoFlight(progress: end)
            completion()
        }
    }
}
