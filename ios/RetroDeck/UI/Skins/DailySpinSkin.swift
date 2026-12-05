import SwiftUI

private let dsVariants = [
    Variant(name: "Morning", swatch: RDColor(0xFFF1E8D4)),
    Variant(name: "Evening Pink", swatch: RDColor(0xFFF3D9D2)),
    Variant(name: "Financial", swatch: RDColor(0xFFF5DCC0)),
]
private let dsInk = RDColor(0xFF1B1813)
private let stampRed = RDColor(0xFFB3261E)

private struct DsLayout {
    let page: CGRect
    let stamps: [CGRect]
    let progress: CGRect
    let u: CGFloat
    let landscape: Bool
    let fold: CGFloat
    let modes: [CGRect]
}

private func dsLayout(_ s: DeviceScope, form: Form) -> DsLayout {
    let w = s.w
    let h = s.h
    let m = min(w, h) * 0.05
    let pl = max(s.safeLeft, 0) + m
    let pt = max(s.safeTop, 0) + m
    let pr = w - max(s.safeRight, 0) - m
    let pb = h - max(s.safeBottom, 0) - m
    let page = CGRect(x: pl, y: pt, width: pr - pl, height: pb - pt)

    if case .landscape = form {
        let colL = page.minX + page.width * 0.74
        let sh = page.height * 0.13
        let stamps = (0..<3).map { i in
            CGRect(x: colL, y: page.minY + page.height * (0.5 + CGFloat(i) * 0.16), width: page.maxX - colL, height: sh)
        }
        let mw = (page.maxX - colL - m * 0.2) / 2
        let modes = (0..<4).map { i in
            let c = i % 2; let r = i / 2
            return CGRect(x: colL + CGFloat(c) * (mw + m * 0.2), y: page.minY + page.height * (0.3 + CGFloat(r) * 0.09), width: mw, height: page.height * 0.075)
        }
        return DsLayout(page: page, stamps: stamps, progress: CGRect(x: colL, y: page.minY + page.height * 0.23, width: page.maxX - colL, height: page.height * 0.05), u: h, landscape: true, fold: w * 0.5, modes: modes)
    }

    let tabletopFold: CGFloat? = {
        if case .tabletop(let ht, let hb) = form { return (ht + hb) / 2 }
        return nil
    }()
    let sh = w * 0.15
    let by = page.maxY - sh
    let gap = w * 0.025
    let sw = (page.width - gap * 2) / 3
    let stamps = (0..<3).map { i in CGRect(x: page.minX + CGFloat(i) * (sw + gap), y: by, width: sw, height: sh) }
    let mh = w * 0.085
    let my = by - gap - mh
    let mw = (page.width - gap * 3) / 4
    let modes = (0..<4).map { i in CGRect(x: page.minX + CGFloat(i) * (mw + gap), y: my, width: mw, height: mh) }
    return DsLayout(
        page: page, stamps: stamps,
        progress: CGRect(x: page.minX, y: my - w * 0.075, width: page.width, height: w * 0.055),
        u: w, landscape: false, fold: tabletopFold ?? h * 0.5, modes: modes
    )
}

private final class PageGeometry {
    var photo: CGRect? = nil
    var textCol: CGRect = .zero
    var page: CGRect = .zero
    var top: CGFloat = 0
    var bottom: CGFloat = 0
    var wrapUnder: CGFloat = 0
    var landscape = false
}

let DailySpinSkin = Skin(
    id: "dailyspin",
    name: "The Daily Spin",
    inspiredBy: "Vintage broadsheet newspaper",
    era: "1950s print",
    variants: dsVariants,
    device: { env in AnyView(DailySpinDevice(env: env)) },
    tips: [
        "Every song gets its own (ridiculous) front page.",
        "PREVIOUS / NEXT EDITION skip songs; STOP THE PRESSES plays and pauses.",
        "LYRICS prints the song's lyrics on the page instead; the line being sung gets highlighted when timing is available.",
        "Tap the photo to see the cover in full color.",
    ],
    tipLook: TipLooks.DailySpin
)

private struct DailySpinDevice: View {
    let env: SkinEnv

    @ObservedObject private var prefs = SkinPrefs.shared
    @ObservedObject private var lyricsRepo = LyricsRepository.shared
    @State private var geo = PageGeometry()

    private static let dateFormatter: DateFormatter = {
        let df = DateFormatter()
        df.locale = Locale(identifier: "en_US")
        df.dateFormat = "EEEE, MMMM d, yyyy"
        return df
    }()

    var body: some View {
        let np = env.np
        let paper = dsVariants.pick(variant: env.variant, custom: env.custom)
        let grid: [Float] = np.art.map { ArtCache.shared.luminanceGrid($0, cols: 44, rows: 44) } ?? pixelRecord(n: 44, seed: np.title)
        let rawImg = np.art?.cgImage
        let dateStr = Self.dateFormatter.string(from: Date()).uppercased()
        let edition = NewsDesk.edition(np)
        // lyrics are on by default; "ds_story" means the reader switched to the made-up story instead
        let lyricsMode = !prefs.flag("ds_story")
        let lyrics = lyricsRepo.state
        let thisSong = lyrics.key == LyricsRepository.keyOf(title: np.title, artist: np.artist)
        let noWords = thisSong && (lyrics.status == .missing || lyrics.status == .instrumental)
        let printLyrics = lyricsMode && !noWords
        let lyricsLoading = printLyrics && (!thisSong || lyrics.status == .loading || lyrics.status == .idle)
        let note: String = {
            if !lyricsMode || !noWords { return "" }
            if lyrics.status == .instrumental { return "[EDITOR'S NOTE: This one has no words, so the presses ran the news instead.] " }
            return "[EDITOR'S NOTE: No lyrics on file for this one, so the presses ran the news instead.] "
        }()

        DeviceBox { s in
            let L = dsLayout(s, form: env.form)

            PixelCanvas { scope in
                drawFrontPage(scope, L, np: np, paper: paper, grid: grid, date: dateStr, ed: edition, lyricsMode: printLyrics, raw: env.rawArt ? rawImg : nil, geo: geo, note: note)
            }
            .at(CGRect(x: 0, y: 0, width: s.w, height: s.h))
            .allowsHitTesting(false)

            if printLyrics && np.hasTrack {
                AnimatedPixelCanvas(np: np, needPos: true, needFrame: lyricsLoading) { scope, pos, timeMs, _ in
                    drawLyrics(scope, geo: geo, ly: lyrics, np: np, pos: pos, u: L.u, timeMs: lyricsLoading ? timeMs : 0)
                }
                .at(CGRect(x: 0, y: 0, width: s.w, height: s.h))
                .allowsHitTesting(false)
            }

            ArtTapZone(env: env, scope: s) { geo.photo }

            AnimatedPixelCanvas(np: np, needPos: true) { scope, pos, _, _ in
                drawReadingTime(scope, np: np, pos: pos)
            }
            .at(L.progress)
            .allowsHitTesting(false)

            let labels = ["PREVIOUS\nEDITION", np.isPlaying ? "STOP THE\nPRESSES!" : "START THE\nPRESSES!", "NEXT\nEDITION"]
            let acts: [() -> Void] = [{ env.actions.previous() }, { env.actions.playPause() }, { env.actions.next() }]
            ForEach(0..<3, id: \.self) { i in
                Pressable(onClick: acts[i], onLongPress: { env.actions.openMenu() }) { scope, pressed in
                    drawClassified(scope, label: labels[i], red: i == 1, pressed: pressed)
                }.at(L.stamps[i])
            }

            let repeatLabel: String = switch np.repeatMode {
            case .off: "OFF"
            case .all: "ALL"
            case .one: "ONE"
            }
            let modeLabels = [
                "SHUFFLE: " + (np.shuffle ? "ON" : "OFF"),
                "REPEAT: " + repeatLabel,
                lyricsMode ? "LYRICS: ON" : "LYRICS: OFF",
                "SECTIONS ▸",
            ]
            let modeActs: [() -> Void] = [
                { env.actions.toggleShuffle() },
                { env.actions.cycleRepeat() },
                { prefs.toggleFlag("ds_story") },
                { env.actions.openMenu() },
            ]
            ForEach(0..<4, id: \.self) { i in
                let active = (i == 0 && np.shuffle) || (i == 1 && np.repeatMode != .off) || (i == 2 && lyricsMode)
                Pressable(onClick: modeActs[i]) { scope, pressed in
                    drawClassified(scope, label: modeLabels[i], red: false, pressed: pressed, inverted: active)
                }.at(L.modes[i])
            }

            MenuAnchor(env: env, rect: L.modes[3])
        }
    }
}

private func drawPaper(_ scope: DrawScope, paper: RDColor, fold: CGFloat?) {
    scope.drawRect(paper)
    scope.drawRect(Textures.fibreBrush, alpha: 0.35, blend: .overlay)
    scope.drawRect(Textures.grainBrush, alpha: 0.25, blend: .multiply)
    scope.drawRect(.radialGradient([.transparent, RDColor(0x40A07A3A)], center: scope.center, radius: scope.size.maxDimension * 0.72))
    if let fold {
        let band = scope.size.minDimension * 0.05
        scope.drawRect(.verticalGradient([.transparent, RDColor.black.copy(alpha: 0.10)], startY: fold - band, endY: fold), topLeft: CGPoint(x: 0, y: fold - band), size: CGSize(width: scope.size.width, height: band))
        scope.drawRect(.verticalGradient([RDColor.white.copy(alpha: 0.22), .transparent], startY: fold, endY: fold + band), topLeft: CGPoint(x: 0, y: fold), size: CGSize(width: scope.size.width, height: band))
        scope.drawLine(RDColor.black.copy(alpha: 0.12), start: CGPoint(x: 0, y: fold), end: CGPoint(x: scope.size.width, y: fold), strokeWidth: 1.2)
    }
}

private func wrapText(_ s: String, width: CGFloat, size: CGFloat, face: RDFace) -> [String] {
    var out: [String] = []
    var line = ""
    for word in s.split(separator: " ", omittingEmptySubsequences: false).map(String.init) {
        let t = line.isEmpty ? word : "\(line) \(word)"
        if measureText(t, sizePx: size, face: face) <= width || line.isEmpty {
            line = t
        } else {
            out.append(line)
            line = word
        }
    }
    if !line.isEmpty { out.append(line) }
    return out
}

private func flowJustified(_ scope: DrawScope, _ s: String, top: CGFloat, bottom: CGFloat, size: CGFloat, lead: CGFloat, lineBox: (CGFloat) -> (CGFloat, CGFloat)) {
    let words = s.split(separator: " ").map(String.init).filter { !$0.isEmpty }
    let space = measureText(" ", sizePx: size, face: Faces.serif)
    var i = 0
    var y = top + size
    while i < words.count && y <= bottom {
        let (x, w) = lineBox(y - size)
        var line = [words[i]]; i += 1
        var lw = measureText(line[0], sizePx: size, face: Faces.serif)
        while i < words.count {
            let ww = measureText(words[i], sizePx: size, face: Faces.serif)
            if lw + space + ww > w { break }
            line.append(words[i]); lw += space + ww; i += 1
        }
        let last = i >= words.count || y + size * lead > bottom
        let gap = (line.count > 1 && !last) ? (w - (lw - space * CGFloat(line.count - 1))) / CGFloat(line.count - 1) : space
        var cx = x
        for word in line {
            scope.text(word, cx, y, size, dsInk, Faces.serif)
            cx += measureText(word, sizePx: size, face: Faces.serif) + gap
        }
        y += size * lead
    }
}

private func lyricSkeleton(_ scope: DrawScope, top: CGFloat, bottom: CGFloat, size: CGFloat, lead: CGFloat, t: CGFloat, lineBox: (CGFloat) -> (CGFloat, CGFloat)) {
    let widths: [CGFloat] = [0.86, 0.64, 0.78, 0.52, 0, 0.9, 0.7, 0.82, 0.58, 0]
    var y = top + size * 0.25
    var k = 0
    while y + size <= bottom {
        let wf = widths[k % widths.count]
        if wf == 0 { y += size * 0.6; k += 1; continue }
        let (x, w) = lineBox(y)
        let shimmer: CGFloat = t > 0 ? (0.5 + 0.5 * sin(t * 3.2 - CGFloat(k) * 0.45)) : 0.5
        scope.drawRoundRect(dsInk.copy(alpha: 0.07 + 0.07 * shimmer), topLeft: CGPoint(x: x, y: y + size * 0.15), size: CGSize(width: w * wf, height: size * 0.72), cornerRadius: size * 0.36)
        y += size * lead
        k += 1
    }
}

@discardableResult
private func paragraph(_ scope: DrawScope, _ s: String, rect r: CGRect, size: CGFloat, face: RDFace, color: RDColor = dsInk, lead: CGFloat = 1.28, align: Align = .left) -> CGFloat {
    var y = r.minY + size
    for line in wrapText(s, width: r.width, size: size, face: face) {
        if y > r.maxY { break }
        let x: CGFloat = switch align {
        case .left: r.minX
        case .center: r.midX
        case .right: r.maxX
        }
        scope.text(line, x, y, size, color, face, align)
        y += size * lead
    }
    return y
}

private func dsRule(_ scope: DrawScope, _ x0: CGFloat, _ x1: CGFloat, _ y: CGFloat, _ thick: CGFloat) {
    scope.drawRect(dsInk, topLeft: CGPoint(x: x0, y: y), size: CGSize(width: max(0, x1 - x0), height: thick))
}

private func drawFrontPage(
    _ scope: DrawScope, _ L: DsLayout, np: NowPlaying, paper: RDColor, grid: [Float], date: String,
    ed: NewsDesk.Edition, lyricsMode: Bool, raw: CGImage?, geo: PageGeometry, note: String
) {
    let u = L.u
    drawPaper(scope, paper: paper, fold: L.landscape ? nil : L.fold)
    let p = L.page
    var y = p.minY
    let earW = L.landscape ? p.width * 0.2 : 0
    let mast = L.landscape ? u * 0.13 : u * 0.15
    if L.landscape {
        scope.drawRect(dsInk, topLeft: CGPoint(x: p.minX, y: y), size: CGSize(width: earW, height: mast * 0.9), style: .stroke(width: 1.5))
        paragraph(scope, ed.weather, rect: CGRect(x: p.minX + 4, y: y + 2, width: earW - 8, height: mast * 0.9), size: mast * 0.12, face: Faces.serif, lead: 1.2, align: .center)
        scope.drawRect(dsInk, topLeft: CGPoint(x: p.maxX - earW, y: y), size: CGSize(width: earW, height: mast * 0.9), style: .stroke(width: 1.5))
        paragraph(scope, "LATE CITY EDITION · ALL THE HITS THAT ARE FIT TO SPIN", rect: CGRect(x: p.maxX - earW + 4, y: y + 2, width: earW - 8, height: mast * 0.9), size: mast * 0.12, face: Faces.serifBold, lead: 1.2, align: .center)
    }

    let mastSize = min(mast * 0.62, (p.width - earW * 2.2) / 6.2)
    scope.text("The Daily Spin", p.midX, y + mast * 0.66, mastSize, dsInk, Faces.serifBold, .center)
    y += mast
    dsRule(scope, p.minX, p.maxX, y, 3); y += 5
    dsRule(scope, p.minX, p.maxX, y, 1); y += 3

    let es = u * 0.022
    scope.text("VOL. XXVI · No. \(np.trackSerial)", p.minX, y + es * 1.2, es, dsInk, Faces.serif)
    scope.text(date, p.midX, y + es * 1.2, es, dsInk, Faces.serif, .center)
    scope.text("FIVE CENTS", p.maxX, y + es * 1.2, es, dsInk, Faces.serif, .right)
    y += es * 1.7
    dsRule(scope, p.minX, p.maxX, y, 1); y += 3
    dsRule(scope, p.minX, p.maxX, y, 3); y += u * 0.02

    let headCol = L.landscape ? CGRect(x: p.minX + p.width * 0.3, y: y, width: p.width * 0.41, height: p.maxY - y) : CGRect(x: p.minX, y: y, width: p.width, height: p.maxY - y)
    if !np.hasTrack {
        geo.photo = nil
        y = paragraph(scope, "PRESSES IDLE: NO MUSIC REPORTED", rect: headCol, size: u * 0.08, face: Faces.serifBold, lead: 1.05, align: .center)
        paragraph(scope, "Readers are urged to play a song on Spotify. Correspondents standing by.", rect: CGRect(x: headCol.minX, y: y, width: headCol.width, height: max(20, headCol.maxY - y)), size: u * 0.035, face: Faces.serifItalic, align: .center)
        return
    }

    let title = ed.headlineOverride ?? np.title.uppercased()
    // iOS sets this in Georgia Bold, which runs wider and heavier than Android's serif at the same size,
    // so it starts smaller to look the same
    var hs = u * 0.088
    while hs > u * 0.045 && wrapText(title, width: headCol.width, size: hs, face: Faces.serifBold).count > 3 { hs *= 0.9 }
    y = paragraph(scope, title, rect: CGRect(x: headCol.minX, y: y, width: headCol.width, height: hs * 4), size: hs, face: Faces.serifBold, lead: 1.02, align: .center)
    let artistName = np.artist.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? "the Artist" : np.artist
    let deck = lyricsMode ? "The Complete Words, Printed in Full by Popular Demand — As Sung by \(artistName)" : ed.deck
    y = paragraph(scope, deck, rect: CGRect(x: headCol.minX + u * 0.03, y: y - hs * 0.2, width: headCol.width - u * 0.06, height: u * 0.12 + hs * 0.2), size: u * 0.034, face: Faces.serifItalic, lead: 1.2, align: .center)
    dsRule(scope, headCol.minX + headCol.width * 0.3, headCol.maxX - headCol.width * 0.3, y, 1)
    y += u * 0.025

    let bodyBottom = L.landscape ? p.maxY : (L.progress.minY - u * 0.03)
    let photoCol: CGRect
    let textCol: CGRect
    if L.landscape {
        photoCol = CGRect(x: p.minX, y: p.minY + mast + es * 2.5 + u * 0.04, width: p.width * 0.28, height: p.maxY - (p.minY + mast + es * 2.5 + u * 0.04))
        textCol = CGRect(x: headCol.minX, y: y, width: headCol.width, height: max(10, bodyBottom - y))
    } else {
        photoCol = CGRect(x: p.minX, y: y, width: p.width * 0.5, height: max(10, bodyBottom - y))
        textCol = CGRect(x: photoCol.maxX + u * 0.03, y: y, width: p.maxX - (photoCol.maxX + u * 0.03), height: max(10, bodyBottom - y))
    }

    let side = min(photoCol.width, photoCol.height * (L.landscape ? 0.8 : 0.55))
    let photo = CGRect(x: photoCol.minX, y: photoCol.minY, width: side, height: side)
    if let raw {
        scope.drawArtStyled(raw, photo)
        scope.drawRect(dsInk, topLeft: photo.topLeft, size: photo.size, style: .stroke(width: 1.5))
    } else {
        drawHalftone(scope, grid: grid, n: 44, r: photo)
    }
    geo.photo = photo

    let capText = lyricsMode ? "PICTURED: “\(np.album.isEmpty ? np.title : np.album).”" : ed.caption
    let capEnd = paragraph(scope, capText, rect: CGRect(x: photo.minX, y: photo.maxY + 4, width: photo.width, height: max(10, photoCol.maxY - photo.maxY - 4)), size: u * 0.022, face: Faces.serifItalic, lead: 1.2)
    scope.text("By \(np.artist.uppercased())", textCol.minX, textCol.minY + u * 0.025, u * 0.026, dsInk, Faces.serifBold, maxWidth: textCol.width)
    scope.text(lyricsMode ? "Words & Music" : "Staff Musician", textCol.minX, textCol.minY + u * 0.055, u * 0.022, dsInk, Faces.serifItalic)

    let wrapUnder = capEnd + u * 0.015
    geo.textCol = textCol; geo.page = p; geo.top = textCol.minY + u * 0.07; geo.bottom = bodyBottom; geo.wrapUnder = wrapUnder; geo.landscape = L.landscape

    if !lyricsMode {
        flowJustified(scope, note + ed.body, top: textCol.minY + u * 0.07, bottom: bodyBottom, size: u * 0.027, lead: 1.32) { lineTop in
            (L.landscape || lineTop < wrapUnder) ? (textCol.minX, textCol.width) : (p.minX, p.width)
        }
    }

    if L.landscape {
        let sideCol = CGRect(x: L.stamps[0].minX, y: p.minY + mast + es * 2.5 + u * 0.02, width: p.maxX - L.stamps[0].minX, height: L.progress.minY - u * 0.02 - (p.minY + mast + es * 2.5 + u * 0.02))
        scope.text("ALSO INSIDE", sideCol.minX, sideCol.minY + u * 0.03, u * 0.032, dsInk, Faces.serifBold)
        paragraph(scope, ed.alsoInside.map { "■ \($0)" }.joined(separator: "  "), rect: CGRect(x: sideCol.minX, y: sideCol.minY + u * 0.05, width: sideCol.width, height: max(10, sideCol.height - u * 0.05)), size: u * 0.024, face: Faces.serif)
    }

    if raw == nil {
        scope.rotate(-11, pivot: CGPoint(x: photo.midX, y: photo.maxY - side * 0.15)) {
            let label = !np.isPlaying ? "ON HOLD" : (lyricsMode ? "SING ALONG" : ed.stamp)
            let ss = u * 0.07 * (label.count > 8 ? 0.75 : 1)
            let tw = measureText(label, sizePx: ss, face: Faces.serifBold)
            let c = CGPoint(x: photo.midX, y: photo.maxY - side * 0.15)
            let box = CGRect(x: c.x - tw / 2 - ss * 0.3, y: c.y - ss * 0.95, width: tw + ss * 0.6, height: ss * 1.25)
            scope.drawRect(stampRed.copy(alpha: 0.8), topLeft: box.topLeft, size: box.size, style: .stroke(width: ss * 0.1))
            scope.text(label, c.x, c.y, ss, stampRed.copy(alpha: 0.82), Faces.serifBold, .center)
            scope.clipRect(box.minX - 6, box.minY - 6, box.maxX + 6, box.maxY + 6) {
                scope.drawRect(Textures.fibreBrush, alpha: 0.6, blend: .screen)
            }
        }
    }
}

private func drawLyrics(_ scope: DrawScope, geo: PageGeometry, ly: LyricsRepository.State, np: NowPlaying, pos: Int64, u: CGFloat, timeMs: Int64) {
    if geo.bottom <= geo.top { return }
    let size = u * 0.03
    let lead: CGFloat = 1.36
    func box(_ top: CGFloat) -> (CGFloat, CGFloat) {
        (geo.landscape || top < geo.wrapUnder) ? (geo.textCol.minX, geo.textCol.width) : (geo.page.minX, geo.page.width)
    }

    let ours = ly.key == LyricsRepository.keyOf(title: np.title, artist: np.artist)
    if !ours || ly.status == .loading || ly.status == .idle {
        lyricSkeleton(scope, top: geo.top, bottom: geo.bottom, size: size, lead: lead, t: CGFloat(timeMs) / 1000.0) { box($0) }
        return
    }
    let note: String? = switch ly.status {
    case .instrumental: "NO WORDS. This one is purely instrumental. Our staff poet has been sent home early and is, reportedly, thrilled."
    case .missing: "LYRICS WITHHELD. Our reporters could not obtain the words to this one. The artist's representatives replied only with a thumbs-up emoji."
    default: nil
    }
    if let note {
        flowJustified(scope, note, top: geo.top, bottom: geo.bottom, size: size * 0.92, lead: 1.32) { box($0) }
        return
    }

    let lines = ly.lines
    let synced = !ly.synced.isEmpty
    let cur = ly.currentIndex(posMs: pos + 300, durationMs: np.durationMs)
    var i = max(0, cur - 2)
    var y = geo.top + size
    while i < lines.count && y <= geo.bottom {
        let raw = lines[i]
        if raw.trimmingCharacters(in: .whitespaces).isEmpty { y += size * 0.6; i += 1; continue }
        let (x, w) = box(y - size)
        let parts = wrapText(raw, width: w, size: size, face: Faces.serif)
        for (k, part) in parts.enumerated() {
            if y > geo.bottom { break }
            let lx = x + (k > 0 ? size * 1.2 : 0)
            if synced && i == cur {
                let tw = measureText(part, sizePx: size, face: Faces.serifBold)
                scope.drawRect(RDColor(0xFFFFE45C).copy(alpha: 0.75), topLeft: CGPoint(x: lx - size * 0.2, y: y - size * 0.85), size: CGSize(width: tw + size * 0.4, height: size * 1.15))
                scope.text(part, lx, y, size, dsInk, Faces.serifBold)
            } else {
                scope.text(part, lx, y, size, dsInk.copy(alpha: (synced && i < cur) ? 0.55 : 1), Faces.serif)
            }
            y += size * lead
        }
        i += 1
    }
}

private func drawHalftone(_ scope: DrawScope, grid: [Float], n: Int, r: CGRect) {
    let cell = r.width / CGFloat(n)
    for y in 0..<n {
        for x in 0..<n {
            let dark = 1 - CGFloat(grid[y * n + x])
            let rad = cell * 0.66 * sqrt(max(0, dark))
            if rad > 0.3 {
                scope.drawCircle(dsInk.copy(alpha: 0.92), radius: rad, center: CGPoint(x: r.minX + CGFloat(x) * cell + cell / 2, y: r.minY + CGFloat(y) * cell + cell / 2))
            }
        }
    }
    scope.drawRect(dsInk, topLeft: r.topLeft, size: r.size, style: .stroke(width: 1.5))
}

private func drawReadingTime(_ scope: DrawScope, np: NowPlaying, pos: Int64) {
    let s = scope.size.height * 0.42
    scope.text(formatTime(pos), 0, scope.size.height * 0.68, s, dsInk, Faces.serifBold)
    scope.text(formatTime(np.durationMs), scope.size.width, scope.size.height * 0.68, s, dsInk, Faces.serifBold, .right)
    let l = measureText("00:00", sizePx: s, face: Faces.serifBold) + 8
    let r = scope.size.width - l
    let p = np.durationMs > 0 ? min(max(0, CGFloat(pos) / CGFloat(np.durationMs)), 1) : 0
    var x = l
    while x < r {
        let done = (x - l) / max(1, r - l) <= p
        scope.drawCircle(dsInk.copy(alpha: done ? 0.95 : 0.3), radius: done ? scope.size.height * 0.13 : scope.size.height * 0.07, center: CGPoint(x: x, y: scope.size.height / 2))
        x += max(2, scope.size.height * 0.4)
    }
}

private func drawClassified(_ scope: DrawScope, label: String, red: Bool, pressed: Bool, inverted: Bool = false) {
    let ink = red ? stampRed : dsInk
    if inverted {
        scope.drawRect(dsInk.copy(alpha: pressed ? 0.75 : 0.9))
        let ts = min(scope.size.height * 0.34, scope.size.width * 0.1)
        scope.text(label, scope.size.width / 2, scope.size.height / 2 + ts * 0.35, ts, RDColor(0xFFF1E8D4), Faces.serifBold, .center)
        return
    }
    if pressed { scope.drawRect(ink.copy(alpha: 0.12)) }
    scope.drawRect(ink, style: .stroke(width: red ? 4 : 2))
    scope.drawRect(ink, topLeft: CGPoint(x: 5, y: 5), size: CGSize(width: max(0, scope.size.width - 10), height: max(0, scope.size.height - 10)), style: .stroke(width: 1))
    let lines = label.components(separatedBy: "\n")
    let ts = lines.count == 1 ? min(scope.size.height * 0.34, scope.size.width * 0.1) : min(scope.size.height * 0.24, scope.size.width * 0.12)
    for (i, ln) in lines.enumerated() {
        let yOff = (CGFloat(i) - CGFloat(lines.count - 1) / 2) * ts * 1.15
        scope.text(ln, scope.size.width / 2, scope.size.height / 2 + ts * 0.35 + yOff, ts, ink, Faces.serifBold, .center)
    }
}


// ------------------------------------------------------------------ widget: a clipped front page

let dailySpinWidget = SkinWidget(layout: { w, h in
    let bh = h * 0.22
    let gap = w * 0.02
    let bw = (w * 0.9 - gap * 2) / 3
    let stamps = (0..<3).map { i in CGRect(x: w * 0.05 + CGFloat(i) * (bw + gap), y: h - bh - h * 0.07, width: bw, height: bh) }
    // leaves a strip above the stamps for the reading-time (progress) line
    return WidgetGeometry(screen: CGRect(x: w * 0.05, y: h * 0.06, width: w * 0.9, height: stamps[0].minY - h * 0.12 - h * 0.06), buttons: stamps)
}) { s, f in
    let paper = dsVariants.pick(variant: f.variant, custom: f.custom)
    drawPaper(s, paper: paper, fold: nil)
    let np = f.np
    let sc = f.geo.screen
    let u = s.size.height
    s.text("The Daily Spin", sc.midX, sc.minY + u * 0.11, u * 0.11, dsInk, Faces.serifBold, .center)
    dsRule(s, sc.minX, sc.maxX, sc.minY + u * 0.14, 2)
    let side = sc.maxY - (sc.minY + u * 0.17)
    let photo = CGRect(x: sc.minX, y: sc.minY + u * 0.17, width: side, height: side)
    if f.rawArt, let art = np.art?.cgImage {
        s.drawArtStyled(art, photo)
        s.drawRect(dsInk, topLeft: photo.topLeft, size: photo.size, style: .stroke(width: 1.5))
    } else {
        let grid: [Float] = np.art.map { ArtCache.shared.luminanceGrid($0, cols: 30, rows: 30) } ?? pixelRecord(n: 30, seed: np.title)
        drawHalftone(s, grid: grid, n: 30, r: photo)
    }
    let tc = CGRect(x: photo.maxX + u * 0.04, y: photo.minY, width: sc.maxX - (photo.maxX + u * 0.04), height: sc.maxY - photo.minY)
    // Headline: drop "(feat. …)" (the byline names everyone) and shrink to fit one line; if it still doesn't
    // fit, wrap onto more lines. Never cut off.
    let t: String = np.hasTrack
        ? np.title.replacingOccurrences(of: "\\s*[\\(\\[](feat\\.?|ft\\.?|featuring|with)\\s[^)\\]]*[\\)\\]]", with: "", options: [.regularExpression, .caseInsensitive]).uppercased()
        : "PRESSES IDLE"
    var hs = u * 0.085
    while hs > u * 0.052 && measureText(t, sizePx: hs, face: Faces.serifBold) > tc.width { hs *= 0.94 }
    let headLines = wrapText(t, width: tc.width, size: hs, face: Faces.serifBold)
    for (k, l) in headLines.enumerated() { s.text(l, tc.minX, tc.minY + hs + CGFloat(k) * hs * 1.02, hs, dsInk, Faces.serifBold) }
    var y = tc.minY + hs * (1.12 + CGFloat(headLines.count - 1) * 1.02) + u * 0.045
    s.text(np.hasTrack ? "By \(np.artist)" : "Play a song on Spotify", tc.minX, y + u * 0.02, u * 0.05, dsInk, Faces.serifItalic, maxWidth: tc.width)
    y += u * 0.06
    dsRule(s, tc.minX, tc.maxX, y, 1)
    y += u * 0.015
    // the empty column carries the lyrics (line being sung marked), or the story when there are none
    if np.hasTrack {
        let ly = f.lyrics
        let ls = u * 0.048
        let ours = ly.key == LyricsRepository.keyOf(title: np.title, artist: np.artist)
        if ours && !ly.lines.isEmpty {
            let lines = ly.lines
            let cur = ly.currentIndex(posMs: np.livePosition() + 300, durationMs: np.durationMs)
            let indent = ls * 0.9
            // past the last sung line (outro): keep showing the final line rather than going blank
            var i = lines[min(cur, lines.count)...].allSatisfy({ $0.trimmingCharacters(in: .whitespaces).isEmpty })
                ? max(0, lines.lastIndex(where: { !$0.trimmingCharacters(in: .whitespaces).isEmpty }) ?? 0) : cur
            var ly2 = y + ls
            while i < lines.count && ly2 <= tc.maxY {
                let line = lines[i]
                if line.trimmingCharacters(in: .whitespaces).isEmpty { i += 1; continue }
                let hi = i == cur && !ly.synced.isEmpty
                let face = hi ? Faces.serifBold : Faces.serif
                for (k, part) in wrapText(line, width: tc.width - indent, size: ls, face: face).enumerated() {
                    if ly2 > tc.maxY { break }
                    let x = tc.minX + (k > 0 ? indent : 0)
                    if hi { s.drawRect(RDColor(0xFFFFE45C).copy(alpha: 0.75), topLeft: CGPoint(x: x - 2, y: ly2 - ls * 0.85), size: CGSize(width: measureText(part, sizePx: ls, face: face) + 4, height: ls * 1.15)) }
                    s.text(part, x, ly2, ls, dsInk, face)
                    ly2 += ls * 1.28
                }
                i += 1
            }
        } else if !ours || ly.status == .loading || ly.status == .idle {
            lyricSkeleton(s, top: y, bottom: tc.maxY, size: ls, lead: 1.28, t: 0) { _ in (tc.minX, tc.width) }
        } else {
            flowJustified(s, NewsDesk.edition(np).body, top: y, bottom: tc.maxY, size: ls * 0.92, lead: 1.25) { _ in (tc.minX, tc.width) }
        }
    }
    // reading time = song progress
    if np.hasTrack {
        let pr = CGRect(x: sc.minX, y: sc.maxY + u * 0.015, width: sc.width, height: f.geo.buttons[0].minY - u * 0.02 - (sc.maxY + u * 0.015))
        s.translate(pr.minX, pr.minY) { s.drawIntoLcd(pr.size) { drawReadingTime(s, np: np, pos: np.livePosition()) } }
    }
    let labels = ["◀ PREV.", np.isPlaying ? "STOP PRESSES" : "START PRESSES", "NEXT ▶"]
    for (i, r) in f.geo.buttons.enumerated() {
        let ink = i == 1 ? stampRed : dsInk
        s.drawRect(ink, topLeft: r.topLeft, size: r.size, style: .stroke(width: i == 1 ? 3 : 1.5))
        s.text(labels[i], r.midX, r.midY + r.height * 0.12, min(r.height * 0.34, r.width * 0.11), ink, Faces.serifBold, .center)
    }
}
