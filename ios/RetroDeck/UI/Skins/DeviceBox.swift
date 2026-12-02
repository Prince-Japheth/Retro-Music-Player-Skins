import SwiftUI
import UIKit

private func windowSafeAreaInsets() -> UIEdgeInsets {
    for scene in UIApplication.shared.connectedScenes {
        if let ws = scene as? UIWindowScene {
            if let win = ws.windows.first(where: { $0.isKeyWindow }) ?? ws.windows.first {
                return win.safeAreaInsets
            }
        }
    }
    return .zero
}

/// Pixel-space layout scope for a full-screen device.
struct DeviceScope {
    let w: CGFloat
    let h: CGFloat
    let safeTop: CGFloat
    let safeBottom: CGFloat
    let safeLeft: CGFloat
    let safeRight: CGFloat

    var portrait: Bool { h >= w }

    func dp(_ v: CGFloat) -> CGFloat { v * rdDisplayScale }
}

extension View {
    /// Place a child exactly over `r` (physical px) with optional center rotation in degrees.
    func at(_ r: CGRect, rotate degrees: Double = 0) -> some View {
        let s = rdDisplayScale
        return self
            .frame(width: max(0, r.width / s), height: max(0, r.height / s))
            .rotationEffect(.degrees(degrees))
            .position(x: r.midX / s, y: r.midY / s)
    }
}

/// Fills the whole window; `content` places drawn layers and controls in physical pixel coordinates.
struct DeviceBox<Content: View>: View {
    let content: (DeviceScope) -> Content

    init(@ViewBuilder content: @escaping (DeviceScope) -> Content) {
        self.content = content
    }

    var body: some View {
        GeometryReader { geo in
            let s = rdDisplayScale
            let winInsets = windowSafeAreaInsets()
            let top = geo.safeAreaInsets.top > 0 ? geo.safeAreaInsets.top : winInsets.top
            let bottom = geo.safeAreaInsets.bottom > 0 ? geo.safeAreaInsets.bottom : winInsets.bottom
            let left = geo.safeAreaInsets.leading > 0 ? geo.safeAreaInsets.leading : winInsets.left
            let right = geo.safeAreaInsets.trailing > 0 ? geo.safeAreaInsets.trailing : winInsets.right
            let scope = DeviceScope(
                w: geo.size.width * s,
                h: geo.size.height * s,
                safeTop: top * s,
                safeBottom: bottom * s,
                safeLeft: left * s,
                safeRight: right * s
            )
            ZStack(alignment: .topLeading) {
                Color.clear
                content(scope)
            }
            .frame(width: geo.size.width, height: geo.size.height, alignment: .topLeading)
        }
        .ignoresSafeArea()
    }
}

/// Full-screen tap catcher under the controls: a tap that lands on the album art flips
/// between the device-styled cover and the original image.
struct ArtTapZone: View {
    let env: SkinEnv
    let scope: DeviceScope
    let rect: () -> CGRect?

    var body: some View {
        Color.clear
            .contentShape(Rectangle())
            .at(CGRect(x: 0, y: 0, width: scope.w, height: scope.h))
            .gesture(
                DragGesture(minimumDistance: 0)
                    .onEnded { value in
                        let s = rdDisplayScale
                        let p = CGPoint(x: value.location.x * s, y: value.location.y * s)
                        if let r = rect(), r.contains(p) {
                            env.actions.toggleRawArt()
                        }
                    }
            )
            .onAppear { env.onArtAnchor(rect()) }
            .onChange(of: env.np.trackSerial) { _, _ in env.onArtAnchor(rect()) }
            .onChange(of: env.form) { _, _ in env.onArtAnchor(rect()) }
    }
}

/// Tells the host where this device's theme-menu control is (first-visit tips point at it).
struct MenuAnchor: View {
    let env: SkinEnv
    let rect: CGRect

    var body: some View {
        Color.clear
            .frame(width: 0, height: 0)
            .onAppear { env.onMenuAnchor(rect) }
            .onChange(of: rect) { _, newRect in env.onMenuAnchor(newRect) }
    }
}

