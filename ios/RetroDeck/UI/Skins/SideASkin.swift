import SwiftUI

private let saAspect: CGFloat = 0.66
private let saPad: CGFloat = 0.07

private let saVariants = [
    Variant(name: "Cherry", swatch: RDColor(0xFFC41E2A)),
    Variant(name: "Oxblood", swatch: RDColor(0xFF521519)),
    Variant(name: "Mint", swatch: RDColor(0xFFA9DCC6)),
    Variant(name: "Steel", swatch: RDColor(0xFF9BA2AA)),
    Variant(name: "Carbon", swatch: RDColor(0xFF26272B)),
    Variant(name: "Walnut", swatch: RDColor(0xFF6B3F21)),
]

private enum SaFinish { case plastic, steel, carbon, walnut }

private struct SaLook {
    let body: RDColor
    let finish: SaFinish
    let bar: RDColor
    let frame: RDColor
    let ink: RDColor
    let icon: RDColor
    let lit: RDColor
    var left: RDColor? = nil
}

private let saGreen = RDColor(0xFF6BFF5C)

private func saLook(_ variant: Int, custom: RDColor?) -> SaLook {
    if let custom {
        let light = custom.brightness() > 0.6
        return SaLook(body: custom, finish: .plastic, bar: RDColor(0xFFFF8A1E), frame: custom.darken(0.3), ink: light ? RDColor(0xFF1E1E22) : RDColor(0xFFF2EEE6), icon: RDColor(0xFFEDEDED), lit: saGreen)
    }
    let n = saVariants.count
    let idx = ((variant % n) + n) % n
    switch idx {
    case 1: return SaLook(body: saVariants[1].swatch, finish: .plastic, bar: RDColor(0xFFFF8A1E), frame: RDColor(0xFF2A0B0D), ink: RDColor(0xFFE9D8C8), icon: RDColor(0xFF59E04A), lit: saGreen)
    case 2: return SaLook(body: saVariants[2].swatch, finish: .plastic, bar: RDColor(0xFFFF8A1E), frame: RDColor(0xFFF4A3B6), ink: RDColor(0xFF26443A), icon: RDColor(0xFFEDEDED), lit: saGreen)
    case 3: return SaLook(body: saVariants[3].swatch, finish: .steel, bar: RDColor(0xFFF3F3F0), frame: RDColor(0xFF1D3F78), ink: RDColor(0xFF15171B), icon: RDColor(0xFFEDEDED), lit: saGreen, left: RDColor(0xFF2F5FA6))
    case 4: return SaLook(body: saVariants[4].swatch, finish: .carbon, bar: RDColor(0xFFFF8A1E), frame: RDColor(0xFF0E0E10), ink: RDColor(0xFFD9D9DC), icon: RDColor(0xFFEDEDED), lit: saGreen)
    case 5: return SaLook(body: saVariants[5].swatch, finish: .walnut, bar: RDColor(0xFFFF8A1E), frame: RDColor(0xFF2A170B), ink: RDColor(0xFFF1E3CC), icon: RDColor(0xFFEDEDED), lit: saGreen)
    default: return SaLook(body: saVariants[0].swatch, finish: .plastic, bar: RDColor(0xFFFF8A1E), frame: RDColor(0xFF6E0E15), ink: RDColor(0xFFF7EBDD), icon: RDColor(0xFFEDEDED), lit: saGreen)
    }
}

private struct SaGeo {
    let bw: CGFloat
    let n: CGFloat
    let bh: CGFloat
    let pad: CGFloat
    let cw: CGFloat
    let ch: CGFloat
    let compact: Bool
    let body: CGRect
    let window: CGRect
    let cassette: CGRect
    let specY: CGFloat
    let grille: CGRect?
    let panel: CGRect
    let keys: [CGRect]
    let speaker: CGRect
    let strip: CGRect
    let cap: CGRect
    let bar: CGRect
    let wheel: CGRect
    let wheelTouch: CGRect
    let label: CGRect
    let reelWin: CGRect
    let reelA: CGPoint
    let reelB: CGPoint
    let tapeWin: CGRect
    let art: CGRect

    init(bw: CGFloat, tall: CGFloat? = nil, compact: Bool = false) {
        let n = bw / saAspect
        let bh = max(tall ?? n, n)
        let pad = bw * saPad
        self.bw = bw; self.n = n; self.bh = bh; self.pad = pad
        self.cw = bw + 2 * pad; self.ch = bh + 2 * pad
        self.compact = compact

        func x(_ f: CGFloat) -> CGFloat { pad + f * bw }
        func y(_ f: CGFloat) -> CGFloat { pad + f * n }
        func yb(_ f: CGFloat) -> CGFloat { pad + bh - (1 - f) * n }
        func r(_ l: CGFloat, _ t: CGFloat, _ rr: CGFloat, _ b: CGFloat) -> CGRect { CGRect(x: x(l), y: y(t), width: x(rr) - x(l), height: yb(b) - y(t)) }

        self.body = r(0, 0, 1, 1)
        let wl = x(compact ? 0.05 : 0.075); let wr = x(compact ? 0.745 : 0.635); let wt = y(0.19)
        let cassH = (wr - wl - bw * 0.052) * 1.94
        let window = CGRect(x: wl, y: wt, width: wr - wl, height: min(yb(0.87), wt + cassH + bw * 0.044) - wt)
        self.window = window
        let cassette = CGRect(x: window.minX + bw * 0.03, y: window.minY + bw * 0.022, width: window.width - bw * 0.052, height: window.height - bw * 0.044)
        self.cassette = cassette
        let specY = window.maxY + 0.035 * n
        self.specY = specY
        let gr = CGRect(x: window.minX, y: specY + 0.06 * n, width: window.width, height: yb(0.955) - (specY + 0.06 * n))
        self.grille = gr.height > bw * 0.12 ? gr : nil

        let panel = r(0.82, 0.225, 0.96, 0.81)
        self.panel = panel
        let k = bw * 0.108
        let inner = panel.height - bw * 0.06
        let gap = (inner - 6 * k) / 5
        self.keys = (0..<6).map { i in
            let t = panel.minY + bw * 0.03 + CGFloat(i) * (k + gap)
            return CGRect(x: panel.midX - k / 2, y: t, width: k, height: k)
        }
        self.speaker = r(0.80, 0.84, 0.96, 0.955)
        self.strip = compact ? r(0.762, 0.06, 0.80, 0.95) : r(0.665, 0.06, 0.735, 0.95)
        self.cap = CGRect(x: x(0.08), y: y(0) - bw * 0.05, width: x(0.25) - x(0.08), height: bw * 0.062)
        self.bar = CGRect(x: x(0.46), y: y(0) - bw * 0.04, width: x(0.78) - x(0.46), height: bw * 0.048)
        let wheel = CGRect(x: x(1) - bw * 0.02, y: y(0.38), width: bw * 0.055, height: y(0.6) - y(0.38))
        self.wheel = wheel
        self.wheelTouch = CGRect(x: wheel.minX - bw * 0.06, y: wheel.minY, width: wheel.width + bw * 0.07, height: wheel.height)

        let cl = cassette
        func cx(_ f: CGFloat) -> CGFloat { cl.minX + f * cl.width }
        func cy(_ f: CGFloat) -> CGFloat { cl.minY + f * cl.height }
        self.label = CGRect(x: cx(0.11), y: cy(0.03), width: cx(0.95) - cx(0.11), height: cy(0.97) - cy(0.03))
        self.reelWin = CGRect(x: cx(0.47), y: cy(0.11), width: cx(0.87) - cx(0.47), height: cy(0.89) - cy(0.11))
        self.reelA = CGPoint(x: cx(0.67), y: cy(0.25))
        self.reelB = CGPoint(x: cx(0.67), y: cy(0.75))
        self.tapeWin = CGRect(x: cx(0.55), y: cy(0.36), width: cx(0.79) - cx(0.55), height: cy(0.64) - cy(0.36))
        let s = cl.width * 0.29
        self.art = CGRect(x: cx(0.15), y: cy(0.06), width: s, height: s)
    }
}

let SideASkin = Skin(
    id: "sidea",
    name: "Side A 82",
    inspiredBy: "Upright cassette player",
    era: "80s",
    variants: saVariants,
    device: { env in AnyView(SideADevice(env: env)) },
    tips: [
        "The six keys: ◀◀ previous, ▶ play / pause, ▶▶ next, ■ stop, then SHUFFLE and REPEAT.",
        "The orange bar on top also plays / pauses. Roll the VOLUME wheel on the right edge.",
        "The knurled MODE cap at the top left opens the theme menu.",
        "Tap the cover printed on the cassette label to see the original image.",
    ]
)

private struct SideADevice: View {
    let env: SkinEnv

    @ObservedObject private var prefs = SkinPrefs.shared

    var body: some View {
        let np = env.np
        let look = saLook(env.variant, custom: env.custom)
        let classic = !prefs.flag("sa_full")

        GeometryReader { geo in
            deviceContent(geo: geo, np: np, look: look, classic: classic)
        }
        .ignoresSafeArea()
    }

    @ViewBuilder
    private func deviceContent(geo: GeometryProxy, np: NowPlaying, look: SaLook, classic: Bool) -> some View {
        let s = rdDisplayScale
        let sw = geo.size.width * s
        let sh = geo.size.height * s
        let rotated: Bool = {
            if case .landscape = env.form { return true }
            return sw > sh * 1.05
        }()
        let availH: CGFloat = {
            if case .tabletop(let ht, _) = env.form { return ht }
            return sh
        }()
        let across = rotated ? sh : sw
        let along = rotated ? sw : availH
        let margin: CGFloat = 0.045
        let bw = min(across * 0.99 / (1 + 2 * margin), along * 0.985 / (1 / saAspect + 2 * margin))
        let tall = classic ? bw / saAspect : along * 0.985 - 2 * bw * margin
        let G = SaGeo(bw: bw, tall: tall)
        let cx = sw / 2
        let cy = rotated ? sh / 2 : availH / 2

        ZStack(alignment: .topLeading) {
            PixelCanvas { scope in
                drawBackdrop(scope)
            }
            .frame(width: geo.size.width, height: geo.size.height)
            .allowsHitTesting(false)

            ZStack(alignment: .topLeading) {
                Color.clear
                PixelCanvas { scope in
                    drawSaBody(scope, G, look, playing: np.isPlaying)
                }
                .at(CGRect(x: 0, y: 0, width: G.cw, height: G.ch))
                .allowsHitTesting(false)

                AnimatedPixelCanvas(np: np, needPos: true, needMusic: true, spinUpSeconds: 0.4) { scope, pos, _, snap in
                    let prog: CGFloat = np.durationMs > 0 ? CGFloat(pos) / CGFloat(np.durationMs) : 0
                    scope.translate(-G.window.minX, -G.window.minY) {
                        drawSaCassette(scope, G, np: np, progress: prog, t: CGFloat(snap.t), raw: env.rawArt)
                        drawSaGlass(scope, G, look)
                    }
                }
                .at(G.window)
                .allowsHitTesting(false)

                if np.art != nil {
                    Color.clear
                        .contentShape(Rectangle())
                        .at(G.art)
                        .onTapGesture { env.actions.toggleRawArt() }
                }

                let keyActs: [() -> Void] = [
                    { env.actions.previous() }, { env.actions.playPause() }, { env.actions.next() },
                    { env.actions.stop() }, { env.actions.toggleShuffle() }, { env.actions.cycleRepeat() },
                ]
                ForEach(0..<G.keys.count, id: \.self) { i in
                    let k = G.keys[rotated ? 5 - i : i]
                    let active: Bool = switch i {
                    case 1: np.isPlaying
                    case 4: np.shuffle
                    case 5: np.repeatMode.ordinal > 0
                    default: false
                    }
                    Pressable(onClick: keyActs[i]) { scope, pressed in
                        drawSaKey(scope, i, CGRect(origin: .zero, size: scope.size), look, pressed: pressed, active: active, one: np.repeatMode.ordinal == 2, upright: rotated)
                    }
                    .at(k)
                }

                Pressable(onClick: { env.actions.playPause() }) { scope, pressed in
                    scope.translate(G.bw * 0.02, G.bw * 0.02) {
                        drawSaBar(scope, CGRect(origin: .zero, size: G.bar.size), look, pressed: pressed)
                    }
                }
                .at(G.bar.inflate(G.bw * 0.02))

                let capRect = G.cap.inflate(G.bw * 0.03)
                Pressable(onClick: { env.actions.openMenu() }) { scope, pressed in
                    scope.translate(G.bw * 0.03, G.bw * 0.03) {
                        drawSaCap(scope, CGRect(origin: .zero, size: G.cap.size), pressed: pressed)
                    }
                }
                .at(capRect)

                SaWheel(G: G) { dir in
                    if dir > 0 { env.actions.volumeUp() } else { env.actions.volumeDown() }
                }
                .at(G.wheelTouch)
            }
            .frame(width: G.cw / s, height: G.ch / s)
            .rotationEffect(.degrees(rotated ? 90 : 0))
            .position(x: cx / s, y: cy / s)
        }
        .onAppear {
            env.onMenuAnchor(toScreen(G.cap.inflate(G.bw * 0.03), G: G, cx: cx, cy: cy, rotated: rotated))
            env.onArtAnchor(np.art != nil ? toScreen(G.art, G: G, cx: cx, cy: cy, rotated: rotated) : nil)
        }
        .onChange(of: env.np) { _, newNp in
            env.onArtAnchor(newNp.art != nil ? toScreen(G.art, G: G, cx: cx, cy: cy, rotated: rotated) : nil)
        }
        .onChange(of: rotated) { _, newRot in
            env.onMenuAnchor(toScreen(G.cap.inflate(G.bw * 0.03), G: G, cx: cx, cy: cy, rotated: newRot))
            env.onArtAnchor(np.art != nil ? toScreen(G.art, G: G, cx: cx, cy: cy, rotated: newRot) : nil)
        }
    }

    private func toScreen(_ r: CGRect, G: SaGeo, cx: CGFloat, cy: CGFloat, rotated: Bool) -> CGRect {
        func pt(_ x: CGFloat, _ y: CGFloat) -> CGPoint {
            let dx = x - G.cw / 2
            let dy = y - G.ch / 2
            return rotated ? CGPoint(x: cx - dy, y: cy + dx) : CGPoint(x: cx + dx, y: cy + dy)
        }
        let a = pt(r.minX, r.minY)
        let b = pt(r.maxX, r.maxY)
        return CGRect(x: min(a.x, b.x), y: min(a.y, b.y), width: abs(b.x - a.x), height: abs(b.y - a.y))
    }
}

private func drawBackdrop(_ scope: DrawScope) {
    scope.drawRect(RDColor(0xFF111113))
    scope.drawRect(Textures.grainBrush, alpha: 0.35, blend: .overlay)
    scope.drawRect(.radialGradient([RDColor.white.copy(alpha: 0.07), .transparent], center: CGPoint(x: scope.size.width * 0.45, y: scope.size.height * 0.38), radius: scope.size.maxDimension * 0.7))
    scope.drawRect(.radialGradient([.transparent, RDColor.black.copy(alpha: 0.55)], center: scope.center, radius: scope.size.maxDimension * 0.75))
}

private let carbonBrush: RDBrush = {
    let n = 16
    let s = n * 2
    var px = [UInt8](repeating: 255, count: s * s * 4)
    for y in 0..<s {
        for x in 0..<s {
            let horiz = ((x / n) + (y / n)) % 2 == 0
            let u = horiz ? Float(y % n) / Float(n) : Float(x % n) / Float(n)
            let along = horiz ? Float(x % n) / Float(n) : Float(y % n) / Float(n)
            let v = UInt8(min(max(0, Int(34 + 40 * sin(u * .pi) * (0.75 + 0.25 * sin(along * .pi)))), 255))
            let b = UInt8(min(255, Int(Float(v) * 1.05)))
            let off = (y * s + x) * 4
            px[off] = v; px[off + 1] = v; px[off + 2] = b; px[off + 3] = 255
        }
    }
    let cs = CGColorSpaceCreateDeviceRGB()
    let info = CGImageAlphaInfo.premultipliedLast.rawValue | CGBitmapInfo.byteOrder32Big.rawValue
    let ctx = CGContext(data: &px, width: s, height: s, bitsPerComponent: 8, bytesPerRow: s * 4, space: cs, bitmapInfo: info)!
    return .tiled(ctx.makeImage()!)
}()

private let saWoodBrush: RDBrush = {
    let w = 256
    let h = 512
    var rnd = SeededRandom(7)
    let phases = (0..<6).map { _ in rnd.nextFloat() * 6.28 }
    var tile = [UInt8](repeating: 255, count: w * h * 4)
    for y in 0..<h {
        for x in 0..<w {
            let xx = Float(x) + 9 * sin(Float(y) * 0.012 + phases[0]) + 4 * sin(Float(y) * 0.041 + Float(x) * 0.02 + phases[1])
            let ring = sin(xx * 0.21 + 2.2 * sin(xx * 0.031 + phases[2])) * 0.5 + 0.5
            let fine = sin(xx * 1.7 + phases[3]) * 0.5 + 0.5
            let pore: Float = rnd.nextFloat() < 0.012 ? 0.55 : 1.0
            let t = (0.55 * ring + 0.15 * fine) * pore
            let off = (y * w + x) * 4
            tile[off]     = UInt8(min(max(0, Int(118 - 62 * t)), 255))
            tile[off + 1] = UInt8(min(max(0, Int(70 - 40 * t)), 255))
            tile[off + 2] = UInt8(min(max(0, Int(38 - 22 * t)), 255))
            tile[off + 3] = 255
        }
    }
    // 2x2 mirrored tile for exact TileMode.Mirror behavior
    let mw = w * 2
    let mh = h * 2
    var px = [UInt8](repeating: 255, count: mw * mh * 4)
    for y in 0..<mh {
        let sy = y < h ? y : (mh - 1 - y)
        for x in 0..<mw {
            let sx = x < w ? x : (mw - 1 - x)
            let src = (sy * w + sx) * 4
            let dst = (y * mw + x) * 4
            px[dst] = tile[src]; px[dst + 1] = tile[src + 1]; px[dst + 2] = tile[src + 2]; px[dst + 3] = 255
        }
    }
    let cs = CGColorSpaceCreateDeviceRGB()
    let info = CGImageAlphaInfo.premultipliedLast.rawValue | CGBitmapInfo.byteOrder32Big.rawValue
    let ctx = CGContext(data: &px, width: mw, height: mh, bitsPerComponent: 8, bytesPerRow: mw * 4, space: cs, bitmapInfo: info)!
    return .tiled(ctx.makeImage()!)
}()

private func drawSaBody(_ scope: DrawScope, _ G: SaGeo, _ look: SaLook, playing: Bool) {
    let bw = G.bw
    let shell = rrect(G.body, bw * 0.05)
    scope.dropShadow(shell, color: RDColor.black.copy(alpha: 0.75), blur: bw * 0.05, dx: bw * 0.012, dy: bw * 0.03)
    scope.dropShadow(shell, color: RDColor.black.copy(alpha: 0.5), blur: bw * 0.012, dy: bw * 0.006)
    drawSaBarSlot(scope, G, look)
    scope.drawPath(rrect(G.body.translate(0, bw * 0.012), bw * 0.05), color: look.body.darken(0.55))

    switch look.finish {
    case .plastic:
        scope.plastic(shell, base: look.body, light: 0.12, grain: 0.35, gloss: 0.14)
    case .carbon:
        scope.drawPath(shell, color: look.body)
        scope.drawPath(shell, brush: carbonBrush)
        scope.drawPath(shell, brush: .linearGradient([RDColor.white.copy(alpha: 0.16), .transparent, RDColor.white.copy(alpha: 0.06), .transparent], start: G.body.topLeft, end: G.body.bottomRight))
    case .walnut:
        scope.drawPath(shell, brush: saWoodBrush)
        scope.drawPath(shell, brush: Textures.grainBrush, alpha: 0.2, blend: .overlay)
        scope.drawPath(shell, brush: .linearGradient([RDColor.white.copy(alpha: 0.14), .transparent, RDColor.black.copy(alpha: 0.18)], start: G.body.topLeft, end: G.body.bottomRight))
    case .steel:
        scope.brushedMetal(shell, tint: look.body, strength: 0.7)
        scope.clipPath(shell) {
            let split = G.pad + 0.65 * bw
            let blue = rrect(CGRect(x: G.body.minX, y: G.body.minY, width: split - G.body.minX, height: G.body.height), 0)
            scope.brushedMetal(blue, tint: look.left ?? look.body, strength: 0.6)
            scope.drawLine(RDColor.black.copy(alpha: 0.55), start: CGPoint(x: split, y: G.body.minY), end: CGPoint(x: split, y: G.body.maxY), strokeWidth: bw * 0.004)
            scope.drawLine(RDColor.white.copy(alpha: 0.35), start: CGPoint(x: split + bw * 0.004, y: G.body.minY), end: CGPoint(x: split + bw * 0.004, y: G.body.maxY), strokeWidth: bw * 0.002)
        }
    }

    scope.drawPath(shell, brush: .linearGradient([RDColor.white.copy(alpha: 0.55), RDColor.white.copy(alpha: 0.1), RDColor.black.copy(alpha: 0.45)], start: G.body.topLeft, end: G.body.bottomRight), style: .stroke(width: bw * 0.008))
    scope.bevel(shell, width: bw * 0.012, light: 0.35, dark: 0.4)

    func x(_ f: CGFloat) -> CGFloat { G.pad + f * bw }
    func y(_ f: CGFloat) -> CGFloat { G.pad + f * G.n }
    func yb(_ f: CGFloat) -> CGFloat { G.pad + G.bh - (1 - f) * G.n }

    let ink = look.ink
    let inkL = look.left != nil ? RDColor(0xFFEEF2F7) : ink
    scope.text("SIDE A", x(0.085), y(0.085), bw * 0.085, inkL, Faces.sansBlackItalic, spacing: 0.04, emboss: 1.4)
    scope.text("82", x(0.085) + measureText("SIDE A ", sizePx: bw * 0.085, face: Faces.sansBlackItalic, spacing: 0.04), y(0.085), bw * 0.04, look.finish != .steel ? look.bar : RDColor(0xFFE23A2E), Faces.sansBlackItalic)
    scope.text("STEREO CASSETTE PLAYER", x(0.088), y(0.115), bw * 0.026, inkL.copy(alpha: 0.85), Faces.sansBold, spacing: 0.16)
    scope.text("MODE", G.cap.midX, y(0.03), bw * 0.022, inkL.copy(alpha: 0.8), Faces.sansBold, .center, spacing: 0.2)
    scope.text("PLAY", G.bar.midX, y(0.03), bw * 0.022, inkL.copy(alpha: 0.8), Faces.sansBold, .center, spacing: 0.2)

    let lamp = CGPoint(x: x(0.585), y: y(0.105))
    scope.drawCircle(RDColor.black.copy(alpha: 0.55), radius: bw * 0.016, center: lamp)
    scope.drawCircle(playing ? RDColor(0xFFFF3B2F) : RDColor(0xFF4A1210), radius: bw * 0.011, center: lamp)
    if playing { scope.glow(lamp, bw * 0.05, RDColor(0xFFFF3B2F).copy(alpha: 0.35)) }
    scope.drawCircle(RDColor.white.copy(alpha: 0.6), radius: bw * 0.003, center: lamp + CGPoint(x: -bw * 0.004, y: -bw * 0.004))
    scope.text("RUN", lamp.x, lamp.y + bw * 0.04, bw * 0.018, inkL.copy(alpha: 0.75), Faces.sansBold, .center, spacing: 0.15)

    let lip = rrect(G.window.inflate(bw * 0.016), bw * 0.03)
    scope.dropShadow(lip, color: RDColor.black.copy(alpha: 0.35), blur: bw * 0.01, dy: bw * 0.004)
    scope.drawPath(lip, brush: .linearGradient([look.frame.lighten(0.25), look.frame, look.frame.darken(0.35)], start: G.window.topLeft, end: G.window.bottomRight))
    scope.drawPath(lip, brush: Textures.grainBrush, alpha: 0.25, blend: .overlay)
    scope.bevel(lip, width: bw * 0.006, light: 0.4, dark: 0.4)
    scope.drawPath(rrect(G.window, bw * 0.02), color: RDColor(0xFF0B0B0D))

    scope.text("NORMAL · CrO2 · METAL", G.window.minX + bw * 0.01, G.specY, bw * 0.022, inkL.copy(alpha: 0.8), Faces.sansBold, spacing: 0.16)
    scope.text("AUTO STOP", G.window.maxX - bw * 0.01, G.specY, bw * 0.022, inkL.copy(alpha: 0.8), Faces.sansBold, .right, spacing: 0.16)
    scope.text("⏏ PUSH OPEN", G.window.minX + bw * 0.01, G.specY + 0.035 * G.n, bw * 0.019, inkL.copy(alpha: 0.6), Faces.sansBold, spacing: 0.16)

    let s = G.strip
    var strip = Path()
    strip.move(to: CGPoint(x: s.minX, y: s.minY + s.width))
    strip.addLine(to: CGPoint(x: s.maxX, y: s.minY))
    strip.addLine(to: CGPoint(x: s.maxX, y: s.maxY - s.width * 0.3))
    strip.addQuadCurve(to: CGPoint(x: s.maxX - s.width * 0.3, y: s.maxY), control: CGPoint(x: s.maxX, y: s.maxY))
    strip.addLine(to: CGPoint(x: s.minX + s.width * 0.3, y: s.maxY))
    strip.addQuadCurve(to: CGPoint(x: s.minX, y: s.maxY - s.width * 0.3), control: CGPoint(x: s.minX, y: s.maxY))
    strip.closeSubpath()
    scope.dropShadow(strip, color: RDColor.black.copy(alpha: 0.45), blur: bw * 0.008, dx: bw * 0.003, dy: bw * 0.004)
    scope.drawPath(strip, brush: .horizontalGradient([RDColor(0xFF8E949C), .white, RDColor(0xFFC9CED5), RDColor(0xFF7D838B), RDColor(0xFFE8EBEE)], startX: s.minX, endX: s.maxX))
    scope.drawPath(strip, brush: Textures.brushedBrush, alpha: 0.35, blend: .overlay)
    scope.bevel(strip, width: bw * 0.003, light: 0.6, dark: 0.5)
    scope.rotate(-90, pivot: s.center) {
        scope.text("AUTO REVERSE  ·  2 HEAD  ·  STEREO", s.midX, s.midY + bw * (G.compact ? 0.008 : 0.011), bw * (G.compact ? 0.022 : 0.03), RDColor(0xFF3A3E44), Faces.sansBold, .center, spacing: 0.18, emboss: 0.8)
    }

    let ax = x(G.compact ? 0.89 : 0.778)
    func tri(_ c: CGPoint, _ up: Bool, _ col: RDColor) {
        var p = Path()
        let r = bw * 0.017
        if up {
            p.move(to: CGPoint(x: c.x, y: c.y - r))
            p.addLine(to: CGPoint(x: c.x + r, y: c.y + r * 0.8))
            p.addLine(to: CGPoint(x: c.x - r, y: c.y + r * 0.8))
        } else {
            p.move(to: CGPoint(x: c.x, y: c.y + r))
            p.addLine(to: CGPoint(x: c.x + r, y: c.y - r * 0.8))
            p.addLine(to: CGPoint(x: c.x - r, y: c.y - r * 0.8))
        }
        p.closeSubpath()
        scope.drawPath(p, color: col)
    }
    let up = CGPoint(x: ax, y: y(0.10))
    let dn = CGPoint(x: ax, y: y(0.145))
    tri(up + CGPoint(x: 0, y: 1.5), true, RDColor.black.copy(alpha: 0.5))
    tri(up, true, playing ? saGreen : RDColor(0xFF1F3A1C))
    if playing { scope.glow(up, bw * 0.045, saGreen.copy(alpha: 0.3)) }
    tri(dn + CGPoint(x: 0, y: 1.5), false, RDColor.black.copy(alpha: 0.5))
    tri(dn, false, RDColor(0xFF3A1A12))
    scope.text("DIR", ax, y(0.18), bw * 0.018, ink.copy(alpha: 0.75), Faces.sansBold, .center, spacing: 0.15)

    let pnl = rrect(G.panel, bw * 0.025)
    scope.dropShadow(pnl, color: RDColor.white.copy(alpha: 0.12), blur: bw * 0.004, dy: bw * 0.004)
    scope.drawPath(pnl, brush: .verticalGradient([RDColor(0xFF1B1B1E), RDColor(0xFF0C0C0E)], startY: G.panel.minY, endY: G.panel.maxY))
    scope.innerShadow(pnl, color: .black, blur: bw * 0.012, dy: bw * 0.006)

    if let gr = G.grille {
        let gp = rrect(gr, bw * 0.03)
        scope.drawPath(gp, color: look.body.darken(0.35))
        scope.innerShadow(gp, color: RDColor.black.copy(alpha: 0.7), blur: bw * 0.01, dy: bw * 0.005)
        scope.speakerHoles(gr.deflate(bw * 0.02), pitch: bw * 0.028, holeR: bw * 0.0075, base: look.body, diagonal: true)
        scope.drawPath(gp, brush: .verticalGradient([RDColor.white.copy(alpha: 0.06), .transparent], startY: gr.minY, endY: gr.maxY))
    }

    let spk = rrect(G.speaker, bw * 0.02)
    scope.drawPath(spk, color: look.body.darken(0.35))
    scope.innerShadow(spk, color: RDColor.black.copy(alpha: 0.7), blur: bw * 0.008, dy: bw * 0.004)
    scope.speakerHoles(G.speaker.deflate(bw * 0.012), pitch: bw * 0.024, holeR: bw * 0.0065, base: look.body)
    scope.text("SPEAKER", G.speaker.midX, G.speaker.minY - bw * 0.012, bw * 0.018, ink.copy(alpha: 0.7), Faces.sansBold, .center, spacing: 0.2)

    scope.rotate(-90, pivot: CGPoint(x: x(0.985), y: y(0.7))) {
        scope.text("VOLUME", x(0.985), y(0.7) + bw * 0.008, bw * 0.021, ink.copy(alpha: 0.85), Faces.sansBold, .center, spacing: 0.2)
    }

    for sc in [CGPoint(x: x(0.035), y: y(0.03)), CGPoint(x: x(0.965), y: y(0.03)), CGPoint(x: x(0.035), y: yb(0.97)), CGPoint(x: x(0.72), y: yb(0.975))] {
        scope.screw(sc, radius: bw * 0.014)
    }
}

private func drawSaBarSlot(_ scope: DrawScope, _ G: SaGeo, _ look: SaLook) {
    let bw = G.bw
    scope.drawPath(rrect(CGRect(x: G.bar.minX - bw * 0.006, y: G.bar.minY + bw * 0.01, width: G.bar.width + bw * 0.012, height: G.body.minY + bw * 0.02 - (G.bar.minY + bw * 0.01)), bw * 0.01), color: RDColor(0xFF0E0E10))
    scope.drawPath(rrect(CGRect(x: G.wheel.minX, y: G.wheel.minY - bw * 0.01, width: max(1, G.wheel.width - bw * 0.01), height: G.wheel.height + bw * 0.02), bw * 0.012), color: RDColor(0xFF0E0E10))
    scope.drawPath(rrect(CGRect(x: G.cap.minX + bw * 0.01, y: G.cap.minY + bw * 0.02, width: max(1, G.cap.width - bw * 0.02), height: G.body.minY + bw * 0.02 - (G.cap.minY + bw * 0.02)), bw * 0.01), color: look.body.darken(0.6))
}

private func drawSaKey(_ scope: DrawScope, _ i: Int, _ r: CGRect, _ look: SaLook, pressed: Bool, active: Bool, one: Bool, upright: Bool) {
    let k = r.width
    let travel = pressed ? k * 0.05 : ((active && i == 1) ? k * 0.025 : 0)
    let skirt = rrect(r.deflate(k * 0.02).translate(0, k * 0.04), k * 0.12)
    scope.drawPath(skirt, color: RDColor.black.copy(alpha: 0.85))
    let faceR = r.deflate(k * 0.04).translate(0, travel)
    let face = rrect(faceR, k * 0.11)
    scope.drawPath(face, brush: .verticalGradient([RDColor(0xFF3A3A3F), RDColor(0xFF222225), RDColor(0xFF18181A)], startY: faceR.minY, endY: faceR.maxY))
    scope.drawPath(face, brush: Textures.grainBrush, alpha: 0.45, blend: .overlay)
    scope.drawPath(face, brush: .radialGradient([RDColor.white.copy(alpha: pressed ? 0.04 : 0.1), .transparent], center: faceR.topLeft + CGPoint(x: k * 0.3, y: k * 0.25), radius: k * 0.7))
    scope.drawPath(face, brush: .verticalGradient([RDColor.white.copy(alpha: 0.25), RDColor.black.copy(alpha: 0.5)], startY: faceR.minY, endY: faceR.maxY), style: .stroke(width: k * 0.02))
    if active && i == 1 {
        scope.drawPath(rrect(faceR.deflate(k * 0.035), k * 0.09), color: look.lit.copy(alpha: 0.9), style: .stroke(width: k * 0.025))
    }
    let col = active ? look.lit : look.icon
    let c = faceR.center
    scope.rotate(upright ? -90 : 0, pivot: c) {
        let ic = c + CGPoint(x: 0, y: -k * 0.08)
        let s = k * 0.36
        switch i {
        case 0:
            saTriangle(scope, ic + CGPoint(x: s * 0.1, y: 0), s * 0.42, right: false, col: col)
            saTriangle(scope, ic + CGPoint(x: -s * 0.32, y: 0), s * 0.42, right: false, col: col)
        case 1:
            saTriangle(scope, ic + CGPoint(x: -s * 0.28, y: 0), s * 0.42, right: true, col: col)
            scope.drawRect(col, topLeft: CGPoint(x: ic.x + s * 0.12, y: ic.y - s * 0.32), size: CGSize(width: s * 0.12, height: s * 0.64))
            scope.drawRect(col, topLeft: CGPoint(x: ic.x + s * 0.32, y: ic.y - s * 0.32), size: CGSize(width: s * 0.12, height: s * 0.64))
        case 2:
            saTriangle(scope, ic + CGPoint(x: -s * 0.1, y: 0), s * 0.42, right: true, col: col)
            saTriangle(scope, ic + CGPoint(x: s * 0.32, y: 0), s * 0.42, right: true, col: col)
        case 3:
            scope.drawRect(col, topLeft: CGPoint(x: ic.x - s * 0.3, y: ic.y - s * 0.3), size: CGSize(width: s * 0.6, height: s * 0.6))
        case 4:
            scope.shuffleIcon(ic, s * 0.95, col)
        default:
            scope.repeatIcon(ic, s * 0.95, col, one: one)
        }
        if active && i != 1 { scope.glow(ic, s, look.lit.copy(alpha: 0.18)) }
        let cap = ["PREV", "PLAY", "NEXT", "STOP", "SHUF", one ? "RPT 1" : "RPT"][i]
        scope.text(cap, c.x, c.y + k * 0.33, k * 0.15, col.copy(alpha: 0.85), Faces.condensed, .center, spacing: 0.06)
    }
}

private func saTriangle(_ scope: DrawScope, _ c: CGPoint, _ r: CGFloat, right: Bool, col: RDColor) {
    var p = Path()
    if right {
        p.move(to: CGPoint(x: c.x + r * 0.8, y: c.y))
        p.addLine(to: CGPoint(x: c.x - r * 0.6, y: c.y - r))
        p.addLine(to: CGPoint(x: c.x - r * 0.6, y: c.y + r))
    } else {
        p.move(to: CGPoint(x: c.x - r * 0.8, y: c.y))
        p.addLine(to: CGPoint(x: c.x + r * 0.6, y: c.y - r))
        p.addLine(to: CGPoint(x: c.x + r * 0.6, y: c.y + r))
    }
    p.closeSubpath()
    scope.drawPath(p, color: col)
}

private func drawSaBar(_ scope: DrawScope, _ r: CGRect, _ look: SaLook, pressed: Bool) {
    let d = pressed ? r.height * 0.35 : 0
    let b = CGRect(x: r.minX, y: r.minY + d, width: r.width, height: max(1, r.height - d))
    let p = rrect(b, r.height * 0.3, r.height * 0.3, 0, 0)
    scope.drawPath(p, brush: .verticalGradient([look.bar.lighten(0.35), look.bar, look.bar.darken(0.35)], startY: b.minY, endY: b.maxY))
    scope.drawPath(p, brush: Textures.grainBrush, alpha: 0.3, blend: .overlay)
    scope.drawLine(RDColor.white.copy(alpha: 0.6), start: CGPoint(x: b.minX + r.height * 0.3, y: b.minY + 1.5), end: CGPoint(x: b.maxX - r.height * 0.3, y: b.minY + 1.5), strokeWidth: 1.5)
    for j in 0...6 {
        let x = b.minX + b.width * (0.3 + CGFloat(j) * 0.066)
        scope.drawLine(look.bar.darken(0.4), start: CGPoint(x: x, y: b.minY + b.height * 0.25), end: CGPoint(x: x, y: b.minY + b.height * 0.6), strokeWidth: r.height * 0.06)
    }
}

private func drawSaCap(_ scope: DrawScope, _ r: CGRect, pressed: Bool) {
    let d = pressed ? r.height * 0.25 : 0
    let b = CGRect(x: r.minX, y: r.minY + d, width: r.width, height: max(1, r.height - d))
    let p = rrect(b, r.height * 0.2, r.height * 0.2, 0, 0)
    scope.clipPath(p) {
        scope.drawRect(.horizontalGradient([RDColor(0xFF55595F), RDColor(0xFFE9ECEF), RDColor(0xFFB8BDC3), RDColor(0xFF6A6F76), RDColor(0xFF3A3D42)], startX: b.minX, endX: b.maxX), topLeft: b.topLeft, size: b.size)
        let pitch = max(1.5, b.width / 18)
        var x = b.minX
        while x < b.maxX {
            let nx = ((x - b.minX) / b.width - 0.5) * 2
            let a = min(max(0.1, 1 - abs(nx)), 1)
            scope.drawLine(RDColor.black.copy(alpha: 0.4 * a), start: CGPoint(x: x, y: b.minY), end: CGPoint(x: x, y: b.maxY), strokeWidth: pitch * 0.35)
            x += pitch
        }
    }
    scope.drawLine(RDColor.white.copy(alpha: 0.7), start: CGPoint(x: b.minX + b.width * 0.15, y: b.minY + 1.2), end: CGPoint(x: b.maxX - b.width * 0.15, y: b.minY + 1.2), strokeWidth: 1.2)
}

private struct SaWheel: View {
    let G: SaGeo
    let onStep: (Int) -> Void

    @State private var offset: CGFloat = 0
    @State private var acc: CGFloat = 0
    @State private var lastY: CGFloat? = nil

    var body: some View {
        GeometryReader { geo in
            PixelCanvas { scope in
                let size = scope.size
                let wr = CGRect(x: size.width - G.wheel.width - (G.wheelTouch.maxX - G.wheel.maxX), y: 0, width: G.wheel.width, height: size.height)
                drawSaWheel(scope, wr: wr, offset: offset)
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
                        while acc >= step { acc += step; onStep(-1); Haptics.tick() }
                    }
                    .onEnded { _ in lastY = nil; acc = 0 }
            )
        }
    }
}

private func drawSaWheel(_ scope: DrawScope, wr: CGRect, offset: CGFloat) {
    let p = rrect(wr, wr.width * 0.35)
    scope.dropShadow(p, color: RDColor.black.copy(alpha: 0.6), blur: wr.width * 0.3, dx: wr.width * 0.15, dy: wr.width * 0.2)
    scope.clipPath(p) {
        scope.drawRect(.horizontalGradient([RDColor(0xFF2A2B2F), RDColor(0xFF9FA4AA), RDColor(0xFF3A3B40)], startX: wr.minX, endX: wr.maxX), topLeft: wr.topLeft, size: wr.size)
        let pitch = max(2, wr.width * 0.28)
        var y = wr.minY + offset.truncatingRemainder(dividingBy: pitch) - pitch
        while y < wr.maxY + pitch {
            let ny = min(max(0, (y - wr.minY) / wr.height), 1)
            let shade = max(0.05, 1 - abs(ny - 0.5) * 1.7)
            scope.drawLine(RDColor.black.copy(alpha: 0.55 * shade), start: CGPoint(x: wr.minX, y: y), end: CGPoint(x: wr.maxX, y: y), strokeWidth: pitch * 0.35)
            scope.drawLine(RDColor.white.copy(alpha: 0.3 * shade), start: CGPoint(x: wr.minX, y: y + pitch * 0.35), end: CGPoint(x: wr.maxX, y: y + pitch * 0.35), strokeWidth: pitch * 0.12)
            y += pitch
        }
        scope.drawRect(.verticalGradient([RDColor.black.copy(alpha: 0.6), .transparent, .transparent, RDColor.black.copy(alpha: 0.6)], startY: wr.minY, endY: wr.maxY), topLeft: wr.topLeft, size: wr.size)
    }
}

private func drawSaCassette(_ scope: DrawScope, _ G: SaGeo, np: NowPlaying, progress: CGFloat, t: CGFloat, raw: Bool) {
    let bw = G.bw
    let c = G.cassette
    scope.drawRect(.verticalGradient([RDColor(0xFF17171A), RDColor(0xFF0C0C0E)], startY: G.window.minY, endY: G.window.maxY), topLeft: G.window.topLeft, size: G.window.size)
    scope.drawRect(RDColor(0xFF2A2A2E), topLeft: CGPoint(x: G.window.minX, y: c.minY + c.height * 0.3), size: CGSize(width: c.minX - G.window.minX, height: c.height * 0.4))

    let shell = rrect(c, bw * 0.018)
    scope.dropShadow(shell, color: RDColor.black.copy(alpha: 0.8), blur: bw * 0.014, dx: bw * 0.004, dy: bw * 0.006)
    scope.drawPath(shell, brush: .horizontalGradient([RDColor(0xFF2C2C31), RDColor(0xFF1F1F23), RDColor(0xFF29292E)], startX: c.minX, endX: c.maxX))
    scope.drawPath(shell, brush: Textures.grainBrush, alpha: 0.4, blend: .overlay)

    var trap = Path()
    trap.move(to: CGPoint(x: c.minX, y: c.minY + c.height * 0.14))
    trap.addLine(to: CGPoint(x: c.minX + c.width * 0.09, y: c.minY + c.height * 0.2))
    trap.addLine(to: CGPoint(x: c.minX + c.width * 0.09, y: c.minY + c.height * 0.8))
    trap.addLine(to: CGPoint(x: c.minX, y: c.minY + c.height * 0.86))
    trap.closeSubpath()
    scope.drawPath(trap, color: RDColor(0xFF34343A))
    scope.bevel(trap, width: 1.5, light: 0.25, dark: 0.4)
    for f in [CGFloat(0.3), 0.5, 0.7] { scope.drawCircle(.black, radius: c.width * 0.022, center: CGPoint(x: c.minX + c.width * 0.05, y: c.minY + c.height * f)) }
    scope.drawLine(RDColor(0xFF3B2416), start: CGPoint(x: c.minX + c.width * 0.012, y: c.minY + c.height * 0.16), end: CGPoint(x: c.minX + c.width * 0.012, y: c.minY + c.height * 0.84), strokeWidth: c.width * 0.012)

    let L = G.label
    let lp = rrect(L, bw * 0.01)
    scope.drawPath(lp, color: RDColor(0xFFF3EBD8))
    scope.drawPath(lp, brush: Textures.fibreBrush, alpha: 0.28, blend: .overlay)
    scope.drawRect(RDColor(0xFFD7322A), topLeft: CGPoint(x: L.maxX - L.width * 0.075, y: L.minY), size: CGSize(width: L.width * 0.035, height: L.height))
    scope.drawRect(RDColor(0xFFE88A2A), topLeft: CGPoint(x: L.maxX - L.width * 0.035, y: L.minY), size: CGSize(width: L.width * 0.02, height: L.height))
    scope.rotate(-90, pivot: CGPoint(x: L.maxX - L.width * 0.1, y: L.maxY - L.height * 0.06)) {
        scope.text("INDEX", L.maxX - L.width * 0.1, L.maxY - L.height * 0.06, L.width * 0.04, RDColor(0xFFD7322A), Faces.sansBlack, spacing: 0.2)
    }

    let art = np.art?.cgImage
    let A = G.art
    if let art, raw {
        scope.dropShadow(rrect(A, 2), color: RDColor.black.copy(alpha: 0.4), blur: 4, dy: 2)
        scope.drawArtStyled(art, A)
        scope.drawRect(.linearGradient([RDColor.white.copy(alpha: 0.28), .transparent], start: A.topLeft, end: A.center), topLeft: A.topLeft, size: A.size)
    } else if let art {
        scope.drawArtStyled(art, A, alpha: 0.92, filter: desaturate(0.25), blend: .multiply)
        scope.drawRect(Textures.fibreBrush, topLeft: A.topLeft, size: A.size, alpha: 0.35, blend: .overlay)
        scope.drawRect(RDColor(0xFF2B2B2B).copy(alpha: 0.35), topLeft: A.topLeft, size: A.size, style: .stroke(width: 1))
    } else {
        scope.text("A", A.midX, A.midY + A.height * 0.3, A.height * 0.8, RDColor(0xFFD7322A), Faces.sansBlack, .center)
    }

    let textTop = A.maxY + L.height * 0.03
    let textBottom = L.maxY - L.height * 0.04
    let pen = RDColor(0xFF1B2A6B)
    let ruleCol = RDColor(0xFFE2847A)
    let col1 = A.minX + A.width * 0.42
    let col2 = A.minX + A.width * 0.82
    for x in [col1, col2] {
        scope.drawLine(ruleCol, start: CGPoint(x: x + 1.5, y: textTop), end: CGPoint(x: x + 1.5, y: textBottom), strokeWidth: 1.2)
    }
    scope.drawLine(ruleCol, start: CGPoint(x: A.minX - 1, y: textTop), end: CGPoint(x: A.minX - 1, y: textBottom), strokeWidth: 1)
    let span = max(10, textBottom - textTop)
    scope.rotate(-90, pivot: CGPoint(x: col1, y: textBottom)) {
        scope.text(np.hasTrack ? np.title : "Mixtape Vol. 1", col1 + L.height * 0.005, textBottom - A.width * 0.04, A.width * (G.compact ? 0.36 : 0.3), pen, Faces.cursive, maxWidth: span * 0.98)
    }
    scope.rotate(-90, pivot: CGPoint(x: col2, y: textBottom)) {
        scope.text(np.hasTrack ? np.artist : "play something", col2 + L.height * 0.005, textBottom - A.width * 0.04, A.width * (G.compact ? 0.27 : 0.22), pen.copy(alpha: 0.85), Faces.cursive, maxWidth: span * 0.98)
    }

    scope.text("A", G.reelWin.midX, L.minY + L.height * 0.06, L.width * 0.07, RDColor(0xFF2B2B2B), Faces.sansBlack, .center)
    scope.text("C-60", G.reelWin.midX, L.maxY - L.height * 0.025, L.width * 0.045, RDColor(0xFF2B2B2B), Faces.sansBlack, .center)

    let rw = G.reelWin
    let win = rrect(rw, rw.width * 0.5)
    scope.drawPath(win, color: RDColor(0xFF0F0F12))
    let hub = c.width * 0.085
    let maxPack = c.width * 0.27
    func pack(_ f: CGFloat) -> CGFloat { sqrt(hub * hub + (maxPack * maxPack - hub * hub) * f) }
    let ra = pack(1 - min(max(0, progress), 1))
    let rb = pack(min(max(0, progress), 1))

    scope.clipPath(win) {
        for (cc, rad) in [(G.reelA, ra), (G.reelB, rb)] {
            scope.drawCircle(.radialGradient([RDColor(0xFF5A3A26), RDColor(0xFF3C2416), RDColor(0xFF2A190F)], center: cc, radius: rad), radius: rad, center: cc)
            for k in 1...7 {
                scope.drawCircle(RDColor.black.copy(alpha: 0.12), radius: hub + (rad - hub) * CGFloat(k) / 8, center: cc, style: .stroke(width: 0.8))
            }
            scope.drawCircle(RDColor.white.copy(alpha: 0.08), radius: rad * 0.94, center: cc, style: .stroke(width: rad * 0.05))
        }
        scope.drawLine(RDColor(0xFF3B2416).copy(alpha: 0.8), start: CGPoint(x: G.reelA.x - ra, y: G.reelA.y), end: CGPoint(x: G.reelB.x - rb, y: G.reelB.y), strokeWidth: 1.4)
        scope.drawRect(RDColor(0xFF8090A8).copy(alpha: 0.08), topLeft: rw.topLeft, size: rw.size)
    }
    drawSaHub(scope, G.reelA, hub, -t * 300 * (hub / ra) * 2.2)
    drawSaHub(scope, G.reelB, hub, -t * 300 * (hub / rb) * 2.2)

    let tw = G.tapeWin
    scope.drawRect(RDColor.white.copy(alpha: 0.06), topLeft: tw.topLeft, size: tw.size)
    scope.drawRect(RDColor.white.copy(alpha: 0.35), topLeft: tw.topLeft, size: tw.size, style: .stroke(width: 1.2))
    for j in 0...10 {
        let yy = tw.minY + tw.height * CGFloat(j) / 10
        let long = j % 5 == 0
        scope.drawLine(RDColor.white.copy(alpha: 0.7), start: CGPoint(x: tw.maxX, y: yy), end: CGPoint(x: tw.maxX - tw.width * (long ? 0.2 : 0.1), y: yy), strokeWidth: 1)
        if long {
            scope.rotate(-90, pivot: CGPoint(x: tw.maxX - tw.width * 0.26, y: yy)) {
                scope.text("\(100 - j * 10)", tw.maxX - tw.width * 0.26, yy, tw.width * 0.11, RDColor.white.copy(alpha: 0.8), Faces.sansBold, .center)
            }
        }
    }
    scope.bevel(win, width: 1.5, light: 0.3, dark: 0.5)
    for sc in [
        CGPoint(x: c.minX + c.width * 0.06, y: c.minY + c.height * 0.03),
        CGPoint(x: c.maxX - c.width * 0.035, y: c.minY + c.height * 0.03),
        CGPoint(x: c.minX + c.width * 0.06, y: c.maxY - c.height * 0.03),
        CGPoint(x: c.maxX - c.width * 0.035, y: c.maxY - c.height * 0.03),
    ] {
        scope.screw(sc, radius: c.width * 0.022)
    }
}

private func drawSaHub(_ scope: DrawScope, _ c: CGPoint, _ r: CGFloat, _ deg: CGFloat) {
    scope.drawCircle(.radialGradient([.white, RDColor(0xFFD4D4D4)], center: c, radius: r), radius: r, center: c)
    scope.rotate(deg, pivot: c) {
        for i in 0..<6 {
            scope.rotate(CGFloat(i) * 60, pivot: c) {
                scope.drawRect(RDColor(0xFF2A2A2E), topLeft: CGPoint(x: c.x - r * 0.11, y: c.y - r * 0.98), size: CGSize(width: r * 0.22, height: r * 0.3))
            }
        }
    }
    scope.drawCircle(RDColor(0xFFBDBDBD), radius: r * 0.45, center: c, style: .stroke(width: r * 0.1))
}

private func drawSaGlass(_ scope: DrawScope, _ G: SaGeo, _ look: SaLook) {
    let w = rrect(G.window, G.bw * 0.02)
    scope.clipPath(w) {
        scope.drawRect(RDColor(0xFF1A2130).copy(alpha: 0.22), topLeft: G.window.topLeft, size: G.window.size)
        scope.drawRect(
            .linearGradient(
                [.transparent, RDColor.white.copy(alpha: 0.10), .transparent, .transparent, RDColor.white.copy(alpha: 0.05), .transparent],
                start: G.window.topLeft, end: GPointOffset(G.window.topLeft, G.window.width * 1.1, G.window.height * 0.7)
            ),
            topLeft: G.window.topLeft, size: G.window.size
        )
    }
    scope.glassGlare(w, strength: 1.1)
    scope.innerShadow(w, color: RDColor.black.copy(alpha: 0.8), blur: G.bw * 0.02, dy: G.bw * 0.01)
}

private func GPointOffset(_ p: CGPoint, _ dx: CGFloat, _ dy: CGFloat) -> CGPoint {
    CGPoint(x: p.x + dx, y: p.y + dy)
}


// ------------------------------------------------------------------ widget: the player lying on its side

/// Lying on its side (rotated a quarter turn clockwise): the body's width runs down the widget and its length
/// stretches across the full width. Only the volume wheel sticks out downward.
private func saWidgetXf(_ w: CGFloat, _ h: CGFloat) -> (G: SaGeo, cx: CGFloat, cy: CGFloat) {
    let mTop: CGFloat = 0.01, mBot: CGFloat = 0.04, m: CGFloat = 0.05
    let bw = min(h / (1 + mTop + mBot), w * 0.99 / (1 / saAspect + 2 * m))
    let tall = w * 0.99 - 2 * bw * m
    return (SaGeo(bw: bw, tall: tall, compact: true), w / 2, bw * (mTop + 0.5))
}

/// Canvas rect -> widget rect (quarter turn clockwise about the canvas center).
private func saWidgetMap(_ x: (G: SaGeo, cx: CGFloat, cy: CGFloat), _ r: CGRect) -> CGRect {
    func pt(_ px: CGFloat, _ py: CGFloat) -> CGPoint { CGPoint(x: x.cx - (py - x.G.ch / 2), y: x.cy + (px - x.G.cw / 2)) }
    let a = pt(r.minX, r.minY), b = pt(r.maxX, r.maxY)
    return CGRect(x: min(a.x, b.x), y: min(a.y, b.y), width: abs(a.x - b.x), height: abs(a.y - b.y))
}

let sideAWidget = SkinWidget(layout: { w, h in
    let x = saWidgetXf(w, h)
    // keys run right-to-left once rotated, so PREV / PLAY / NEXT are slots 5, 4, 3
    return WidgetGeometry(screen: saWidgetMap(x, x.G.window), buttons: [5, 4, 3].map { saWidgetMap(x, x.G.keys[$0].inflate(x.G.bw * 0.02)) })
}) { s, f in
    let x = saWidgetXf(s.size.width, s.size.height)
    let G = x.G
    let look = saLook(f.variant, custom: f.custom)
    // the player lies on the same dark surface as in the app (on iOS the plate behind it would be bare black)
    drawBackdrop(s)
    s.translate(x.cx - G.cw / 2, x.cy - G.ch / 2) {
        s.rotate(90, pivot: CGPoint(x: G.cw / 2, y: G.ch / 2)) {
            drawSaBody(s, G, look, playing: f.np.isPlaying)
            drawSaCassette(s, G, np: f.np, progress: CGFloat(f.np.progress()), t: f.t, raw: f.rawArt)
            drawSaGlass(s, G, look)
            for i in 0..<6 {
                let k = G.keys[5 - i]
                let active = i == 1 ? f.np.isPlaying : i == 4 ? f.np.shuffle : i == 5 ? f.np.repeatMode != .off : false
                s.translate(k.minX, k.minY) {
                    drawSaKey(s, i, CGRect(origin: .zero, size: k.size), look, pressed: false, active: active, one: f.np.repeatMode == .one, upright: true)
                }
            }
            s.translate(G.bar.minX, G.bar.minY) { drawSaBar(s, CGRect(origin: .zero, size: G.bar.size), look, pressed: f.np.isPlaying) }
            s.translate(G.cap.minX, G.cap.minY) { drawSaCap(s, CGRect(origin: .zero, size: G.cap.size), pressed: false) }
            drawSaWheel(s, wr: G.wheel, offset: 0)
        }
    }
}
