import SwiftUI

private let wtVariants = [
    Variant(name: "Cobalt", swatch: RDColor(0xFF2F5CA8)),
    Variant(name: "Crimson", swatch: RDColor(0xFFA8302F)),
    Variant(name: "Silver", swatch: RDColor(0xFFB4B9C1)),
    Variant(name: "Gold", swatch: RDColor(0xFFB8913F)),
]

private let chrome = RDColor(0xFFDDE1E6)
private let orange = RDColor(0xFFFF7A1A)

private struct WtLayout {
    let door: CGRect
    let tape: CGRect
    let logo: CGPoint
    let counter: CGRect
    let keys: [CGRect]
    let wheel: CGRect
    let jack: CGPoint
    let u: CGFloat
    let screws: [CGPoint]
    let landscape: Bool
    let open: CGRect
    let shuffle: CGRect
    let repeatMode: CGRect
}

private func wtLayout(_ s: DeviceScope, form: Form) -> WtLayout {
    let w = s.w
    let h = s.h
    if case .landscape = form {
        let th = h * 0.6
        let tw = th * 1.58
        let left = max(s.safeLeft, 0) + w * 0.06
        let tape = CGRect(x: left + th * 0.08, y: h * 0.26, width: tw, height: th)
        let door = tape.inflate(th * 0.07)
        let kx = door.maxX + w * 0.05
        let kw = w - s.safeRight - w * 0.12 - kx
        let kh = h * 0.13
        let keys = (0..<4).map { i in CGRect(x: kx, y: h * 0.08 + CGFloat(i) * (kh + h * 0.03), width: kw, height: kh) }
        let sw = (kw - w * 0.02) / 2
        let shuffle = CGRect(x: kx, y: h * 0.73, width: sw, height: h * 0.09)
        let rep = CGRect(x: kx + sw + w * 0.02, y: h * 0.73, width: sw, height: h * 0.09)
        let wheel = CGRect(x: w - s.safeRight - w * 0.08, y: h * 0.2, width: w * 0.06, height: h * 0.6)
        let counter = CGRect(x: door.maxX - h * 0.24, y: h * 0.06, width: h * 0.24, height: h * 0.09)
        return WtLayout(
            door: door, tape: tape, logo: CGPoint(x: door.minX, y: h * 0.12), counter: counter, keys: keys, wheel: wheel,
            jack: CGPoint(x: door.midX, y: h * 0.96), u: h,
            screws: [CGPoint(x: w * 0.02, y: h * 0.05), CGPoint(x: w * 0.02, y: h * 0.95)],
            landscape: true,
            open: CGRect(x: kx + kw * 0.25, y: h * 0.855, width: kw * 0.5, height: h * 0.12),
            shuffle: shuffle,
            repeatMode: rep
        )
    }

    let tabletopTop: CGFloat?
    let tabletopBottom: CGFloat?
    if case .tabletop(let ht, let hb) = form { tabletopTop = ht; tabletopBottom = hb } else { tabletopTop = nil; tabletopBottom = nil }

    let top = max(s.safeTop, 0) + w * 0.26
    var tw = w * 0.80
    var th = tw / 1.58
    if let ht = tabletopTop, top + th * 1.2 > ht {
        th = (ht - top) / 1.2
        tw = th * 1.58
    }
    let tape = CGRect(x: w / 2 - tw / 2, y: top, width: tw, height: th)
    let door = tape.inflate(tw * 0.045)
    let rowTop = door.maxY + w * 0.06
    let keysTop = tabletopBottom.map { $0 + w * 0.1 } ?? (door.maxY + (h - door.maxY) * 0.36)
    let kh = min(w * 0.36, (h - keysTop) * 0.42)
    let gap = w * 0.025
    let kw = (w * 0.80 - gap * 3) / 4
    let keys = (0..<4).map { i in CGRect(x: w * 0.08 + CGFloat(i) * (kw + gap), y: keysTop, width: kw, height: kh) }
    let wheelH = max(w * 0.2, min(kh * 0.95, keysTop - rowTop - w * 0.04))
    let wheel = CGRect(x: w * 0.88, y: rowTop, width: w * 0.09, height: wheelH)
    let rowH = w * 0.1
    return WtLayout(
        door: door, tape: tape, logo: CGPoint(x: door.minX, y: top - w * 0.15),
        counter: CGRect(x: w * 0.08, y: rowTop, width: w * 0.19, height: w * 0.09),
        keys: keys, wheel: wheel,
        jack: CGPoint(x: w / 2, y: h - max(s.safeBottom, 0) - w * 0.08), u: w,
        screws: [
            CGPoint(x: w * 0.035, y: max(s.safeTop, 0) + w * 0.035),
            CGPoint(x: w * 0.965, y: max(s.safeTop, 0) + w * 0.035),
            CGPoint(x: w * 0.04, y: h - w * 0.05),
            CGPoint(x: w * 0.96, y: h - w * 0.05),
        ],
        landscape: false,
        open: CGRect(x: w * 0.70, y: top - w * 0.2, width: w * 0.22, height: w * 0.1),
        shuffle: CGRect(x: w * 0.32, y: rowTop, width: w * 0.23, height: rowH),
        repeatMode: CGRect(x: w * 0.59, y: rowTop, width: w * 0.25, height: rowH)
    )
}

let WalkTapeSkin = Skin(
    id: "walktape",
    name: "Walk-Tape 84",
    inspiredBy: "Portable cassette player",
    era: "80s",
    variants: wtVariants,
    device: { env in AnyView(WalkTapeDevice(env: env)) },
    tips: [
        "REW / FF skip songs. PLAY stays pressed while playing; STOP pauses.",
        "Slide SHUFFLE and REPEAT to change play mode. Roll the VOL wheel for volume.",
        "OPEN · SKINS opens the theme menu.",
        "Tap the cover printed on the cassette label to see the original image.",
    ],
    tipLook: TipLooks.WalkTape
)

private struct WalkTapeDevice: View {
    let env: SkinEnv

    var body: some View {
        let np = env.np
        let bodyColor = wtVariants.pick(variant: env.variant, custom: env.custom)

        DeviceBox { s in
            let L = wtLayout(s, form: env.form)

            PixelCanvas { scope in
                drawWtShell(scope, L, bodyColor)
            }
            .at(CGRect(x: 0, y: 0, width: s.w, height: s.h))
            .allowsHitTesting(false)

            AnimatedPixelCanvas(np: np, needPos: true, needMusic: true, spinUpSeconds: 0.3) { scope, pos, _, snap in
                let local = CGRect(x: L.tape.minX - L.door.minX, y: L.tape.minY - L.door.minY, width: L.tape.width, height: L.tape.height)
                let prog: CGFloat = np.durationMs > 0 ? CGFloat(pos) / CGFloat(np.durationMs) : 0
                drawDoor(scope, tape: local, np: np, progress: prog, t: CGFloat(snap.t), raw: env.rawArt)
            }
            .at(L.door)
            .allowsHitTesting(false)

            AnimatedPixelCanvas(np: np, needPos: true) { scope, pos, _, _ in
                let val = (pos / 1000) % 1000
                let frac = CGFloat(pos % 1000) / 1000.0
                drawCounter(scope, value: val, frac: frac)
            }
            .at(L.counter)
            .allowsHitTesting(false)

            ArtTapZone(env: env, scope: s) {
                np.art != nil ? cassetteArtRect(L.tape) : nil
            }

            let labels = [("◀◀", "REW"), ("▶", "PLAY"), ("▶▶", "FF"), ("■", "STOP")]
            KeyControl(onClick: { env.actions.previous() }, face: chrome, glyph: labels[0].0, caption: labels[0].1).at(L.keys[0])
            KeyControl(onClick: { env.actions.playPause() }, face: orange, glyph: labels[1].0, latched: np.isPlaying, caption: labels[1].1).at(L.keys[1])
            KeyControl(onClick: { env.actions.next() }, face: chrome, glyph: labels[2].0, caption: labels[2].1).at(L.keys[2])
            KeyControl(onClick: { env.actions.stop() }, face: chrome, glyph: labels[3].0, caption: labels[3].1).at(L.keys[3])

            ThumbWheel(body: bodyColor) { dir in
                if dir > 0 { env.actions.volumeUp() } else { env.actions.volumeDown() }
            }
            .at(L.wheel)

            RubberKey(
                onClick: { env.actions.openMenu() },
                face: chrome,
                caption: "OPEN · SKINS",
                captionColor: chrome,
                icon: { scope, c, sz, col in ejectIcon(scope, c, sz, col) }
            )
            .at(L.open)
            MenuAnchor(env: env, rect: L.open)

            SlideSelector(index: np.shuffle ? 1 : 0, labels: ["OFF", "SHUF"], onClick: { env.actions.toggleShuffle() }, track: RDColor(0xFF111114), knob: chrome, labelColor: chrome)
                .at(L.shuffle)
            SlideSelector(index: np.repeatMode.ordinal, labels: ["OFF", "ALL", "ONE"], onClick: { env.actions.cycleRepeat() }, track: RDColor(0xFF111114), knob: chrome, labelColor: chrome)
                .at(L.repeatMode)
        }
    }
}

private func drawWtShell(_ scope: DrawScope, _ L: WtLayout, _ body: RDColor) {
    let u = L.u
    scope.brushedMetal(rrect(CGRect(origin: .zero, size: scope.size), 0), tint: body, strength: 0.65)
    scope.text("WALK-TAPE", L.logo.x, L.logo.y, u * (L.landscape ? 0.09 : 0.075), chrome, Faces.sansBlackItalic, spacing: 0.12, emboss: 1.5)
    scope.text("STEREO CASSETTE PLAYER · AUTO REVERSE", L.logo.x, L.logo.y + u * 0.042, u * 0.024, chrome.copy(alpha: 0.8), Faces.sansBold, spacing: 0.12)

    let frame = rrect(L.door.inflate(u * 0.012), u * 0.025)
    scope.dropShadow(frame, color: RDColor.black.copy(alpha: 0.5), blur: u * 0.02, dy: u * 0.012)
    scope.drawPath(frame, brush: .linearGradient([.white, chrome, RDColor(0xFF8A9099), chrome, .white], start: L.door.topLeft, end: L.door.bottomRight))
    scope.drawPath(frame, brush: Textures.brushedBrush, alpha: 0.5, blend: .overlay)

    let cw = rrect(L.counter.inflate(u * 0.008), u * 0.01)
    scope.drawPath(cw, color: RDColor(0xFF111114))
    scope.innerShadow(cw, color: .black, blur: u * 0.01, dy: u * 0.006)
    scope.text("COUNTER", L.counter.minX, L.counter.maxY + u * 0.035, u * 0.022, chrome.copy(alpha: 0.85), Faces.sansBold, spacing: 0.15)

    let kb = CGRect(x: L.keys.first!.minX, y: L.keys.first!.minY, width: L.keys.last!.maxX - L.keys.first!.minX, height: L.keys.last!.maxY - L.keys.first!.minY).inflate(u * 0.018)
    let bed = rrect(kb, u * 0.02)
    scope.drawPath(bed, color: body.darken(0.55))
    scope.innerShadow(bed, color: RDColor.black.copy(alpha: 0.8), blur: u * 0.02, dy: u * 0.012)

    let slot = rrect(L.wheel.inflate(u * 0.006), u * 0.015)
    scope.drawPath(slot, color: RDColor(0xFF0E0E10))
    scope.innerShadow(slot, color: .black, blur: u * 0.01, dy: u * 0.005)
    scope.text("VOL", L.wheel.midX, L.wheel.minY - u * 0.015, u * 0.026, chrome, Faces.sansBold, .center)

    scope.text("SHUFFLE", L.shuffle.midX, L.shuffle.minY - u * 0.012, u * 0.022, chrome, Faces.sansBold, .center, spacing: 0.15)
    scope.text("REPEAT", L.repeatMode.midX, L.repeatMode.minY - u * 0.012, u * 0.022, chrome, Faces.sansBold, .center, spacing: 0.15)

    scope.drawCircle(RDColor(0xFF0A0A0C), radius: u * 0.025, center: L.jack)
    scope.drawCircle(.radialGradient([RDColor(0xFFE8C66A), RDColor(0xFF9B7A2A)], center: L.jack, radius: u * 0.04), radius: u * 0.04, center: L.jack, style: .stroke(width: u * 0.012))
    scope.text("Φ PHONES", L.jack.x, L.jack.y + u * 0.075, u * 0.024, chrome, Faces.sansBold, .center, spacing: 0.15)
    for sc in L.screws { scope.screw(sc, radius: u * 0.018) }
}

func drawDoor(_ scope: DrawScope, tape: CGRect, np: NowPlaying, progress: CGFloat, t: CGFloat, raw: Bool = false) {
    scope.drawRect(RDColor(0xFF141416))
    drawCassette(scope, r: tape, np: np, progress: progress, t: t, raw: raw)
    scope.drawRect(RDColor(0xFF1A2130).copy(alpha: 0.28))
    scope.glassGlare(rrect(CGRect(origin: .zero, size: scope.size), 0), strength: 1.4)
    scope.innerShadow(rrect(CGRect(origin: .zero, size: scope.size), 0), color: RDColor.black.copy(alpha: 0.7), blur: scope.size.minDimension * 0.04, dy: scope.size.minDimension * 0.02)
}

func cassetteArtRect(_ r: CGRect) -> CGRect {
    let w = r.width
    let label = CGRect(x: r.minX + w * 0.055, y: r.minY + r.height * 0.06, width: w * 0.89, height: r.height * 0.60)
    let artSide = label.height * 0.58
    return CGRect(x: label.maxX - w * 0.03 - artSide, y: label.minY + label.height * 0.03, width: artSide, height: artSide)
}

func drawCassette(_ scope: DrawScope, r: CGRect, np: NowPlaying, progress: CGFloat, t: CGFloat, raw: Bool = false) {
    let w = r.width
    let h = r.height
    func p(_ x: CGFloat, _ y: CGFloat) -> CGPoint { CGPoint(x: r.minX + w * x, y: r.minY + h * y) }

    let shell = rrect(r, w * 0.03)
    scope.dropShadow(shell, color: RDColor.black.copy(alpha: 0.7), blur: w * 0.02, dy: w * 0.01)
    scope.drawPath(shell, brush: .verticalGradient([RDColor(0xFF34343A), RDColor(0xFF222226), RDColor(0xFF1A1A1D)], startY: r.minY, endY: r.maxY))
    scope.drawPath(shell, brush: Textures.grainBrush, alpha: 0.4, blend: .overlay)

    let l0 = p(0.055, 0.06); let l1 = p(0.945, 0.66)
    let label = CGRect(x: l0.x, y: l0.y, width: l1.x - l0.x, height: l1.y - l0.y)
    let lp = rrect(label, w * 0.015)
    scope.drawPath(lp, color: RDColor(0xFFF2E9D2))
    scope.drawPath(lp, brush: Textures.fibreBrush, alpha: 0.25, blend: .overlay)
    scope.drawRect(RDColor(0xFFE8542F), topLeft: CGPoint(x: label.minX, y: label.minY + label.height * 0.62), size: CGSize(width: label.width, height: label.height * 0.07))
    scope.drawRect(RDColor(0xFFF3A33A), topLeft: CGPoint(x: label.minX, y: label.minY + label.height * 0.69), size: CGSize(width: label.width, height: label.height * 0.05))
    for i in 0...1 {
        let ly = label.minY + label.height * (0.30 + CGFloat(i) * 0.2)
        scope.drawLine(RDColor(0xFF9DB4D9), start: CGPoint(x: label.minX + w * 0.05, y: ly), end: CGPoint(x: label.maxX - w * 0.05, y: ly), strokeWidth: 1.3)
    }

    let art = np.art?.cgImage
    let artRect = cassetteArtRect(r)
    if let art, raw {
        scope.drawArtStyled(art, artRect)
        scope.drawRect(.linearGradient([RDColor.white.copy(alpha: 0.25), .transparent], start: artRect.topLeft, end: artRect.center), topLeft: artRect.topLeft, size: artRect.size)
    } else if let art {
        scope.drawArtStyled(art, artRect, alpha: 0.92, filter: desaturate(0.25), blend: .multiply)
        scope.drawRect(Textures.fibreBrush, topLeft: artRect.topLeft, size: artRect.size, alpha: 0.35, blend: .overlay)
        scope.drawRect(RDColor(0xFF2B2B2B).copy(alpha: 0.35), topLeft: artRect.topLeft, size: artRect.size, style: .stroke(width: 1))
    }

    let textRight = art != nil ? artRect.minX - w * 0.02 : label.maxX - w * 0.03
    scope.text("A", label.minX + w * 0.025, label.minY + label.height * 0.25, h * 0.11, RDColor(0xFF2B2B2B), Faces.sansBlack)
    if art == nil {
        scope.text("C-90", textRight, label.minY + label.height * 0.2, h * 0.07, RDColor(0xFF2B2B2B), Faces.sansBlack, .right)
    } else {
        scope.text("C-90", artRect.maxX, artRect.maxY + label.height * 0.12, h * 0.06, RDColor(0xFF2B2B2B), Faces.sansBlack, .right)
    }

    let pen = RDColor(0xFF1B2A6B)
    let tMax = max(10, textRight - (label.minX + w * 0.09))
    scope.text(np.hasTrack ? np.title : "Mixtape Vol. 1", label.minX + w * 0.09, label.minY + label.height * 0.28, h * 0.12, pen, Faces.cursive, maxWidth: tMax)
    scope.text(np.hasTrack ? np.artist : "play something on Spotify", label.minX + w * 0.09, label.minY + label.height * 0.48, h * 0.085, pen.copy(alpha: 0.85), Faces.cursive, maxWidth: tMax)

    let w0 = p(0.22, 0.42); let w1 = p(0.78, 0.62)
    let win = CGRect(x: w0.x, y: w0.y, width: w1.x - w0.x, height: w1.y - w0.y)
    let winP = rrect(win, win.height / 2)
    scope.drawPath(winP, color: RDColor(0xFF0D0D10))
    let lc = p(0.31, 0.52)
    let rc = p(0.69, 0.52)
    let hub = h * 0.085
    let maxPack = h * 0.3
    func pack(_ f: CGFloat) -> CGFloat { sqrt(hub * hub + (maxPack * maxPack - hub * hub) * f) }
    let lr = pack(1 - min(max(0, progress), 1))
    let rr = pack(min(max(0, progress), 1))

    scope.clipPath(winP) {
        for (c, rad) in [(lc, lr), (rc, rr)] {
            scope.drawCircle(.radialGradient([RDColor(0xFF5A3A26), RDColor(0xFF3C2416), RDColor(0xFF2A190F)], center: c, radius: rad), radius: rad, center: c)
            for k in 1...6 {
                scope.drawCircle(RDColor.black.copy(alpha: 0.12), radius: hub + (rad - hub) * CGFloat(k) / 7, center: c, style: .stroke(width: 0.8))
            }
            scope.drawCircle(RDColor.white.copy(alpha: 0.08), radius: rad * 0.94, center: c, style: .stroke(width: rad * 0.06))
        }
    }
    drawHub(scope, c: lc, r: hub, deg: t * 300 * (hub / lr) * 2.2)
    drawHub(scope, c: rc, r: hub, deg: t * 300 * (hub / rr) * 2.2)

    var trap = Path()
    trap.move(to: p(0.2, 0.78))
    trap.addLine(to: p(0.8, 0.78))
    trap.addLine(to: p(0.86, 1))
    trap.addLine(to: p(0.14, 1))
    trap.closeSubpath()
    scope.drawPath(trap, color: RDColor(0xFF2C2C31))
    scope.bevel(trap, width: 1.5, light: 0.2, dark: 0.4)
    for x in [CGFloat(0.3), 0.5, 0.7] { scope.drawCircle(.black, radius: h * 0.025, center: p(x, 0.9)) }
    scope.drawLine(RDColor(0xFF3B2416), start: p(0.17, 0.97), end: p(0.83, 0.97), strokeWidth: h * 0.012)
    for pt in [p(0.035, 0.08), p(0.965, 0.08), p(0.035, 0.92), p(0.965, 0.92), p(0.5, 0.86)] {
        scope.screw(pt, radius: h * 0.022)
    }
}

private func drawHub(_ scope: DrawScope, c: CGPoint, r: CGFloat, deg: CGFloat) {
    scope.drawCircle(.radialGradient([.white, RDColor(0xFFD8D8D8)], center: c, radius: r), radius: r, center: c)
    scope.rotate(deg, pivot: c) {
        for i in 0..<6 {
            scope.rotate(CGFloat(i) * 60, pivot: c) {
                scope.drawRect(RDColor(0xFF2A2A2E), topLeft: CGPoint(x: c.x - r * 0.11, y: c.y - r * 0.98), size: CGSize(width: r * 0.22, height: r * 0.3))
            }
        }
    }
    scope.drawCircle(RDColor(0xFFBDBDBD), radius: r * 0.45, center: c, style: .stroke(width: r * 0.1))
}

private func drawCounter(_ scope: DrawScope, value: Int64, frac: CGFloat) {
    let digits = String(format: "%03d", max(0, value))
    let dw = scope.size.width / 3
    for (i, ch) in digits.enumerated() {
        let x = CGFloat(i) * dw
        scope.clipRect(x + 2, 0, x + dw - 2, scope.size.height) {
            scope.drawRect(.verticalGradient([RDColor(0xFF9A9A9A), .white, RDColor(0xFF9A9A9A)], startY: 0, endY: scope.size.height), topLeft: CGPoint(x: x + 2, y: 0), size: CGSize(width: dw - 4, height: scope.size.height))
            let d = Int(String(ch)) ?? 0
            let roll = (i == 2) ? frac : 0
            let ts = scope.size.height * 0.72
            scope.text("\(d)", x + dw / 2, scope.size.height * 0.78 - roll * scope.size.height, ts, RDColor(0xFF151515), Faces.mono, .center)
            scope.text("\((d + 1) % 10)", x + dw / 2, scope.size.height * 1.78 - roll * scope.size.height, ts, RDColor(0xFF151515), Faces.mono, .center)
        }
    }
}

private struct ThumbWheel: View {
    let bodyColor: RDColor
    let onStep: (Int) -> Void

    init(body: RDColor, onStep: @escaping (Int) -> Void) {
        self.bodyColor = body
        self.onStep = onStep
    }

    @State private var offset: CGFloat = 0
    @State private var acc: CGFloat = 0
    @State private var lastY: CGFloat? = nil

    var body: some View {
        GeometryReader { geo in
            PixelCanvas { scope in
                let size = scope.size
                let r = rrect(CGRect(origin: .zero, size: size).deflate(2), size.width * 0.35)
                scope.clipPath(r) {
                    scope.drawRect(.horizontalGradient([RDColor(0xFF3A3A40), RDColor(0xFFBFC3C9), RDColor(0xFF3A3A40)], startX: 0, endX: size.width))
                    let pitch = max(2, size.width * 0.32)
                    var y = offset.truncatingRemainder(dividingBy: pitch) - pitch
                    while y < size.height + pitch {
                        let ny = min(max(0, y / size.height), 1)
                        let shade = 1 - abs(ny - 0.5) * 1.6
                        scope.drawLine(RDColor.black.copy(alpha: 0.45 * max(0.1, shade)), start: CGPoint(x: 0, y: y), end: CGPoint(x: size.width, y: y), strokeWidth: 2.5)
                        scope.drawLine(RDColor.white.copy(alpha: 0.35 * max(0, shade)), start: CGPoint(x: 0, y: y + 2.5), end: CGPoint(x: size.width, y: y + 2.5), strokeWidth: 1.2)
                        y += pitch
                    }
                }
                scope.drawPath(r, color: bodyColor.copy(alpha: 0.15))
            }
            .contentShape(Rectangle())
            .gesture(
                DragGesture(minimumDistance: 0)
                    .onChanged { value in
                        let y = value.location.y * rdDisplayScale
                        guard let prev = lastY else { lastY = y; return }
                        let dy = y - prev
                        lastY = y
                        offset += dy
                        acc += dy
                        let step = max(10, geo.size.height * rdDisplayScale / 8)
                        while acc <= -step { acc += step; onStep(1); Haptics.tick() }
                        while acc >= step { acc -= step; onStep(-1); Haptics.tick() }
                    }
                    .onEnded { _ in
                        lastY = nil
                        acc = 0
                    }
            )
        }
    }
}

private func ejectIcon(_ scope: DrawScope, _ c: CGPoint, _ s: CGFloat, _ color: RDColor) {
    var tri = Path()
    tri.move(to: CGPoint(x: c.x, y: c.y - s * 0.45))
    tri.addLine(to: CGPoint(x: c.x + s * 0.45, y: c.y + s * 0.1))
    tri.addLine(to: CGPoint(x: c.x - s * 0.45, y: c.y + s * 0.1))
    tri.closeSubpath()
    scope.drawPath(tri, color: color)
    scope.drawRect(color, topLeft: CGPoint(x: c.x - s * 0.45, y: c.y + s * 0.22), size: CGSize(width: s * 0.9, height: s * 0.18))
}


// ------------------------------------------------------------------ widget: mini cassette player

let walkTapeWidget = SkinWidget(layout: { w, h in
    let m = h * 0.1
    // the door runs the full height on the left; its top lines up with the tops of the keys
    let doorH = h - 2 * m
    let tapeH = doorH / 1.14
    let door = CGRect(x: m, y: m, width: tapeH * 1.58 + tapeH * 0.14, height: doorH)
    let tape = door.insetBy(dx: tapeH * 0.07, dy: tapeH * 0.07)
    // REW / PLAY / FF stand side by side like a real Walkman's piano keys
    let rx = door.maxX + h * 0.1
    let rw = w - rx - m
    let gap = rw * 0.045
    let kw = (rw - 2 * gap) / 3
    let keys = (0..<3).map { i in CGRect(x: rx + CGFloat(i) * (kw + gap), y: m, width: kw, height: doorH * 0.6) }
    return WidgetGeometry(screen: tape, buttons: keys)
}) { s, f in
    let size = s.size
    let h = size.height
    let body = wtVariants.pick(variant: f.variant, custom: f.custom)
    let shell = beginShell(s, body.darken(0.2))
    s.brushedMetal(shell, tint: body, strength: 0.65)
    s.drawPath(shell, brush: .linearGradient([RDColor.white.copy(alpha: 0.6), .transparent, RDColor.black.copy(alpha: 0.4)], start: .zero, end: CGPoint(x: size.width, y: h)), style: .stroke(width: 3))

    // door: chrome frame + smoked window, left corners concentric with the widget's
    let tape = f.geo.screen
    let door = tape.insetBy(dx: -tape.height * 0.07, dy: -tape.height * 0.07)
    let left = (tl: true, tr: false, br: false, bl: true)
    s.drawPath(concentricRect(door.inflate(3), in: size, corners: left, other: 6),
               brush: .linearGradient([.white, chrome, RDColor(0xFF8A9099)], start: door.topLeft, end: door.bottomRight))
    s.clipPath(concentricRect(door, in: size, corners: left, other: 3)) {
        s.translate(door.minX, door.minY) {
            s.drawIntoLcd(door.size) {
                drawDoor(s, tape: tape.translate(-door.minX, -door.minY), np: f.np, progress: CGFloat(f.np.progress()), t: f.t, raw: f.rawArt)
            }
        }
    }

    // key bed + keys
    let keys = f.geo.buttons
    let kb = CGRect(x: keys[0].minX, y: keys[0].minY, width: keys[2].maxX - keys[0].minX, height: keys[0].height).inflate(4)
    s.drawPath(rrect(kb, 6), color: body.darken(0.55))
    s.innerShadow(rrect(kb, 6), color: RDColor.black.copy(alpha: 0.7), blur: 4, dy: 2)
    let glyphs = ["◀◀", f.np.isPlaying ? "❚❚" : "▶", "▶▶"]
    let captions = ["REW", "PLAY", "FF"]
    for (i, k) in keys.enumerated() {
        let latched = i == 1 && f.np.isPlaying
        let depth = k.height * 0.16
        s.pianoKey(k, face: i == 1 ? orange : chrome, pressed: false, depth: depth, latched: latched)
        let cy = k.minY + (k.height - depth) / 2 + (latched ? depth * 0.55 : 0)
        let gs = min(k.width * 0.36, k.height * 0.26)
        s.text(glyphs[i], k.midX, cy + gs * 0.1, gs, RDColor(0xFF1C2230), Faces.sansBlack, .center)
        s.text(captions[i], k.midX, cy + gs * 0.95, gs * 0.42, RDColor(0xFF1C2230).copy(alpha: 0.8), Faces.condensed, .center, spacing: 0.08)
    }

    // counter + tape progress under the keys
    let pr = CGRect(x: kb.minX + 4, y: kb.maxY + h * 0.07, width: kb.width - 8, height: (h - h * 0.1) - (kb.maxY + h * 0.07))
    if f.np.hasTrack && pr.height > 4 {
        let ts = min(pr.height * 0.62, pr.width * 0.12)
        let l = formatTime(f.np.livePosition()), r = formatTime(f.np.durationMs)
        let base = pr.midY + ts * 0.36
        s.text(l, pr.minX, base, ts, chrome, Faces.mono)
        s.text(r, pr.maxX, base, ts, chrome, Faces.mono, .right)
        let bl = pr.minX + measureText(l, sizePx: ts, face: Faces.mono) + ts * 0.5
        let br = pr.maxX - measureText(r, sizePx: ts, face: Faces.mono) - ts * 0.5
        if br - bl > 6 {
            let gh = ts * 0.5
            let groove = rrect(CGRect(x: bl, y: pr.midY - gh / 2, width: br - bl, height: gh), gh / 2)
            s.drawPath(groove, color: RDColor(0xFF0E0E10))
            s.innerShadow(groove, blur: 3, dy: 2)
            let fw = (br - bl) * CGFloat(f.np.progress())
            if fw > 1 {
                s.drawPath(rrect(CGRect(x: bl, y: pr.midY - gh * 0.38, width: fw, height: gh * 0.76), gh * 0.38),
                           brush: .verticalGradient([orange.lighten(0.3), orange, orange.darken(0.3)], startY: pr.midY - gh * 0.38, endY: pr.midY + gh * 0.38))
            }
        }
    }
    // "playing" lamp between the door and the keys
    let lamp = CGPoint(x: door.maxX + (kb.minX - door.maxX) / 2, y: h * 0.5)
    s.drawCircle(RDColor.black.copy(alpha: 0.5), radius: h * 0.03, center: lamp)
    s.drawCircle(f.np.isPlaying ? RDColor(0xFFFF4B3A) : RDColor(0xFF4A1A16), radius: h * 0.022, center: lamp)
    if f.np.isPlaying { s.glow(lamp, h * 0.07, RDColor(0xFFFF4B3A)) }
}
