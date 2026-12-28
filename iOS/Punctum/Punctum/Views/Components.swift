import SwiftUI
import UIKit

struct GalleryTitleText: View {
    let text: String
    var size: CGFloat
    var color: Color
    var alignment: Alignment = .leading
    var textAlignment: TextAlignment = .leading
    var maxLines: Int = 1
    var minimumScaleFactor: CGFloat = 0.65
    var lineSpacing: CGFloat = 0

    var body: some View {
        GalleryTitleLabel(
            text: text,
            font: PunctumTheme.galleryTitleUIFont(text, size: size),
            color: UIColor(color),
            alignment: nsAlignment,
            maxLines: maxLines,
            minimumScaleFactor: minimumScaleFactor,
            lineSpacing: lineSpacing
        )
    }

    private var nsAlignment: NSTextAlignment {
        switch textAlignment {
        case .center: return .center
        case .trailing: return .right
        default: return .left
        }
    }
}

/// UILabel so invitation-card Buttons cannot synthesize extra CJK weight.
private struct GalleryTitleLabel: UIViewRepresentable {
    var text: String
    var font: UIFont
    var color: UIColor
    var alignment: NSTextAlignment
    var maxLines: Int
    var minimumScaleFactor: CGFloat
    var lineSpacing: CGFloat

    func makeUIView(context: Context) -> CenteredTitleHost {
        CenteredTitleHost()
    }

    func updateUIView(_ host: CenteredTitleHost, context: Context) {
        apply(to: host)
    }

    func sizeThatFits(_ proposal: ProposedViewSize, uiView: CenteredTitleHost, context: Context) -> CGSize? {
        apply(to: uiView)
        let width = proposal.width ?? 0
        let constraintWidth = width > 0 ? width : CGFloat.greatestFiniteMagnitude
        let textSize = uiView.label.sizeThatFits(
            CGSize(width: constraintWidth, height: .greatestFiniteMagnitude)
        )
        if let height = proposal.height, height.isFinite, height > textSize.height {
            return CGSize(width: width > 0 ? width : textSize.width, height: height)
        }
        return textSize
    }

    private func apply(to host: CenteredTitleHost) {
        let paragraph = NSMutableParagraphStyle()
        paragraph.alignment = alignment
        paragraph.lineBreakMode = .byTruncatingTail
        if lineSpacing > 0 {
            paragraph.lineSpacing = lineSpacing
        }
        let label = host.label
        label.lockedFont = font
        label.setLockedText(NSAttributedString(string: text, attributes: [
            .font: font,
            .foregroundColor: color,
            .paragraphStyle: paragraph
        ]))
        label.numberOfLines = maxLines
        label.adjustsFontSizeToFitWidth = minimumScaleFactor < 1
        label.minimumScaleFactor = minimumScaleFactor
        label.baselineAdjustment = .alignCenters
        host.containsChinese = text.containsChinese
        host.setNeedsLayout()
    }
}

final class CenteredTitleHost: UIView {
    let label = LockedFontLabel()
    var containsChinese = false

    override init(frame: CGRect) {
        super.init(frame: frame)
        isOpaque = false
        backgroundColor = .clear
        label.adjustsFontForContentSizeCategory = false
        label.setContentCompressionResistancePriority(.defaultLow, for: .horizontal)
        addSubview(label)
    }

    required init?(coder: NSCoder) { nil }

    override func layoutSubviews() {
        super.layoutSubviews()
        let fitted = label.sizeThatFits(
            CGSize(width: bounds.width, height: .greatestFiniteMagnitude)
        )
        let height = max(fitted.height, 1)
        var y = (bounds.height - height) / 2
        if containsChinese, let font = label.lockedFont {
            y -= font.pointSize * 0.1
        }
        label.frame = CGRect(x: 0, y: y, width: bounds.width, height: height)
    }
}

final class LockedFontLabel: UILabel {
    var lockedFont: UIFont? {
        didSet { super.font = lockedFont }
    }

    override var font: UIFont! {
        get { lockedFont ?? super.font }
        set { super.font = lockedFont ?? newValue }
    }

    func setLockedText(_ value: NSAttributedString?) {
        guard let lockedFont, let value, value.length > 0 else {
            super.attributedText = value
            return
        }
        let mutable = NSMutableAttributedString(attributedString: value)
        mutable.addAttribute(
            .font,
            value: lockedFont,
            range: NSRange(location: 0, length: mutable.length)
        )
        super.attributedText = mutable
    }
}

struct InvitationCardButtonStyle: PrimitiveButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        ImmediatePressButtonBody(action: configuration.trigger, activateOnRelease: true) { isPressed in
            configuration.label
                .scaleEffect(isPressed ? 0.985 : 1)
                .offset(y: isPressed ? 4 : 0)
                .opacity(isPressed ? 0.96 : 1)
        }
    }
}

/// Keep the quote's larger hit area stationary while only its text moves.
struct HomeQuoteButtonStyle: PrimitiveButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        ImmediatePressButtonBody(action: configuration.trigger, verticalHitSlop: 8) { pressed in
            configuration.label
                .scaleEffect(pressed ? 0.97 : 1)
                .offset(y: pressed ? 2 : 0)
                .opacity(pressed ? 0.78 : 1)
        }
    }
}

struct IconPressButtonStyle: PrimitiveButtonStyle {
    var activateOnRelease = false
    func makeBody(configuration: Configuration) -> some View {
        ImmediatePressButtonBody(action: configuration.trigger, activateOnRelease: activateOnRelease) { isPressed in
            configuration.label
                .scaleEffect(isPressed ? 0.88 : 1)
                .offset(y: isPressed ? 2 : 0)
                .opacity(isPressed ? 0.78 : 1)
        }
    }
}

/// A tap shorter than 110 ms still gets a complete downstroke. For immediate
/// actions (such as sorting) the action and the visual feedback are independent.
struct PressCycle {
    enum Step: Equatable { case idle, holding, releasing, bouncing }
    private(set) var step = Step.idle
    private(set) var revision = 0
    private(set) var downComplete = false
    mutating func begin() -> Int? {
        guard step == .idle else { return nil }
        revision += 1
        step = .holding
        downComplete = false
        return revision
    }
    mutating func end() -> Bool {
        guard step == .holding else { return false }
        step = downComplete ? .bouncing : .releasing
        return true
    }
    mutating func downFinished(_ token: Int) {
        guard revision == token else { return }
        downComplete = true
        if step == .releasing { step = .bouncing }
    }
    mutating func finish(_ token: Int) -> Bool {
        guard revision == token && step == .bouncing else { return false }
        step = .idle
        return true
    }
    mutating func cancel() {
        revision += 1
        step = .idle
    }
}

private struct ImmediatePressButtonBody<Content: View>: View {
    let action: () -> Void
    var activateOnRelease = false
    var verticalHitSlop: CGFloat = 0
    @ViewBuilder let content: (Bool) -> Content

    @Environment(\.isEnabled) private var isEnabled
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var isPressed = false
    @State private var press = PressCycle()

    var body: some View {
        content(reduceMotion ? false : isPressed)
            .opacity(reduceMotion && isPressed ? 0.8 : 1)
            .contentShape(Rectangle())
            .overlay {
                ImmediatePressGestureOverlay(onPhase: handleGesturePhase)
                    .padding(.vertical, -verticalHitSlop)
                    .allowsHitTesting(isEnabled)
            }
            .accessibilityAction { if isEnabled { action() } }
            .onChange(of: isEnabled) { _, enabled in if !enabled { reset() } }
            .onReceive(NotificationCenter.default.publisher(for: UIApplication.willResignActiveNotification)) { _ in reset() }
            .onDisappear(perform: reset)
    }

    private func reset() {
        press.cancel()
        isPressed = false
    }

    private func rebound() {
        let token = press.revision
        withAnimation(reduceMotion ? nil : PunctumMotion.release, completionCriteria: .logicallyComplete) {
            isPressed = false
        } completion: {
            guard press.finish(token), isEnabled, !activateOnRelease else { return }
            action()
        }
    }

    private func handleGesturePhase(_ phase: ImmediatePressGestureOverlay.Phase) {
        switch phase {
        case .began:
            if activateOnRelease && press.step != .idle { reset() }
            guard isEnabled, let token = press.begin() else { return }
            withAnimation(reduceMotion ? nil : PunctumMotion.down) {
                isPressed = true
            } completion: {
                guard press.revision == token else { return }
                press.downFinished(token)
                if press.step == .bouncing { rebound() }
            }
        case .ended:
            guard isEnabled, press.end() else { return }
            if activateOnRelease { action() }
            if press.step == .bouncing { rebound() }
        case .cancelled:
            guard press.step == .holding else { return }
            press.cancel()
            withAnimation(reduceMotion ? nil : PunctumMotion.cancel) { isPressed = false }
        }
    }
}

private struct ImmediatePressGestureOverlay: UIViewRepresentable {
    enum Phase {
        case began
        case ended
        case cancelled
    }

    let onPhase: (Phase) -> Void

    func makeCoordinator() -> Coordinator {
        Coordinator(onPhase: onPhase)
    }

    func makeUIView(context: Context) -> UIView {
        let view = UIView(frame: .zero)
        view.backgroundColor = .clear

        let recognizer = UILongPressGestureRecognizer(
            target: context.coordinator,
            action: #selector(Coordinator.handlePress(_:))
        )
        recognizer.minimumPressDuration = 0
        recognizer.allowableMovement = 10
        recognizer.cancelsTouchesInView = false
        recognizer.delegate = context.coordinator
        view.addGestureRecognizer(recognizer)
        context.coordinator.recognizer = recognizer
        return view
    }

    func updateUIView(_ view: UIView, context: Context) {
        context.coordinator.onPhase = onPhase
    }

    final class Coordinator: NSObject, UIGestureRecognizerDelegate {
        var onPhase: (Phase) -> Void
        weak var recognizer: UILongPressGestureRecognizer?
        private var travel = PressTravelGate()

        init(onPhase: @escaping (Phase) -> Void) {
            self.onPhase = onPhase
            super.init()
            NotificationCenter.default.addObserver(self, selector: #selector(suspendPress),
                name: UIApplication.willResignActiveNotification, object: nil)
        }
        deinit { NotificationCenter.default.removeObserver(self) }

        @objc private func suspendPress() {
            travel.cancel()
            onPhase(.cancelled)
            recognizer?.isEnabled = false
            recognizer?.isEnabled = true
        }

        private func isScrolling(_ view: UIView?) -> Bool {
            var ancestor = view?.superview
            while let candidate = ancestor {
                if let scroll = candidate as? UIScrollView, scroll.isDragging || scroll.isDecelerating { return true }
                ancestor = candidate.superview
            }
            return false
        }

        @objc func handlePress(_ recognizer: UILongPressGestureRecognizer) {
            let point = recognizer.location(in: recognizer.view?.window)
            switch recognizer.state {
            case .began:
                travel.begin(at: point)
                if isScrolling(recognizer.view) { travel.cancel() }
                onPhase(travel.isTap ? .began : .cancelled)
            case .changed:
                travel.move(to: point)
                if isScrolling(recognizer.view) { travel.cancel() }
                if !travel.isTap { onPhase(.cancelled) }
            case .ended:
                travel.move(to: point)
                guard travel.isTap, !isScrolling(recognizer.view), let view = recognizer.view,
                      view.bounds.insetBy(dx: -4, dy: -4).contains(recognizer.location(in: view)) else {
                    onPhase(.cancelled)
                    return
                }
                travel.cancel()
                onPhase(.ended)
            case .cancelled, .failed:
                travel.cancel()
                onPhase(.cancelled)
            default: break
            }
        }

        func gestureRecognizer(
            _ gestureRecognizer: UIGestureRecognizer,
            shouldRecognizeSimultaneouslyWith otherGestureRecognizer: UIGestureRecognizer
        ) -> Bool {
            true
        }
    }
}

struct SectionLabel: View {
    let text: String

    var body: some View {
        Text(text)
            .font(PunctumTheme.georgia(12, bold: true))
            .tracking(1.2)
            .foregroundStyle(PunctumTheme.muted)
    }
}

struct HairlineDivider: View {
    var body: some View {
        Rectangle().fill(PunctumTheme.hairline).frame(height: 1)
    }
}

struct PunctumDialogBackdrop: View {
    var body: some View {
        Color.black
            .opacity(0.22)
            .ignoresSafeArea()
            .allowsHitTesting(false)
            .transition(.opacity)
    }
}

extension View {
    func punctumDialogSurface() -> some View {
        background(PunctumTheme.dialogSurface.ignoresSafeArea())
            .overlay {
                RoundedRectangle(cornerRadius: 28, style: .continuous)
                    .stroke(PunctumTheme.bone.opacity(0.12), lineWidth: 1)
                    .allowsHitTesting(false)
            }
            .shadow(color: .black.opacity(0.60), radius: 24, y: 8)
    }

    func punctumDialogPresentation() -> some View {
        presentationBackground(PunctumTheme.dialogSurface)
            .presentationCornerRadius(28)
            .presentationDragIndicator(.hidden)
    }
}

struct FrameButton: View {
    let text: String
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Text(text)
                .font(PunctumTheme.georgia(12, bold: true))
                .tracking(1.2)
                .foregroundStyle(PunctumTheme.gold)
                .padding(.horizontal, 32)
                .padding(.vertical, 15)
                .overlay(Rectangle().stroke(PunctumTheme.gold.opacity(0.55), lineWidth: 1))
        }
        .buttonStyle(IconPressButtonStyle())
    }
}

enum DetailIconMetrics {
    static let size: CGFloat = 23
    static let stroke: CGFloat = size * 0.085
}

struct MoveToAlbumIcon: View {
    var body: some View {
        Canvas { context, size in
            let line = DetailIconMetrics.stroke
            let back = Path(roundedRect: CGRect(
                x: size.width * 0.08,
                y: size.height * 0.08,
                width: size.width * 0.46,
                height: size.height * 0.58
            ), cornerRadius: size.width * 0.06)
            context.stroke(back, with: .foreground, lineWidth: line)

            let front = Path(roundedRect: CGRect(
                x: size.width * 0.22,
                y: size.height * 0.28,
                width: size.width * 0.46,
                height: size.height * 0.58
            ), cornerRadius: size.width * 0.06)
            context.stroke(front, with: .foreground, lineWidth: line)

            let arrowY = size.height * 0.42
            var arrow = Path()
            arrow.move(to: CGPoint(x: size.width * 0.58, y: arrowY))
            arrow.addLine(to: CGPoint(x: size.width * 0.92, y: arrowY))
            context.stroke(arrow, with: .foreground, style: StrokeStyle(lineWidth: line, lineCap: .round))

            var head = Path()
            head.move(to: CGPoint(x: size.width * 0.78, y: arrowY - size.height * 0.16))
            head.addLine(to: CGPoint(x: size.width * 0.94, y: arrowY))
            head.addLine(to: CGPoint(x: size.width * 0.78, y: arrowY + size.height * 0.16))
            context.stroke(head, with: .foreground, style: StrokeStyle(lineWidth: line, lineCap: .round, lineJoin: .round))
        }
        .aspectRatio(1, contentMode: .fit)
    }
}

struct ToastView: View {
    let message: String
    var fontSize: CGFloat = 12
    var multiline = false

    var body: some View {
        Text(message)
            .font(PunctumTheme.serifSC(fontSize))
            .foregroundStyle(PunctumTheme.bone.opacity(0.92))
            .multilineTextAlignment(multiline ? .leading : .center)
            .fixedSize(horizontal: false, vertical: true)
            .lineSpacing(multiline ? 5 : 0)
            .padding(.horizontal, 16)
            .padding(.vertical, multiline ? 16 : 10)
            .background {
                let color = Color(red: 25 / 255, green: 25 / 255, blue: 25 / 255).opacity(0.86)
                if multiline { RoundedRectangle(cornerRadius: 14).fill(color) }
                else { Capsule().fill(color) }
            }
    }
}

struct ShareSheet: UIViewControllerRepresentable {
    let items: [Any]

    func makeUIViewController(context: Context) -> UIActivityViewController {
        UIActivityViewController(activityItems: items, applicationActivities: nil)
    }

    func updateUIViewController(_ uiViewController: UIActivityViewController, context: Context) {}
}

/// Once a press travels beyond tap slop, returning to its start never makes it a tap again.
struct PressTravelGate {
    private var start = CGPoint.zero
    private(set) var isTap = false
    mutating func begin(at point: CGPoint) { start = point; isTap = true }
    mutating func move(to point: CGPoint) {
        if hypot(point.x - start.x, point.y - start.y) > 10 { isTap = false }
    }
    mutating func cancel() { isTap = false }
}
