import Combine
import QuartzCore
import SwiftUI
import UIKit

// MARK: - Time & Motion

func formatTime(_ ms: Int64) -> String {
    let total = max(0, ms / 1000)
    return String(format: "%d:%02d", total / 60, total % 60)
}

@MainActor
final class LivePositionClock: ObservableObject {
    @Published private(set) var posMs: Int64 = 0
    private var np: NowPlaying = .empty
    private var timer: Timer?

    func update(np: NowPlaying) {
        let wasPlaying = self.np.isPlaying
        self.np = np
        self.posMs = np.livePosition()
        if np.isPlaying && (!wasPlaying || timer == nil) {
            timer?.invalidate()
            timer = Timer.scheduledTimer(withTimeInterval: 0.2, repeats: true) { [weak self] _ in
                Task { @MainActor in
                    guard let self else { return }
                    self.posMs = self.np.livePosition()
                }
            }
        } else if !np.isPlaying {
            timer?.invalidate()
            timer = nil
        }
    }

    func stop() {
        timer?.invalidate()
        timer = nil
    }

    deinit {
        timer?.invalidate()
    }
}

@MainActor
final class FrameClock: ObservableObject {
    @Published private(set) var timeMs: Int64 = elapsedRealtimeMs()
    private var link: CADisplayLink?
    private var active = true

    func start() {
        guard link == nil else { return }
        let dl = CADisplayLink(target: self, selector: #selector(step))
        dl.preferredFrameRateRange = CAFrameRateRange(minimum: 20, maximum: 60, preferred: 30)
        dl.add(to: .main, forMode: .common)
        link = dl
    }

    func stop() {
        link?.invalidate()
        link = nil
    }

    @objc private func step(_ dl: CADisplayLink) {
        timeMs = elapsedRealtimeMs()
    }

    deinit {
        link?.invalidate()
    }
}

struct MusicSnapshot: Sendable {
    let t: Float
    let energy: Float
    let beats: Int
    let shown: [Float]
    let bassLevel: Float

    func beat() -> Float {
        min(max(0, (bassLevel - 0.25) / 0.75), 1)
    }

    func level(_ i: Int, _ n: Int) -> Float {
        let pos = (Float(i) + 0.5) / Float(n) * Float(shown.count) - 0.5
        let i0 = min(max(0, Int(pos)), shown.count - 1)
        let i1 = min(i0 + 1, shown.count - 1)
        let f = min(max(0, pos - Float(i0)), 1)
        return min(max(0, shown[i0] * (1 - f) + shown[i1] * f), 1)
    }
}

/// A clock that only advances while music plays, with inertia: it spins up when play starts and
/// coasts to a stop on pause. Reels, discs, needles and speakers all hang off this.
@MainActor
final class MusicClock: ObservableObject {
    @Published private(set) var t: Float = 0
    @Published private(set) var energy: Float = 0
    @Published private(set) var frame: Int = 0
    @Published private(set) var beats: Int = 0

    func snapshot() -> MusicSnapshot {
        _ = frame
        return MusicSnapshot(t: t, energy: energy, beats: beats, shown: shown, bassLevel: bassLevel)
    }

    private var shown = [Float](repeating: 0, count: AudioAnalyzer.bands)
    private var target = [Float](repeating: 0, count: AudioAnalyzer.bands)
    private var bassLevel: Float = 0
    private var armed = true

    private var isPlaying = false
    private var spinUpSeconds: Float = 0.6
    private var link: CADisplayLink?
    private var lastTimestamp: CFTimeInterval = 0

    var active: Bool { shown.contains { $0 > 0.01 } }

    func setPlaying(_ playing: Bool, spinUpSeconds: Float = 0.6) {
        self.isPlaying = playing
        self.spinUpSeconds = spinUpSeconds
        if playing || energy > 0 || active {
            ensureLink()
        }
    }

    private func ensureLink() {
        guard link == nil else { return }
        lastTimestamp = 0
        let dl = CADisplayLink(target: self, selector: #selector(tick))
        dl.preferredFrameRateRange = CAFrameRateRange(minimum: 20, maximum: 60, preferred: 30)
        dl.add(to: .main, forMode: .common)
        link = dl
    }

    func stop() {
        link?.invalidate()
        link = nil
    }

    @objc private func tick(_ dl: CADisplayLink) {
        if lastTimestamp == 0 {
            lastTimestamp = dl.timestamp
            return
        }
        let dt = Float(min(0.1, dl.timestamp - lastTimestamp))
        lastTimestamp = dl.timestamp
        let step = dt / max(0.05, spinUpSeconds)
        energy = isPlaying ? min(1, energy + step) : max(0, energy - step)
        t += dt * energy
        pull(dt: dt)
        if !isPlaying && energy == 0 && !active {
            link?.invalidate()
            link = nil
        }
    }

    private func pull(dt: Float) {
        AudioAnalyzer.shared.read(into: &target)
        let up = min(1, dt * 30)
        let down = min(1, dt * 7)
        for i in shown.indices {
            let k = target[i] > shown[i] ? up : down
            shown[i] += (target[i] - shown[i]) * k
        }
        let b = AudioAnalyzer.bass(shown)
        bassLevel = b
        if armed && b > 0.62 {
            beats += 1
            armed = false
        } else if b < 0.42 {
            armed = true
        }
        frame += 1
    }

    /// Bass punch 0..1 from the real audio.
    func beat() -> Float {
        _ = frame
        return min(max(0, (bassLevel - 0.25) / 0.75), 1)
    }

    /// Real level of band `i` of `n` (resampled from the analyzer's bands), 0..1.
    func level(_ i: Int, _ n: Int) -> Float {
        _ = frame
        let pos = (Float(i) + 0.5) / Float(n) * Float(shown.count) - 0.5
        let i0 = min(max(0, Int(pos)), shown.count - 1)
        let i1 = min(i0 + 1, shown.count - 1)
        let f = min(max(0, pos - Float(i0)), 1)
        return min(max(0, shown[i0] * (1 - f) + shown[i1] * f), 1)
    }

    deinit {
        link?.invalidate()
    }
}

/// Reusable animated PixelCanvas leaf view so parent shells and buttons never re-render at 30fps.
struct AnimatedPixelCanvas: View {
    let np: NowPlaying
    var needPos: Bool = false
    var needFrame: Bool = false
    var needMusic: Bool = false
    var spinUpSeconds: Float = 0.6
    let draw: (DrawScope, Int64, Int64, MusicSnapshot) -> Void

    @StateObject private var posClock = LivePositionClock()
    @StateObject private var frameClock = FrameClock()
    @StateObject private var musicClock = MusicClock()

    var body: some View {
        let pos = needPos ? posClock.posMs : np.positionMs
        let timeMs = needFrame ? frameClock.timeMs : 0
        let snap = needMusic ? musicClock.snapshot() : MusicSnapshot(t: 0, energy: 0, beats: 0, shown: [], bassLevel: 0)

        PixelCanvas { scope in
            draw(scope, pos, timeMs, snap)
        }
        .onAppear {
            if needPos { posClock.update(np: np) }
            if needFrame { frameClock.start() }
            if needMusic { musicClock.setPlaying(np.isPlaying, spinUpSeconds: spinUpSeconds) }
        }
        .onDisappear {
            if needPos { posClock.stop() }
            if needFrame { frameClock.stop() }
            if needMusic { musicClock.stop() }
        }
        .onChange(of: np) { _, newNp in
            if needPos { posClock.update(np: newNp) }
            if needMusic { musicClock.setPlaying(newNp.isPlaying, spinUpSeconds: spinUpSeconds) }
        }
        .onChange(of: needFrame) { _, active in
            if active { frameClock.start() } else { frameClock.stop() }
        }
        .onChange(of: needPos) { _, active in
            if active { posClock.update(np: np) } else { posClock.stop() }
        }
        .onChange(of: needMusic) { _, active in
            if active { musicClock.setPlaying(np.isPlaying, spinUpSeconds: spinUpSeconds) } else { musicClock.stop() }
        }
    }
}

/// Horizontal scroll offset for marquee text that doesn't fit (with a pause at the start).
func marquee(timeMs: Int64, textW: CGFloat, boxW: CGFloat, pxPerSec: CGFloat) -> CGFloat {
    if textW <= boxW || pxPerSec <= 0 { return 0 }
    let gap = boxW * 0.35
    let travel = textW + gap
    let pause: Int64 = 1400
    let cycle = Int64(travel / pxPerSec * 1000) + pause
    guard cycle > 0 else { return 0 }
    let t = timeMs % cycle
    if t < pause { return 0 }
    return CGFloat(t - pause) / 1000.0 * pxPerSec
}

// MARK: - Album Art Helpers

func colorsFor(_ seed: String) -> (RDColor, RDColor) {
    let h = abs(seed.javaHashCode())
    let hue1 = CGFloat(h % 360)
    let hue2 = CGFloat((Int(hue1) + 40 + (h / 360) % 80) % 360)
    return (RDColor.hsv(hue1, 0.55, 0.85), RDColor.hsv(hue2, 0.65, 0.45))
}

func monoTint(_ c: RDColor) -> RDColorFilter {
    let r = Float(c.red)
    let g = Float(c.green)
    let b = Float(c.blue)
    return .colorMatrix([
        0.299 * r, 0.587 * r, 0.114 * r, 0, 0,
        0.299 * g, 0.587 * g, 0.114 * g, 0, 0,
        0.299 * b, 0.587 * b, 0.114 * b, 0, 0,
        0, 0, 0, 1, 0,
    ])
}

func desaturate(_ amount: Float) -> RDColorFilter {
    let s = 1 - amount
    let inv = 1 - s
    let r = 0.213 * inv
    let g = 0.715 * inv
    let b = 0.072 * inv
    return .colorMatrix([
        r + s, g,     b,     0, 0,
        r,     g + s, b,     0, 0,
        r,     g,     b + s, 0, 0,
        0,     0,     0,     1, 0,
    ])
}

extension DrawScope {
    /// Album art (or a generated record-sleeve placeholder) cropped into `rect`.
    func drawArt(_ img: CGImage?, _ rect: CGRect, seed: String, pixelated: Bool = false) {
        if let img {
            let side = min(img.width, img.height)
            drawImage(
                img,
                srcOffset: CGPoint(x: (img.width - side) / 2, y: (img.height - side) / 2),
                srcSize: CGSize(width: side, height: side),
                dstOffset: rect.topLeft,
                dstSize: rect.size,
                pixelated: pixelated
            )
        } else {
            let (a, b) = colorsFor(seed)
            drawRect(.linearGradient([a, b], start: rect.topLeft, end: rect.bottomRight), topLeft: rect.topLeft, size: rect.size)
            let c = rect.center
            let r = min(rect.width, rect.height) * 0.34
            drawCircle(RDColor.black.copy(alpha: 0.6), radius: r, center: c)
            for k in 1...3 {
                drawCircle(RDColor.white.copy(alpha: 0.08), radius: r * (0.5 + CGFloat(k) * 0.15), center: c, style: .stroke(width: 1))
            }
            drawCircle(RDColor.white.copy(alpha: 0.8), radius: r * 0.3, center: c)
            drawCircle(RDColor.black.copy(alpha: 0.7), radius: r * 0.06, center: c)
        }
    }

    /// Center-cropped art drawn with a filter / blend so it reads as part of the device.
    func drawArtStyled(
        _ img: CGImage,
        _ rect: CGRect,
        alpha: CGFloat = 1,
        filter: RDColorFilter? = nil,
        blend: RDBlendMode = .srcOver
    ) {
        let side = min(img.width, img.height)
        drawImage(
            img,
            srcOffset: CGPoint(x: (img.width - side) / 2, y: (img.height - side) / 2),
            srcSize: CGSize(width: side, height: side),
            dstOffset: rect.topLeft,
            dstSize: CGSize(width: max(1, rect.width), height: max(1, rect.height)),
            alpha: alpha,
            colorFilter: filter,
            blendMode: blend,
            pixelated: false
        )
    }
}

func pixelRecord(n: Int, seed: String) -> [Float] {
    let off = Float(abs(seed.javaHashCode()) % 7) / 20.0
    return (0..<(n * n)).map { i in
        let x = Float(i % n) / Float(n) - 0.5
        let y = Float(i / n) / Float(n) - 0.5
        let d = sqrt(x * x + y * y)
        if d < 0.06 { return 1 }
        if d < 0.16 { return 0.66 + off }
        if d < 0.44 { return (Int(d * 30) % 2 == 0) ? 0.05 : 0.2 }
        return 0.95
    }
}

func pixelPlaceholder(seed: String, n: Int) -> CGImage? {
    let (a, b) = colorsFor(seed)
    let lum = pixelRecord(n: n, seed: seed)
    var px = [UInt8](repeating: 255, count: n * n * 4)
    for i in 0..<(n * n) {
        let l = lum[i]
        let x = CGFloat(i % n) / CGFloat(n)
        let base: RDColor
        if l > 0.9 {
            base = RDColor.lerp(a, b, x)
        } else if l > 0.6 {
            base = RDColor(0xFFF4F0E6)
        } else if l > 0.15 {
            base = RDColor(0xFF2A2A2E)
        } else {
            base = RDColor(0xFF101012)
        }
        let off = i * 4
        px[off] = UInt8(min(max(0, Int(base.red * 255)), 255))
        px[off + 1] = UInt8(min(max(0, Int(base.green * 255)), 255))
        px[off + 2] = UInt8(min(max(0, Int(base.blue * 255)), 255))
        px[off + 3] = 255
    }
    let cs = CGColorSpaceCreateDeviceRGB()
    let info = CGImageAlphaInfo.premultipliedLast.rawValue | CGBitmapInfo.byteOrder32Big.rawValue
    guard let ctx = CGContext(data: &px, width: n, height: n, bitsPerComponent: 8, bytesPerRow: n * 4, space: cs, bitmapInfo: info) else { return nil }
    return ctx.makeImage()
}

// MARK: - UI Text (non-device chrome)

struct Txt: View {
    let text: String
    let color: Color
    let fontSize: CGFloat
    var weight: Font.Weight = .regular
    var alignment: TextAlignment = .leading
    var lineSpacing: CGFloat = 0
    var maxLines: Int? = 1

    init(
        _ text: String,
        color: Color = .white,
        size: CGFloat,
        weight: Font.Weight = .regular,
        alignment: TextAlignment = .leading,
        lineHeight: CGFloat? = nil,
        maxLines: Int? = 1
    ) {
        self.text = text
        self.color = color
        self.fontSize = size
        self.weight = weight
        self.alignment = alignment
        self.lineSpacing = lineHeight.map { max(0, $0 - size * 1.2) } ?? 0
        self.maxLines = maxLines
    }

    var body: some View {
        Text(plainSymbols(text))
            .font(.system(size: fontSize, weight: weight))
            .foregroundColor(color)
            .multilineTextAlignment(alignment)
            .lineSpacing(lineSpacing)
            .lineLimit(maxLines)
            .truncationMode(.tail)
    }
}

func frac(_ w: CGFloat, _ h: CGFloat, _ l: CGFloat, _ t: CGFloat, _ r: CGFloat, _ b: CGFloat) -> CGRect {
    CGRect(x: w * l, y: h * t, width: w * (r - l), height: h * (b - t))
}

