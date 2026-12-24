import UIKit
import SwiftUI
import ComposeApp

struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

struct ContentView: View {
    var body: some View {
        ComposeView()
            .overlay(ScreenReporterView())
            .ignoresSafeArea()
            .statusBarHidden() // The clock and the battery would lie over the crowns in the corners
    }
}

private struct ScreenReporterView: UIViewRepresentable {
    func makeUIView(context: Context) -> ScreenReporter { ScreenReporter() }

    func updateUIView(_ uiView: ScreenReporter, context: Context) {}
}

/// Tells the shared code where a half-open iPhone folds, and where its camera is. Lies over the app without showing anything
/// or taking touches.
private final class ScreenReporter: UIView {
    override init(frame: CGRect) {
        super.init(frame: frame)
        isUserInteractionEnabled = false
        isAccessibilityElement = false
    }

    required init?(coder: NSCoder) {
        fatalError("Only made in code")
    }

    /// iOS calls this again whenever the regions it asks for change.
    override func layoutSubviews() {
        super.layoutSubviews()
        guard #available(iOS 27.1, *) else { return }
        reportFold()
        reportCamera()
    }

    @available(iOS 27.1, *)
    private func reportFold() {
        // A fold that runs across the screen. In a book it runs from top to bottom, which needs no other layout.
        let fold = reservedRegions(kind: .division).first { $0.isActive && $0.frame.width > $0.frame.height }
        if let fold {
            // Without the margins, because the screens keep their own distance
            let frame = fold.frame.inset(by: fold.margins)
            Fold_iosKt.reportFold(top: frame.minY, bottom: frame.maxY)
        } else {
            Fold_iosKt.reportNoFold()
        }
    }

    /// Only a camera that the safe area leaves out, as on a closed iPhone Duo without the status bar.
    @available(iOS 27.1, *)
    private func reportCamera() {
        let safeArea = bounds.inset(by: window?.safeAreaInsets ?? .zero)
        let cameras = reservedRegions(kind: .occlusion)
            .filter { $0.isActive }
            .map { $0.frame.inset(by: $0.margins) }
            .filter { $0.intersects(safeArea) }
        let top = cameras.filter { $0.midY < bounds.midY }.map(\.maxY).max() ?? 0
        let bottom = cameras.filter { $0.midY >= bounds.midY }.map { bounds.maxY - $0.minY }.max() ?? 0
        Camera_iosKt.reportCamera(top: top, bottom: bottom)
    }
}
