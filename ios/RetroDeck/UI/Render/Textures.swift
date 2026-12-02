import CoreGraphics
import Foundation

/// Kotlin-compatible XorWow deterministic PRNG so seeded procedural textures, wood, and stories match 1:1.
struct SeededRandom {
    private var x: Int32
    private var y: Int32
    private var z: Int32 = 0
    private var w: Int32 = 0
    private var v: Int32
    private var addend: Int32

    init(_ seed: Int) {
        let s = Int32(truncatingIfNeeded: seed)
        self.x = s
        self.y = s >> 31
        self.v = ~s
        self.addend = (s << 10) ^ Int32(bitPattern: UInt32(bitPattern: s) >> 4)
        for _ in 0..<64 { _ = nextBits(32) }
    }

    mutating func nextBits(_ bitCount: Int) -> UInt32 {
        var t = x
        t ^= Int32(bitPattern: UInt32(bitPattern: t) >> 2)
        x = y; y = z; z = w
        let v0 = v
        w = v0
        t = (t ^ (t << 1)) ^ v0 ^ (v0 << 4)
        v = t
        addend = addend &+ 362437
        let u = UInt32(bitPattern: t &+ addend)
        if bitCount >= 32 { return u }
        return u >> UInt32(32 - bitCount)
    }

    mutating func nextInt() -> Int {
        Int(Int32(bitPattern: nextBits(32)))
    }

    mutating func nextInt(_ until: Int) -> Int {
        guard until > 0 else { return 0 }
        let bound = UInt32(until)
        if (bound & (bound &- 1)) == 0 {
            let bitCount = 31 - bound.leadingZeroBitCount
            return Int(nextBits(bitCount))
        }
        while true {
            let bits = nextBits(31)
            let val = bits % bound
            if Int64(bits) - Int64(val) + Int64(bound - 1) >= 0 {
                return Int(val)
            }
        }
    }

    mutating func nextFloat() -> Float {
        Float(nextBits(24)) / Float(1 << 24)
    }

    mutating func nextBoolean() -> Bool {
        nextBits(1) != 0
    }
}

extension String {
    /// Deterministic Java/Kotlin `String.hashCode()` across UTF-16 code units.
    func javaHashCode() -> Int {
        var h: Int32 = 0
        for u in utf16 {
            h = h &* 31 &+ Int32(u)
        }
        return Int(h)
    }
}

/// Procedural surface textures, generated once and tiled. No image assets needed.
enum Textures {
    private static func makeImage(width: Int, height: Int, pixels: [UInt8]) -> CGImage {
        var copy = pixels
        let cs = CGColorSpaceCreateDeviceRGB()
        let info = CGImageAlphaInfo.premultipliedLast.rawValue | CGBitmapInfo.byteOrder32Big.rawValue
        let ctx = CGContext(data: &copy, width: width, height: height, bitsPerComponent: 8, bytesPerRow: width * 4, space: cs, bitmapInfo: info)!
        return ctx.makeImage()!
    }

    /// Fine plastic / paper grain, gray around 50% for Overlay blending.
    static let grain: CGImage = {
        let w = 256
        var rnd = SeededRandom(11)
        var px = [UInt8](repeating: 255, count: w * w * 4)
        for i in 0..<(w * w) {
            let v = UInt8(min(max(0, Int(128 + (rnd.nextFloat() - 0.5) * 90)), 255))
            let off = i * 4
            px[off] = v; px[off + 1] = v; px[off + 2] = v; px[off + 3] = 255
        }
        return makeImage(width: w, height: w, pixels: px)
    }()

    /// Horizontal brushed-metal streaks.
    static let brushed: CGImage = {
        let w = 512
        let h = 256
        var rnd = SeededRandom(5)
        var px = [UInt8](repeating: 255, count: w * h * 4)
        for y in 0..<h {
            let base = (rnd.nextFloat() - 0.5) * 70
            let freq = rnd.nextFloat() * 0.03
            let phase = rnd.nextFloat() * 6
            for x in 0..<w {
                let v = UInt8(min(max(0, Int(128 + base + sin(Float(x) * freq + phase) * 12 + (rnd.nextFloat() - 0.5) * 14)), 255))
                let off = (y * w + x) * 4
                px[off] = v; px[off + 1] = v; px[off + 2] = v; px[off + 3] = 255
            }
        }
        return makeImage(width: w, height: h, pixels: px)
    }()

    /// Concentric "spun metal" rings (CD player lids, knobs). Transparent with light/dark rings.
    static let spun: CGImage = {
        let s = 900
        let cs = CGColorSpaceCreateDeviceRGB()
        let info = CGImageAlphaInfo.premultipliedLast.rawValue | CGBitmapInfo.byteOrder32Big.rawValue
        let ctx = CGContext(data: nil, width: s, height: s, bitsPerComponent: 8, bytesPerRow: s * 4, space: cs, bitmapInfo: info)!
        ctx.setLineWidth(1.4)
        var rnd = SeededRandom(9)
        var r: CGFloat = 2
        let half = CGFloat(s) / 2
        while r < half {
            let light = rnd.nextBoolean()
            if light {
                ctx.setStrokeColor(CGColor(red: 1, green: 1, blue: 1, alpha: CGFloat(rnd.nextFloat() * 70) / 255.0))
            } else {
                ctx.setStrokeColor(CGColor(red: 0, green: 0, blue: 0, alpha: CGFloat(rnd.nextFloat() * 60) / 255.0))
            }
            ctx.strokeEllipse(in: CGRect(x: half - r, y: half - r, width: r * 2, height: r * 2))
            r += 1.3 + CGFloat(rnd.nextFloat())
        }
        return ctx.makeImage()!
    }()

    /// Paper fibres for newsprint.
    static let fibres: CGImage = {
        let s = 512
        let cs = CGColorSpaceCreateDeviceRGB()
        let info = CGImageAlphaInfo.premultipliedLast.rawValue | CGBitmapInfo.byteOrder32Big.rawValue
        let ctx = CGContext(data: nil, width: s, height: s, bitsPerComponent: 8, bytesPerRow: s * 4, space: cs, bitmapInfo: info)!
        ctx.setFillColor(CGColor(red: 128.0 / 255.0, green: 128.0 / 255.0, blue: 128.0 / 255.0, alpha: 1))
        ctx.fill(CGRect(x: 0, y: 0, width: s, height: s))
        ctx.setLineWidth(0.8)
        var rnd = SeededRandom(21)
        for _ in 0..<1400 {
            let x = CGFloat(rnd.nextFloat()) * CGFloat(s)
            let y = CGFloat(rnd.nextFloat()) * CGFloat(s)
            let len = CGFloat(4 + rnd.nextFloat() * 14)
            let a = CGFloat(rnd.nextFloat() * 6.28)
            let v = CGFloat(rnd.nextBoolean() ? 150 + rnd.nextInt(60) : 70 + rnd.nextInt(40)) / 255.0
            ctx.setStrokeColor(CGColor(red: v, green: v, blue: v, alpha: 120.0 / 255.0))
            ctx.move(to: CGPoint(x: x, y: y))
            ctx.addLine(to: CGPoint(x: x + cos(a) * len, y: y + sin(a) * len))
            ctx.strokePath()
        }
        for _ in 0..<3000 {
            let v = CGFloat(rnd.nextInt(256)) / 255.0
            ctx.setFillColor(CGColor(red: v, green: v, blue: v, alpha: 90.0 / 255.0))
            let px = CGFloat(rnd.nextFloat()) * CGFloat(s)
            let py = CGFloat(rnd.nextFloat()) * CGFloat(s)
            ctx.fill(CGRect(x: px, y: py, width: 1, height: 1))
        }
        return ctx.makeImage()!
    }()

    static let grainBrush = RDBrush.tiled(grain)
    static let brushedBrush = RDBrush.tiled(brushed)
    static let fibreBrush = RDBrush.tiled(fibres)
}

