import SwiftUI

private struct PodFinish {
    let face: RDColor
    let wheel: RDColor
    let ring: RDColor
    let label: RDColor
    let centerTop: RDColor
    let centerBottom: RDColor
    let centerEdge: RDColor
    let dark: Bool
    let isBrushedSilver: Bool
}

private let podVariants = [
    Variant(name: "White", swatch: RDColor(0xFFF3F3F4)),
    Variant(name: "Black", swatch: RDColor(0xFF1B1B1E)),
    Variant(name: "Silver", swatch: RDColor(0xFFBFC3C8)),
]

private let podFinishes = [
    PodFinish(face: RDColor(0xFFF5F5F6), wheel: RDColor(0xFFF1F1F2), ring: RDColor(0xFFD2D4D7), label: RDColor(0xFF9CA1A7), centerTop: .white, centerBottom: RDColor(0xFFE9EAEC), centerEdge: RDColor(0xFFCDD0D3), dark: false, isBrushedSilver: false),
    PodFinish(face: RDColor(0xFF17171A), wheel: RDColor(0xFF2E2E33), ring: RDColor(0xFF1A1A1D), label: RDColor(0xFF8B8E95), centerTop: RDColor(0xFF34343A), centerBottom: RDColor(0xFF222226), centerEdge: RDColor(0xFF45454C), dark: true, isBrushedSilver: false),
    PodFinish(face: RDColor(0xFFC3C7CC), wheel: RDColor(0xFFF1F1F2), ring: RDColor(0xFFD2D4D7), label: RDColor(0xFF9CA1A7), centerTop: .white, centerBottom: RDColor(0xFFE9EAEC), centerEdge: RDColor(0xFFCDD0D3), dark: false, isBrushedSilver: true),
]

private func podFinish(_ variant: Int, custom: RDColor?) -> PodFinish {
    guard let custom else {
        let n = podFinishes.count
        return podFinishes[((variant % n) + n) % n]
    }
    let base = custom.brightness() < 0.4 ? podFinishes[1] : podFinishes[0]
    return PodFinish(face: custom, wheel: base.wheel, ring: base.ring, label: base.label, centerTop: base.centerTop, centerBottom: base.centerBottom, centerEdge: base.centerEdge, dark: base.dark, isBrushedSilver: false)
}

private enum PodPanel {
    static let scrub = 0
    static let shuffle = 1
    static let repeatMode = 2
}

private struct PodLayout {
    let screen: CGRect
    let wheel: CGRect
    let u: CGFloat
}

private func podLayout(_ s: DeviceScope, form: Form) -> PodLayout {
    let w = s.w
    let h = s.h
    if case .landscape = form {
        let sh = h * 0.72
        let sw = sh * 4.0 / 3.0
        let left = max(s.safeLeft, 0) + w * 0.05
        let screen = CGRect(x: left, y: (h - sh) / 2, width: sw, height: sh)
        let restL = screen.maxX
        let d = min(h * 0.82, (w - s.safeRight - restL) * 0.86)
        let c = CGPoint(x: (restL + w - s.safeRight) / 2, y: h / 2)
        return PodLayout(screen: screen, wheel: CGRect(center: c, radius: d / 2), u: h)
    }
    let tabletopTop: CGFloat?
    let tabletopBottom: CGFloat?
    if case .tabletop(let ht, let hb) = form { tabletopTop = ht; tabletopBottom = hb } else { tabletopTop = nil; tabletopBottom = nil }

    let top = max(s.safeTop, 0) + w * 0.08
    var sw = w * 0.84
    var sh = sw * 0.75
    if let ht = tabletopTop, top + sh > ht - w * 0.05 {
        sh = ht - w * 0.05 - top
        sw = sh * 4.0 / 3.0
    }
    let screen = CGRect(x: w / 2 - sw / 2, y: top, width: sw, height: sh)
    let restTop = tabletopBottom ?? screen.maxY
    let avail = h - restTop - s.safeBottom
    let d = min(w * 0.80, avail * 0.84)
    return PodLayout(screen: screen, wheel: CGRect(center: CGPoint(x: w / 2, y: restTop + avail / 2), radius: d / 2), u: w)
}

let ClickPodSkin = Skin(
    id: "clickpod",
    name: "ClickPod",
    inspiredBy: "Click-wheel MP3 player",
    era: "2000s",
    variants: podVariants,
    device: { env in AnyView(ClickPodDevice(env: env)) },
    tips: [
        "Tap ⏮ ⏭ to skip, ▶❚❚ to play / pause. MENU opens themes.",
        "Drag your thumb around the wheel to scrub through the song.",
        "Press the center button for Shuffle, again for Repeat, then turn the wheel to change it.",
        "Tap the cover to show it full screen.",
    ],
    tipLook: TipLooks.ClickPod
)

private struct ClickPodDevice: View {
    let env: SkinEnv

    @ObservedObject private var battery = BatteryMonitor.shared
    @State private var panel = PodPanel.scrub
    @State private var touched: Int = 0

    var body: some View {
        let np = env.np
        let fin = podFinish(env.variant, custom: env.custom)
        let art = np.art?.cgImage
        let batt = battery.state

        DeviceBox { s in
            let L = podLayout(s, form: env.form)

            PixelCanvas { scope in
                let face = rrect(CGRect(origin: .zero, size: scope.size), 0)
                scope.plastic(face, base: fin.face, light: fin.dark ? 0.08 : 0.05, grain: 0.12, gloss: fin.dark ? 0.16 : 0.5)
                if fin.isBrushedSilver {
                    scope.drawPath(face, brush: Textures.brushedBrush, alpha: 0.45, blend: .overlay)
                }
                let mask = rrect(L.screen.inflate(L.u * 0.025), L.u * 0.02)
                scope.drawPath(mask, color: RDColor(0xFF0B0B0D))
                scope.innerShadow(mask, color: RDColor.black.copy(alpha: 0.6), blur: 4, dy: 2)
            }
            .at(CGRect(x: 0, y: 0, width: s.w, height: s.h))
            .allowsHitTesting(false)

            AnimatedPixelCanvas(np: np, needPos: true, needFrame: true) { scope, pos, timeMs, _ in
                scope.clipRect {
                    drawPodLcd(scope, np: np, pos: pos, art: art, timeMs: timeMs, battery: batt, panel: panel, fullArt: env.rawArt)
                }
                scope.glassGlare(rrect(CGRect(origin: .zero, size: scope.size), 0), strength: 1.1)
            }
            .at(L.screen)
            .allowsHitTesting(false)

            ArtTapZone(env: env, scope: s) {
                if env.rawArt { return L.screen }
                let u = L.screen.width / 320.0
                return CGRect(x: L.screen.minX + 12 * u, y: L.screen.minY + 32 * u, width: 120 * u, height: 120 * u)
            }

            let menuAnchorRect = CGRect(x: L.wheel.midX - L.wheel.width * 0.14, y: L.wheel.minY, width: L.wheel.width * 0.28, height: L.wheel.height * 0.2)
            MenuAnchor(env: env, rect: menuAnchorRect)

            ClickWheel(
                env: env,
                fin: fin,
                panel: panel,
                onCenter: {
                    panel = (panel + 1) % 3
                    touched += 1
                },
                onTouched: { touched += 1 }
            )
            .at(L.wheel)
        }
        .task(id: "\(panel)_\(touched)") {
            if panel != PodPanel.scrub {
                try? await Task.sleep(nanoseconds: 5_000_000_000)
                if !Task.isCancelled { panel = PodPanel.scrub }
            }
        }
    }
}

private struct ClickWheel: View {
    let env: SkinEnv
    let fin: PodFinish
    let panel: Int
    let onCenter: () -> Void
    let onTouched: () -> Void

    @State private var pressedZone = -1
    @State private var pressToken = 0
    @State private var pressStart = Date.distantPast
    @State private var startZone = -1
    @State private var lastAngle: CGFloat? = nil
    @State private var acc: CGFloat = 0
    @State private var scrolled = false

    var body: some View {
        GeometryReader { geo in
            PixelCanvas { scope in
                drawWheel(scope, fin: fin, pressedZone: pressedZone)
            }
            .contentShape(Circle())
            .gesture(
                DragGesture(minimumDistance: 0)
                    .onChanged { value in
                        let c = CGPoint(x: geo.size.width / 2, y: geo.size.height / 2)
                        let r = geo.size.width / 2
                        func angleOf(_ p: CGPoint) -> CGFloat {
                            atan2(p.y - c.y, p.x - c.x) * 180 / .pi
                        }
                        func zoneOf(_ p: CGPoint) -> Int {
                            if hypot(p.x - c.x, p.y - c.y) < r * 0.36 { return 4 }
                            let a = (angleOf(p).truncatingRemainder(dividingBy: 360) + 360).truncatingRemainder(dividingBy: 360)
                            if a >= 225 && a < 315 { return 0 }
                            if a >= 315 || a < 45 { return 1 }
                            if a >= 45 && a < 135 { return 2 }
                            return 3
                        }

                        if lastAngle == nil {
                            let z = zoneOf(value.location)
                            startZone = z
                            pressedZone = z
                            pressToken += 1
                            pressStart = Date()
                            lastAngle = angleOf(value.location)
                            acc = 0
                            scrolled = false
                            Haptics.clickDown()
                            return
                        }

                        if hypot(value.location.x - c.x, value.location.y - c.y) > r * 0.36 {
                            let a = angleOf(value.location)
                            var d = a - (lastAngle ?? a)
                            if d > 180 { d -= 360 }
                            if d < -180 { d += 360 }
                            lastAngle = a
                            acc += d
                            if abs(acc) > 6 { scrolled = true }
                            let step: CGFloat = panel == PodPanel.scrub ? 24 : 40
                            while acc >= step { acc -= step; detent(1) }
                            while acc <= -step { acc += step; detent(-1) }
                            if scrolled { pressedZone = -1 }
                        }
                    }
                    .onEnded { _ in
                        Haptics.clickUp()
                        if !scrolled {
                            switch startZone {
                            case 0: env.actions.openMenu()
                            case 1: env.actions.next()
                            case 2: env.actions.playPause()
                            case 3: env.actions.previous()
                            case 4: onCenter()
                            default: break
                            }
                        }
                        // keep a quick tap's pressed shading visible for a moment (a scroll already cleared it)
                        if scrolled { pressedZone = -1 } else {
                            PressVisual.release(startedAt: pressStart, token: pressToken, currentToken: { pressToken }) { pressedZone = -1 }
                        }
                        startZone = -1
                        lastAngle = nil
                        acc = 0
                        scrolled = false
                    }
            )
        }
    }

    private func detent(_ dir: Int) {
        Haptics.tick()
        onTouched()
        switch panel {
        case PodPanel.shuffle:
            if (dir > 0) != env.np.shuffle { env.actions.toggleShuffle() }
        case PodPanel.repeatMode:
            if dir > 0 { env.actions.cycleRepeat() } else { env.actions.cycleRepeat(); env.actions.cycleRepeat() }
        default:
            env.actions.seekBy(Int64(dir) * 5_000)
        }
    }
}

private func drawWheel(_ scope: DrawScope, fin: PodFinish, pressedZone: Int) {
    let c = scope.center
    let r = scope.size.minDimension / 2 * 0.97
    scope.dropShadow(circlePath(c, r), color: RDColor.black.copy(alpha: fin.dark ? 0.5 : 0.22), blur: r * 0.07, dy: r * 0.03)
    scope.drawCircle(.radialGradient([fin.wheel, fin.wheel, fin.ring], center: c, radius: r), radius: r, center: c)
    if (0...3).contains(pressedZone) {
        let start: CGFloat = switch pressedZone {
        case 0: 225
        case 1: -45
        case 2: 45
        default: 135
        }
        scope.drawArc(RDColor.black.copy(alpha: 0.06), startAngle: start, sweepAngle: 90, useCenter: true, topLeft: c - CGPoint(x: r, y: r), size: CGSize(width: r * 2, height: r * 2))
    }
    scope.drawCircle(RDColor.white.copy(alpha: fin.dark ? 0.08 : 0.5), radius: r - 2, center: c, style: .stroke(width: 2))

    let g = r * 0.075
    scope.text("MENU", c.x, c.y - r * 0.74, r * 0.09, fin.label, Faces.sansBold, .center, spacing: 0.06)
    skipGlyph(scope, at: CGPoint(x: c.x + r * 0.76, y: c.y), g: g, color: fin.label, forward: true)
    skipGlyph(scope, at: CGPoint(x: c.x - r * 0.76, y: c.y), g: g, color: fin.label, forward: false)
    let by = c.y + r * 0.76
    var playTri = Path()
    playTri.move(to: CGPoint(x: c.x - g * 1.9, y: by - g))
    playTri.addLine(to: CGPoint(x: c.x - g * 0.4, y: by))
    playTri.addLine(to: CGPoint(x: c.x - g * 1.9, y: by + g))
    playTri.closeSubpath()
    scope.drawPath(playTri, color: fin.label)
    scope.drawRect(fin.label, topLeft: CGPoint(x: c.x + g * 0.1, y: by - g), size: CGSize(width: g * 0.45, height: g * 2))
    scope.drawRect(fin.label, topLeft: CGPoint(x: c.x + g * 0.95, y: by - g), size: CGSize(width: g * 0.45, height: g * 2))

    let cr = r * 0.36
    let pressed = pressedZone == 4
    if !pressed {
        scope.dropShadow(circlePath(c, cr), color: RDColor.black.copy(alpha: fin.dark ? 0.6 : 0.25), blur: cr * 0.12, dy: cr * 0.06)
    }
    scope.drawCircle(.verticalGradient([fin.centerTop, fin.centerBottom], startY: c.y - cr, endY: c.y + cr), radius: cr, center: c)
    if pressed { scope.drawCircle(RDColor.black.copy(alpha: 0.06), radius: cr, center: c) }
    scope.drawCircle(fin.centerEdge, radius: cr, center: c, style: .stroke(width: r * 0.008 + 1))
}

private func skipGlyph(_ scope: DrawScope, at: CGPoint, g: CGFloat, color: RDColor, forward: Bool) {
    let dir: CGFloat = forward ? 1 : -1
    func tri(_ x0: CGFloat) -> Path {
        var p = Path()
        p.move(to: CGPoint(x: at.x + dir * x0, y: at.y - g))
        p.addLine(to: CGPoint(x: at.x + dir * (x0 + g * 1.3), y: at.y))
        p.addLine(to: CGPoint(x: at.x + dir * x0, y: at.y + g))
        p.closeSubpath()
        return p
    }
    scope.drawPath(tri(-g * 1.6), color: color)
    scope.drawPath(tri(-g * 0.3), color: color)
    scope.drawRect(color, topLeft: CGPoint(x: forward ? at.x + g * 1.0 : at.x - g * 1.35, y: at.y - g), size: CGSize(width: g * 0.35, height: g * 2))
}

// MARK: - 320x240 LCD

private let podBlue = RDColor(0xFF2E7BD6)

private func drawPodLcd(_ scope: DrawScope, np: NowPlaying, pos: Int64, art: CGImage?, timeMs: Int64, battery: Battery, panel: Int = PodPanel.scrub, fullArt: Bool = false) {
    if fullArt, let art {
        scope.drawRect(.black)
        let side = scope.size.height
        scope.drawArt(art, CGRect(x: (scope.size.width - side) / 2, y: 0, width: side, height: side), seed: np.album)
        let u0 = scope.size.width / 320.0
        scope.drawRect(
            .verticalGradient([.transparent, RDColor.black.copy(alpha: 0.75)], startY: scope.size.height * 0.7, endY: scope.size.height),
            topLeft: CGPoint(x: 0, y: scope.size.height * 0.7),
            size: CGSize(width: scope.size.width, height: scope.size.height * 0.3)
        )
        scope.text(np.title, 12 * u0, scope.size.height - 26 * u0, 14 * u0, .white, Faces.sansBold, maxWidth: scope.size.width - 24 * u0)
        scope.text(np.artist, 12 * u0, scope.size.height - 10 * u0, 11 * u0, RDColor.white.copy(alpha: 0.8), Faces.sans, maxWidth: scope.size.width - 24 * u0)
        return
    }

    let u = scope.size.width / 320.0
    let ink = RDColor(0xFF1A1D22)
    scope.drawRect(.verticalGradient([.white, RDColor(0xFFEFF1F4)], startY: 0, endY: scope.size.height))

    scope.drawRect(.verticalGradient([RDColor(0xFFF6F8FA), RDColor(0xFFD5DBE1), RDColor(0xFFBFC7CF)], startY: 0, endY: 20 * u), size: CGSize(width: scope.size.width, height: 20 * u))
    scope.drawLine(RDColor(0xFF8E979F), start: CGPoint(x: 0, y: 20 * u), end: CGPoint(x: scope.size.width, y: 20 * u), strokeWidth: u)
    scope.text("Now Playing", scope.size.width / 2, 14.5 * u, 11.5 * u, ink, Faces.sansBold, .center)

    if np.isPlaying {
        var p = Path()
        p.move(to: CGPoint(x: 8 * u, y: 5 * u))
        p.addLine(to: CGPoint(x: 16 * u, y: 10 * u))
        p.addLine(to: CGPoint(x: 8 * u, y: 15 * u))
        p.closeSubpath()
        scope.drawPath(p, color: podBlue)
    } else {
        scope.drawRect(podBlue, topLeft: CGPoint(x: 8 * u, y: 5 * u), size: CGSize(width: 3 * u, height: 10 * u))
        scope.drawRect(podBlue, topLeft: CGPoint(x: 13 * u, y: 5 * u), size: CGSize(width: 3 * u, height: 10 * u))
    }

    var ix = 30 * u
    if np.shuffle { scope.shuffleIcon(CGPoint(x: ix, y: 10 * u), 12 * u, podBlue); ix += 18 * u }
    if np.repeatMode != .off { scope.repeatIcon(CGPoint(x: ix, y: 10 * u), 12 * u, podBlue, one: np.repeatMode == .one) }

    scope.batteryGauge(CGRect(x: 286 * u, y: 5 * u, width: 24 * u, height: 10 * u), battery, RDColor(0xFF5B636B))

    let ar = CGRect(x: 12 * u, y: 32 * u, width: 120 * u, height: 120 * u)
    let seed = np.album.isEmpty ? np.title : np.album
    scope.drawArt(art, ar, seed: seed)
    scope.clipRect(ar.minX, ar.maxY + 2 * u, ar.maxX, scope.size.height) {
        scope.translate(0, ar.maxY * 2 + 2 * u) {
            scope.scale(1, -1, pivot: .zero) {
                scope.drawArt(art, ar, seed: seed)
            }
        }
        scope.drawRect(.verticalGradient([RDColor.white.copy(alpha: 0.6), .white], startY: ar.maxY, endY: ar.maxY + 60 * u), topLeft: CGPoint(x: ar.minX, y: ar.maxY), size: CGSize(width: ar.width, height: scope.size.height))
    }

    let tx = 146 * u
    let maxW = scope.size.width - tx - 8 * u
    scope.text("\(max(1, np.trackSerial % 20)) of 20", tx, 42 * u, 10 * u, RDColor(0xFF7A828A), Faces.sans)
    let tw = measureText(np.title, sizePx: 15 * u, face: Faces.sansBold)
    let off = marquee(timeMs: timeMs, textW: tw, boxW: maxW, pxPerSec: 26 * u)
    scope.clipRect(tx, 46 * u, tx + maxW, 70 * u) {
        scope.text(np.title.isEmpty ? "Not Playing" : np.title, tx - off, 64 * u, 15 * u, ink, Faces.sansBold)
        if off > 0 { scope.text(np.title, tx - off + tw + maxW * 0.35, 64 * u, 15 * u, ink, Faces.sansBold) }
    }
    scope.text(np.artist, tx, 84 * u, 13 * u, ink, Faces.sans, maxWidth: maxW)
    scope.text(np.album, tx, 102 * u, 12 * u, RDColor(0xFF6A727A), Faces.sans, maxWidth: maxW)

    let py = 132 * u
    switch panel {
    case PodPanel.shuffle:
        segmentPanel(scope, title: "Shuffle", options: ["Off", "Songs"], selected: np.shuffle ? 1 : 0, x: tx, y: py, w: maxW, u: u, ink: ink)
    case PodPanel.repeatMode:
        segmentPanel(scope, title: "Repeat", options: ["Off", "All", "One"], selected: np.repeatMode.ordinal, x: tx, y: py, w: maxW, u: u, ink: ink)
    default:
        let bw = maxW
        let p = np.durationMs > 0 ? min(max(0, CGFloat(pos) / CGFloat(np.durationMs)), 1) : 0
        scope.drawRect(RDColor(0xFFBFC6CD), topLeft: CGPoint(x: tx, y: py), size: CGSize(width: bw, height: 8 * u))
        scope.drawRect(.verticalGradient([RDColor(0xFF9CCBF5), RDColor(0xFF3D8BDB), RDColor(0xFF2569B5)], startY: py, endY: py + 8 * u), topLeft: CGPoint(x: tx, y: py), size: CGSize(width: bw * p, height: 8 * u))
        scope.drawRect(RDColor(0xFF7C858E), topLeft: CGPoint(x: tx, y: py), size: CGSize(width: bw, height: 8 * u), style: .stroke(width: u))
        let dx = tx + bw * p
        var diamond = Path()
        diamond.move(to: CGPoint(x: dx, y: py - 3 * u))
        diamond.addLine(to: CGPoint(x: dx + 6 * u, y: py + 4 * u))
        diamond.addLine(to: CGPoint(x: dx, y: py + 11 * u))
        diamond.addLine(to: CGPoint(x: dx - 6 * u, y: py + 4 * u))
        diamond.closeSubpath()
        scope.drawPath(diamond, color: RDColor(0xFF1E4F8A))
        scope.text(formatTime(pos), tx, py + 24 * u, 11 * u, ink, Faces.sansBold)
        scope.text("-" + formatTime(np.durationMs - pos), tx + bw, py + 24 * u, 11 * u, ink, Faces.sansBold, .right)
        scope.text("Press center for Shuffle · Repeat", tx, 226 * u, 9 * u, RDColor(0xFF9AA2AA), Faces.sans, maxWidth: maxW)
    }
    scope.drawRect(.radialGradient([.transparent, RDColor(0x14000000)], center: scope.center, radius: scope.size.maxDimension * 0.7))
}

private func segmentPanel(_ scope: DrawScope, title: String, options: [String], selected: Int, x: CGFloat, y: CGFloat, w: FloatLiteralType, u: CGFloat, ink: RDColor) {
    let wf = CGFloat(w)
    scope.text(title, x, y + 2 * u, 12 * u, ink, Faces.sansBold)
    let top = y + 8 * u
    let h = 20 * u
    let sw = wf / CGFloat(options.count)
    scope.drawRect(RDColor(0xFF8E979F), topLeft: CGPoint(x: x, y: top), size: CGSize(width: wf, height: h), style: .stroke(width: u))
    for (i, o) in options.enumerated() {
        let l = x + CGFloat(i) * sw
        if i == selected {
            scope.drawRect(.verticalGradient([RDColor(0xFF9CCBF5), RDColor(0xFF3D8BDB), RDColor(0xFF2569B5)], startY: top, endY: top + h), topLeft: CGPoint(x: l, y: top), size: CGSize(width: sw, height: h))
        }
        if i > 0 {
            scope.drawLine(RDColor(0xFF8E979F), start: CGPoint(x: l, y: top), end: CGPoint(x: l, y: top + h), strokeWidth: u)
        }
        scope.text(o, l + sw / 2, top + h * 0.7, 11 * u, i == selected ? .white : ink, Faces.sansBold, .center)
    }
    scope.text("Turn the wheel to change", x, top + h + 16 * u, 9 * u, RDColor(0xFF7A828A), Faces.sans)
}


// ------------------------------------------------------------------ widget: horizontal mini player

let clickPodWidget = SkinWidget(layout: { w, h in
    let pad = h * 0.1
    let sh = h - pad * 2
    let sw = min(sh * 4 / 3, w * 0.58)
    let screen = CGRect(x: pad, y: (h - sw * 0.75) / 2, width: sw, height: sw * 0.75)
    let d = min(h * 0.84, w - screen.maxX - pad * 2)
    let wc = CGPoint(x: (screen.maxX + w) / 2, y: h / 2)
    let r = d / 2
    return WidgetGeometry(screen: screen, buttons: [
        CGRect(x: wc.x - r, y: wc.y - r * 0.35, width: r * 0.62, height: r * 0.7),
        CGRect(x: wc.x - r * 0.38, y: wc.y - r * 0.38, width: r * 0.76, height: r * 1.38),
        CGRect(x: wc.x + r * 0.38, y: wc.y - r * 0.35, width: r * 0.62, height: r * 0.7),
    ])
}) { s, f in
    let fin = podFinish(f.variant, custom: f.custom)
    let size = s.size
    let shell = beginShell(s, fin.face.darken(0.12))
    s.plastic(shell, base: fin.face, light: 0.05, grain: 0.12, gloss: fin.dark ? 0.16 : 0.5)
    s.drawPath(shell, brush: .linearGradient([.white, RDColor(0xFF9AA0A6), .white, RDColor(0xFF7E848B)], start: .zero, end: CGPoint(x: size.width, y: size.height)), style: .stroke(width: size.height * 0.02))
    let sc = f.geo.screen
    // the screen sits close to the widget's left corners, so its left corners follow the plate's curve
    let left = (tl: true, tr: false, br: false, bl: true)
    s.drawPath(concentricRect(sc.inflate(size.height * 0.03), in: size, corners: left, other: 4), color: RDColor(0xFF0B0B0D))
    let glass = concentricRect(sc, in: size, corners: left, other: 0)
    s.clipPath(glass) {
        s.translate(sc.minX, sc.minY) {
            s.drawIntoLcd(sc.size) { drawPodLcd(s, np: f.np, pos: f.np.livePosition(), art: f.np.art?.cgImage, timeMs: f.timeMs, battery: f.battery) }
        }
    }
    s.glassGlare(glass, strength: 1)
    let b = f.geo.buttons
    let d = b[2].maxX - b[0].minX
    let wc = CGPoint(x: (b[0].minX + b[2].maxX) / 2, y: b[0].midY)
    s.translate(wc.x - d / 2, wc.y - d / 2) { s.drawIntoLcd(CGSize(width: d, height: d)) { drawWheel(s, fin: fin, pressedZone: -1) } }
}
