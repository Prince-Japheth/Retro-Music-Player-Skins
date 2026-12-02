import SwiftUI

private let g0 = RDColor(0xFF0F380F)
private let g1 = RDColor(0xFF306230)
private let g2 = RDColor(0xFF8BAC0F)
private let g3 = RDColor(0xFF9BBC0F)

private let pbVariants = [
    Variant(name: "Classic", swatch: RDColor(0xFFC9C5BC)),
    Variant(name: "Clear", swatch: RDColor(0xFFB9BDC4)),
    Variant(name: "Play It Loud Red", swatch: RDColor(0xFFC8303A)),
    Variant(name: "Jet Black", swatch: RDColor(0xFF2C2C30)),
]

private let maroon = RDColor(0xFF9E2556)
private let navy = RDColor(0xFF2B3990)
private let boyBezel = RDColor(0xFF5B5D6F)

private struct PbLayout {
    let bezel: CGRect
    let bezelShape: Path
    let lcd: CGRect
    let led: CGPoint
    let brand: CGPoint
    let unit: CGFloat
    let dpad: CGRect
    let a: CGRect
    let b: CGRect
    let select: CGRect
    let start: CGRect
    let speaker: CGPoint
    let angled: Bool
}

private func pbLayout(_ s: DeviceScope, form: Form) -> PbLayout {
    let w = s.w
    let h = s.h
    if case .landscape = form {
        let lcdH = h * 0.62
        let lcdW = lcdH / 0.9
        let cx = w / 2
        let lcd = CGRect(x: cx - lcdW / 2, y: h * 0.14, width: lcdW, height: lcdH)
        let bezel = CGRect(x: lcd.minX - lcdW * 0.17, y: h * 0.04, width: lcdW * 1.26, height: lcd.maxY + h * 0.05 - h * 0.04)
        let leftW = bezel.minX - s.safeLeft
        let leftC = s.safeLeft + leftW / 2
        let rightW = w - s.safeRight - bezel.maxX
        let ds = min(leftW * 0.66, h * 0.42)
        let r = min(rightW * 0.15, h * 0.1) * 1.16
        let pw = lcdW * 0.2
        let py = bezel.maxY + (h - bezel.maxY) * 0.42
        return PbLayout(
            bezel: bezel,
            bezelShape: rrect(bezel, h * 0.03, h * 0.03, h * 0.14, h * 0.03),
            lcd: lcd,
            led: CGPoint(x: (bezel.minX + lcd.minX) / 2, y: lcd.minY + lcdH * 0.35),
            brand: CGPoint(x: leftC - leftW * 0.3, y: h * 0.15),
            unit: h,
            dpad: CGRect(center: CGPoint(x: leftC, y: h * 0.6), radius: ds / 2),
            a: CGRect(center: CGPoint(x: bezel.maxX + rightW * 0.68, y: h * 0.46), radius: r),
            b: CGRect(center: CGPoint(x: bezel.maxX + rightW * 0.36, y: h * 0.6), radius: r),
            select: CGRect(x: cx - lcdW * 0.2 - pw / 2, y: py - pw * 0.18, width: pw, height: pw * 0.36),
            start: CGRect(x: cx + lcdW * 0.2 - pw / 2, y: py - pw * 0.18, width: pw, height: pw * 0.36),
            speaker: CGPoint(x: bezel.maxX + rightW * 0.55, y: h * 0.84),
            angled: false
        )
    }

    let tabletopTop: CGFloat?
    let tabletopBottom: CGFloat?
    if case .tabletop(let ht, let hb) = form { tabletopTop = ht; tabletopBottom = hb } else { tabletopTop = nil; tabletopBottom = nil }

    let top = max(s.safeTop, 0) + w * 0.09
    let bl = w * 0.07
    let br = w * 0.93
    let bw = br - bl
    var lcdW = bw * 0.70
    var lcdH = lcdW * 0.9
    let padTop = bw * 0.13
    let padBottom = bw * 0.08
    if let ht = tabletopTop {
        let avail = ht - top - w * 0.12 - padTop - padBottom
        if lcdH > avail { lcdH = avail; lcdW = lcdH / 0.9 }
    }
    let lcd = CGRect(x: w / 2 - lcdW / 2, y: top + padTop, width: lcdW, height: lcdH)
    let bezel = CGRect(x: bl, y: top, width: bw, height: lcd.maxY + padBottom - top)
    let brand = CGPoint(x: bl + w * 0.02, y: bezel.maxY + w * 0.09)
    let ctlTop = (tabletopBottom ?? brand.y) + w * 0.04
    let ch = h - ctlTop - max(s.safeBottom, w * 0.03)
    let ds = min(w * 0.36, ch * 0.5)
    let r = min(w * 0.085, ch * 0.12) * 1.16
    let pw = w * 0.15
    let py = ctlTop + ch * 0.74
    return PbLayout(
        bezel: bezel,
        bezelShape: rrect(bezel, w * 0.025, w * 0.025, w * 0.16, w * 0.025),
        lcd: lcd,
        led: CGPoint(x: (bezel.minX + lcd.minX) / 2, y: lcd.minY + lcdH * 0.35),
        brand: brand,
        unit: w,
        dpad: CGRect(center: CGPoint(x: w * 0.24, y: ctlTop + ch * 0.32), radius: ds / 2),
        a: CGRect(center: CGPoint(x: w * 0.83, y: ctlTop + ch * 0.25), radius: r),
        b: CGRect(center: CGPoint(x: w * 0.64, y: ctlTop + ch * 0.36), radius: r),
        select: CGRect(x: w * 0.37 - pw / 2, y: py - pw * 0.18, width: pw, height: pw * 0.36),
        start: CGRect(x: w * 0.55 - pw / 2, y: py - pw * 0.18, width: pw, height: pw * 0.36),
        speaker: CGPoint(x: w * 0.8, y: ctlTop + ch * 0.82),
        angled: true
    )
}

let PocketBoySkin = Skin(
    id: "pocketboy",
    name: "Pocket Boy",
    inspiredBy: "Brick handheld game system",
    era: "1989",
    variants: pbVariants,
    device: { env in AnyView(PocketBoyDevice(env: env)) },
    tips: [
        "A plays / pauses. B toggles shuffle. START cycles repeat.",
        "D-pad: left / right skip songs, up / down change volume.",
        "The EQ bars move with the actual music.",
        "Tap the cover on the screen to switch between 4-shade green and the original image.",
    ],
    tipLook: TipLooks.PocketBoy
)

private struct PocketBoyDevice: View {
    let env: SkinEnv

    @ObservedObject private var battery = BatteryMonitor.shared

    var body: some View {
        let np = env.np
        let bodyColor = pbVariants.pick(variant: env.variant, custom: env.custom)
        let dark = bodyColor.luminance() < 0.3
        let rawImg = np.art?.cgImage
        let palette: [UInt32] = [UInt32(bitPattern: g0.toArgb()), UInt32(bitPattern: g1.toArgb()), UInt32(bitPattern: g2.toArgb()), UInt32(bitPattern: g3.toArgb())]
        let art = np.art.flatMap { ArtCache.shared.posterize($0, size: 48, palette: palette).cgImage }
        let pillColor = dark ? RDColor(0xFF55555B) : RDColor(0xFF8E8A84)

        DeviceBox { s in
            let L = pbLayout(s, form: env.form)
            let landscape: Bool = { if case .landscape = env.form { return true }; return false }()

            PixelCanvas { scope in
                scope.plastic(rrect(CGRect(origin: .zero, size: scope.size), 0), base: bodyColor, light: 0.12, grain: 0.5, gloss: 0.08)
                drawBoyShell(scope, L, bodyColor, dark: dark, landscape: landscape, lowBattery: battery.state.percent <= 15)
            }
            .at(CGRect(x: 0, y: 0, width: s.w, height: s.h))
            .allowsHitTesting(false)

            AnimatedPixelCanvas(np: np, needPos: true, needFrame: true, needMusic: true) { scope, pos, nowMs, snap in
                scope.clipRect {
                    drawDmgLcd(scope, np: np, pos: pos, art: art, clock: snap, timeMs: nowMs, raw: env.rawArt ? rawImg : nil)
                }
                scope.glassGlare(rrect(CGRect(origin: .zero, size: scope.size), 2), strength: 0.6)
            }
            .at(L.lcd)
            .allowsHitTesting(false)

            ArtTapZone(env: env, scope: s) {
                let vp = L.lcd.width / 160.0
                return CGRect(x: L.lcd.minX + 6 * vp, y: L.lcd.minY + 18 * vp, width: 52 * vp, height: 52 * vp)
            }

            DPadControl(color: RDColor(0xFF2A2A2E)) { arm in
                switch arm {
                case 0: env.actions.volumeUp()
                case 1: env.actions.next()
                case 2: env.actions.volumeDown()
                default: env.actions.previous()
                }
            }
            .at(L.dpad)

            DomeButton(onClick: { env.actions.playPause() }, color: maroon, gloss: 0.4).at(L.a)
            DomeButton(onClick: { env.actions.toggleShuffle() }, color: maroon, gloss: 0.4).at(L.b)

            let rot = L.angled ? -25.0 : 0.0
            PillButton(onClick: { env.actions.openMenu() }, color: pillColor).at(L.select, rotate: rot)
            MenuAnchor(env: env, rect: L.select)
            PillButton(onClick: { env.actions.cycleRepeat() }, color: pillColor).at(L.start, rotate: rot)
        }
    }
}

private func drawBoyShell(_ scope: DrawScope, _ L: PbLayout, _ body: RDColor, dark: Bool, landscape: Bool, lowBattery: Bool) {
    let u = L.unit
    let ink = dark ? RDColor(0xFF9DA6E0) : navy
    if !landscape {
        let ridgeY = L.bezel.minY - u * 0.05
        scope.drawLine(RDColor.black.copy(alpha: 0.22), start: CGPoint(x: 0, y: ridgeY), end: CGPoint(x: scope.size.width, y: ridgeY), strokeWidth: 2)
        scope.drawLine(RDColor.white.copy(alpha: 0.35), start: CGPoint(x: 0, y: ridgeY + 2), end: CGPoint(x: scope.size.width, y: ridgeY + 2), strokeWidth: 1.5)
        scope.text("◁OFF·ON▷", u * 0.08, ridgeY - u * 0.015, u * 0.026, body.darken(0.45), Faces.sansBold, emboss: 1)
    }
    scope.dropShadow(L.bezelShape, color: RDColor.black.copy(alpha: 0.25), blur: u * 0.01, dy: u * 0.004)
    scope.drawPath(L.bezelShape, brush: .verticalGradient([boyBezel.lighten(0.08), boyBezel, boyBezel.darken(0.18)], startY: L.bezel.minY, endY: L.bezel.maxY))
    scope.drawPath(L.bezelShape, brush: Textures.grainBrush, alpha: 0.25, blend: .overlay)
    scope.bevel(L.bezelShape, width: 2, light: 0.25, dark: 0.35)

    let sy = (L.bezel.minY + L.lcd.minY) / 2
    let ts = (L.lcd.minY - L.bezel.minY) * 0.22
    let caption = "DOT MATRIX · STEREO SOUND"
    let cw = measureText(caption, sizePx: ts, face: Faces.sansBlackItalic)
    let cx = L.lcd.midX
    let leftW = max(0, cx - cw / 2 - L.bezel.minX - u * 0.05)
    let rightX = cx + cw / 2 + u * 0.02
    let rightW = max(0, L.bezel.maxX - u * 0.03 - rightX)
    scope.drawRect(maroon, topLeft: CGPoint(x: L.bezel.minX + u * 0.03, y: sy - ts * 0.55), size: CGSize(width: leftW, height: ts * 0.16))
    scope.drawRect(navy, topLeft: CGPoint(x: L.bezel.minX + u * 0.03, y: sy + ts * 0.15), size: CGSize(width: leftW, height: ts * 0.16))
    scope.drawRect(maroon, topLeft: CGPoint(x: rightX, y: sy - ts * 0.55), size: CGSize(width: rightW, height: ts * 0.16))
    scope.drawRect(navy, topLeft: CGPoint(x: rightX, y: sy + ts * 0.15), size: CGSize(width: rightW, height: ts * 0.16))
    scope.text(caption, cx, sy + ts * 0.35, ts, RDColor(0xFFD8D8E4), Faces.sansBlackItalic, .center)
    scope.recess(rrect(L.lcd.inflate(3), 3), fill: .black, depth: u * 0.012)

    let lr = (L.lcd.minX - L.bezel.minX) * 0.08
    scope.drawCircle(RDColor.black.copy(alpha: 0.5), radius: lr * 1.3, center: L.led)
    scope.drawCircle(lowBattery ? RDColor(0xFF6A1A1A) : RDColor(0xFFFF2B2B), radius: lr, center: L.led)
    if !lowBattery { scope.glow(L.led, lr * 4, RDColor(0xFFFF2B2B)) }
    scope.text("BATTERY", L.led.x, L.led.y + lr * 3.6, lr * 1.5, RDColor(0xFFCACAD6), Faces.sansBold, .center)
    scope.glassGlare(L.bezelShape, strength: 0.5)

    scope.text("Pocket Boy", L.brand.x, L.brand.y, u * 0.075, ink, Faces.sansBlackItalic, emboss: 1.2)

    let mid = CGPoint(x: (L.a.midX + L.b.midX) / 2, y: (L.a.midY + L.b.midY) / 2)
    let gw = (L.a.center - L.b.center).getDistance() + L.a.width * 1.05
    let gh = L.a.height * 1.05
    let angle = atan2(L.a.midY - L.b.midY, L.a.midX - L.b.midX) * 180 / .pi
    scope.rotate(angle, pivot: mid) {
        let groove = rrect(CGRect(x: mid.x - gw / 2, y: mid.y - gh / 2, width: gw, height: gh), gh / 2)
        scope.drawPath(groove, color: body.darken(0.08))
        scope.innerShadow(groove, color: RDColor.black.copy(alpha: 0.4), blur: gh * 0.06, dy: gh * 0.04)
    }

    let ls = L.a.width * 0.24
    scope.text("A", L.a.midX, L.a.maxY + ls * 1.2, ls, ink, Faces.sansBlackItalic, .center)
    scope.text("PLAY/PAUSE", L.a.midX, L.a.maxY + ls * 2.1, ls * 0.55, ink, Faces.sansBold, .center, spacing: 0.06)
    scope.text("B", L.b.midX, L.b.maxY + ls * 1.2, ls, ink, Faces.sansBlackItalic, .center)
    scope.text("SHUFFLE", L.b.midX, L.b.maxY + ls * 2.1, ls * 0.55, ink, Faces.sansBold, .center, spacing: 0.06)

    let d = L.dpad
    let dl = ls * 0.55
    scope.text("VOL+", d.midX, d.minY - d.width * 0.075, dl, ink, Faces.sansBold, .center)
    scope.text("VOL–", d.midX, d.maxY + d.width * 0.075 + dl, dl, ink, Faces.sansBold, .center)
    scope.text("PREV", d.minX + d.width / 6, d.maxY - d.height * 0.2, dl, ink, Faces.sansBold, .center)
    scope.text("NEXT", d.maxX - d.width / 6, d.maxY - d.height * 0.2, dl, ink, Faces.sansBold, .center)

    let rot: CGFloat = L.angled ? -25 : 0
    for (r, label) in [(L.select, "SKINS"), (L.start, "REPEAT")] {
        scope.rotate(rot, pivot: r.center) {
            scope.text(label, r.midX, r.maxY + ls * 0.9, ls * 0.6, ink, Faces.sansBold, .center, spacing: 0.12)
        }
    }

    let sw = L.angled ? u * 0.024 : u * 0.02
    let sl = L.angled ? u * 0.13 : u * 0.12
    scope.rotate(L.angled ? -28 : 0, pivot: L.speaker) {
        for i in -3...2 {
            let x = L.speaker.x + CGFloat(i) * sw * 1.9
            let slot = rrect(CGRect(x: x, y: L.speaker.y - sl / 2, width: sw, height: sl), sw / 2)
            scope.drawPath(slot, color: body.darken(0.6))
            scope.innerShadow(slot, color: RDColor.black.copy(alpha: 0.8), blur: sw * 0.4, dy: sw * 0.3)
        }
    }
    if !landscape {
        scope.text("PHONES", scope.size.width / 2, scope.size.height - u * 0.025, u * 0.024, body.darken(0.4), Faces.sansBold, .center, spacing: 0.2, emboss: 1)
    }
}

private func drawDmgLcd(_ scope: DrawScope, np: NowPlaying, pos: Int64, art: CGImage?, clock: MusicSnapshot?, timeMs: Int64, raw: CGImage? = nil) {
    let vp = scope.size.width / 160.0
    scope.drawRect(g2)
    var x: CGFloat = 0
    while x < scope.size.width { scope.drawLine(g3.copy(alpha: 0.45), start: CGPoint(x: x, y: 0), end: CGPoint(x: x, y: scope.size.height), strokeWidth: vp * 0.12); x += vp }
    var y: CGFloat = 0
    while y < scope.size.height { scope.drawLine(g3.copy(alpha: 0.45), start: CGPoint(x: 0, y: y), end: CGPoint(x: scope.size.width, y: y), strokeWidth: vp * 0.12); y += vp }

    func rect(_ c: RDColor, _ x0: CGFloat, _ y0: CGFloat, _ w: CGFloat, _ h: CGFloat) {
        scope.drawRect(c, topLeft: CGPoint(x: x0 * vp, y: y0 * vp), size: CGSize(width: w * vp, height: h * vp))
    }

    PixelFont.drawPixelText(scope, "NOW PLAYING", origin: CGPoint(x: (80 - CGFloat(PixelFont.cells("NOW PLAYING")) / 2) * vp, y: 4 * vp), px: vp, color: g0)
    if np.shuffle { PixelFont.drawPixelText(scope, "SHF", origin: CGPoint(x: 6 * vp, y: 4 * vp), px: vp, color: g1) }
    if np.repeatMode != .off {
        let t = np.repeatMode == .one ? "RP1" : "RPT"
        PixelFont.drawPixelText(scope, t, origin: CGPoint(x: CGFloat(154 - PixelFont.cells(t)) * vp, y: 4 * vp), px: vp, color: g1)
    }
    rect(g0, 6, 13, 148, 1)

    rect(g0, 6, 18, 52, 52)
    if let raw {
        scope.drawArt(raw, CGRect(x: 8 * vp, y: 20 * vp, width: 48 * vp, height: 48 * vp), seed: np.album)
    } else if let art {
        scope.drawImage(art, dstOffset: CGPoint(x: 8 * vp, y: 20 * vp), dstSize: CGSize(width: 48 * vp, height: 48 * vp), pixelated: true)
    } else {
        let g = pixelRecord(n: 24, seed: np.title)
        let pal = [g0, g1, g2, g3]
        for i in g.indices {
            rect(pal[min(3, Int(g[i] * 3.99))], 8 + CGFloat(i % 24) * 2, 20 + CGFloat(i / 24) * 2, 2, 2)
        }
    }

    let bands = 8
    for b in 0..<bands {
        let lvl = max(1, Int((clock?.level(b, bands) ?? (np.isPlaying ? 0.5 : 0.1)) * 12))
        for k in 0..<lvl {
            rect(k > 8 ? g0 : g1, 64 + CGFloat(b) * 11, 66 - CGFloat(k) * 4, 9, 3)
        }
    }

    let title = PixelFont.clean(np.hasTrack ? np.title.uppercased() : "NO GAME PAK")
    let tw = PixelFont.width(title, px: vp)
    let bw = 148 * vp
    let off = marquee(timeMs: timeMs, textW: tw, boxW: bw, pxPerSec: 20 * vp)
    scope.clipRect(6 * vp, 76 * vp, 154 * vp, 84 * vp) {
        PixelFont.drawPixelText(scope, title, origin: CGPoint(x: 6 * vp - off, y: 77 * vp), px: vp, color: g0)
        if off > 0 {
            PixelFont.drawPixelText(scope, title, origin: CGPoint(x: 6 * vp - off + tw + bw * 0.35, y: 77 * vp), px: vp, color: g0)
        }
    }
    PixelFont.drawPixelText(scope, String(PixelFont.clean(np.artist.uppercased()).prefix(24)), origin: CGPoint(x: 6 * vp, y: 89 * vp), px: vp, color: g1)

    rect(g0, 6, 103, 148, 7)
    rect(g2, 7, 104, 146, 5)
    let p = np.durationMs > 0 ? min(max(0, CGFloat(pos) / CGFloat(np.durationMs)), 1) : 0
    rect(g1, 7, 104, 146 * p, 5)

    PixelFont.drawPixelText(scope, formatTime(pos), origin: CGPoint(x: 6 * vp, y: 114 * vp), px: vp, color: g0)
    let d = formatTime(np.durationMs)
    PixelFont.drawPixelText(scope, d, origin: CGPoint(x: CGFloat(154 - PixelFont.cells(d)) * vp, y: 114 * vp), px: vp, color: g0)

    let blink = (timeMs / 520) % 2 == 0
    let status = np.isPlaying ? "> PLAYING" : (blink ? "|| PAUSED" : "")
    if !status.isEmpty {
        PixelFont.drawPixelText(scope, status, origin: CGPoint(x: (80 - CGFloat(PixelFont.cells(status)) / 2) * vp, y: 130 * vp), px: vp, color: g0)
    }
    scope.drawRect(.verticalGradient([RDColor.black.copy(alpha: 0.16), .transparent], startY: 0, endY: scope.size.height * 0.08))
}


// ------------------------------------------------------------------ widget

let pocketBoyWidget = SkinWidget(layout: handheldWidgetGeo) { s, f in
    let body = pbVariants.pick(variant: f.variant, custom: f.custom)
    let palette: [UInt32] = [UInt32(bitPattern: g0.toArgb()), UInt32(bitPattern: g1.toArgb()), UInt32(bitPattern: g2.toArgb()), UInt32(bitPattern: g3.toArgb())]
    let art = f.np.art.flatMap { ArtCache.shared.posterize($0, size: 48, palette: palette).cgImage }
    drawHandheldWidget(s, f, body: body, bezel: boyBezel, buttonColor: maroon, dpadColor: RDColor(0xFF2A2A2E), ink: navy) { s in
        drawDmgLcd(s, np: f.np, pos: f.np.livePosition(), art: art, clock: nil, timeMs: f.timeMs, raw: f.rawArt ? f.np.art?.cgImage : nil)
    }
}
