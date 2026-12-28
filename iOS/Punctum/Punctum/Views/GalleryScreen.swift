import SwiftUI
import UIKit

enum GalleryStatusBar {
    static func hidden(home: Bool, detail: Bool, galleryID: String?, scrolledID: String?) -> Bool {
        detail || (!home && galleryID != nil && galleryID == scrolledID)
    }
}

struct GalleryScreen: View {
    @Environment(\.displayScale) private var displayScale
    let gallery: PunctumGallery
    let photos: [PhotoItem]
    let overview: GalleryOverview?
    let isLoading: Bool
    let onOpenSwitcher: () -> Void
    let onRename: () -> Void
    let sortingEnabled: Bool
    let onToggleSort: () -> Void
    let onSelectPhoto: (PhotoItem, PhotoMetadata, Set<String>) -> Void
    let onDeletePhoto: (PhotoItem) -> Void
    let returnTargetID: String?
    let onReturnPositioned: (String) -> Void
    var onLoadMore: () -> Void = {}
    var onScrollStateChange: (String?) -> Void = { _ in }
    var prefetchEnabled = true
    @State private var headerActions = GalleryHeaderActions()
    @State private var reservedTop: CGFloat = 0
    var metadataForPhoto: (PhotoItem) async -> PhotoMetadata = { await MetadataService.shared.metadata(for: $0) }
    @State private var sortOpacity = 1.0
    // No view renders these values. Changing the visible row must not re-run
    // the entire lazy stack or rebuild the list of identities every frame.
    @State private var window = GalleryViewport()

    var body: some View {
        GeometryReader { viewport in
            ScrollViewReader { reader in
                ScrollView(showsIndicators: false) {
                    LazyVStack(spacing: 0) {
                    GalleryHeader(
                        gallery: gallery,
                        count: overview?.count ?? photos.count,
                        timeSpan: overview?.timeSpan ?? "",
                        onOpenSwitcher: { headerActions.perform(onOpenSwitcher) },
                        onRename: { headerActions.perform(onRename) },
                        sortingEnabled: sortingEnabled,
                        onToggleSort: { headerActions.perform(onToggleSort) }
                    )
                    .padding(.top, max(reservedTop, viewport.safeAreaInsets.top))
                    .id("gallery-header")
                    .onTapGesture(count: 2) {
                        headerActions.cancel()
                        withAnimation { reader.scrollTo("gallery-header", anchor: .top) }
                    }

                    if isLoading {
                        ProgressView()
                            .tint(PunctumTheme.gold)
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 80)
                    } else if photos.isEmpty {
                        Text("这个图集里还没有照片")
                            .font(PunctumTheme.serifSC(15))
                            .foregroundStyle(PunctumTheme.muted)
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 80)
                    } else {
                        ForEach(GalleryPhotoRow.rows(from: photos)) { row in
                            let index = row.startIndex
                            OriginalRatioRow(
                                photos: row.photos,
                                startIndex: index,
                                metadataForPhoto: metadataForPhoto,
                                onSelect: { photo, metadata in
                                    guard let selectedIndex = photos.firstIndex(where: { $0.id == photo.id }) else { return }
                                    var entryIDs = window.visibleIDs
                                    let rowStart = selectedIndex / 2 * 2
                                    for photo in photos[rowStart..<min(rowStart + 2, photos.count)] {
                                        entryIDs.insert(photo.id)
                                    }
                                    onSelectPhoto(photo, metadata, entryIDs)
                                },
                                onDelete: onDeletePhoto
                            )
                            .id(row.contentID)
                            .background {
                                GeometryReader { row in
                                    Color.clear.preference(
                                        key: GalleryRowFramesKey.self,
                                        value: [index: row.frame(in: .named("gallery-viewport"))]
                                    )
                                }
                            }
                            .opacity(sortOpacity)
                            .id(row.id)
                            .onAppear {
                                if index + GalleryThumbnails.lookAhead + 4 >= photos.count {
                                    onLoadMore()
                                }
                            }
                        }
                    }

                    Spacer().frame(height: 24)
                    }
                    .background { GalleryTopTapAnchor(actions: headerActions) }
                    // The stack remains mounted when its lazy header scrolls offscreen.
                    // Only publish the change at the edge, never every scroll offset.
                    .onGeometryChange(for: Bool.self) { proxy in
                        proxy.frame(in: .named("gallery-viewport")).minY < -0.5
                    } action: { scrolled in
                        onScrollStateChange(scrolled ? gallery.id : nil)
                    }
                }
                .coordinateSpace(name: "gallery-viewport")
                .onPreferenceChange(GalleryRowFramesKey.self) { frames in
                    let viewportRect = CGRect(origin: .zero, size: viewport.size)
                    let indices = GalleryReturnPosition.visibleIndices(
                        rowFrames: frames, viewport: viewportRect, photoCount: photos.count
                    )
                    window.update(photos, indices: indices, width: viewport.size.width * displayScale,
                                  enabled: prefetchEnabled)
                }
                .onChange(of: prefetchEnabled) { _, enabled in
                    if enabled {
                        window.preheat(photos, width: viewport.size.width * displayScale)
                    } else {
                        GalleryThumbnails.shared.stopPreheating()
                    }
                }
                .onChange(of: photos.count) { old, new in
                    guard old > 0, new > 0, prefetchEnabled else { return }
                    window.preheat(photos, width: viewport.size.width * displayScale)
                }
                .onChange(of: gallery.sortOrder) { _, _ in
                    var transaction = Transaction()
                    transaction.disablesAnimations = true
                    withTransaction(transaction) {
                        reader.scrollTo("gallery-header", anchor: .top)
                        sortOpacity = 0.55
                    }
                    withAnimation(.easeOut(duration: 0.16)) { sortOpacity = 1 }
                }
                .onChange(of: returnTargetID) { _, targetID in
                    guard let targetID else { return }
                    positionReturn(targetID, using: reader)
                }
                .onAppear {
                    reservedTop = viewport.safeAreaInsets.top
                    if let returnTargetID { positionReturn(returnTargetID, using: reader) }
                }
                .ignoresSafeArea(.container, edges: .top)
                .background(PunctumTheme.ink)
            }
        }
    }

    private func positionReturn(_ targetID: String, using reader: ScrollViewProxy) {
        guard let index = photos.firstIndex(where: { $0.id == targetID }) else { return }
        let rowID = photos[index / 2 * 2].id
        var transaction = Transaction()
        transaction.disablesAnimations = true
        withTransaction(transaction) { reader.scrollTo(rowID, anchor: .center) }
        Task { @MainActor in
            try? await Task.sleep(for: .milliseconds(32))
            onReturnPositioned(targetID)
        }
    }
}

@MainActor
private final class GalleryViewport {
    private(set) var visibleIDs: Set<String> = []
    private var visible: ClosedRange<Int>?
    private var direction = GalleryThumbnails.Direction()
    private var lastWidth: CGFloat = 0

    func update(_ photos: [PhotoItem], indices: Set<Int>, width: CGFloat, enabled: Bool) {
        guard let first = indices.min(), let last = indices.max() else { return }
        let range = first...last
        let ids = Set(indices.map { photos[$0].id })
        guard visible != range || ids != visibleIDs || lastWidth != width else { return }
        if direction.update(first: first), enabled { GalleryThumbnails.shared.didScrollRapidly() }
        visible = range
        visibleIDs = ids
        lastWidth = width
        if enabled { preheat(photos, width: width) }
    }

    func preheat(_ photos: [PhotoItem], width: CGFloat) {
        guard let visible else { return }
        let indices = GalleryThumbnails.window(count: photos.count, visible: direction.covering(visible),
                                                backwards: direction.backwards)
        GalleryThumbnails.shared.preheat(photos, indices: indices, pixelWidth: width)
    }
}

/// A partly scrolled header can put a button directly under the top edge.
/// Keep its press feedback, then let UIKit settle single vs. double tap.
@MainActor
final class GalleryHeaderActions {
    private var waiting = false
    private var pending: (() -> Void)?

    func begin(atEdge: Bool) {
        pending = nil
        waiting = atEdge
    }

    func perform(_ action: @escaping () -> Void) {
        if waiting { pending = action } else { action() }
    }

    func confirm() {
        let action = pending
        begin(atEdge: false)
        action?()
    }

    func cancel() { pending = nil }
}

/// The header is lazy. Keep one recognizer on the list itself so its edge stays
/// reachable when the header is offscreen, including across two different cells.
private struct GalleryTopTapAnchor: UIViewRepresentable {
    let actions: GalleryHeaderActions
    func makeUIView(context: Context) -> GalleryTopTapView {
        let view = GalleryTopTapView()
        view.actions = actions
        return view
    }
    func updateUIView(_ view: GalleryTopTapView, context: Context) { view.attachIfNeeded() }
    static func dismantleUIView(_ view: GalleryTopTapView, coordinator: ()) { view.detach() }
}

final class GalleryTopTapView: UIView, UIGestureRecognizerDelegate {
    weak var actions: GalleryHeaderActions?
    private weak var list: UIScrollView?
    private lazy var headerTap: UITapGestureRecognizer = {
        let recognizer = UITapGestureRecognizer(target: self, action: #selector(confirmHeaderTap))
        recognizer.cancelsTouchesInView = false
        recognizer.delaysTouchesBegan = false
        recognizer.require(toFail: doubleTap)
        recognizer.delegate = self
        return recognizer
    }()
    private lazy var doubleTap: UITapGestureRecognizer = {
        let recognizer = UITapGestureRecognizer(target: self, action: #selector(returnToTop))
        recognizer.numberOfTapsRequired = 2
        recognizer.delaysTouchesBegan = false
        recognizer.delegate = self
        return recognizer
    }()

    override init(frame: CGRect) {
        super.init(frame: frame)
        isUserInteractionEnabled = false
        isAccessibilityElement = false
    }
    required init?(coder: NSCoder) { nil }

    override func didMoveToWindow() {
        super.didMoveToWindow()
        if window == nil { detach() } else { attachIfNeeded() }
    }

    func attachIfNeeded() {
        guard window != nil else { return }
        var parent = superview
        while let view = parent {
            if let scroll = view as? UIScrollView {
                guard scroll !== list else { return }
                detach()
                list = scroll
                scroll.addGestureRecognizer(doubleTap)
                scroll.addGestureRecognizer(headerTap)
                return
            }
            parent = view.superview
        }
    }

    func detach() {
        actions?.begin(atEdge: false)
        list?.removeGestureRecognizer(headerTap)
        list?.removeGestureRecognizer(doubleTap)
        list = nil
    }

    static func accepts(y: CGFloat, safeTop: CGFloat, offset: CGFloat) -> Bool {
        offset > 0.5 && y >= 0 && y <= max(52, safeTop + 8)
    }

    func gestureRecognizer(_ gestureRecognizer: UIGestureRecognizer, shouldReceive touch: UITouch) -> Bool {
        guard let list, let window = list.window else { return false }
        let edge = Self.accepts(y: touch.location(in: window).y, safeTop: window.safeAreaInsets.top,
                                offset: list.contentOffset.y + list.adjustedContentInset.top)
        let header = edge && !(touch.view is GridPressView)
        if gestureRecognizer === doubleTap { actions?.begin(atEdge: header) }
        return gestureRecognizer === doubleTap ? edge : header
    }

    // UIKit only considers this dependency for touches accepted above. Ordinary
    // single taps elsewhere, long presses and the scroll pan keep their timing.
    func gestureRecognizer(_ gestureRecognizer: UIGestureRecognizer,
                           shouldBeRequiredToFailBy other: UIGestureRecognizer) -> Bool {
        gestureRecognizer === doubleTap && other !== headerTap &&
            (other as? UITapGestureRecognizer)?.numberOfTapsRequired == 1
    }

    @objc private func confirmHeaderTap() { actions?.confirm() }

    @objc private func returnToTop() {
        actions?.cancel()
        guard let list else { return }
        let origin = CGPoint(x: list.contentOffset.x, y: -list.adjustedContentInset.top)
        list.setContentOffset(origin, animated: !UIAccessibility.isReduceMotionEnabled)
    }
}

struct GalleryPhotoRow: Identifiable {
    let startIndex: Int
    private let pair: ArraySlice<PhotoItem>
    var photos: [PhotoItem] { Array(pair) }
    // ScrollViewReader uses the lead ID, while replacing either member resets content.
    var id: String { pair[pair.startIndex].id }
    var contentID: [String] { pair.map { PhotoThumbnailCache.version(of: $0.asset) } }

    // SwiftUI asks for identities beyond the viewport. Only materialize the two
    // PhotoItems for a row when its content is requested, not on every scroll tick.
    struct Rows: RandomAccessCollection {
        let assets: [PhotoItem]
        var startIndex: Int { 0 }
        var endIndex: Int { (assets.count + 1) / 2 }
        subscript(position: Int) -> GalleryPhotoRow {
            let start = position * 2
            return GalleryPhotoRow(startIndex: start, pair: assets[start..<Swift.min(start + 2, assets.count)])
        }
    }

    static func rows(from photos: [PhotoItem]) -> Rows { Rows(assets: photos) }
}

private struct GalleryRowFramesKey: PreferenceKey {
    static var defaultValue: [Int: CGRect] = [:]

    static func reduce(value: inout [Int: CGRect], nextValue: () -> [Int: CGRect]) {
        value.merge(nextValue()) { _, latest in latest }
    }
}

private struct GalleryHeader: View {
    let gallery: PunctumGallery
    let count: Int
    let timeSpan: String
    let onOpenSwitcher: () -> Void
    let onRename: () -> Void
    let sortingEnabled: Bool
    let onToggleSort: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            HStack {
                Button(action: onOpenSwitcher) {
                    HStack(spacing: 8) {
                        Image(systemName: "arrow.left").font(.system(size: 14, weight: .medium))
                        Text("Your Punctums")
                            .font(PunctumTheme.georgia(12, bold: true))
                            .tracking(1.2)
                    }
                    .foregroundStyle(PunctumTheme.muted)
                    .frame(minHeight: 44, alignment: .leading)
                    .padding(.trailing, 8)
                    .contentShape(Rectangle())
                }
                .buttonStyle(IconPressButtonStyle(activateOnRelease: true))
                Spacer()
                Button(action: onRename) {
                    Image(systemName: "pencil")
                        .font(.system(size: 22, weight: .medium))
                        .foregroundStyle(PunctumTheme.muted)
                        .frame(width: 44, height: 44)
                }
                .buttonStyle(IconPressButtonStyle(activateOnRelease: true))
                .accessibilityLabel("重命名")
            }

            Text(gallery.displayName)
                .font(PunctumTheme.galleryTitle(gallery.displayName, size: 44))
                .foregroundStyle(PunctumTheme.bone)
                .padding(.top, 14)

            if !timeSpan.isEmpty {
                Text(timeSpan)
                    .font(PunctumTheme.serifSC(15))
                    .foregroundStyle(PunctumTheme.muted)
                    .padding(.top, 14)
                    .padding(.trailing, 12)
            }

            HStack(alignment: .firstTextBaseline) {
                Text("关于 \(count) 幅作品的故事")
                    .font(PunctumTheme.serifSC(15))
                    .foregroundStyle(PunctumTheme.muted)
                Spacer(minLength: 8)
                Button(action: onToggleSort) {
                    Text("排序 · \(gallery.sortOrder.label)")
                        .font(PunctumTheme.georgia(12, bold: true))
                        .tracking(1.2)
                        .foregroundStyle(PunctumTheme.gold.opacity(0.8))
                        .fixedSize()
                        // Centre a 44 pt hit target on the ink without moving the baseline.
                        .padding(EdgeInsets(top: 18, leading: 8, bottom: 14, trailing: 0))
                        .contentShape(Rectangle())
                }
                .buttonStyle(IconPressButtonStyle(activateOnRelease: true))
                .disabled(!sortingEnabled)
                .accessibilityLabel("排序 · \(gallery.sortOrder.label)")
                .accessibilityValue(gallery.sortOrder.accessibilityDescription)
                .accessibilityIdentifier("gallery-sort")
                .padding(.top, -18)
                .padding(.bottom, -14)
            }
            .padding(.top, timeSpan.isEmpty ? 14 : 6)
            .padding(.trailing, 12)

            HairlineDivider()
                .padding(.top, 16)
                .padding(.trailing, 12)
        }
        .padding(.leading, 24)
        .padding(.trailing, 12)
        .padding(.top, 18)
        .padding(.bottom, 16)
    }
}

private struct OriginalRatioRow: View {
    @Environment(\.displayScale) private var displayScale
    let photos: [PhotoItem]
    let startIndex: Int
    let metadataForPhoto: (PhotoItem) async -> PhotoMetadata
    let onSelect: (PhotoItem, PhotoMetadata) -> Void
    let onDelete: (PhotoItem) -> Void

    var body: some View {
        let layout = GalleryRowLayout(photos[0], photos.count > 1 ? photos[1] : nil)
        let sum = layout.aspect
        Color.clear
            .aspectRatio(sum, contentMode: .fit)
            .overlay {
                GeometryReader { geometry in
                    HStack(spacing: 0) {
                        ForEach(Array(photos.enumerated()), id: \.element.id) { offset, photo in
                            PhotoGridCell(
                                photo: photo,
                                targetSize: layout.target(photo, column: offset,
                                                          pixelWidth: geometry.size.width * displayScale),
                                metadataForPhoto: metadataForPhoto,
                                onSelect: { metadata in
                                    onSelect(photo, metadata)
                                },
                                onDelete: { onDelete(photo) }
                            )
                            .id(photo.id)
                            .accessibilityIdentifier("photo-grid-cell-\(startIndex + offset)")
                            .accessibilityValue(photo.id)
                            .frame(
                                width: geometry.size.width * (offset == 0 ? layout.left : layout.right) / sum,
                                height: geometry.size.height
                            )
                            .clipped()
                        }
                        if photos.count == 1 {
                            Color.clear.frame(
                                width: geometry.size.width * layout.left / sum,
                                height: geometry.size.height
                            )
                        }
                    }
                }
            }
    }
}

private struct PhotoGridCell: View {
    @Environment(\.navigationAnchors) private var anchors
    let photo: PhotoItem
    let targetSize: CGSize
    let metadataForPhoto: (PhotoItem) async -> PhotoMetadata
    let onSelect: (PhotoMetadata) -> Void
    let onDelete: () -> Void

    var body: some View {
        ZStack {
            PhotoAssetImage(
                photo: photo,
                targetSize: targetSize,
                contentMode: .fill,
                grid: true
            )
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .center)
            .opacity(anchors?.hiddenThumbnail == photo.id ? 0 : 1)
            GridPressCatcher(
                photoID: photo.id,
                onTouchDown: {
                    Task(priority: .userInitiated) {
                        _ = await metadataForPhoto(photo)
                    }
                },
                onTap: {
                    Task(priority: .userInitiated) {
                        let metadata = await metadataForPhoto(photo)
                        guard !Task.isCancelled else { return }
                        onSelect(metadata)
                    }
                },
                onCommit: {
                    UINotificationFeedbackGenerator().notificationOccurred(.warning)
                    onDelete()
                }
            )
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .clipped()
        .contentShape(Rectangle())
    }
}

private struct GridPressCatcher: UIViewRepresentable {
    @Environment(\.navigationAnchors) private var anchors
    let photoID: String
    var onTouchDown: () -> Void
    var onTap: () -> Void
    var onCommit: () -> Void

    func makeCoordinator() -> Coordinator {
        Coordinator()
    }

    func makeUIView(context: Context) -> GridPressView {
        let view = GridPressView()
        context.coordinator.attach(to: view)
        return view
    }

    func updateUIView(_ uiView: GridPressView, context: Context) {
        context.coordinator.track(uiView, id: photoID, anchors: anchors)
        uiView.onTouchDown = onTouchDown
        uiView.onTap = onTap
        uiView.accessibilityIdentifier = "photo-grid-touch-\(photoID)"
        uiView.accessibilityValue = photoID
        context.coordinator.onCommit = onCommit
        context.coordinator.view = uiView
    }

    static func dismantleUIView(_ view: GridPressView, coordinator: Coordinator) {
        coordinator.track(view, id: nil, anchors: nil)
    }

    final class Coordinator: NSObject, UIGestureRecognizerDelegate {
        var onCommit: () -> Void = {}
        weak var view: GridPressView?
        weak var anchors: NavigationAnchors?
        var trackedID: String?
        @MainActor func track(_ view: GridPressView, id: String?, anchors: NavigationAnchors?) {
            if trackedID != id || self.anchors !== anchors {
                if let trackedID { self.anchors?.detach(view, from: .grid(trackedID)) }
                self.anchors = anchors
                trackedID = id
            }
            if let id { anchors?.attach(view, to: .grid(id)) }
        }
        private var ignoreTap = false
        private var committed = false
        private var tap: UITapGestureRecognizer!
        private var preview: UILongPressGestureRecognizer!
        private var commit: UILongPressGestureRecognizer!
        private var displayLink: CADisplayLink?
        private var pressStartedAt: CFTimeInterval = 0
        private let previewDuration: CFTimeInterval = 0.22
        private let commitDuration: CFTimeInterval = 0.7

        func attach(to view: GridPressView) {
            self.view = view
            tap = UITapGestureRecognizer(target: self, action: #selector(handleTap))
            preview = UILongPressGestureRecognizer(target: self, action: #selector(handlePreview(_:)))
            preview.minimumPressDuration = previewDuration
            preview.allowableMovement = 8
            preview.cancelsTouchesInView = false
            preview.delaysTouchesBegan = false
            commit = UILongPressGestureRecognizer(target: self, action: #selector(handleCommit(_:)))
            commit.minimumPressDuration = commitDuration
            commit.allowableMovement = 8
            commit.cancelsTouchesInView = false
            commit.delaysTouchesBegan = false
            tap.delegate = self
            preview.delegate = self
            commit.delegate = self
            tap.require(toFail: preview)
            view.addGestureRecognizer(tap)
            view.addGestureRecognizer(preview)
            view.addGestureRecognizer(commit)
        }

        func gestureRecognizer(
            _ gestureRecognizer: UIGestureRecognizer,
            shouldRecognizeSimultaneouslyWith other: UIGestureRecognizer
        ) -> Bool {
            if other is UIPanGestureRecognizer { return false }
            return (gestureRecognizer === preview && other === commit)
                || (gestureRecognizer === commit && other === preview)
        }

        func gestureRecognizer(
            _ gestureRecognizer: UIGestureRecognizer,
            shouldBeRequiredToFailBy other: UIGestureRecognizer
        ) -> Bool {
            other is UIPanGestureRecognizer &&
                (gestureRecognizer === preview || gestureRecognizer === commit)
        }

        @objc private func handleTap() {
            guard !ignoreTap else { return }
            view?.onTap()
        }

        @objc private func handlePreview(_ recognizer: UILongPressGestureRecognizer) {
            switch recognizer.state {
            case .began:
                ignoreTap = true
                committed = false
                UIImpactFeedbackGenerator(style: .medium).impactOccurred()
                startProgress()
            case .ended, .cancelled, .failed:
                stopProgress(reset: !committed)
                DispatchQueue.main.asyncAfter(deadline: .now() + 0.4) { [weak self] in
                    self?.ignoreTap = false
                }
            default:
                break
            }
        }

        @objc private func handleCommit(_ recognizer: UILongPressGestureRecognizer) {
            guard recognizer.state == .began else { return }
            ignoreTap = true
            committed = true
            view?.progress = 1
            stopProgress(reset: false)
            onCommit()
            DispatchQueue.main.asyncAfter(deadline: .now() + 0.8) { [weak self] in
                self?.view?.progress = 0
            }
        }

        private func startProgress() {
            pressStartedAt = CACurrentMediaTime()
            view?.progress = 0.08
            displayLink?.invalidate()
            let link = CADisplayLink(target: self, selector: #selector(tickProgress))
            link.add(to: .main, forMode: .common)
            displayLink = link
        }

        @objc private func tickProgress() {
            let elapsed = CACurrentMediaTime() - pressStartedAt
            let span = commitDuration - previewDuration
            let t = min(max(elapsed / span, 0), 1)
            view?.progress = 0.08 + t * 0.9
        }

        private func stopProgress(reset: Bool) {
            displayLink?.invalidate()
            displayLink = nil
            if reset { view?.progress = 0 }
        }
    }
}

final class GridPressView: UIView {
    var onTap: () -> Void = {}
    var onTouchDown: () -> Void = {}
    var progress: CGFloat = 0 {
        didSet { badge.progress = progress }
    }

    private let badge = DeleteBadgeView()

    override init(frame: CGRect) {
        super.init(frame: frame)
        isOpaque = false
        backgroundColor = .clear
        isUserInteractionEnabled = true
        badge.translatesAutoresizingMaskIntoConstraints = false
        addSubview(badge)
        NSLayoutConstraint.activate([
            badge.topAnchor.constraint(equalTo: topAnchor, constant: 8),
            badge.trailingAnchor.constraint(equalTo: trailingAnchor, constant: -8),
            badge.widthAnchor.constraint(equalToConstant: 34),
            badge.heightAnchor.constraint(equalToConstant: 34),
        ])
    }

    required init?(coder: NSCoder) { nil }

    override func touchesBegan(_ touches: Set<UITouch>, with event: UIEvent?) {
        onTouchDown()
        super.touchesBegan(touches, with: event)
    }
}

private final class DeleteBadgeView: UIView {
    var progress: CGFloat = 0 {
        didSet {
            isHidden = progress <= 0
            setNeedsDisplay()
        }
    }

    override init(frame: CGRect) {
        super.init(frame: frame)
        isOpaque = false
        backgroundColor = .clear
        isUserInteractionEnabled = false
        isHidden = true
    }

    required init?(coder: NSCoder) { nil }

    override func draw(_ rect: CGRect) {
        guard progress > 0, let ctx = UIGraphicsGetCurrentContext() else { return }
        let bounds = rect.insetBy(dx: 0.5, dy: 0.5)
        ctx.setFillColor(UIColor.black.withAlphaComponent(0.72).cgColor)
        ctx.fillEllipse(in: bounds)

        let ring = bounds.insetBy(dx: 3, dy: 3)
        ctx.setStrokeColor(UIColor.white.withAlphaComponent(0.28).cgColor)
        ctx.setLineWidth(2)
        ctx.strokeEllipse(in: ring)

        let amount = min(max(progress, 0), 1)
        if amount > 0 {
            let center = CGPoint(x: bounds.midX, y: bounds.midY)
            let radius = ring.width / 2
            ctx.setStrokeColor(UIColor(red: 230 / 255, green: 59 / 255, blue: 66 / 255, alpha: 1).cgColor)
            ctx.setLineCap(.round)
            ctx.setLineWidth(2)
            ctx.addArc(
                center: center,
                radius: radius,
                startAngle: -.pi / 2,
                endAngle: -.pi / 2 + .pi * 2 * amount,
                clockwise: false
            )
            ctx.strokePath()
        }

        let trash = UIImage(systemName: "trash")?
            .withConfiguration(UIImage.SymbolConfiguration(pointSize: 15, weight: .medium))
            .withTintColor(.white, renderingMode: .alwaysOriginal)
        let size = trash?.size ?? .zero
        trash?.draw(in: CGRect(
            x: bounds.midX - size.width / 2,
            y: bounds.midY - size.height / 2,
            width: size.width,
            height: size.height
        ))
    }
}
