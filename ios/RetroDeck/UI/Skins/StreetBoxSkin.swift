import SwiftUI

private let sbVariants = [
    Variant(name: "Midnight", swatch: RDColor(0xFF1B1C1F)),
    Variant(name: "Chrome", swatch: RDColor(0xFF9EA4AC)),
    Variant(name: "Candy Red", swatch: RDColor(0xFFB0222C)),
]
private let chromeHi = RDColor(0xFFE6E9ED)
private let vfdColor = RDColor(0xFF52F5E9)
private let sbRed = RDColor(0xFFE0283C)

private struct SbLayout {
    let keys: [CGRect]
    let display: CGRect
    let deck: CGRect
    let tape: CGRect
    let speakers: [CGPoint]
    let spR: CGFloat
    let tweeters: [CGPoint]
    let u: CGFloat
    let screws: [CGPoint]

    var modeKeys: [CGRect] {
        let top = display.maxY + u * 0.025
        let bottom = deck.minY - u * 0.025
        let kh = min(bottom - top, u * 0.1)
        let right = display.maxX
        let kw = min(display.width * 0.17, u * 0.17)
        return (0..<3).map { i in
            let l = right - CGFloat(3 - i) * kw - CGFloat(2 - i) * u * 0.01
            return CGRect(x: l, y: top, width: kw, height: kh)
        }
    }
}

private func sbLayout(_ s: DeviceScope, form: Form) -> SbLayout {
    let w = s.w
    let h = s.h
    if case .landscape = form {
        let spR = min(h * 0.36, w * 0.145)
        let l = CGPoint(x: max(s.safeLeft, 0) + w * 0.02 + spR, y: h * 0.56)
        let r = CGPoint(x: w - max(s.safeRight, 0) - w * 0.02 - spR, y: h * 0.56)
        let cl = l.x + spR + w * 0.03
        let cr = r.x - spR - w * 0.03
        let cw = cr - cl
        let kh = h * 0.16
        let gap = cw * 0.02
        let kw = (cw - gap * 5) / 6
        let keys = (0..<6).map { i in CGRect(x: cl + CGFloat(i) * (kw + gap), y: h * 0.04, width: kw, height: kh) }
        let display = CGRect(x: cl, y: h * 0.24, width: cw, height: h * 0.22)
        let th = h * 0.3
        let tape = CGRect(x: w / 2 - th * 0.79, y: h * 0.63, width: th * 1.58, height: th)
        return SbLayout(
            keys: keys, display: display, deck: tape.inflate(th * 0.08), tape: tape, speakers: [l, r], spR: spR,
            tweeters: [CGPoint(x: l.x, y: h * 0.1), CGPoint(x: r.x, y: h * 0.1)], u: h, screws: [CGPoint(x: w * 0.5, y: h * 0.97)]
        )
    }

    let tabletopTop: CGFloat?
    let tabletopBottom: CGFloat?
    if case .tabletop(let ht, let hb) = form { tabletopTop = ht; tabletopBottom = hb } else { tabletopTop = nil; tabletopBottom = nil }

    let top = max(s.safeTop, 0) + w * 0.03
    let kh = w * 0.15
    let gap = w * 0.015
    let kw = (w * 0.88 - gap * 5) / 6
    let keys = (0..<6).map { i in CGRect(x: w * 0.06 + CGFloat(i) * (kw + gap), y: top, width: kw, height: kh) }
    let display = CGRect(x: w * 0.06, y: top + kh + w * 0.05, width: w * 0.88, height: w * 0.32)
    var th = w * 0.36
    let tapeTop = display.maxY + w * 0.17
    if let ht = tabletopTop { th = min(th, ht - tapeTop - w * 0.05) }
    let tape = CGRect(x: w / 2 - th * 0.79, y: tapeTop, width: th * 1.58, height: th)
    let deck = tape.inflate(th * 0.08)
    let spTop = (tabletopBottom ?? deck.maxY) + w * 0.05
    let avail = h - spTop - max(s.safeBottom, 0) - w * 0.03
    let speakers: [CGPoint]
    let spR: CGFloat
    if avail > w * 1.05 && tabletopTop == nil {
        spR = min(w * 0.4, avail / 4.2)
        speakers = [CGPoint(x: w / 2, y: spTop + avail * 0.27), CGPoint(x: w / 2, y: spTop + avail * 0.73)]
    } else {
        spR = min(w * 0.23, avail * 0.46)
        speakers = [CGPoint(x: w * 0.27, y: spTop + avail / 2), CGPoint(x: w * 0.73, y: spTop + avail / 2)]
    }
    return SbLayout(
        keys: keys, display: display, deck: deck, tape: tape, speakers: speakers, spR: spR, tweeters: [], u: w,
        screws: [CGPoint(x: w * 0.03, y: display.minY), CGPoint(x: w * 0.97, y: display.minY), CGPoint(x: w * 0.03, y: h - w * 0.03), CGPoint(x: w * 0.97, y: h - w * 0.03)]
    )
}

let StreetBoxSkin = Skin(
    id: "streetbox",
    name: "StreetBox 88",
    inspiredBy: "80s boombox stereo",
    era: "80s",
    variants: sbVariants,
    device: { env in AnyView(StreetBoxDevice(env: env)) },
    tips: [
        "Top keys: REW, PLAY, F.FWD, STOP and volume.",
        "SHUFFLE and REPEAT light up when on; SKINS opens the theme menu.",
        "The woofers and the spectrum analyzer react to the actual music.",
        "Tap the cover on the cassette label to see the original image.",
    ],
    tipLook: TipLooks.StreetBox
)

private struct StreetBoxDevice: View {
    let env: SkinEnv

    var body: some View {
        let np = env.np
        let bodyColor = sbVariants.pick(variant: env.variant, custom: env.custom)

        DeviceBox { s in
            let L = sbLayout(s, form: env.form)

            PixelCanvas { scope in
                drawSbBody(scope, L, bodyColor)
            }
            .at(CGRect(x: 0, y: 0, width: s.w, height: s.h))
            .allowsHitTesting(false)

            AnimatedPixelCanvas(np: np, needPos: true, needFrame: true, needMusic: true, spinUpSeconds: 0.25) { scope, pos, nowMs, snap in
                drawVfd(scope, np: np, pos: pos, clock: snap, timeMs: nowMs)
            }
            .at(L.display)
            .allowsHitTesting(false)

            AnimatedPixelCanvas(np: np, needPos: true, needMusic: true, spinUpSeconds: 0.25) { scope, pos, _, snap in
                let local = CGRect(x: L.tape.minX - L.deck.minX, y: L.tape.minY - L.deck.minY, width: L.tape.width, height: L.tape.height)
                let prog: CGFloat = np.durationMs > 0 ? CGFloat(pos) / CGFloat(np.durationMs) : 0
                drawDoor(scope, tape: local, np: np, progress: prog, t: CGFloat(snap.t), raw: env.rawArt)
            }
            .at(L.deck)
            .allowsHitTesting(false)

            ForEach(0..<L.speakers.count, id: \.self) { i in
                AnimatedPixelCanvas(np: np, needMusic: true, spinUpSeconds: 0.25) { scope, _, _, snap in
                    drawWoofer(scope, beat: CGFloat(snap.beat()), energy: CGFloat(snap.energy))
                }
                .at(CGRect(center: L.speakers[i], radius: L.spR))
                .allowsHitTesting(false)
            }

            ArtTapZone(env: env, scope: s) {
                np.art != nil ? cassetteArtRect(L.tape) : nil
            }

            let mk = L.modeKeys
            let keyFace = RDColor(0xFF2E3036)
            RubberKey(onClick: { env.actions.toggleShuffle() }, face: keyFace, caption: "SHUFFLE", captionColor: chromeHi, lit: np.shuffle, icon: { scope, c, sz, col in
                scope.shuffleIcon(c, sz, col)
            }).at(mk[0])

            RubberKey(onClick: { env.actions.cycleRepeat() }, face: keyFace, caption: np.repeatMode == .one ? "REPEAT 1" : "REPEAT", captionColor: chromeHi, lit: np.repeatMode != .off, icon: { scope, c, sz, col in
                scope.repeatIcon(c, sz, col)
            }).at(mk[1])

            MenuAnchor(env: env, rect: mk[2])
            RubberKey(onClick: { env.actions.openMenu() }, face: keyFace, caption: "SKINS", captionColor: chromeHi, icon: { scope, c, sz, col in
                scope.drawRect(col, topLeft: c - CGPoint(x: sz * 0.45, y: sz * 0.3), size: CGSize(width: sz * 0.9, height: sz * 0.12))
                scope.drawRect(col, topLeft: c - CGPoint(x: sz * 0.45, y: sz * 0.05), size: CGSize(width: sz * 0.9, height: sz * 0.12))
                scope.drawRect(col, topLeft: c - CGPoint(x: sz * 0.45, y: -sz * 0.2), size: CGSize(width: sz * 0.9, height: sz * 0.12))
            }).at(mk[2])

            let k = [("◀◀", "REW"), ("▶", "PLAY"), ("▶▶", "F.FWD"), ("■", "STOP"), ("–", "VOL"), ("+", "VOL")]
            let acts: [() -> Void] = [{ env.actions.previous() }, { env.actions.playPause() }, { env.actions.next() }, { env.actions.stop() }, { env.actions.volumeDown() }, { env.actions.volumeUp() }]
            ForEach(0..<L.keys.count, id: \.self) { i in
                KeyControl(
                    onClick: acts[i],
                    face: i == 1 ? sbRed : (i >= 4 ? RDColor(0xFF3A3C42) : chromeHi),
                    glyph: k[i].0,
                    glyphColor: (i == 1 || i >= 4) ? .white : RDColor(0xFF1B1C1F),
                    latched: i == 1 && np.isPlaying,
                    caption: k[i].1
                ).at(L.keys[i])
            }
        }
    }
}

private func drawSbBody(_ scope: DrawScope, _ L: SbLayout, _ body: RDColor) {
    let u = L.u
    scope.plastic(rrect(CGRect(origin: .zero, size: scope.size), 0), base: body, light: 0.1, grain: 0.8, gloss: 0.05)
    scope.drawRect(Textures.grainBrush, alpha: 0.6, blend: .overlay)
    for y in [L.display.minY - u * 0.025, L.deck.maxY + u * 0.025] {
        scope.drawRect(.verticalGradient([.white, chromeHi, RDColor(0xFF7C838C), chromeHi], startY: y, endY: y + u * 0.012), topLeft: CGPoint(x: 0, y: y), size: CGSize(width: scope.size.width, height: u * 0.012))
    }
    let kb = CGRect(x: L.keys.first!.minX, y: L.keys.first!.minY, width: L.keys.last!.maxX - L.keys.first!.minX, height: L.keys.last!.maxY - L.keys.first!.minY).inflate(u * 0.012)
    scope.drawPath(rrect(kb, u * 0.01), color: RDColor.black.copy(alpha: 0.8))

    let dp = rrect(L.display.inflate(u * 0.015), u * 0.02)
    scope.dropShadow(dp, blur: u * 0.015, dy: u * 0.01)
    scope.drawPath(dp, brush: .verticalGradient([chromeHi, RDColor(0xFF7C838C)], startY: L.display.minY, endY: L.display.maxY))

    let df = rrect(L.deck.inflate(u * 0.012), u * 0.015)
    scope.drawPath(df, brush: .linearGradient([chromeHi, RDColor(0xFF6E747C), chromeHi], start: L.deck.topLeft, end: L.deck.bottomRight))

    let mk0 = L.modeKeys[0]
    scope.text("STREETBOX 88", L.display.minX, mk0.midY + u * 0.015, u * 0.04, chromeHi, Faces.sansBlackItalic, spacing: 0.1, maxWidth: max(20, mk0.minX - L.display.minX - u * 0.02), emboss: 1)
    if L.tweeters.isEmpty {
        scope.text("STEREO RADIO CASSETTE RECORDER", L.display.minX, mk0.midY + u * 0.045, u * 0.018, chromeHi.copy(alpha: 0.7), Faces.sansBold, spacing: 0.1)
    }

    for c in L.speakers {
        let outer = circlePath(c, L.spR * 1.06)
        scope.dropShadow(outer, blur: u * 0.02, dy: u * 0.01)
        scope.drawCircle(.sweepGradient([chromeHi, RDColor(0xFF6E747C), .white, RDColor(0xFF6E747C), chromeHi], center: c), radius: L.spR * 1.06, center: c)
        scope.drawCircle(RDColor(0xFF0B0B0D), radius: L.spR, center: c)
        scope.innerShadow(circlePath(c, L.spR), color: .black, blur: L.spR * 0.06, dy: L.spR * 0.03)
        for i in 0..<6 {
            scope.rotate(CGFloat(i) * 60, pivot: c) {
                scope.screw(c + CGPoint(x: 0, y: -L.spR * 1.03), radius: u * 0.009)
            }
        }
    }
    for c in L.tweeters {
        let r = L.spR * 0.22
        scope.drawCircle(.sweepGradient([chromeHi, RDColor(0xFF6E747C), chromeHi], center: c), radius: r * 1.2, center: c)
        scope.speakerHoles(CGRect(center: c, radius: r), pitch: r / 3.5, holeR: r / 12, base: RDColor(0xFF8A9099), circular: true)
    }
    for sc in L.screws { scope.screw(sc, radius: u * 0.012) }
}

private func drawWoofer(_ scope: DrawScope, beat: CGFloat, energy: CGFloat) {
    let c = scope.center
    let r = scope.size.minDimension / 2 * 0.98
    let k = 1 + beat * 0.06
    scope.drawCircle(.radialGradient([RDColor(0xFF2A2B2F), RDColor(0xFF111214), RDColor(0xFF3A3B40), RDColor(0xFF0E0F11)], center: c, radius: r), radius: r, center: c)
    let cr = r * 0.82 * k
    scope.drawCircle(.radialGradient([RDColor(0xFF3A3C42), RDColor(0xFF1C1D21), RDColor(0xFF2A2C31)], center: c + CGPoint(x: 0, y: -cr * 0.1), radius: cr), radius: cr, center: c)
    scope.drawCircle(Textures.grainBrush, radius: cr, center: c, alpha: 0.5, blend: .overlay)
    for i in 0..<24 {
        scope.rotate(CGFloat(i) * 15, pivot: c) {
            scope.drawLine(RDColor.white.copy(alpha: 0.025), start: c + CGPoint(x: 0, y: -cr * 0.3), end: c + CGPoint(x: 0, y: -cr), strokeWidth: 1.5)
        }
    }
    scope.drawCircle(RDColor.white.copy(alpha: 0.06 + beat * 0.06), radius: cr, center: c, style: .stroke(width: r * 0.02))
    let dr = r * 0.28 * k
    scope.dropShadow(circlePath(c, dr), blur: dr * 0.3, dy: dr * 0.15)
    scope.drawCircle(.radialGradient([.white, RDColor(0xFFB9BEC5), RDColor(0xFF5E636B)], center: c + CGPoint(x: -dr * 0.3, y: -dr * 0.35), radius: dr * 1.3), radius: dr, center: c)
    if energy > 0 { scope.drawCircle(RDColor.white.copy(alpha: beat * 0.12), radius: r, center: c) }
}

private func drawVfd(_ scope: DrawScope, np: NowPlaying, pos: Int64, clock: MusicSnapshot?, timeMs: Int64, compact: Bool = false) {
    scope.drawRect(RDColor(0xFF040708))
    scope.drawRect(.verticalGradient([RDColor(0xFF0B1A1C), RDColor(0xFF030506)], startY: 0, endY: scope.size.height))
    let px = scope.size.height / 30.0
    let ghost = vfdColor.copy(alpha: 0.05)

    let title = PixelFont.clean(np.hasTrack ? "\(np.title) * \(np.artist)".uppercased() : "TUNE IN * PLAY SOMETHING") + "     "
    let tw = PixelFont.width(title, px: px)
    let off = marquee(timeMs: timeMs, textW: tw, boxW: scope.size.width * 0.96, pxPerSec: px * 18)
    scope.clipRect(scope.size.width * 0.02, 0, scope.size.width * 0.98, px * 9) {
        PixelFont.drawPixelText(scope, title, origin: CGPoint(x: scope.size.width * 0.02 - off, y: px * 1.2), px: px, color: vfdColor)
        if off > 0 {
            PixelFont.drawPixelText(scope, title, origin: CGPoint(x: scope.size.width * 0.02 - off + tw + scope.size.width * 0.3, y: px * 1.2), px: px, color: vfdColor)
        }
    }

    let t = String(format: "%d:%02d", pos / 60000, (pos / 1000) % 60)
    let sp = px * 0.7
    let y = scope.size.height - px * 6.5
    // the small widget display uses short labels so they never collide; the app keeps the full ones
    let state = compact ? (np.isPlaying ? ">" : "||") : (np.isPlaying ? "TAPE >" : "TAPE ||")
    var modeParts: [String] = []
    if np.shuffle { modeParts.append(compact ? "S" : "SHUF") }
    if np.repeatMode == .one { modeParts.append(compact ? "R1" : "RPT1") } else if np.repeatMode == .all { modeParts.append(compact ? "R" : "RPT") }
    let modes = modeParts.joined(separator: " ")

    let left = scope.size.width * 0.02
    let right = scope.size.width * 0.98
    let tW = PixelFont.width(t, px: sp)
    let sW = PixelFont.width(state, px: sp)
    PixelFont.drawPixelText(scope, state, origin: CGPoint(x: left, y: y), px: sp, color: vfdColor)
    PixelFont.drawPixelText(scope, t, origin: CGPoint(x: right - tW, y: y), px: sp, color: vfdColor)
    if !modes.isEmpty {
        let mW = PixelFont.width(modes, px: sp)
        let free0 = left + sW + sp * 3
        let free1 = right - tW - sp * 3
        if free1 - free0 >= mW {
            PixelFont.drawPixelText(scope, modes, origin: CGPoint(x: (free0 + free1) / 2 - mW / 2, y: y), px: sp, color: RDColor(0xFFFFB13B))
        }
    }

    let bands = 16
    let segs = 10
    let area = CGRect(x: scope.size.width * 0.02, y: px * 10.5, width: scope.size.width * 0.96, height: scope.size.height - px * 18.5)
    let bw = area.width / CGFloat(bands)
    let sh = area.height / CGFloat(segs)
    for b in 0..<bands {
        let lvl = Int((clock?.level(b, bands) ?? (np.isPlaying ? 0.5 : 0.05)) * Float(segs))
        for s in 0..<segs {
            let col = s >= 8 ? RDColor(0xFFFF5A6E) : vfdColor
            let tl = CGPoint(x: area.minX + CGFloat(b) * bw + bw * 0.14, y: area.maxY - CGFloat(s + 1) * sh + sh * 0.18)
            let sz = CGSize(width: bw * 0.72, height: sh * 0.64)
            if s < lvl {
                scope.drawRect(col.copy(alpha: 0.22), topLeft: tl - CGPoint(x: sz.width * 0.15, y: sz.height * 0.25), size: CGSize(width: sz.width * 1.3, height: sz.height * 1.5))
                scope.drawRect(col, topLeft: tl, size: sz)
            } else {
                scope.drawRect(ghost, topLeft: tl, size: sz)
            }
        }
    }

    var x: CGFloat = 0
    while x < scope.size.width {
        scope.drawLine(RDColor.black.copy(alpha: 0.25), start: CGPoint(x: x, y: 0), end: CGPoint(x: x, y: scope.size.height), strokeWidth: 1)
        x += max(1, px * 0.5)
    }
    scope.glassGlare(rrect(CGRect(origin: .zero, size: scope.size), 0), strength: 1.2)
}


// ------------------------------------------------------------------ widget: mini boombox

let streetBoxWidget = SkinWidget(layout: { w, h in
    let spR = min(h * 0.34, w * 0.12)
    let cl = spR * 2 + h * 0.14
    let cr = w - spR * 2 - h * 0.14
    let display = CGRect(x: cl, y: h * 0.1, width: cr - cl, height: h * 0.42)
    let kw = (cr - cl - 8) / 3
    let keys = (0..<3).map { i in CGRect(x: cl + CGFloat(i) * (kw + 4), y: h * 0.62, width: kw, height: h * 0.28) }
    return WidgetGeometry(screen: display, buttons: keys)
}) { s, f in
    let size = s.size
    let body = sbVariants.pick(variant: f.variant, custom: f.custom)
    let shell = rrect(CGRect(origin: .zero, size: size), size.height * 0.12)
    s.plastic(shell, base: body, light: 0.1, grain: 0.8)
    s.drawPath(shell, brush: .linearGradient([chromeHi, RDColor(0xFF6E747C), chromeHi], start: .zero, end: CGPoint(x: size.width, y: size.height)), style: .stroke(width: 4))
    let spR = min(size.height * 0.34, size.width * 0.12)
    for c in [CGPoint(x: size.height * 0.07 + spR, y: size.height / 2), CGPoint(x: size.width - size.height * 0.07 - spR, y: size.height / 2)] {
        s.drawCircle(.sweepGradient([chromeHi, RDColor(0xFF6E747C), .white, RDColor(0xFF6E747C), chromeHi], center: c), radius: spR * 1.06, center: c)
        s.translate(c.x - spR, c.y - spR) { s.drawIntoLcd(CGSize(width: spR * 2, height: spR * 2)) { drawWoofer(s, beat: 0, energy: 0) } }
    }
    let d = f.geo.screen
    s.recess(rrect(d.inflate(3), 4), fill: .black, depth: 3)
    s.translate(d.minX, d.minY) { s.drawIntoLcd(d.size) { drawVfd(s, np: f.np, pos: f.np.livePosition(), clock: nil, timeMs: f.timeMs, compact: true) } }
    let glyphs = ["◀◀", f.np.isPlaying ? "❚❚" : "▶", "▶▶"]
    for (i, k) in f.geo.buttons.enumerated() {
        s.pianoKey(k, face: i == 1 ? sbRed : chromeHi, pressed: false, depth: k.height * 0.16, latched: i == 1 && f.np.isPlaying)
        s.text(glyphs[i], k.midX, k.midY + k.height * 0.05, k.height * 0.36, i == 1 ? .white : RDColor(0xFF1B1C1F), Faces.sansBlack, .center)
    }
}
