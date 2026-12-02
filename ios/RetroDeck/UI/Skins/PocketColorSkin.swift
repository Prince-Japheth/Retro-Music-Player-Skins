import SwiftUI

private let pcVariants = [
    Variant(name: "Grape", swatch: RDColor(0xFF5B2DB6)),
    Variant(name: "Teal", swatch: RDColor(0xFF169FA5)),
    Variant(name: "Berry", swatch: RDColor(0xFFD03A6C)),
    Variant(name: "Kiwi", swatch: RDColor(0xFF86B52B)),
    Variant(name: "Dandelion", swatch: RDColor(0xFFF0B81C)),
    Variant(name: "Smoke", swatch: RDColor(0xFF4F4C55)),
    Variant(name: "Blossom", swatch: RDColor(0xFFF8D5DD)),
]

private let blossom = RDColor(0xFFF8D5DD)
private let blossomFace = RDColor(0xFFF9DAE1)
private let blossomFrame = RDColor(0xFFF3CAD4)
private let mauve = RDColor(0xFF7E5A65)
private let buttonDark = RDColor(0xFF26252B)
private let bezelColor = RDColor(0xFF2B2B33)
private let logoColors = [RDColor(0xFFE5433D), RDColor(0xFFF39A2B), RDColor(0xFFF5D43A), RDColor(0xFF45B04B), RDColor(0xFF3C7FE0)]

private func isBlossom(_ body: RDColor) -> Bool { body == blossom }
private func buttonsFor(_ body: RDColor) -> RDColor { isBlossom(body) ? blossomFace : buttonDark }
private func pillsFor(_ body: RDColor) -> RDColor { isBlossom(body) ? blossomFace : RDColor(0xFF3B3A40) }

private extension DrawScope {
    func whiteMark(_ s: String, _ x: CGFloat, _ y: CGFloat, _ size: CGFloat, _ face: RDFace, _ align: Align, spacing: CGFloat = 0) {
        text(s, x, y + size * 0.07, size, mauve.copy(alpha: 0.85), face, align, spacing: spacing)
        text(s, x, y, size, .white, face, align, spacing: spacing)
    }

    func blossomDpad(_ rect: CGRect, pressedArm: Int) {
        let s = min(rect.width, rect.height) * 0.94
        let o = CGPoint(x: rect.midX - s / 2, y: rect.midY - s / 2)
        let arm = s / 3.0
        let cr = arm * 0.14
        let v = rrect(CGRect(x: o.x + arm, y: o.y, width: arm, height: s), cr)
        let hz = rrect(CGRect(x: o.x, y: o.y + arm, width: s, height: arm), cr)
        let cross = Path(v.cgPath.union(hz.cgPath))
        dropShadow(cross, color: mauve.copy(alpha: 0.28), blur: s * 0.03, dy: s * 0.025)
        drawPath(cross, brush: .verticalGradient([blossomFace.lighten(0.35), blossomFace, blossomFace.darken(0.04)], startY: o.y, endY: o.y + s))
        if pressedArm >= 0 {
            let r: CGRect = switch pressedArm {
            case 0: CGRect(x: o.x + arm, y: o.y, width: arm, height: arm)
            case 1: CGRect(x: o.x + arm * 2, y: o.y + arm, width: arm, height: arm)
            case 2: CGRect(x: o.x + arm, y: o.y + arm * 2, width: arm, height: arm)
            default: CGRect(x: o.x, y: o.y + arm, width: arm, height: arm)
            }
            drawRect(mauve.copy(alpha: 0.12), topLeft: r.topLeft, size: r.size)
        }
        drawPath(cross, color: mauve, style: .stroke(width: s * 0.016))
        let w = s * 0.022
        let c = CGPoint(x: o.x + s / 2, y: o.y + s / 2)
        for p in [CGPoint(x: c.x, y: o.y + arm * 0.5), CGPoint(x: c.x, y: o.y + s - arm * 0.5)] {
            drawLine(.white, start: p - CGPoint(x: 0, y: arm * 0.2), end: p + CGPoint(x: 0, y: arm * 0.2), strokeWidth: w, cap: .round)
        }
        for p in [CGPoint(x: o.x + arm * 0.5, y: c.y), CGPoint(x: o.x + s - arm * 0.5, y: c.y)] {
            drawLine(.white, start: p - CGPoint(x: arm * 0.2, y: 0), end: p + CGPoint(x: arm * 0.2, y: 0), strokeWidth: w, cap: .round)
        }
    }

    func blossomButton(_ sz: CGSize, pressed: Bool, letter: String) {
        let r = sz.minDimension / 2 * 0.86
        let c = CGPoint(x: sz.width / 2, y: sz.height / 2 + (pressed ? r * 0.04 : 0))
        if !pressed { dropShadow(circlePath(c, r), color: mauve.copy(alpha: 0.3), blur: r * 0.14, dy: r * 0.1) }
        drawCircle(.radialGradient([blossomFace.lighten(0.45), blossomFace, blossomFace.darken(0.05)], center: c + CGPoint(x: -r * 0.3, y: -r * 0.4), radius: r * 1.5), radius: r, center: c)
        if pressed { drawCircle(mauve.copy(alpha: 0.1), radius: r, center: c) }
        drawCircle(mauve, radius: r, center: c, style: .stroke(width: r * 0.07))
        whiteMark(letter, c.x, c.y + r * 0.3, r * 0.85, Faces.sansBold, .center)
    }

    func blossomPill(_ sz: CGSize, pressed: Bool) {
        let h = sz.height * 0.62
        let rect = CGRect(x: sz.width * 0.12, y: (sz.height - h) / 2 + (pressed ? h * 0.06 : 0), width: sz.width * 0.76, height: h)
        let p = rrect(rect, h / 2)
        if !pressed { dropShadow(p, color: mauve.copy(alpha: 0.3), blur: h * 0.25, dy: h * 0.18) }
        drawPath(p, brush: .verticalGradient([blossomFace.lighten(0.4), blossomFace], startY: rect.minY, endY: rect.maxY))
        drawPath(p, color: mauve, style: .stroke(width: h * 0.1))
    }
}

private struct PcLayout {
    let bezel: CGRect
    let bezelShape: Path
    let lcd: CGRect
    let led: CGPoint
    let logo: CGPoint
    let logoSize: CGFloat
    let dpad: CGRect
    let a: CGRect
    let b: CGRect
    let select: CGRect
    let start: CGRect
    let menu: CGRect
    let speaker: CGRect
    let labelSize: CGFloat
    let brand: CGPoint
}

private func pcLayout(_ s: DeviceScope, form: Form) -> PcLayout {
    let w = s.w
    let h = s.h
    if case .landscape = form {
        let lcdH = h * 0.66
        let lcdW = lcdH / 0.9
        let cx = w / 2
        let lcd = CGRect(x: cx - lcdW / 2, y: h * 0.055, width: lcdW, height: lcdH)
        let bezel = CGRect(x: lcd.minX - lcdW * 0.1, y: -h * 0.05, width: lcdW * 1.2, height: lcd.maxY + h * 0.105 + h * 0.05)
        let leftW = bezel.minX - s.safeLeft
        let leftC = s.safeLeft + leftW / 2
        let rightW = w - s.safeRight - bezel.maxX
        let ds = min(leftW * 0.68, h * 0.42)
        let dc = CGPoint(x: leftC, y: h * 0.64)
        let r = min(rightW * 0.16, h * 0.105) * 1.16
        let ac = CGPoint(x: bezel.maxX + rightW * 0.70, y: h * 0.56)
        let bc = CGPoint(x: bezel.maxX + rightW * 0.36, y: h * 0.71)
        let pillW = lcdW * 0.2
        let py = bezel.maxY + (h - bezel.maxY) * 0.36
        return PcLayout(
            bezel: bezel,
            bezelShape: rrect(bezel, 0, 0, h * 0.11, h * 0.11),
            lcd: lcd,
            led: CGPoint(x: (bezel.minX + lcd.minX) / 2, y: lcd.minY + lcdH * 0.3),
            logo: CGPoint(x: cx, y: lcd.maxY + h * 0.08),
            logoSize: h * 0.05,
            dpad: CGRect(center: dc, radius: ds / 2),
            a: CGRect(center: ac, radius: r),
            b: CGRect(center: bc, radius: r),
            select: CGRect(x: cx - lcdW * 0.19 - pillW / 2, y: py - pillW * 0.2, width: pillW, height: pillW * 0.4),
            start: CGRect(x: cx + lcdW * 0.19 - pillW / 2, y: py - pillW * 0.2, width: pillW, height: pillW * 0.4),
            menu: CGRect(x: leftC - leftW * 0.2, y: h * 0.10, width: leftW * 0.4, height: leftW * 0.14),
            speaker: CGRect(x: bezel.maxX + rightW * 0.38, y: h * 0.08, width: rightW * 0.48, height: h * 0.22),
            labelSize: h * 0.032,
            brand: CGPoint(x: leftC, y: h * 0.94)
        )
    }
    let tabletopTop: CGFloat?
    let tabletopBottom: CGFloat?
    if case .tabletop(let ht, let hb) = form { tabletopTop = ht; tabletopBottom = hb } else { tabletopTop = nil; tabletopBottom = nil }

    let top = max(s.safeTop + w * 0.03, h * 0.035)
    let bl = w * 0.055
    let br = w * 0.945
    let bw = br - bl
    var lcdW = bw * 0.80
    var lcdH = lcdW * 0.9
    let padTop = bw * 0.085
    let padBottom = bw * 0.155
    if let ht = tabletopTop {
        let avail = ht - top - w * 0.04 - padTop - padBottom
        if lcdH > avail { lcdH = avail; lcdW = lcdH / 0.9 }
    }
    let cx = w / 2
    let lcd = CGRect(x: cx - lcdW / 2, y: top + padTop, width: lcdW, height: lcdH)
    let bezel = CGRect(x: bl, y: top, width: bw, height: lcd.maxY + padBottom - top)
    let ctlTop = (tabletopBottom ?? bezel.maxY) + w * 0.03
    let ch = h - ctlTop - max(s.safeBottom, w * 0.03)
    let ds = min(w * 0.38, ch * 0.46)
    let dc = CGPoint(x: w * 0.26, y: ctlTop + ch * 0.40)
    let r = min(w * 0.088, ch * 0.11) * 1.16
    let pillW = w * 0.17
    let py = ctlTop + ch * 0.80
    return PcLayout(
        bezel: bezel,
        bezelShape: rrect(bezel, w * 0.035, w * 0.035, w * 0.17, w * 0.035),
        lcd: lcd,
        led: CGPoint(x: (bezel.minX + lcd.minX) / 2, y: lcd.minY + lcdH * 0.3),
        logo: CGPoint(x: cx, y: lcd.maxY + padBottom * 0.62),
        logoSize: w * 0.052,
        dpad: CGRect(center: dc, radius: ds / 2),
        a: CGRect(center: CGPoint(x: w * 0.82, y: ctlTop + ch * 0.33), radius: r),
        b: CGRect(center: CGPoint(x: w * 0.635, y: ctlTop + ch * 0.45), radius: r),
        select: CGRect(x: w * 0.40 - pillW / 2, y: py - pillW * 0.2, width: pillW, height: pillW * 0.4),
        start: CGRect(x: w * 0.60 - pillW / 2, y: py - pillW * 0.2, width: pillW, height: pillW * 0.4),
        menu: CGRect(x: w * 0.06, y: ctlTop + ch * 0.03, width: w * 0.14, height: w * 0.05),
        speaker: CGRect(x: w * 0.70, y: ctlTop + ch * 0.66, width: w * 0.24, height: ch * 0.29),
        labelSize: w * 0.03,
        brand: CGPoint(x: w * 0.18, y: ctlTop + ch * 0.97)
    )
}

let PocketColorSkin = Skin(
    id: "console",
    name: "Pocket Color",
    inspiredBy: "Color handheld game system",
    era: "late 90s",
    variants: pcVariants,
    device: { env in AnyView(PocketColorDevice(env: env)) },
    tips: [
        "A plays / pauses. B toggles shuffle. START cycles repeat (off, all, one).",
        "D-pad: left / right skip songs, up / down change volume.",
        "SELECT cycles this console's colors.",
        "Tap the cover on the screen to switch between pixel art and the original image.",
    ],
    tipLook: TipLooks.PocketColor
)

private struct PocketColorDevice: View {
    let env: SkinEnv

    @ObservedObject private var battery = BatteryMonitor.shared

    var body: some View {
        let np = env.np
        let bodyColor = pcVariants.pick(variant: env.variant, custom: env.custom)
        let rawImg = np.art?.cgImage
        let art = np.art.flatMap { ArtCache.shared.pixelate($0, size: 56, levels: 5).cgImage }
        let placeholder = pixelPlaceholder(seed: np.album.isEmpty ? np.title : np.album, n: 28)

        DeviceBox { s in
            let L = pcLayout(s, form: env.form)
            let landscape: Bool = { if case .landscape = env.form { return true }; return false }()

            PixelCanvas { scope in
                scope.plastic(rrect(CGRect(origin: .zero, size: scope.size), 0), base: bodyColor, light: 0.14, grain: 0.45, gloss: 0.12)
                scope.drawRect(.verticalGradient([RDColor.black.copy(alpha: 0.18), .transparent], startY: 0, endY: scope.size.height * 0.02), size: CGSize(width: scope.size.width, height: scope.size.height * 0.02))
                drawShellPrint(scope, L, bodyColor, landscape: landscape)
                drawBezel(scope, L, playing: np.isPlaying, lowBattery: battery.state.percent <= 15, blossomMode: isBlossom(bodyColor))
                scope.speakerHoles(L.speaker, pitch: L.speaker.width / 6.2, holeR: L.speaker.width / 26, base: bodyColor, diagonal: true)
            }
            .at(CGRect(x: 0, y: 0, width: s.w, height: s.h))
            .allowsHitTesting(false)

            AnimatedPixelCanvas(np: np, needPos: true, needFrame: true) { scope, pos, timeMs, _ in
                scope.clipRect {
                    drawPocketColorLcd(scope, np: np, pos: pos, art: art ?? placeholder, timeMs: timeMs, raw: env.rawArt ? rawImg : nil)
                }
                scope.lcdGrid(CGRect(origin: .zero, size: scope.size), pitch: scope.size.width / 160.0, color: RDColor.black.copy(alpha: 0.06))
                scope.glassGlare(rrect(CGRect(origin: .zero, size: scope.size), 2), strength: 0.8)
            }
            .at(L.lcd)
            .allowsHitTesting(false)

            ArtTapZone(env: env, scope: s) {
                let vp = L.lcd.width / 160.0
                return CGRect(x: L.lcd.minX + 50 * vp, y: L.lcd.minY + 8 * vp, width: 60 * vp, height: 60 * vp)
            }

            DPadControl(
                color: buttonsFor(bodyColor),
                painter: isBlossom(bodyColor) ? { scope, r, arm in scope.blossomDpad(r, pressedArm: arm) } : nil
            ) { arm in
                switch arm {
                case 0: env.actions.volumeUp()
                case 1: env.actions.next()
                case 2: env.actions.volumeDown()
                default: env.actions.previous()
                }
            }
            .at(L.dpad)

            if isBlossom(bodyColor) {
                Pressable(onClick: { env.actions.playPause() }) { scope, p in scope.blossomButton(scope.size, pressed: p, letter: "A") }.at(L.a)
                Pressable(onClick: { env.actions.toggleShuffle() }) { scope, p in scope.blossomButton(scope.size, pressed: p, letter: "B") }.at(L.b)
                Pressable(onClick: { env.actions.nextVariant() }) { scope, p in scope.blossomPill(scope.size, pressed: p) }.at(L.select)
                Pressable(onClick: { env.actions.cycleRepeat() }) { scope, p in scope.blossomPill(scope.size, pressed: p) }.at(L.start)
                Pressable(onClick: { env.actions.openMenu() }) { scope, p in scope.blossomPill(scope.size, pressed: p) }.at(L.menu)
            } else {
                DomeButton(onClick: { env.actions.playPause() }, color: buttonsFor(bodyColor), gloss: 0.35).at(L.a)
                DomeButton(onClick: { env.actions.toggleShuffle() }, color: buttonsFor(bodyColor), gloss: 0.35).at(L.b)
                PillButton(onClick: { env.actions.nextVariant() }, color: pillsFor(bodyColor)).at(L.select)
                PillButton(onClick: { env.actions.cycleRepeat() }, color: pillsFor(bodyColor)).at(L.start)
                PillButton(onClick: { env.actions.openMenu() }, color: pillsFor(bodyColor)).at(L.menu)
            }

            MenuAnchor(env: env, rect: L.menu)
        }
    }
}

private func drawShellPrint(_ scope: DrawScope, _ L: PcLayout, _ body: RDColor, landscape: Bool) {
    if isBlossom(body) {
        drawBlossomPrint(scope, L, landscape: landscape)
        return
    }
    let ink = body.darken(0.5).copy(alpha: 0.9)
    let ls = L.labelSize
    scope.text("COLOR", L.select.midX, L.select.maxY + ls * 1.25, ls, ink, Faces.sansBold, .center, spacing: 0.1, emboss: 1)
    scope.text("REPEAT", L.start.midX, L.start.maxY + ls * 1.25, ls, ink, Faces.sansBold, .center, spacing: 0.1, emboss: 1)
    scope.text("SKINS", L.menu.midX, L.menu.maxY + ls * 1.25, ls, ink, Faces.sansBold, .center, spacing: 0.1, emboss: 1)
    scope.text("A", L.a.midX + L.a.width * 0.42, L.a.maxY + ls * 0.2, ls * 1.5, ink, Faces.sansBlack, .center, emboss: 1)
    scope.text("PLAY/PAUSE", L.a.midX, L.a.minY - ls * 0.35, ls * 0.9, ink, Faces.sansBold, .center, spacing: 0.06, emboss: 1)
    scope.text("B", L.b.midX + L.b.width * 0.42, L.b.maxY + ls * 0.2, ls * 1.5, ink, Faces.sansBlack, .center, emboss: 1)
    scope.text("SHUFFLE", L.b.midX, L.b.maxY + ls * 1.5, ls * 0.9, ink, Faces.sansBold, .center, spacing: 0.06, emboss: 1)

    let d = L.dpad
    let dl = ls * 0.85
    scope.text("VOL+", d.midX, d.minY - d.width * 0.075, dl, ink, Faces.sansBold, .center, emboss: 1)
    scope.text("VOL–", d.midX, d.maxY + d.width * 0.075 + dl, dl, ink, Faces.sansBold, .center, emboss: 1)
    scope.text("PREV", d.minX + d.width / 6, d.maxY - d.height * 0.2, dl, ink, Faces.sansBold, .center, emboss: 1)
    scope.text("NEXT", d.maxX - d.width / 6, d.maxY - d.height * 0.2, dl, ink, Faces.sansBold, .center, emboss: 1)
    if !landscape {
        scope.text("RETRODECK", L.brand.x, L.brand.y, ls * 1.1, ink.copy(alpha: 0.55), Faces.sansBlackItalic, .center, spacing: 0.15, emboss: 1.2)
    }
    scope.drawCircle(RDColor.white.copy(alpha: 0.06), radius: L.dpad.width * 0.62, center: L.dpad.center, style: .stroke(width: 2))
}

private func drawBlossomPrint(_ scope: DrawScope, _ L: PcLayout, landscape: Bool) {
    let ls = L.labelSize
    scope.whiteMark("COLOR", L.select.midX, L.select.maxY + ls * 1.25, ls, Faces.sansBold, .center, spacing: 0.1)
    scope.whiteMark("REPEAT", L.start.midX, L.start.maxY + ls * 1.25, ls, Faces.sansBold, .center, spacing: 0.1)
    scope.whiteMark("SKINS", L.menu.midX, L.menu.maxY + ls * 1.25, ls, Faces.sansBold, .center, spacing: 0.1)
    scope.whiteMark("PLAY/PAUSE", L.a.midX, L.a.minY - ls * 0.35, ls * 0.9, Faces.sansBold, .center, spacing: 0.06)
    scope.whiteMark("SHUFFLE", L.b.midX, L.b.maxY + ls * 1.5, ls * 0.9, Faces.sansBold, .center, spacing: 0.06)
    let d = L.dpad
    let dl = ls * 0.85
    scope.whiteMark("VOL+", d.midX, d.minY - d.width * 0.075, dl, Faces.sansBold, .center)
    scope.whiteMark("VOL–", d.midX, d.maxY + d.width * 0.075 + dl, dl, Faces.sansBold, .center)
    scope.whiteMark("PREV", d.minX + d.width / 6, d.maxY - d.height * 0.2, dl, Faces.sansBold, .center)
    scope.whiteMark("NEXT", d.maxX - d.width / 6, d.maxY - d.height * 0.2, dl, Faces.sansBold, .center)
    if !landscape {
        scope.whiteMark("RETRODECK", L.brand.x, L.brand.y, ls * 1.1, Faces.sansBlackItalic, .center, spacing: 0.15)
    }
}

private func drawBezel(_ scope: DrawScope, _ L: PcLayout, playing: Bool, lowBattery: Bool, blossomMode: Bool = false) {
    if blossomMode {
        scope.dropShadow(L.bezelShape, color: mauve.copy(alpha: 0.25), blur: L.logoSize * 0.4, dy: L.logoSize * 0.12)
        scope.drawPath(L.bezelShape, brush: .verticalGradient([blossomFrame.lighten(0.25), blossomFrame, blossomFrame.darken(0.04)], startY: L.bezel.minY, endY: L.bezel.maxY))
        scope.drawPath(L.bezelShape, brush: Textures.grainBrush, alpha: 0.2, blend: .overlay)
        scope.drawPath(L.bezelShape, color: mauve, style: .stroke(width: L.logoSize * 0.06))
        scope.drawPath(rrect(L.lcd.inflate(L.logoSize * 0.14), 6), color: mauve, style: .stroke(width: L.logoSize * 0.06))
    } else {
        scope.dropShadow(L.bezelShape, color: RDColor.black.copy(alpha: 0.45), blur: L.logoSize * 0.5, dy: L.logoSize * 0.18)
        scope.drawPath(L.bezelShape, brush: .verticalGradient([bezelColor.lighten(0.1), bezelColor, bezelColor.darken(0.25)], startY: L.bezel.minY, endY: L.bezel.maxY))
        scope.drawPath(L.bezelShape, brush: Textures.grainBrush, alpha: 0.25, blend: .overlay)
        scope.bevel(L.bezelShape, width: 2.5, light: 0.25, dark: 0.4)
    }

    scope.recess(rrect(L.lcd.inflate(L.logoSize * 0.08), 4), fill: .black, depth: L.logoSize * 0.2)

    let ledR = L.logoSize * 0.16
    scope.drawCircle(RDColor.black.copy(alpha: 0.5), radius: ledR * 1.3, center: L.led)
    let ledOn = lowBattery ? RDColor(0xFF9A2A22) : RDColor(0xFFFF3B30)
    scope.drawCircle(playing ? ledOn : RDColor(0xFF4A1512), radius: ledR, center: L.led)
    if playing && !lowBattery { scope.glow(L.led, ledR * 4, RDColor(0xFFFF3B30)) }
    scope.drawCircle(RDColor.white.copy(alpha: 0.55), radius: ledR * 0.35, center: L.led + CGPoint(x: -ledR * 0.3, y: -ledR * 0.35))
    if blossomMode {
        scope.whiteMark("POWER", L.led.x, L.led.y + ledR * 3.4, L.logoSize * 0.36, Faces.sansBold, .center, spacing: 0.08)
    } else {
        scope.text("POWER", L.led.x, L.led.y + ledR * 3.4, L.logoSize * 0.36, RDColor(0xFF9C9CA8), Faces.sansBold, .center, spacing: 0.08)
    }

    let ls = L.logoSize
    let pocketW = measureText("POCKET ", sizePx: ls, face: Faces.sansBlackItalic)
    let colorW = measureText("COLOR", sizePx: ls, face: Faces.sansBlackItalic)
    var x = L.logo.x - (pocketW + colorW) / 2
    if blossomMode {
        scope.whiteMark("POCKET ", x, L.logo.y, ls, Faces.sansBlackItalic, .left)
    } else {
        scope.text("POCKET ", x, L.logo.y, ls, RDColor(0xFFE9E9F0), Faces.sansBlackItalic)
    }
    x += pocketW
    for (i, c) in "COLOR".enumerated() {
        let s = String(c)
        scope.text(s, x, L.logo.y, ls, logoColors[i], Faces.sansBlackItalic)
        x += measureText(s, sizePx: ls, face: Faces.sansBlackItalic)
    }
    scope.glassGlare(L.bezelShape, strength: 0.7)
}

// MARK: - 160x144 Virtual Pixel LCD

private let skyBands = [RDColor(0xFF8FD3FF), RDColor(0xFF7CC4F7), RDColor(0xFF68B3EE), RDColor(0xFF58A2E2), RDColor(0xFF4B92D6)]
private let cream = RDColor(0xFFF8F4E3)
private let lcdInk = RDColor(0xFF202030)

private func drawPocketColorLcd(_ scope: DrawScope, np: NowPlaying, pos: Int64, art: CGImage?, timeMs: Int64, raw: CGImage? = nil) {
    let vp = scope.size.width / 160.0
    func r(_ x: CGFloat, _ y: CGFloat, _ w: CGFloat, _ h: CGFloat) -> CGRect {
        CGRect(x: x * vp, y: y * vp, width: w * vp, height: h * vp)
    }

    for (i, c) in skyBands.enumerated() {
        scope.drawRect(c, topLeft: CGPoint(x: 0, y: CGFloat(i) * 16 * vp), size: CGSize(width: scope.size.width, height: 16 * vp))
    }

    let drift = np.isPlaying ? CGFloat(timeMs / 120).truncatingRemainder(dividingBy: 200) : 20
    func cloud(_ x: CGFloat, _ y: CGFloat) {
        let cx = (x + drift).truncatingRemainder(dividingBy: 200) - 30
        for cr in [r(cx, y + 3, 22, 5), r(cx + 4, y, 12, 4), r(cx + 9, y - 2, 8, 3)] {
            scope.drawRect(.white, topLeft: cr.topLeft, size: cr.size)
        }
    }
    cloud(0, 14); cloud(110, 30); cloud(60, 58)

    if np.shuffle {
        let sr = r(3, 3, 27, 11)
        scope.drawRect(.white, topLeft: sr.topLeft, size: sr.size)
        PixelFont.drawPixelText(scope, "SHUF", origin: CGPoint(x: 5 * vp, y: 5 * vp), px: vp, color: RDColor(0xFF2A58C8))
    }
    if np.repeatMode != .off {
        let t = np.repeatMode == .one ? "RPT1" : "RPT"
        let w = CGFloat(PixelFont.cells(t)) + 4
        let rr = r(157 - w, 3, w, 11)
        scope.drawRect(.white, topLeft: rr.topLeft, size: rr.size)
        PixelFont.drawPixelText(scope, t, origin: CGPoint(x: (159 - w) * vp, y: 5 * vp), px: vp, color: RDColor(0xFFD02040))
    }

    let ar = r(50, 8, 60, 60)
    scope.drawRect(lcdInk, topLeft: ar.topLeft, size: ar.size)
    let fr = r(51, 9, 58, 58)
    scope.drawRect(.white, topLeft: fr.topLeft, size: fr.size)
    if let raw {
        scope.drawArt(raw, r(53, 11, 54, 54), seed: np.album)
    } else {
        scope.drawArt(art, r(53, 11, 54, 54), seed: np.album.isEmpty ? np.title : np.album, pixelated: true)
    }

    let box = r(3, 75, 154, 66)
    scope.drawRect(lcdInk, topLeft: box.topLeft, size: box.size)
    let innerBox = r(4, 76, 152, 64)
    scope.drawRect(cream, topLeft: innerBox.topLeft, size: innerBox.size)
    let lineBox = r(6, 78, 148, 1)
    scope.drawRect(RDColor(0xFF9090B0), topLeft: lineBox.topLeft, size: lineBox.size)

    let title = PixelFont.clean(np.hasTrack ? np.title.uppercased() : "NO MUSIC")
    let tw = PixelFont.width(title, px: vp)
    let box2 = r(9, 82, 142, 9)
    let off = marquee(timeMs: timeMs, textW: tw, boxW: box2.width, pxPerSec: 22 * vp)
    scope.clipRect(box2.minX, box2.minY, box2.maxX, box2.maxY) {
        PixelFont.drawPixelText(scope, title, origin: CGPoint(x: box2.minX - off, y: box2.minY), px: vp, color: lcdInk)
        if off > 0 {
            PixelFont.drawPixelText(scope, title, origin: CGPoint(x: box2.minX - off + tw + box2.width * 0.35, y: box2.minY), px: vp, color: lcdInk)
        }
    }

    let artist = PixelFont.clean(np.hasTrack ? np.artist : "Open Spotify")
    let aw = PixelFont.width(artist, px: vp)
    let abox = r(9, 94, 142, 8)
    let aoff = marquee(timeMs: timeMs, textW: aw, boxW: abox.width, pxPerSec: 22 * vp)
    scope.clipRect(abox.minX, abox.minY, abox.maxX, abox.maxY) {
        PixelFont.drawPixelText(scope, artist, origin: CGPoint(x: abox.minX - aoff, y: abox.minY), px: vp, color: RDColor(0xFF2A58C8))
        if aoff > 0 {
            PixelFont.drawPixelText(scope, artist, origin: CGPoint(x: abox.minX - aoff + aw + abox.width * 0.35, y: abox.minY), px: vp, color: RDColor(0xFF2A58C8))
        }
    }

    PixelFont.drawPixelText(scope, "TIME", origin: CGPoint(x: 9 * vp, y: 108 * vp), px: vp, color: lcdInk)
    let bar = r(36, 108, 115, 7)
    scope.drawRect(lcdInk, topLeft: bar.topLeft, size: bar.size)
    let track = r(37, 109, 113, 5)
    scope.drawRect(RDColor(0xFF505060), topLeft: track.topLeft, size: track.size)

    let p = np.durationMs > 0 ? min(max(0, CGFloat(pos) / CGFloat(np.durationMs)), 1) : 0
    let fillColor: RDColor = p < 0.5 ? RDColor(0xFF38D048) : (p < 0.8 ? RDColor(0xFFF8C820) : RDColor(0xFFF84838))
    let fillRect = r(37, 109, 113 * p, 5)
    scope.drawRect(fillColor, topLeft: fillRect.topLeft, size: fillRect.size)
    let hiRect = r(37, 109, 113 * p, 1)
    scope.drawRect(RDColor.white.copy(alpha: 0.5), topLeft: hiRect.topLeft, size: hiRect.size)

    PixelFont.drawPixelText(scope, formatTime(pos), origin: CGPoint(x: 9 * vp, y: 124 * vp), px: vp, color: lcdInk)
    let dur = formatTime(np.durationMs)
    PixelFont.drawPixelText(scope, dur, origin: CGPoint(x: CGFloat(151 - PixelFont.cells(dur)) * vp, y: 124 * vp), px: vp, color: lcdInk)

    let blink = (timeMs / 520) % 2 == 0
    let status = np.isPlaying ? ">PLAY" : (blink ? "PAUSE" : "")
    if !status.isEmpty {
        PixelFont.drawPixelText(scope, status, origin: CGPoint(x: (80 - CGFloat(PixelFont.cells(status)) / 2) * vp, y: 124 * vp), px: vp, color: RDColor(0xFFD02040))
    }

    scope.drawRect(.radialGradient([.transparent, RDColor.black.copy(alpha: 0.18)], center: scope.center, radius: scope.size.maxDimension * 0.75))
}


// ------------------------------------------------------------------ widget

let pocketColorWidget = SkinWidget(layout: handheldWidgetGeo) { s, f in
    let body = pcVariants.pick(variant: f.variant, custom: f.custom)
    let art = f.np.art.flatMap { ArtCache.shared.pixelate($0, size: 56, levels: 5).cgImage }
        ?? pixelPlaceholder(seed: f.np.album.isEmpty ? f.np.title : f.np.album, n: 28)
    drawHandheldWidget(s, f, body: body, bezel: isBlossom(body) ? blossomFrame : bezelColor, buttonColor: buttonsFor(body), dpadColor: buttonsFor(body), ink: isBlossom(body) ? mauve : body.darken(0.5)) { s in
        drawPocketColorLcd(s, np: f.np, pos: f.np.livePosition(), art: art, timeMs: f.timeMs, raw: f.rawArt ? f.np.art?.cgImage : nil)
    }
}
