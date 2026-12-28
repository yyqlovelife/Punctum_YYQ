import Photos
import SwiftUI
import UIKit

/// The pager moves the page, while zoom only transforms the photo inside it.
@MainActor
final class DetailPagePosition: ObservableObject {
    @Published var offset: CGFloat?
}

struct DetailHighlightPresentation {
    let position: DetailPagePosition
    let enabled: Bool
    let selected: Bool
    let previous: PHAsset?
    let next: PHAsset?

    func amount(at offset: CGFloat, neighborIsHDR: @autoclosure () -> Bool) -> CGFloat {
        guard enabled, abs(offset) < 0.999 else { return 0 }
        if abs(offset) <= 0.001 { return selected ? 1 : 0 }
        // Between two HDR frames neither image should fade down to SDR.
        return neighborIsHDR() ? 1 : PhotoHDR.visibility(offset: offset)
    }
}

/// A separate dynamic-range surface keeps the SDR still underneath. The same
/// zoom/pan transform applies to both. No EDR setting is applied to the window.
struct DetailHighlightLayer: View {
    @ObservedObject var still: DetailStill
    let presentation: DetailHighlightPresentation

    var body: some View {
        if let image = still.highlights {
            HighlightImage(image: image, presentation: presentation, position: presentation.position)
        }
    }
}

private struct HighlightImage: UIViewRepresentable {
    let image: UIImage
    let presentation: DetailHighlightPresentation
    @ObservedObject var position: DetailPagePosition
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    func makeUIView(context: Context) -> Surface {
        let view = Surface()
        view.alpha = 0
        view.contentMode = .scaleAspectFit
        view.preferredImageDynamicRange = .high
        view.isUserInteractionEnabled = false
        view.setContentCompressionResistancePriority(.defaultLow, for: .horizontal)
        view.setContentCompressionResistancePriority(.defaultLow, for: .vertical)
        return view
    }

    func updateUIView(_ view: Surface, context: Context) {
        if view.image !== image {
            view.reset()
            view.image = image
        }
        let offset = position.offset ?? (presentation.selected ? 0 : 1)
        let dragging = abs(offset) > 0.001 && abs(offset) < 0.999
        let neighbor = offset < 0 ? presentation.next : presentation.previous
        let amount = presentation.amount(at: offset, neighborIsHDR: DetailStill.hasHighlights(neighbor))
        view.setAmount(amount, interactive: (dragging && presentation.enabled) || reduceMotion)
    }

    static func dismantleUIView(_ uiView: Surface, coordinator: ()) { uiView.reset() }

    final class Surface: UIImageView {
        private var target: CGFloat = 0

        func reset() {
            layer.removeAllAnimations()
            target = 0
            alpha = 0
            image = nil
        }

        func setAmount(_ value: CGFloat, interactive: Bool) {
            guard value != target else { return }
            let increasing = value > target
            let entering = target == 0 && increasing
            target = value
            if interactive {
                layer.removeAllAnimations()
                alpha = value
            } else {
                UIView.animate(withDuration: increasing ? 0.28 : 0.15, delay: entering ? 0.048 : 0,
                               options: [.beginFromCurrentState, .allowUserInteraction, .curveEaseInOut]) {
                    self.alpha = value
                }
            }
        }
    }
}
