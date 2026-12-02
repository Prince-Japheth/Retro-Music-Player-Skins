import SwiftUI

private let sdVariants = [
    Variant(name: "Silver", swatch: RDColor(0xFFD3D7DC)),
    Variant(name: "Graphite", swatch: RDColor(0xFF5A5E66)),
    Variant(name: "Ice Blue", swatch: RDColor(0xFF9FC3DA)),
]
private let sdAmber = RDColor(0xFFFFB13B)
private let sdAmberInk = RDColor(0xFF3A2200)

private struct SdLayout {
    let lid: CGPoint
    let lidR: CGFloat
    let window: CGRect
    let lcd: CGRect
    let keys: [CGRect]
    let hold: CGRect
    let volDn: CGRect
    let volUp: CGRect
    let u: CGFloat
    let shuffle: CGRect
    let repeatMode: CGRect

    var latch: CGRect {
        CGRect(x: lid.x + lidR * 0.58, y: lid.y + lidR * 0.84, width: lidR * 0.44, height: lidR * 0.21)
    }
}

private func sdLayout(_ s: DeviceScope, form: Form) -> SdLayout {
    let w = s.w
    let h = s.h
    if case .landscape = form {
        let d = h * 0.9
        let lid = CGPoint(x: max(s.safeLeft, 0) + w * 0.03 + d / 2, y: h / 2)
        let px = lid.x + d / 2 + w * 0.05
        let pw = w - s.safeRight - w * 0.04 - px
        let lcd = CGRect(x: px, y: h * 0.1, width: pw, height: h * 0.34)
        let kr = min(pw / 10, h * 0.085) * 1.16
        let ky = lcd.maxY + h * 0.2
        let keys = (0..<4).map { i in CGRect(center: CGPoint(x: px + pw * (0.125 + CGFloat(i) * 0.25), y: ky), radius: kr * (i == 2 ? 1.25 : 1)) }
        return SdLayout(
            lid: lid, lidR: d / 2, window: CGRect(center: lid, radius: d * 0.33), lcd: lcd, keys: keys,
            hold: CGRect(x: px, y: h * 0.8, width: pw * 0.2, height: h * 0.07),
            volDn: CGRect(center: CGPoint(x: px + pw * 0.72, y: h * 0.84), radius: kr * 0.6),
            volUp: CGRect(center: CGPoint(x: px + pw * 0.9, y: h * 0.84), radius: kr * 0.6),
            u: h,
            shuffle: CGRect(center: CGPoint(x: px + pw * 0.36, y: h * 0.84), radius: kr * 0.6),
            repeatMode: CGRect(center: CGPoint(x: px + pw * 0.52, y: h * 0.84), radius: kr * 0.6)
        )
    }

    let tabletopTop: CGFloat?
    let tabletopBottom: CGFloat?
    if case .tabletop(let ht, let hb) = form { tabletopTop = ht; tabletopBottom = hb } else { tabletopTop = nil; tabletopBottom = nil }

    let top = max(s.safeTop, 0) + w * 0.04
    var d = w * 0.94
    if let ht = tabletopTop { d = min(d, ht - top - w * 0.04) }
    let lid = CGPoint(x: w / 2, y: top + d / 2)
    let pTop = (tabletopBottom ?? (top + d)) + w * 0.06
    let avail = h - pTop - max(s.safeBottom, 0)
    let lcd = CGRect(x: w * 0.1, y: pTop, width: w * 0.8, height: min(w * 0.3, avail * 0.36))
    let kr = min(w * 0.075, avail * 0.11) * 1.16
    let ky = lcd.maxY + (avail - lcd.height) * 0.36
    let keys = (0..<4).map { i in CGRect(center: CGPoint(x: w * (0.18 + CGFloat(i) * 0.213), y: ky), radius: kr * (i == 2 ? 1.25 : 1)) }
    let by = lcd.maxY + (avail - lcd.height) * 0.74
    return SdLayout(
        lid: lid, lidR: d / 2, window: CGRect(center: lid, radius: d * 0.33), lcd: lcd, keys: keys,
        hold: CGRect(x: w * 0.08, y: by - w * 0.035, width: w * 0.16, height: w * 0.07),
        volDn: CGRect(center: CGPoint(x: w * 0.72, y: by), radius: kr * 0.6),
        volUp: CGRect(center: CGPoint(x: w * 0.87, y: by), radius: kr * 0.6),
        u: w,
        shuffle: CGRect(center: CGPoint(x: w * 0.38, y: by), radius: kr * 0.6),
        repeatMode: CGRect(center: CGPoint(x: w * 0.53, y: by), radius: kr * 0.6)
    )
}

let SpinDiscSkin = Skin(
    id: "spindisc",
    name: "SpinDisc 99",
    inspiredBy: "Portable CD player",
    era: "late 90s",
    variants: sdVariants,
    device: { env in AnyView(SpinDiscDevice(env: env)) },
    tips: [
        "SKIP, STOP and the blue PLAY/PAUSE key work like the real thing. Flip HOLD to lock the keys.",
        "PLAY MODE toggles shuffle; REPEAT cycles repeat. The LCD shows SHUF / RPT.",
        "The disc spins up and coasts to a stop on pause. The LCD shows your phone's battery.",
        "OPEN · SKINS opens themes. Tap the disc to turn it into a picture disc.",
    ],
    tipLook: TipLooks.SpinDisc
)

private struct SpinDiscDevice: View {
    let env: SkinEnv

    @ObservedObject private var battery = BatteryMonitor.shared
    @State private var hold = false

    var body: some View {
        let np = env.np
        let bodyColor = sdVariants.pick(variant: env.variant, custom: env.custom)
        let art = np.art?.cgImage
        let batt = battery.state

        DeviceBox { s in
            let L = sdLayout(s, form: env.form)

            PixelCanvas { scope in
                drawSdBody(scope, L, bodyColor)
            }
            .at(CGRect(x: 0, y: 0, width: s.w, height: s.h))
            .allowsHitTesting(false)

            AnimatedPixelCanvas(np: np, needMusic: true, spinUpSeconds: 1.8) { scope, _, _, snap in
                drawDiscWindow(scope, np: np, art: art, t: CGFloat(snap.t), raw: env.rawArt)
            }
            .at(L.window)
            .allowsHitTesting(false)

            ArtTapZone(env: env, scope: s) { L.window }
            MenuAnchor(env: env, rect: L.latch)

            AnimatedPixelCanvas(np: np, needPos: true, needFrame: true) { scope, pos, timeMs, _ in
                drawSdLcd(scope, np: np, pos: pos, hold: hold, battery: batt, timeMs: timeMs)
            }
            .at(L.lcd)
            .allowsHitTesting(false)

            let glyphs = ["⏮\u{FE0E}", "■", np.isPlaying ? "❚❚" : "▶\u{FE0E}", "⏭\u{FE0E}"]
            let acts: [() -> Void] = [{ env.actions.previous() }, { env.actions.stop() }, { env.actions.playPause() }, { env.actions.next() }]
            ForEach(0..<4, id: \.self) { i in
                DomeButton(
                    onClick: acts[i],
                    color: i == 2 ? RDColor(0xFF2B8FD6) : bodyColor.darken(0.12),
                    label: glyphs[i],
                    labelColor: i == 2 ? RDColor.white.copy(alpha: 0.9) : RDColor(0xFF2A2E35),
                    gloss: 0.35,
                    enabled: !hold
                ).at(L.keys[i])
            }

            DomeButton(onClick: { env.actions.volumeDown() }, color: bodyColor.darken(0.2), label: "–", labelColor: RDColor(0xFF2A2E35), gloss: 0.3, enabled: !hold)
                .at(L.volDn)
            DomeButton(onClick: { env.actions.volumeUp() }, color: bodyColor.darken(0.2), label: "+", labelColor: RDColor(0xFF2A2E35), gloss: 0.3, enabled: !hold)
                .at(L.volUp)
            SlideSwitch(on: hold, onToggle: { hold.toggle() }, track: RDColor(0xFF3C4048), knobColor: RDColor(0xFFE9ECEF), onColor: RDColor(0xFFFF6A3D))
                .at(L.hold)

            Pressable(onClick: { env.actions.toggleShuffle() }, enabled: !hold) { scope, p in
                let r = scope.size.minDimension / 2 / 1.16
                scope.domeButton(scope.center, radius: r, color: bodyColor.darken(0.2), pressed: p, gloss: 0.3)
                scope.shuffleIcon(scope.center + CGPoint(x: 0, y: p ? r * 0.04 : 0), r * 0.9, np.shuffle ? RDColor(0xFF0E6FB8) : RDColor(0xFF2A2E35))
            }.at(L.shuffle)

            Pressable(onClick: { env.actions.cycleRepeat() }, enabled: !hold) { scope, p in
                let r = scope.size.minDimension / 2 / 1.16
                scope.domeButton(scope.center, radius: r, color: bodyColor.darken(0.2), pressed: p, gloss: 0.3)
                scope.repeatIcon(scope.center + CGPoint(x: 0, y: p ? r * 0.04 : 0), r * 0.9, np.repeatMode != .off ? RDColor(0xFF0E6FB8) : RDColor(0xFF2A2E35), one: np.repeatMode == .one)
            }.at(L.repeatMode)

            RubberKey(
                onClick: { env.actions.openMenu() },
                face: RDColor(0xFF4A505A),
                caption: "OPEN · SKINS",
                captionColor: bodyColor.red < 0.5 ? RDColor(0xFFD8DCE2) : RDColor(0xFF3F454E),
                icon: { scope, c, sz, col in
                    var tri = Path()
                    tri.move(to: CGPoint(x: c.x, y: c.y - sz * 0.45))
                    tri.addLine(to: CGPoint(x: c.x + sz * 0.45, y: c.y + sz * 0.1))
                    tri.addLine(to: CGPoint(x: c.x - sz * 0.45, y: c.y + sz * 0.1))
                    tri.closeSubpath()
                    scope.drawPath(tri, color: col)
                    scope.drawRect(col, topLeft: CGPoint(x: c.x - sz * 0.45, y: c.y + sz * 0.22), size: CGSize(width: sz * 0.9, height: sz * 0.18))
                }
            ).at(L.latch)
        }
    }
}

private func drawSdBody(_ scope: DrawScope, _ L: SdLayout, _ body: RDColor) {
    let u = L.u
    scope.plastic(rrect(CGRect(origin: .zero, size: scope.size), 0), base: body.darken(0.1), light: 0.12, grain: 0.4, gloss: 0.1)
    let hinge = rrect(CGRect(x: L.lid.x - L.lidR * 0.35, y: L.lid.y - L.lidR * 1.04, width: L.lidR * 0.7, height: L.lidR * 0.14), u * 0.01)
    scope.drawPath(hinge, brush: .verticalGradient([body.lighten(0.3), body.darken(0.4)], startY: L.lid.y - L.lidR * 1.04, endY: L.lid.y - L.lidR * 0.9))

    let lid = circlePath(L.lid, L.lidR)
    scope.dropShadow(lid, color: RDColor.black.copy(alpha: 0.55), blur: u * 0.04, dy: u * 0.025)
    scope.spunMetal(L.lid, radius: L.lidR, tint: body)
    scope.drawCircle(.verticalGradient([RDColor.white.copy(alpha: 0.7), .transparent, RDColor.black.copy(alpha: 0.35)], startY: L.lid.y - L.lidR, endY: L.lid.y + L.lidR), radius: L.lidR - u * 0.004, center: L.lid, style: .stroke(width: u * 0.008))
    scope.drawCircle(RDColor.black.copy(alpha: 0.18), radius: L.lidR * 0.9, center: L.lid, style: .stroke(width: 2))
    scope.drawCircle(RDColor.white.copy(alpha: 0.35), radius: L.lidR * 0.9 + 2, center: L.lid, style: .stroke(width: 1.2))

    let ink = body.red < 0.5 ? RDColor(0xFFD8DCE2) : RDColor(0xFF3F454E)
    scope.text("SPINDISC", L.lid.x, L.lid.y - L.lidR * 0.55, u * 0.05, ink, Faces.sansBlackItalic, .center, spacing: 0.18)
    scope.text("COMPACT DISC PLAYER · ESP 45s", L.lid.x, L.lid.y - L.lidR * 0.45, u * 0.022, ink.copy(alpha: 0.8), Faces.sansBold, .center, spacing: 0.1)
    scope.text("1-BIT DAC · DIGITAL MEGA BASS", L.lid.x, L.lid.y + L.lidR * 0.52, u * 0.022, ink.copy(alpha: 0.8), Faces.sansBold, .center, spacing: 0.1)

    let win = circlePath(L.window.center, L.window.width / 2 + u * 0.012)
    scope.drawPath(win, color: RDColor(0xFF15181D))
    scope.innerShadow(win, color: .black, blur: u * 0.015, dy: u * 0.008)
    scope.recess(rrect(L.lcd.inflate(u * 0.015), u * 0.02), fill: RDColor(0xFF2A2D33), depth: u * 0.012)

    let labels = ["SKIP", "STOP", "PLAY/PAUSE", "SKIP"]
    for (i, r) in L.keys.enumerated() {
        scope.text(labels[i], r.midX, r.maxY + u * 0.03, u * 0.022, ink, Faces.sansBold, .center, spacing: 0.1)
    }
    scope.text("HOLD", L.hold.midX, L.hold.maxY + u * 0.035, u * 0.024, ink, Faces.sansBold, .center, spacing: 0.15)
    scope.text("VOLUME", (L.volDn.midX + L.volUp.midX) / 2, L.volDn.maxY + u * 0.035, u * 0.024, ink, Faces.sansBold, .center, spacing: 0.15)
    scope.text("PLAY MODE", L.shuffle.midX, L.shuffle.maxY + u * 0.035, u * 0.02, ink, Faces.sansBold, .center, spacing: 0.05)
    scope.text("REPEAT", L.repeatMode.midX, L.repeatMode.maxY + u * 0.035, u * 0.02, ink, Faces.sansBold, .center, spacing: 0.05)
}

private func drawDiscWindow(_ scope: DrawScope, np: NowPlaying, art: CGImage?, t: CGFloat, raw: Bool = false) {
    let r = scope.size.minDimension / 2
    let c = scope.center
    scope.clipPath(circlePath(c, r)) {
        scope.drawRect(RDColor(0xFF0C0F13))
        scope.drawCircle(RDColor.black.copy(alpha: 0.6), radius: r * 0.98, center: c + CGPoint(x: 0, y: r * 0.03))
        scope.rotate(t * 280, pivot: c) {
            scope.drawCircle(
                .sweepGradient([
                    RDColor(0xFFDDE2E8), RDColor(0xFFB6F0FF), RDColor(0xFFE6D9FF), RDColor(0xFFFFF0B5), RDColor(0xFFDDE2E8),
                    RDColor(0xFFC6FFDA), RDColor(0xFFFFC7E6), RDColor(0xFFDDE2E8),
                ], center: c),
                radius: r * 0.96, center: c
            )
            if let art {
                scope.clipPath(circlePath(c, r * 0.96)) {
                    scope.drawArtStyled(art, CGRect(center: c, radius: r * 0.96), alpha: 0.22, filter: desaturate(0.5), blend: .multiply)
                }
            }
            for k in 0..<18 {
                scope.drawCircle(RDColor.black.copy(alpha: 0.04), radius: r * (0.4 + CGFloat(k) * 0.031), center: c, style: .stroke(width: 1))
            }
            let lr = r * 0.62
            scope.clipPath(circlePath(c, lr)) {
                scope.drawArt(art, CGRect(center: c, radius: lr), seed: np.album.isEmpty ? np.title : np.album)
                for k in 1...3 {
                    scope.drawCircle(RDColor.white.copy(alpha: 0.06), radius: lr * (0.45 + CGFloat(k) * 0.17), center: c, style: .stroke(width: 1.5))
                }
            }
            scope.drawCircle(RDColor.white.copy(alpha: 0.5), radius: lr, center: c, style: .stroke(width: 1.5))
            if raw, let art {
                scope.clipPath(circlePath(c, r * 0.96)) {
                    scope.drawArtStyled(art, CGRect(center: c, radius: r * 0.96))
                }
            }
            scope.drawCircle(RDColor(0xFFDDE3EA).copy(alpha: 0.75), radius: r * 0.2, center: c)
            scope.drawCircle(RDColor.white.copy(alpha: 0.5), radius: r * 0.2, center: c, style: .stroke(width: 1.5))
            for i in 0..<3 {
                scope.rotate(CGFloat(i) * 120, pivot: c) {
                    scope.drawCircle(RDColor(0xFF9AA2AD), radius: r * 0.03, center: c + CGPoint(x: 0, y: -r * 0.1))
                }
            }
            scope.drawCircle(RDColor(0xFF1A1D22), radius: r * 0.05, center: c)
        }
        scope.drawRect(RDColor(0xFF1C2836).copy(alpha: 0.32))
        scope.drawArc(RDColor.white.copy(alpha: 0.22), startAngle: 200, sweepAngle: 75, useCenter: false, topLeft: CGPoint(x: r * 0.12, y: r * 0.12), size: CGSize(width: r * 1.76, height: r * 1.76), style: .stroke(width: r * 0.1))
        scope.drawCircle(.radialGradient([RDColor.white.copy(alpha: 0.18), .transparent], center: c + CGPoint(x: -r * 0.35, y: -r * 0.45), radius: r * 0.5), radius: r * 0.5, center: c + CGPoint(x: -r * 0.35, y: -r * 0.45))
    }
}

private func drawSdLcd(_ scope: DrawScope, np: NowPlaying, pos: Int64, hold: Bool, battery: Battery, timeMs: Int64) {
    scope.drawRect(.verticalGradient([sdAmber.lighten(0.25), sdAmber, sdAmber.darken(0.08)], startY: 0, endY: scope.size.height))
    let off = sdAmberInk.copy(alpha: 0.07)
    let h = scope.size.height
    let segH = h * 0.66
    let segScope = DrawScope(ctx: scope.ctx, size: CGSize(width: scope.size.width, height: segH))
    drawSdSegments(segScope, np: np, pos: pos, hold: hold, battery: battery, off: off)

    scope.drawLine(sdAmberInk.copy(alpha: 0.35), start: CGPoint(x: h * 0.12, y: segH), end: CGPoint(x: scope.size.width - h * 0.12, y: segH), strokeWidth: 1.5)
    let row = CGRect(x: h * 0.12, y: segH + h * 0.05, width: scope.size.width - h * 0.24, height: h - segH - h * 0.1)
    let px = row.height / 8.5
    let msg = PixelFont.clean(np.hasTrack ? "\(np.title)  -  \(np.artist)" : "NO DISC") + (np.hasTrack ? "     " : "")
    let tw = PixelFont.width(msg, px: px)
    let off2 = marquee(timeMs: timeMs, textW: tw, boxW: row.width, pxPerSec: px * 14)
    scope.clipRect(row.minX, row.minY, row.maxX, row.maxY) {
        let spaces = String(repeating: " ", count: Int(row.width / max(1, px * 6)) + 1)
        PixelFont.drawPixelText(scope, spaces, origin: CGPoint(x: row.minX, y: row.minY + px * 0.6), px: px, color: sdAmberInk, ghost: sdAmberInk.copy(alpha: 0.06))
        PixelFont.drawPixelText(scope, msg, origin: CGPoint(x: row.minX - off2, y: row.minY + px * 0.6), px: px, color: sdAmberInk)
        if off2 > 0 {
            PixelFont.drawPixelText(scope, msg, origin: CGPoint(x: row.minX - off2 + tw + row.width * 0.35, y: row.minY + px * 0.6), px: px, color: sdAmberInk)
        }
    }
    scope.drawRect(.radialGradient([RDColor.white.copy(alpha: 0.18), .transparent], center: CGPoint(x: scope.size.width * 0.5, y: h * 0.2), radius: scope.size.width * 0.6))
}

private func drawSdSegments(_ scope: DrawScope, np: NowPlaying, pos: Int64, hold: Bool, battery: Battery, off: RDColor) {
    let h = scope.size.height
    let track = String(format: "%02d", np.trackSerial % 100)
    scope.text("TRACK", h * 0.12, h * 0.27, h * 0.15, sdAmberInk, Faces.sansBold, spacing: 0.1)
    let th = min(h * 0.46, scope.size.width * 0.12)
    SevenSeg.drawSevenSeg(scope, track, origin: CGPoint(x: h * 0.12, y: h * 0.36), h: th, on: sdAmberInk, off: off)

    let tm = hold ? "HoLd" : String(format: "%2d:%02d", pos / 60000, (pos / 1000) % 60)
    let dh = min(h * 0.62, scope.size.width * 0.15)
    let tw = SevenSeg.width(tm, h: dh)
    SevenSeg.drawSevenSeg(scope, tm, origin: CGPoint(x: scope.size.width - tw - h * 0.2, y: h * 0.2), h: dh, on: sdAmberInk, off: off)

    scope.text(np.isPlaying ? "▶" : "❚❚", scope.size.width * 0.32, h * 0.55, h * 0.24, sdAmberInk, Faces.sansBlack)
    scope.text("ESP", scope.size.width * 0.32, h * 0.84, h * 0.17, sdAmberInk.copy(alpha: np.isPlaying ? 1 : 0.15), Faces.sansBlack)
    scope.text("SHUF", scope.size.width * 0.42, h * 0.84, h * 0.17, sdAmberInk.copy(alpha: np.shuffle ? 1 : 0.12), Faces.sansBlack)
    let rpt = np.repeatMode == .one ? "RPT 1" : "RPT"
    scope.text(rpt, scope.size.width * 0.535, h * 0.84, h * 0.17, sdAmberInk.copy(alpha: np.repeatMode != .off ? 1 : 0.12), Faces.sansBlack)

    let bx = scope.size.width * 0.32
    scope.drawRect(sdAmberInk, topLeft: CGPoint(x: bx, y: h * 0.1), size: CGSize(width: h * 0.36, height: h * 0.16), style: .stroke(width: 1.5))
    scope.drawRect(sdAmberInk, topLeft: CGPoint(x: bx + h * 0.36, y: h * 0.14), size: CGSize(width: h * 0.03, height: h * 0.08))
    let bars = min(max(0, (battery.percent + 24) / 25), 4)
    for i in 0..<4 {
        scope.drawRect(sdAmberInk.copy(alpha: i < bars ? 1 : 0.1), topLeft: CGPoint(x: bx + h * (0.03 + CGFloat(i) * 0.08), y: h * 0.13), size: CGSize(width: h * 0.06, height: h * 0.1))
    }
    scope.text("\(battery.percent)%", bx + h * 0.45, h * 0.25, h * 0.15, sdAmberInk, Faces.sansBlack)
}


// ------------------------------------------------------------------ widget

/// Lid center and diameter on the widget (shared by layout and painter).
private func sdWidgetLid(_ w: CGFloat, _ h: CGFloat) -> (CGPoint, CGFloat) {
    let d = min(h * 0.86, w * 0.48)
    return (CGPoint(x: h * 0.07 + d / 2, y: h / 2), d)
}

let spinDiscWidget = SkinWidget(layout: { w, h in
    let (lid, d) = sdWidgetLid(w, h)
    let px = lid.x + d / 2 + h * 0.1
    let pw = w - px - h * 0.08
    let lcd = CGRect(x: px, y: h * 0.1, width: pw, height: h * 0.38)
    let kr = max(4, min(pw / 6.2, h * 0.16))
    let ky = h * 0.74
    return WidgetGeometry(screen: lcd, buttons: (0..<3).map { i in rectAround(CGPoint(x: px + pw * (0.17 + CGFloat(i) * 0.33), y: ky), kr * (i == 1 ? 1.2 : 1)) })
}) { s, f in
    let size = s.size
    let body = sdVariants.pick(variant: f.variant, custom: f.custom)
    s.plastic(rrect(CGRect(origin: .zero, size: size), size.height * 0.18), base: body.darken(0.1), light: 0.14, grain: 0.4)
    let (lid, d) = sdWidgetLid(size.width, size.height)
    s.dropShadow(circlePath(lid, d / 2), blur: 6, dy: 3)
    s.spunMetal(lid, radius: d / 2, tint: body)
    let wr = d * 0.33
    s.translate(lid.x - wr, lid.y - wr) {
        s.drawIntoLcd(CGSize(width: wr * 2, height: wr * 2)) { drawDiscWindow(s, np: f.np, art: f.np.art?.cgImage, t: f.t, raw: f.rawArt) }
    }
    let l = f.geo.screen
    s.recess(rrect(l.inflate(4), 6), fill: RDColor(0xFF2A2D33), depth: 4)
    s.translate(l.minX, l.minY) {
        s.drawIntoLcd(l.size) { drawSdLcd(s, np: f.np, pos: f.np.livePosition(), hold: false, battery: f.battery, timeMs: f.timeMs) }
    }
    // \u{FE0E} = text style, otherwise iOS draws these as emoji tiles
    let glyphs = ["⏮\u{FE0E}", f.np.isPlaying ? "❚❚" : "▶\u{FE0E}", "⏭\u{FE0E}"]
    for (i, b) in f.geo.buttons.enumerated() {
        let r = b.width / 2 / 1.16
        s.domeButton(b.center, radius: r, color: i == 1 ? RDColor(0xFF2B8FD6) : body.darken(0.12), pressed: false, gloss: 0.35)
        s.text(glyphs[i], b.midX, b.midY + r * 0.22, r * 0.62, i == 1 ? .white : RDColor(0xFF2A2E35), Faces.sansBold, .center)
    }
}
