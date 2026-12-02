import SwiftUI

private struct AwFinish {
    let plate: RDColor
    let ink: RDColor
    let dial: RDColor
}

private let awVariants = [
    Variant(name: "Silver", swatch: RDColor(0xFFCDD0D4)),
    Variant(name: "Champagne", swatch: RDColor(0xFFD9C7A0)),
    Variant(name: "Black", swatch: RDColor(0xFF2A2B2E)),
]
private let awFinishes = [
    AwFinish(plate: RDColor(0xFFC9CCD1), ink: RDColor(0xFF26282C), dial: RDColor(0xFF7FE3FF)),
    AwFinish(plate: RDColor(0xFFD6C39A), ink: RDColor(0xFF3A2C14), dial: RDColor(0xFFFFC35A)),
    AwFinish(plate: RDColor(0xFF2A2B2E), ink: RDColor(0xFFD7D9DD), dial: RDColor(0xFF7FFFB0)),
]
private let walnut = RDColor(0xFF5B3520)

private func awFinish(_ variant: Int, custom: RDColor?) -> AwFinish {
    guard let custom else {
        let n = awFinishes.count
        return awFinishes[((variant % n) + n) % n]
    }
    return AwFinish(plate: custom, ink: custom.brightness() < 0.45 ? RDColor(0xFFD7D9DD) : RDColor(0xFF26282C), dial: awFinishes[0].dial)
}

private struct AwLayout {
    let woods: [CGRect]
    let plate: CGRect
    let dial: CGRect
    let meters: [CGRect]
    let volume: CGRect
    let tuning: CGRect
    let small: [CGRect]
    let toggles: [CGRect]
    let power: CGRect
    let lamp: CGPoint
    let jack: CGPoint
    let u: CGFloat
}

private func awLayout(_ s: DeviceScope, form: Form) -> AwLayout {
    let w = s.w
    let h = s.h
    if case .landscape = form {
        let cheek = max(s.safeLeft, w * 0.05)
        let rCheek = max(s.safeRight, w * 0.05)
        let woods = [CGRect(x: 0, y: 0, width: cheek, height: h), CGRect(x: w - rCheek, y: 0, width: rCheek, height: h)]
        let plate = CGRect(x: cheek, y: 0, width: w - rCheek - cheek, height: h)
        let pw = plate.width
        let top = h * 0.08
        let bottom = h * 0.46
        let mW = (bottom - top) * 1.1
        let m0 = CGRect(x: plate.minX + pw * 0.04, y: top, width: mW, height: bottom - top)
        let meters = [m0, m0.translate(mW + pw * 0.015, 0)]
        let dial = CGRect(x: meters[1].maxX + pw * 0.025, y: top, width: plate.maxX - pw * 0.04 - (meters[1].maxX + pw * 0.025), height: bottom - top)
        let kr = h * 0.2
        let volume = CGRect(center: CGPoint(x: plate.minX + pw * 0.14, y: h * 0.73), radius: kr)
        let tuning = CGRect(center: CGPoint(x: plate.maxX - pw * 0.14, y: h * 0.73), radius: kr * 1.1)
        let small = [CGRect(center: CGPoint(x: plate.minX + pw * 0.3, y: h * 0.68), radius: kr * 0.45), CGRect(center: CGPoint(x: plate.minX + pw * 0.4, y: h * 0.68), radius: kr * 0.45)]
        let tw = h * 0.07
        let toggles = (0..<6).map { i in CGRect(center: CGPoint(x: plate.minX + pw * (0.46 + CGFloat(i) * 0.054), y: h * 0.66), radius: tw) }
        return AwLayout(
            woods: woods, plate: plate, dial: dial, meters: meters, volume: volume, tuning: tuning, small: small, toggles: toggles,
            power: CGRect(x: plate.minX + pw * 0.29, y: h * 0.85, width: pw * 0.08, height: h * 0.07),
            lamp: CGPoint(x: dial.maxX - dial.width * 0.05, y: dial.minY + dial.height * 0.15),
            jack: CGPoint(x: plate.minX + pw * 0.45, y: h * 0.88),
            u: h
        )
    }

    let tabletopTop: CGFloat?
    let tabletopBottom: CGFloat?
    if case .tabletop(let ht, let hb) = form { tabletopTop = ht; tabletopBottom = hb } else { tabletopTop = nil; tabletopBottom = nil }

    let capT = max(s.safeTop, w * 0.07)
    let capB = max(s.safeBottom, w * 0.07)
    let woods = [CGRect(x: 0, y: 0, width: w, height: capT), CGRect(x: 0, y: h - capB, width: w, height: capB)]
    let plate = CGRect(x: 0, y: capT, width: w, height: h - capB - capT)
    let dial = CGRect(x: w * 0.06, y: capT + w * 0.07, width: w * 0.88, height: w * 0.42)
    let mTop = dial.maxY + w * 0.05
    var mh = w * 0.34
    if let ht = tabletopTop { mh = min(mh, ht - mTop - w * 0.03) }
    let meters = [CGRect(x: w * 0.06, y: mTop, width: w * 0.425, height: mh), CGRect(x: w * 0.515, y: mTop, width: w * 0.425, height: mh)]
    let ctl = (tabletopBottom ?? meters[0].maxY) + w * 0.04
    let avail = h - capB - ctl
    let kr = min(w * 0.14, avail * 0.22)
    let ky = ctl + kr * 1.15
    let volume = CGRect(center: CGPoint(x: w * 0.19, y: ky), radius: kr)
    let tuning = CGRect(center: CGPoint(x: w * 0.81, y: ky), radius: kr * 1.08)
    let small = [CGRect(center: CGPoint(x: w * 0.43, y: ky - kr * 0.45), radius: kr * 0.34), CGRect(center: CGPoint(x: w * 0.57, y: ky - kr * 0.45), radius: kr * 0.34)]
    let ty = ctl + avail * 0.72
    let tw = min(w * 0.055, avail * 0.11)
    let toggles = (0..<6).map { i in CGRect(center: CGPoint(x: w * (0.1 + CGFloat(i) * 0.16), y: ty), radius: tw) }
    return AwLayout(
        woods: woods, plate: plate, dial: dial, meters: meters, volume: volume, tuning: tuning, small: small, toggles: toggles,
        power: CGRect(x: w * 0.44, y: ky + kr * 0.2, width: w * 0.12, height: kr * 0.35),
        lamp: CGPoint(x: dial.maxX - dial.width * 0.06, y: dial.minY + dial.height * 0.13),
        jack: CGPoint(x: w * 0.5, y: h - capB - avail * 0.07),
        u: w
    )
}

let AnalogWoodSkin = Skin(
    id: "analogwood",
    name: "Analog Wood 74",
    inspiredBy: "70s stereo receiver",
    era: "1974",
    variants: awVariants,
    device: { env in AnyView(AnalogWoodDevice(env: env)) },
    tips: [
        "Toggles: ◀◀ PLAY ▶▶ skip and play; SHUFFLE and REPEAT light lamps in the dial; SKINS opens themes.",
        "Turn VOLUME for volume. Turn TUNING to scrub through the song; the dial needle shows where you are.",
        "The VU meters swing with the actual music.",
        "Tap the dial glass to see the cover in full color.",
    ],
    tipLook: TipLooks.AnalogWood
)

private struct AnalogWoodDevice: View {
    let env: SkinEnv

    var body: some View {
        let np = env.np
        let fin = awFinish(env.variant, custom: env.custom)

        DeviceBox { s in
            let L = awLayout(s, form: env.form)

            PixelCanvas { scope in
                drawAwBody(scope, L, fin: fin, np: np)
            }
            .at(CGRect(x: 0, y: 0, width: s.w, height: s.h))
            .allowsHitTesting(false)

            AnimatedPixelCanvas(np: np, needPos: true, needFrame: true) { scope, pos, nowMs, _ in
                drawDial(scope, np: np, pos: pos, fin: fin, timeMs: nowMs, raw: env.rawArt)
            }
            .at(L.dial)
            .allowsHitTesting(false)

            ArtTapZone(env: env, scope: s) { np.art != nil ? L.dial : nil }

            ForEach(0..<L.meters.count, id: \.self) { i in
                AnimatedPixelCanvas(np: np, needMusic: true, spinUpSeconds: 0.9) { scope, _, _, snap in
                    drawVu(scope, label: i == 0 ? "LEFT" : "RIGHT", clock: snap, band: i * 3)
                }
                .at(L.meters[i])
                .allowsHitTesting(false)
            }

            KnobControl(stepDegrees: 28, cap: fin.plate.lighten(0.3)) { d in
                if d > 0 { env.actions.volumeUp() } else { env.actions.volumeDown() }
            }.at(L.volume)

            KnobControl(stepDegrees: 14, cap: fin.plate.lighten(0.3)) { d in
                env.actions.seekBy(Int64(d) * 5_000)
            }.at(L.tuning)

            let acts: [() -> Void] = [
                { env.actions.previous() }, { env.actions.playPause() }, { env.actions.next() },
                { env.actions.toggleShuffle() }, { env.actions.cycleRepeat() }, { env.actions.openMenu() },
            ]
            let ups = [false, np.isPlaying, false, np.shuffle, np.repeatMode != .off, false]
            ForEach(0..<L.toggles.count, id: \.self) { i in
                ToggleControl(onClick: acts[i], up: ups[i]).at(L.toggles[i])
            }
            MenuAnchor(env: env, rect: L.toggles[5])

            Pressable(onClick: { env.actions.playPause() }) { scope, pressed in
                let rr = rrect(CGRect(origin: .zero, size: scope.size), scope.size.height * 0.2)
                if !pressed { scope.dropShadow(rr, blur: 6, dy: 4) }
                scope.drawPath(rr, brush: .verticalGradient([fin.plate.lighten(0.4), fin.plate.darken(pressed ? 0.3 : 0.15)], startY: 0, endY: scope.size.height))
                scope.text("POWER", scope.size.width / 2, scope.size.height * 0.62, scope.size.height * 0.32, fin.ink, Faces.sansBold, .center, spacing: 0.1)
            }.at(L.power)
        }
    }
}

private func drawAwBody(_ scope: DrawScope, _ L: AwLayout, fin: AwFinish, np: NowPlaying) {
    let u = L.u
    for r in L.woods { drawWood(scope, r) }
    scope.brushedMetal(rrect(L.plate, 0), tint: fin.plate, strength: 0.5)
    scope.drawRect(.verticalGradient([RDColor.black.copy(alpha: 0.35), .transparent], startY: L.plate.minY, endY: L.plate.minY + u * 0.02), topLeft: L.plate.topLeft, size: CGSize(width: L.plate.width, height: u * 0.02))
    scope.recess(rrect(L.dial.inflate(u * 0.012), u * 0.012), fill: .black, depth: u * 0.012)
    for m in L.meters { scope.recess(rrect(m.inflate(u * 0.01), u * 0.01), fill: .black, depth: u * 0.01) }

    scope.text("VOLUME", L.volume.midX, L.volume.maxY + u * 0.04, u * 0.026, fin.ink, Faces.sansBold, .center, spacing: 0.2)
    scope.text("TUNING", L.tuning.midX, L.tuning.maxY + u * 0.04, u * 0.026, fin.ink, Faces.sansBold, .center, spacing: 0.2)
    for (i, s) in ["BASS", "TREBLE"].enumerated() {
        scope.knob(L.small[i].center, radius: L.small[i].width / 2 * 0.9, rotation: -40 + CGFloat(i) * 70, cap: fin.plate.lighten(0.3))
        scope.text(s, L.small[i].midX, L.small[i].maxY + u * 0.03, u * 0.02, fin.ink, Faces.sansBold, .center, spacing: 0.15)
    }

    let tl = ["◀◀", "PLAY", "▶▶", "SHUFFLE", np.repeatMode == .one ? "REPEAT 1" : "REPEAT", "SKINS"]
    for (i, r) in L.toggles.enumerated() {
        scope.text(tl[i], r.midX, r.maxY + u * 0.035, u * 0.022, fin.ink, Faces.sansBold, .center, spacing: 0.12)
        let on: Bool? = switch i {
        case 1: np.isPlaying
        case 3: np.shuffle
        case 4: np.repeatMode != .off
        default: nil
        }
        if let on {
            let lc = CGPoint(x: r.midX, y: r.minY - u * 0.02)
            scope.drawCircle(RDColor.black.copy(alpha: 0.45), radius: u * 0.009, center: lc)
            scope.drawCircle(on ? RDColor(0xFFFFB13B) : RDColor(0xFF4A3412), radius: u * 0.0065, center: lc)
            if on { scope.glow(lc, u * 0.03, RDColor(0xFFFFB13B)) }
        }
    }

    scope.text("ANALOG WOOD", L.dial.minX, L.dial.minY - u * 0.02, u * 0.03, fin.ink, Faces.serifBold, spacing: 0.25)
    scope.text("MODEL 74 · AM/FM STEREO RECEIVER", L.dial.maxX, L.dial.minY - u * 0.02, u * 0.02, fin.ink.copy(alpha: 0.7), Faces.sansBold, .right, spacing: 0.12)

    scope.drawCircle(RDColor(0xFF0A0A0C), radius: u * 0.02, center: L.jack)
    scope.drawCircle(.sweepGradient([.white, RDColor(0xFF8A9099), .white], center: L.jack), radius: u * 0.034, center: L.jack, style: .stroke(width: u * 0.01))
    scope.text("PHONES", L.jack.x, L.jack.y + u * 0.06, u * 0.02, fin.ink, Faces.sansBold, .center, spacing: 0.15)

    for sc in [
        CGPoint(x: L.plate.minX + u * 0.025, y: L.plate.minY + u * 0.025),
        CGPoint(x: L.plate.maxX - u * 0.025, y: L.plate.minY + u * 0.025),
        CGPoint(x: L.plate.minX + u * 0.025, y: L.plate.maxY - u * 0.025),
        CGPoint(x: L.plate.maxX - u * 0.025, y: L.plate.maxY - u * 0.025),
    ] {
        scope.screw(sc, radius: u * 0.012)
    }
}

private func drawWood(_ scope: DrawScope, _ r: CGRect) {
    scope.drawRect(.linearGradient([RDColor(0xFF6E4029), walnut, RDColor(0xFF3A1F12), walnut], start: r.topLeft, end: r.bottomRight), topLeft: r.topLeft, size: r.size)
    scope.clipRect(r.minX, r.minY, r.maxX, r.maxY) {
        var rnd = SeededRandom(42)
        let horizontal = r.width > r.height
        let len = horizontal ? r.width : r.height
        let across = horizontal ? r.height : r.width
        for _ in 0..<70 {
            let base = CGFloat(rnd.nextFloat())
            let a = CGFloat(rnd.nextFloat()) * 0.6 + 0.2
            let phase = CGFloat(rnd.nextFloat()) * 6
            var t: CGFloat = 0
            var pth = Path()
            var first = true
            while t <= len {
                let o = base * across + sin(t / max(1, len) * 9 + phase) * across * 0.04
                let p = horizontal ? CGPoint(x: r.minX + t, y: r.minY + o) : CGPoint(x: r.minX + o, y: r.minY + t)
                if first {
                    pth.move(to: p)
                    first = false
                } else {
                    pth.addLine(to: p)
                }
                t += 10
            }
            scope.drawPath(pth, color: RDColor.black.copy(alpha: 0.12 * a), style: .stroke(width: 1.4))
        }
    }
    scope.drawRect(.verticalGradient([RDColor.white.copy(alpha: 0.12), .transparent, RDColor.black.copy(alpha: 0.2)], startY: r.minY, endY: r.maxY), topLeft: r.topLeft, size: r.size)
}

private func drawDial(_ scope: DrawScope, np: NowPlaying, pos: Int64, fin: AwFinish, timeMs: Int64, raw: Bool) {
    scope.drawRect(.verticalGradient([RDColor(0xFF05080A), RDColor(0xFF0A1418), RDColor(0xFF05080A)], startY: 0, endY: scope.size.height))
    let glowC = fin.dial
    scope.drawRect(.verticalGradient([.transparent, glowC.copy(alpha: 0.10), .transparent], startY: 0, endY: scope.size.height * 0.6))

    if let img = np.art?.cgImage {
        let side = scope.size.height * 0.96
        let c = CGPoint(x: scope.size.width * 0.6, y: scope.size.height / 2)
        let r = CGRect(center: c, radius: side / 2)
        scope.clipRect(0, 0, scope.size.width, scope.size.height) {
            scope.drawLayer {
                if raw {
                    scope.drawArtStyled(img, r, alpha: 0.9)
                } else {
                    scope.drawArtStyled(img, r, alpha: 0.5, filter: monoTint(glowC))
                }
                scope.drawRect(
                    .radialGradient([.black, .black, RDColor.black.copy(alpha: raw ? 0.7 : 0.45), .transparent], center: c, radius: side * 0.52),
                    blend: .dstIn
                )
            }
        }
    }

    let l = scope.size.width * 0.1
    let r = scope.size.width * 0.95
    let y0 = scope.size.height * 0.16
    let fm = [88, 90, 92, 94, 96, 98, 100, 102, 104, 106, 108]
    for i in 0...50 {
        let x = l + (r - l) * CGFloat(i) / 50
        let major = i % 5 == 0
        scope.drawLine(glowC.copy(alpha: major ? 0.95 : 0.55), start: CGPoint(x: x, y: y0), end: CGPoint(x: x, y: y0 + scope.size.height * (major ? 0.13 : 0.07)), strokeWidth: major ? 2.5 : 1.3)
    }
    for (i, f) in fm.enumerated() {
        scope.text("\(f)", l + (r - l) * CGFloat(i) / CGFloat(fm.count - 1), y0 + scope.size.height * 0.25, scope.size.height * 0.1, glowC, Faces.sansBold, .center)
    }
    scope.text("FM", scope.size.width * 0.04, y0 + scope.size.height * 0.25, scope.size.height * 0.08, glowC.copy(alpha: 0.7), Faces.sansBold, .center)
    let am = [53, 60, 70, 80, 100, 120, 140, 160]
    for (i, f) in am.enumerated() {
        scope.text("\(f)", l + (r - l) * CGFloat(i) / CGFloat(am.count - 1), y0 + scope.size.height * 0.42, scope.size.height * 0.08, glowC.copy(alpha: 0.6), Faces.sansBold, .center)
    }

    let p = np.durationMs > 0 ? min(max(0, CGFloat(pos) / CGFloat(np.durationMs)), 1) : 0
    let nx = l + (r - l) * p
    scope.drawLine(RDColor(0xFFFF5A1F).copy(alpha: 0.35), start: CGPoint(x: nx, y: scope.size.height * 0.05), end: CGPoint(x: nx, y: scope.size.height * 0.62), strokeWidth: 10)
    scope.drawLine(RDColor(0xFFFF6A2B), start: CGPoint(x: nx, y: scope.size.height * 0.05), end: CGPoint(x: nx, y: scope.size.height * 0.62), strokeWidth: 3)

    let lamp = CGPoint(x: scope.size.width * 0.9, y: scope.size.height * 0.07)
    if np.isPlaying { scope.glow(lamp, scope.size.height * 0.08, RDColor(0xFFFF4A3A)) }
    scope.text("STEREO", lamp.x, lamp.y + scope.size.height * 0.03, scope.size.height * 0.075, np.isPlaying ? RDColor(0xFFFF6A5A) : RDColor(0xFF3A1A18), Faces.sansBold, .center, spacing: 0.15)

    let lampOn = RDColor(0xFFFFC35A)
    let lampOff = RDColor(0xFF3A2A12)
    let rptOn = np.repeatMode != .off
    if np.shuffle { scope.glow(CGPoint(x: scope.size.width * 0.52, y: scope.size.height * 0.07), scope.size.height * 0.07, lampOn) }
    scope.text("SHUFFLE", scope.size.width * 0.52, scope.size.height * 0.1, scope.size.height * 0.07, np.shuffle ? lampOn : lampOff, Faces.sansBold, .center, spacing: 0.12)
    if rptOn { scope.glow(CGPoint(x: scope.size.width * 0.71, y: scope.size.height * 0.07), scope.size.height * 0.07, lampOn) }
    scope.text(np.repeatMode == .one ? "REPEAT 1" : "REPEAT", scope.size.width * 0.71, scope.size.height * 0.1, scope.size.height * 0.07, rptOn ? lampOn : lampOff, Faces.sansBold, .center, spacing: 0.12)

    let strip = CGRect(x: scope.size.width * 0.05, y: scope.size.height * 0.68, width: scope.size.width * 0.9, height: scope.size.height * 0.24)
    scope.drawRect(RDColor(0xFF020304), topLeft: strip.topLeft, size: strip.size)
    let px = strip.height / 10.0
    let s = PixelFont.clean(np.hasTrack ? "\(np.title) - \(np.artist)   ".uppercased() : "TUNE TO A STATION   ")
    let tw = PixelFont.width(s, px: px)
    let off = marquee(timeMs: timeMs, textW: tw, boxW: strip.width * 0.96, pxPerSec: px * 16)
    scope.clipRect(strip.minX, strip.minY, strip.maxX, strip.maxY) {
        PixelFont.drawPixelText(scope, s, origin: CGPoint(x: strip.minX + strip.width * 0.02 - off, y: strip.minY + px * 1.5), px: px, color: glowC)
        if off > 0 {
            PixelFont.drawPixelText(scope, s, origin: CGPoint(x: strip.minX + strip.width * 0.02 - off + tw + strip.width * 0.3, y: strip.minY + px * 1.5), px: px, color: glowC)
        }
    }
    scope.glassGlare(rrect(CGRect(origin: .zero, size: scope.size), 0), strength: 1.3)
}

private func drawVu(_ scope: DrawScope, label: String, clock: MusicSnapshot?, band: Int) {
    scope.drawRect(.verticalGradient([RDColor(0xFFFFF4D6), RDColor(0xFFF6DFA6)], startY: 0, endY: scope.size.height))
    scope.drawRect(.radialGradient([RDColor(0xFFFFE6A0).copy(alpha: 0.6), .transparent], center: CGPoint(x: scope.size.width / 2, y: scope.size.height * 0.8), radius: scope.size.width * 0.7))
    let pivot = CGPoint(x: scope.size.width / 2, y: scope.size.height * 1.12)
    let rad = min(scope.size.height * 0.92, scope.size.width * 0.62)
    let sweep: CGFloat = 90
    let start: CGFloat = 270 - sweep / 2
    let arcTl = CGPoint(x: pivot.x - rad, y: pivot.y - rad)
    scope.drawArc(RDColor(0xFF2B2015), startAngle: start, sweepAngle: sweep * 0.7, useCenter: false, topLeft: arcTl, size: CGSize(width: rad * 2, height: rad * 2), style: .stroke(width: 2.2))
    scope.drawArc(RDColor(0xFFD0231B), startAngle: start + sweep * 0.7, sweepAngle: sweep * 0.3, useCenter: false, topLeft: arcTl, size: CGSize(width: rad * 2, height: rad * 2), style: .stroke(width: 6))

    let marks = ["20", "10", "7", "5", "3", "1", "0", "+1", "+2", "+3"]
    for i in 0...9 {
        let a = (start + sweep * CGFloat(i) / 9) * .pi / 180
        let col = i >= 6 ? RDColor(0xFFD0231B) : RDColor(0xFF2B2015)
        scope.drawLine(col, start: CGPoint(x: pivot.x + cos(a) * rad * 0.9, y: pivot.y + sin(a) * rad * 0.9), end: CGPoint(x: pivot.x + cos(a) * rad, y: pivot.y + sin(a) * rad), strokeWidth: 1.6)
        scope.text(marks[i], pivot.x + cos(a) * rad * 1.1, pivot.y + sin(a) * rad * 1.1 + scope.size.height * 0.03, scope.size.height * 0.075, col, Faces.sansBold, .center)
    }
    scope.text("VU", scope.size.width / 2, scope.size.height * 0.68, scope.size.height * 0.13, RDColor(0xFF2B2015), Faces.serifBold, .center)
    scope.text(label, scope.size.width * 0.08, scope.size.height * 0.93, scope.size.height * 0.07, RDColor(0xFF2B2015), Faces.sansBold, spacing: 0.15)

    let level = clock.map { min(max(0, CGFloat($0.level(band, 6) * 0.85 + $0.beat() * 0.15)), 1) } ?? 0
    let a = (start + sweep * level) * .pi / 180
    let tip = CGPoint(x: pivot.x + cos(a) * rad * 1.02, y: pivot.y + sin(a) * rad * 1.02)
    scope.drawLine(RDColor.black.copy(alpha: 0.2), start: pivot + CGPoint(x: 3, y: 2), end: tip + CGPoint(x: 3, y: 2), strokeWidth: 2.5)
    scope.drawLine(RDColor(0xFF15100A), start: pivot, end: tip, strokeWidth: 2.2, cap: .round)
    scope.innerShadow(rrect(CGRect(origin: .zero, size: scope.size), 0), color: RDColor.black.copy(alpha: 0.55), blur: scope.size.height * 0.06, dy: scope.size.height * 0.03)
    scope.glassGlare(rrect(CGRect(origin: .zero, size: scope.size), 0), strength: 1)
}


// ------------------------------------------------------------------ widget: slim receiver strip

let analogWoodWidget = SkinWidget(layout: { w, h in
    let cheek = w * 0.05
    let dial = CGRect(x: cheek + w * 0.03, y: h * 0.1, width: w - 2 * (cheek + w * 0.03), height: h * 0.45)
    let tw = h * 0.13
    return WidgetGeometry(screen: dial, buttons: (0..<3).map { i in rectAround(CGPoint(x: w * (0.38 + CGFloat(i) * 0.12), y: h * 0.77), tw) })
}) { s, f in
    let size = s.size
    let fin = awFinish(f.variant, custom: f.custom)
    let cheek = size.width * 0.05
    drawWood(s, CGRect(x: 0, y: 0, width: cheek, height: size.height))
    drawWood(s, CGRect(x: size.width - cheek, y: 0, width: cheek, height: size.height))
    s.brushedMetal(rrect(CGRect(x: cheek, y: 0, width: size.width - 2 * cheek, height: size.height), 0), tint: fin.plate, strength: 0.5)
    let d = f.geo.screen
    s.recess(rrect(d.inflate(3), 3), fill: .black, depth: 3)
    s.translate(d.minX, d.minY) { s.drawIntoLcd(d.size) { drawDial(s, np: f.np, pos: f.np.livePosition(), fin: fin, timeMs: f.timeMs, raw: f.rawArt) } }
    s.knob(CGPoint(x: size.width * 0.17, y: size.height * 0.77), radius: size.height * 0.15, rotation: 0, cap: fin.plate.lighten(0.3))
    s.knob(CGPoint(x: size.width * 0.83, y: size.height * 0.77), radius: size.height * 0.15, rotation: 30, cap: fin.plate.lighten(0.3))
    let labels = ["◀◀", f.np.isPlaying ? "PAUSE" : "PLAY", "▶▶"]
    for (i, r) in f.geo.buttons.enumerated() {
        let c = r.center
        let w = r.width
        s.drawCircle(.radialGradient([RDColor(0xFFF4F4F4), RDColor(0xFF8C8C90)], center: c, radius: w * 0.4), radius: w * 0.3, center: c)
        let tip = CGPoint(x: c.x, y: c.y + (i == 1 && f.np.isPlaying ? -w * 0.35 : w * 0.35))
        s.drawLine(RDColor(0xFFDCDCDC), start: c, end: tip, strokeWidth: w * 0.13, cap: .round)
        s.drawCircle(.white, radius: w * 0.1, center: tip)
        s.text(labels[i], c.x, r.maxY + size.height * 0.08, size.height * 0.06, fin.ink, Faces.sansBold, .center)
    }
}
