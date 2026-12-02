import SwiftUI

private let petVariants = [
    Variant(name: "Bubblegum", swatch: RDColor(0xFFE6559A)),
    Variant(name: "Grape Soda", swatch: RDColor(0xFF8A63D6)),
    Variant(name: "Mint", swatch: RDColor(0xFF34B99E)),
    Variant(name: "Sunny", swatch: RDColor(0xFFF4B42A)),
]
private let petLcdBg = RDColor(0xFFB9C6A6)
private let petDot = RDColor(0xFF1C2418)
private let petGW = 48
private let petGH = 32

private func eggPath(_ r: CGRect) -> Path {
    let w = r.width
    let h = r.height
    var p = Path()
    p.move(to: CGPoint(x: r.minX + w / 2, y: r.minY))
    p.addCurve(to: CGPoint(x: r.maxX, y: r.minY + h * 0.66), control1: CGPoint(x: r.minX + w * 0.95, y: r.minY), control2: CGPoint(x: r.maxX, y: r.minY + h * 0.55))
    p.addCurve(to: CGPoint(x: r.minX + w / 2, y: r.maxY), control1: CGPoint(x: r.maxX, y: r.minY + h * 0.9), control2: CGPoint(x: r.minX + w * 0.78, y: r.maxY))
    p.addCurve(to: CGPoint(x: r.minX, y: r.minY + h * 0.66), control1: CGPoint(x: r.minX + w * 0.22, y: r.maxY), control2: CGPoint(x: r.minX, y: r.minY + h * 0.9))
    p.addCurve(to: CGPoint(x: r.minX + w / 2, y: r.minY), control1: CGPoint(x: r.minX, y: r.minY + h * 0.55), control2: CGPoint(x: r.minX + w * 0.05, y: r.minY))
    p.closeSubpath()
    return p
}

private struct PetLayout {
    let egg: CGRect
    let face: CGRect
    let lcd: CGRect
    let buttons: [CGRect]
    let reset: CGRect
    let ring: CGPoint
    let u: CGFloat

    func icon(_ i: Int) -> CGPoint {
        CGPoint(x: lcd.minX + lcd.width * (CGFloat(i % 4) + 0.5) / 4, y: i < 4 ? lcd.minY - u * 0.065 : lcd.maxY + u * 0.065)
    }

    func iconHit(_ i: Int) -> CGRect {
        CGRect(center: icon(i), radius: u * 0.06)
    }
}

private func petLayout(_ s: DeviceScope, form: Form) -> PetLayout {
    let w = s.w
    let h = s.h
    let tabletopTop: CGFloat?
    let tabletopBottom: CGFloat?
    if case .tabletop(let ht, let hb) = form { tabletopTop = ht; tabletopBottom = hb } else { tabletopTop = nil; tabletopBottom = nil }

    let availTop = s.safeTop + min(w, h) * 0.12
    let availH = h - availTop - s.safeBottom - min(w, h) * 0.04
    let ew = min(w * 0.92, availH * 0.8)
    let eh = ew * 1.25
    let ex = (w - ew) / 2
    let ey = tabletopTop != nil ? availTop : availTop + (availH - eh) / 2
    let egg = CGRect(x: ex, y: ey, width: ew, height: eh)
    let face = CGRect(x: ex + ew * 0.1, y: ey + eh * 0.16, width: ew * 0.8, height: eh * 0.58)
    var lw = ew * 0.62
    var lh = lw * CGFloat(petGH) / CGFloat(petGW)
    if let ht = tabletopTop {
        let maxH = ht - (ey + eh * 0.27) - ew * 0.08
        if lh > maxH { lh = maxH; lw = lh * CGFloat(petGW) / CGFloat(petGH) }
    }
    let lcd = CGRect(x: w / 2 - lw / 2, y: ey + eh * 0.27, width: lw, height: lh)
    let by = tabletopBottom.map { $0 + ew * 0.12 } ?? (ey + eh * 0.82)
    let br = ew * 0.075 * 1.16
    let buttons = [
        CGRect(center: CGPoint(x: w / 2 - ew * 0.24, y: by - ew * 0.02), radius: br),
        CGRect(center: CGPoint(x: w / 2, y: by + ew * 0.04), radius: br),
        CGRect(center: CGPoint(x: w / 2 + ew * 0.24, y: by - ew * 0.02), radius: br),
    ]
    let reset = CGRect(center: CGPoint(x: w / 2, y: ey + eh * 0.95), radius: ew * 0.035)
    return PetLayout(egg: egg, face: face, lcd: lcd, buttons: buttons, reset: reset, ring: CGPoint(x: w / 2, y: ey - ew * 0.02), u: ew)
}

let PocketPetSkin = Skin(
    id: "pocketpet",
    name: "Pocket Pet",
    inspiredBy: "90s keychain virtual pet",
    era: "1996",
    variants: petVariants,
    device: { env in AnyView(PocketPetDevice(env: env)) },
    tips: [
        "The three buttons are PREV, PLAY and NEXT.",
        "Tap the printed shuffle and repeat icons above the screen to change play mode.",
        "The pet dances to the real beat and naps when the music stops.",
        "The gear icon opens themes. Tap the dotted poster to see the original cover.",
    ],
    tipLook: TipLooks.PocketPet
)

private struct PocketPetDevice: View {
    let env: SkinEnv

    var body: some View {
        let np = env.np
        let bodyColor = petVariants.pick(variant: env.variant, custom: env.custom)
        let rawImg = np.art?.cgImage

        DeviceBox { s in
            let L = petLayout(s, form: env.form)

            PixelCanvas { scope in
                drawPetShell(scope, L, bodyColor, np: np)
            }
            .at(CGRect(x: 0, y: 0, width: s.w, height: s.h))
            .allowsHitTesting(false)

            AnimatedPixelCanvas(np: np, needPos: true, needFrame: true, needMusic: true) { scope, pos, nowMs, snap in
                drawPetLcd(scope, np: np, pos: pos, clock: snap, timeMs: nowMs, raw: env.rawArt ? rawImg : nil)
                scope.glassGlare(rrect(CGRect(origin: .zero, size: scope.size), 6), strength: 1)
            }
            .at(L.lcd)
            .allowsHitTesting(false)

            ArtTapZone(env: env, scope: s) {
                guard np.art != nil else { return nil }
                let d = L.lcd.width / CGFloat(petGW)
                return CGRect(x: L.lcd.minX + 32 * d, y: L.lcd.minY + 10 * d, width: 15 * d, height: 15 * d)
            }

            let acts: [() -> Void] = [{ env.actions.previous() }, { env.actions.playPause() }, { env.actions.next() }]
            ForEach(0..<3, id: \.self) { i in
                DomeButton(onClick: acts[i], color: RDColor(0xFFFFD447), gloss: 0.6).at(L.buttons[i])
            }

            Pressable(onClick: { env.actions.toggleShuffle() }) { scope, p in
                if p { scope.drawCircle(RDColor.black.copy(alpha: 0.08), radius: scope.size.minDimension / 2) }
            }.at(L.iconHit(2))

            Pressable(onClick: { env.actions.cycleRepeat() }) { scope, p in
                if p { scope.drawCircle(RDColor.black.copy(alpha: 0.08), radius: scope.size.minDimension / 2) }
            }.at(L.iconHit(3))

            Pressable(onClick: { env.actions.openMenu() }) { scope, p in
                if p { scope.drawCircle(RDColor.black.copy(alpha: 0.08), radius: scope.size.minDimension / 2) }
            }.at(L.iconHit(7))

            MenuAnchor(env: env, rect: L.iconHit(7))
        }
    }
}

private func drawPetShell(_ scope: DrawScope, _ L: PetLayout, _ body: RDColor, np: NowPlaying) {
    let playing = np.isPlaying
    let u = L.u
    scope.plastic(rrect(CGRect(origin: .zero, size: scope.size), 0), base: body.darken(0.25), light: 0.12, grain: 0.5)
    drawGlitter(scope, CGRect(origin: .zero, size: scope.size), body: body, count: 900, seed: 3)

    let ringR = u * 0.07
    let rc = CGPoint(x: L.ring.x, y: L.ring.y - ringR * 1.6)
    scope.drawCircle(RDColor.black.copy(alpha: 0.3), radius: ringR, center: rc + CGPoint(x: 3, y: 5), style: .stroke(width: u * 0.018))
    scope.drawCircle(.sweepGradient([RDColor(0xFFF2F2F5), RDColor(0xFF8A8D93), RDColor(0xFFF2F2F5), RDColor(0xFF6E7278), RDColor(0xFFF2F2F5)], center: rc), radius: ringR, center: rc, style: .stroke(width: u * 0.016))

    let egg = eggPath(L.egg)
    scope.dropShadow(egg, color: RDColor.black.copy(alpha: 0.5), blur: u * 0.05, dy: u * 0.03)
    scope.plastic(egg, base: body, light: 0.18, grain: 0.35)
    scope.clipPath(egg) {
        drawGlitter(scope, L.egg, body: body, count: 450, seed: 7)
        scope.drawRect(.radialGradient([RDColor.white.copy(alpha: 0.25), .transparent], center: L.egg.topLeft + CGPoint(x: L.egg.width * 0.3, y: L.egg.height * 0.18), radius: L.egg.width * 0.5), topLeft: L.egg.topLeft, size: L.egg.size)
        scope.drawRect(.radialGradient([.transparent, RDColor.black.copy(alpha: 0.28)], center: L.egg.center, radius: L.egg.width * 0.75), topLeft: L.egg.topLeft, size: L.egg.size)
    }
    scope.bevel(egg, width: u * 0.012, light: 0.55, dark: 0.4)

    let face = rrect(L.face, u * 0.12)
    scope.drawPath(face, brush: .verticalGradient([RDColor(0xFFFFF4FA), RDColor(0xFFFCE3EF)], startY: L.face.minY, endY: L.face.maxY))
    scope.clipPath(face) {
        var rnd = SeededRandom(4)
        let cols = [RDColor(0xFFFF8CC0), RDColor(0xFF8AD7F0), RDColor(0xFFFFD447), RDColor(0xFFB99BFF)]
        for it in 0..<26 {
            let c = CGPoint(x: L.face.minX + CGFloat(rnd.nextFloat()) * L.face.width, y: L.face.minY + CGFloat(rnd.nextFloat()) * L.face.height)
            let col = cols[it % 4].copy(alpha: 0.45)
            if it % 2 == 0 { drawStar(scope, c, radius: u * 0.025, color: col) } else { scope.drawCircle(col, radius: u * 0.012, center: c) }
        }
    }
    scope.innerShadow(face, color: RDColor.black.copy(alpha: 0.25), blur: u * 0.01, dy: u * 0.006)

    let on = RDColor(0xFF6B2F8A)
    let off = RDColor(0xFF6B4B7A).copy(alpha: 0.35)
    let isz = u * 0.055
    scope.text("♪", L.icon(0).x, L.icon(0).y + isz * 0.35, isz, playing ? on : off, Faces.sansBold, .center)
    scope.text("♥", L.icon(1).x, L.icon(1).y + isz * 0.35, isz, np.hasTrack ? on : off, Faces.sansBold, .center)
    scope.shuffleIcon(L.icon(2), isz, np.shuffle ? on : off)
    scope.repeatIcon(L.icon(3), isz, np.repeatMode != .off ? on : off, one: np.repeatMode == .one)
    scope.text("Zz", L.icon(4).x, L.icon(4).y + isz * 0.3, isz * 0.8, !playing ? on : off, Faces.sansBlack, .center)
    scope.text("♫", L.icon(5).x, L.icon(5).y + isz * 0.35, isz, off, Faces.sansBold, .center)
    scope.text("★", L.icon(6).x, L.icon(6).y + isz * 0.35, isz, off, Faces.sansBold, .center)
    gearIcon(scope, L.icon(7), radius: isz * 0.45, color: on)

    let cap = u * 0.022
    scope.text("SHUFFLE", L.icon(2).x, L.icon(2).y - isz * 0.7, cap, on, Faces.sansBold, .center)
    scope.text("REPEAT", L.icon(3).x, L.icon(3).y - isz * 0.7, cap, on, Faces.sansBold, .center)
    scope.text("SKINS", L.icon(7).x, L.icon(7).y + isz * 1.05, cap, on, Faces.sansBold, .center)

    scope.recess(rrect(L.lcd.inflate(u * 0.03), u * 0.04), fill: RDColor(0xFF3C3C46), depth: u * 0.01)

    for (i, s) in ["PREV", "PLAY", "NEXT"].enumerated() {
        let b = L.buttons[i]
        scope.text(s, b.midX, b.maxY + u * 0.04, u * 0.03, body.darken(0.5), Faces.sansBlack, .center, emboss: 1.2)
    }
    scope.text("Pocket Pet", L.egg.midX, L.egg.minY + L.egg.height * 0.1, u * 0.06, RDColor.white.copy(alpha: 0.9), Faces.sansBlackItalic, .center, emboss: 1.5)
    if playing {
        scope.text("♪", L.egg.midX + u * 0.17, L.egg.minY + L.egg.height * 0.09, u * 0.05, RDColor.white.copy(alpha: 0.8), Faces.sansBold)
    }
}

private func gearIcon(_ scope: DrawScope, _ c: CGPoint, radius r: CGFloat, color: RDColor) {
    for i in 0..<8 {
        let a = Double(i) * 45.0 * .pi / 180.0
        let p = CGPoint(x: c.x + CGFloat(cos(a)) * r * 1.05, y: c.y + CGFloat(sin(a)) * r * 1.05)
        scope.drawCircle(color, radius: r * 0.28, center: p)
    }
    scope.drawCircle(color, radius: r * 0.95, center: c)
    scope.drawCircle(RDColor(0xFFFFF4FA), radius: r * 0.38, center: c)
}

private func drawGlitter(_ scope: DrawScope, _ r: CGRect, body: RDColor, count: Int, seed: Int) {
    var rnd = SeededRandom(seed)
    for _ in 0..<count {
        let c = CGPoint(x: r.minX + CGFloat(rnd.nextFloat()) * r.width, y: r.minY + CGFloat(rnd.nextFloat()) * r.height)
        let s = CGFloat(rnd.nextFloat()) * 2.6 + 0.6
        let col: RDColor = switch rnd.nextInt(5) {
        case 0: .white
        case 1: body.lighten(0.6)
        case 2: RDColor(0xFFFFE9A8)
        default: body.lighten(0.3)
        }
        scope.drawCircle(col.copy(alpha: 0.25 + CGFloat(rnd.nextFloat()) * 0.5), radius: s, center: c)
    }
}

private func drawStar(_ scope: DrawScope, _ c: CGPoint, radius r: CGFloat, color: RDColor) {
    var p = Path()
    for i in 0..<10 {
        let a = Double(i * 36 - 90) * .pi / 180.0
        let rr = i % 2 == 0 ? r : r * 0.45
        let pt = CGPoint(x: c.x + CGFloat(cos(a)) * rr, y: c.y + CGFloat(sin(a)) * rr)
        if i == 0 { p.move(to: pt) } else { p.addLine(to: pt) }
    }
    p.closeSubpath()
    scope.drawPath(p, color: color)
}

private let petDanceA = [
    "....######....", "..##......##..", ".#..........#.", "##..........##", "##..#....#..##", "##..........##", ".#...#..#...#.",
    ".#....##....#.", "..##......##..", "#...######...#", ".#..#....#..#.", "..##......##..", "...#......#...", "..##......##..",
]
private let petDanceB = [
    "....######....", "..##......##..", ".#..........#.", "##..........##", "##.#.#..#.#.##", "##..........##", ".#..........#.",
    ".#...####...#.", "..##......##..", "....######....", "..#.#....#.#..", ".#..........#.", "....#....#....", "...##....##...",
]
private let petSleep = [
    "..............", "..............", "....######....", "..##......##..", ".#..........#.", "#............#", "#..###..###..#",
    "#............#", "#.....##.....#", ".#..........#.", "..##########..", "..............", "..............", "..............",
]
private let noteSprite = ["..##", "..#.", "..#.", "###.", "##.."]
private let zeeSprite = ["###", "..#", ".#.", "###"]

private func drawPetLcd(_ scope: DrawScope, np: NowPlaying, pos: Int64, clock: MusicSnapshot?, timeMs: Int64, raw: CGImage? = nil) {
    scope.drawRect(.verticalGradient([petLcdBg.lighten(0.08), petLcdBg, petLcdBg.darken(0.06)], startY: 0, endY: scope.size.height))
    let d = scope.size.width / CGFloat(petGW)
    var grid = Array(repeating: Array(repeating: false, count: petGW), count: petGH)

    func sprite(_ s: [String], _ x0: Int, _ y0: Int) {
        for (y, row) in s.enumerated() {
            for (x, ch) in row.enumerated() where ch == "#" {
                let gx = x0 + x; let gy = y0 + y
                if gx >= 0 && gx < petGW && gy >= 0 && gy < petGH { grid[gy][gx] = true }
            }
        }
    }

    let title = PixelFont.clean(np.hasTrack ? "\(np.title) - \(np.artist)".uppercased() : "FEED ME MUSIC") + "   "
    let cells = max(1, PixelFont.cells(title) + 6)
    let scroll = Int((timeMs / 110) % Int64(cells))
    rasterText(title, x0: -scroll, y0: 0, grid: &grid)
    rasterText(title, x0: -scroll + cells, y0: 0, grid: &grid)
    for x in 0..<petGW { grid[8][x] = (x % 2 == 0) }

    let energy = clock?.energy ?? (np.isPlaying ? 1 : 0)
    let beats = clock?.beats ?? 0
    let beat = beats % 2 == 0
    let sway = energy > 0.2 ? [-2, 0, 2, 0][beats % 4] : 0
    let bob = (energy > 0.2 && (clock?.beat() ?? 0) > 0.4) ? -1 : 0
    let sp = energy < 0.2 ? petSleep : (beat ? petDanceA : petDanceB)
    sprite(sp, (np.art != nil ? 14 : 17) + sway, 15 + bob)

    if let art = np.art {
        let n = 13
        let dots = ArtCache.shared.dither(art, n: n)
        let px0 = petGW - n - 2
        let py0 = 11
        for x in -1...n {
            grid[py0 - 1][px0 + x] = true
            grid[py0 + n][px0 + x] = true
        }
        for y in -1...n {
            grid[py0 + y][px0 - 1] = true
            grid[py0 + y][min(px0 + n, petGW - 1)] = true
        }
        for i in dots.indices where dots[i] {
            grid[py0 + i / n][px0 + i % n] = true
        }
    }

    if energy < 0.2 {
        sprite(zeeSprite, np.art != nil ? 6 : 33, 12 + Int((timeMs / 600) % 2))
    } else {
        let ph = beats % 6
        sprite(noteSprite, 8, 22 - ph)
        if np.art == nil { sprite(noteSprite, 37, 18 - (ph + 3) % 6) } else { sprite(noteSprite, 3, 14 - (ph + 3) % 6) }
    }

    let p = np.durationMs > 0 ? Float(pos) / Float(np.durationMs) : 0
    for x in 0..<petGW { grid[petGH - 1][x] = x < Int(Float(petGW) * p) || x % 4 == 0 }

    for gy in 0..<petGH {
        for gx in 0..<petGW {
            let tl = CGPoint(x: CGFloat(gx) * d + d * 0.06, y: CGFloat(gy) * d + d * 0.06)
            if grid[gy][gx] {
                scope.drawRect(petDot.copy(alpha: 0.18), topLeft: tl + CGPoint(x: d * 0.3, y: d * 0.35), size: CGSize(width: d * 0.88, height: d * 0.88))
                scope.drawRect(petDot, topLeft: tl, size: CGSize(width: d * 0.88, height: d * 0.88))
            } else {
                scope.drawRect(petDot.copy(alpha: 0.05), topLeft: tl, size: CGSize(width: d * 0.88, height: d * 0.88))
            }
        }
    }

    if let raw, np.art != nil {
        scope.drawArtStyled(raw, CGRect(x: 33 * d, y: 11 * d, width: 13 * d, height: 13 * d))
    }
}

private func rasterText(_ s: String, x0: Int, y0: Int, grid: inout [[Bool]]) {
    var x = x0
    for ch in s {
        let g = PixelFont.glyph(ch)
        for col in 0..<5 {
            let bits = g[col]
            for row in 0..<7 where ((bits >> row) & 1) == 1 {
                let gx = x + col; let gy = y0 + row
                if gx >= 0 && gx < petGW && gy >= 0 && gy < petGH { grid[gy][gx] = true }
            }
        }
        x += 6
    }
}


// ------------------------------------------------------------------ widget: the egg on its side of the home screen

let pocketPetWidget = SkinWidget(layout: { w, h in
    let gw = CGFloat(petGW), gh = CGFloat(petGH)
    let lh = h * 0.62
    let lw = min(lh * gw / gh, w * 0.6)
    let lcd = CGRect(x: h * 0.16, y: (h - lw * gh / gw) / 2, width: lw, height: lw * gh / gw)
    let bx = (lcd.maxX + w) / 2
    let r = min(h * 0.12, (w - lcd.maxX) * 0.22)
    return WidgetGeometry(screen: lcd, buttons: [rectAround(CGPoint(x: bx, y: h * 0.22), r), rectAround(CGPoint(x: bx, y: h * 0.5), r), rectAround(CGPoint(x: bx, y: h * 0.78), r)])
}) { s, f in
    let size = s.size
    let body = petVariants.pick(variant: f.variant, custom: f.custom)
    let shell = rrect(CGRect(origin: .zero, size: size), size.height * 0.45)
    s.plastic(shell, base: body, light: 0.2, grain: 0.35)
    s.clipPath(shell) { drawGlitter(s, CGRect(origin: .zero, size: size), body: body, count: 260, seed: 8) }
    s.bevel(shell, width: 4, light: 0.5, dark: 0.4)
    let l = f.geo.screen
    s.drawPath(rrect(l.inflate(size.height * 0.08), size.height * 0.12), color: RDColor(0xFFFFF4FA))
    s.recess(rrect(l.inflate(4), 6), fill: RDColor(0xFF3C3C46), depth: 4)
    s.translate(l.minX, l.minY) {
        s.drawIntoLcd(l.size) { drawPetLcd(s, np: f.np, pos: f.np.livePosition(), clock: nil, timeMs: f.timeMs, raw: f.rawArt ? f.np.art?.cgImage : nil) }
    }
    for (i, b) in f.geo.buttons.enumerated() {
        s.domeButton(b.center, radius: b.width / 2 / 1.16, color: RDColor(0xFFFFD447), pressed: false, gloss: 0.6)
        s.text(["◀", "▶❚❚", "▶"][i], b.maxX + size.height * 0.02, b.midY + size.height * 0.025, size.height * 0.07, body.darken(0.55), Faces.sansBold)
    }
}
