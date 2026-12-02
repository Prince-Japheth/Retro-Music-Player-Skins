import CoreGraphics
import UIKit

/// Keeps album art small and caches derived "retro" versions.
final class ArtCache {
    static let shared = ArtCache()
    private init() {}

    private let maxDim: CGFloat = 512
    private var lastSourceId: ObjectIdentifier?
    private var lastShrunk: UIImage?

    private var paletteSrcId: ObjectIdentifier?
    private var paletteOut: UInt32 = 0

    private var ditherSrcId: ObjectIdentifier?
    private var ditherN: Int = 0
    private var ditherOut: [Bool]?

    private var posterizeSrcId: ObjectIdentifier?
    private var posterizeSize: Int = 0
    private var posterizeOut: UIImage?

    private var pixelateSrcId: ObjectIdentifier?
    private var pixelateSize: Int = 0
    private var pixelateLevels: Int = 0
    private var pixelateOut: UIImage?

    func shrink(_ src: UIImage) -> UIImage {
        let id = ObjectIdentifier(src)
        if id == lastSourceId, let cached = lastShrunk { return cached }
        guard let cg = src.cgImage else { return src }
        let w = CGFloat(cg.width)
        let h = CGFloat(cg.height)
        let out: UIImage
        if w <= maxDim && h <= maxDim {
            out = src
        } else {
            let scale = maxDim / max(w, h)
            let nw = max(1, Int(w * scale))
            let nh = max(1, Int(h * scale))
            out = resizedImage(cg, width: nw, height: nh) ?? src
        }
        lastSourceId = id
        lastShrunk = out
        return out
    }

    /// Downscale to a `size`x`size` grid and map luminance onto the given palette (dark -> light, 0xAARRGGBB).
    func posterize(_ src: UIImage, size: Int, palette: [UInt32]) -> UIImage {
        let id = ObjectIdentifier(src)
        if id == posterizeSrcId && size == posterizeSize, let cached = posterizeOut { return cached }
        guard let cg = src.cgImage, !palette.isEmpty,
              var px = rgbaPixels(cg, width: size, height: size) else { return src }
        let count = size * size
        for i in 0..<count {
            let off = i * 4
            let r = Double(px[off])
            let g = Double(px[off + 1])
            let b = Double(px[off + 2])
            let lum = (0.299 * r + 0.587 * g + 0.114 * b) / 255.0
            let idx = min(max(0, Int(lum * Double(palette.count))), palette.count - 1)
            let c = palette[idx]
            px[off]     = UInt8((c >> 16) & 0xFF)
            px[off + 1] = UInt8((c >> 8) & 0xFF)
            px[off + 2] = UInt8(c & 0xFF)
            px[off + 3] = UInt8((c >> 24) & 0xFF)
        }
        let res = imageFromRGBA(px, width: size, height: size) ?? src
        posterizeSrcId = id; posterizeSize = size; posterizeOut = res
        return res
    }

    /// A body color taken from the album art: the most vivid usable swatch,
    /// clamped so it still reads as real plastic/metal rather than neon or mud. Cached per UIImage.
    func dynamicColor(_ src: UIImage) -> UInt32 {
        let id = ObjectIdentifier(src)
        if id == paletteSrcId { return paletteOut }
        var bestR: CGFloat = 90 / 255.0
        var bestG: CGFloat = 60 / 255.0
        var bestB: CGFloat = 180 / 255.0
        if let cg = src.cgImage, let px = rgbaPixels(cg, width: 32, height: 32) {
            struct Bucket {
                var rSum: Double = 0
                var gSum: Double = 0
                var bSum: Double = 0
                var count: Int = 0
            }
            var buckets: [Int: Bucket] = [:]
            for i in 0..<(32 * 32) {
                let off = i * 4
                let a = px[off + 3]
                if a < 128 { continue }
                let r = Int(px[off])
                let g = Int(px[off + 1])
                let b = Int(px[off + 2])
                let key = ((r >> 3) << 10) | ((g >> 3) << 5) | (b >> 3)
                var bk = buckets[key] ?? Bucket()
                bk.rSum += Double(r)
                bk.gSum += Double(g)
                bk.bSum += Double(b)
                bk.count += 1
                buckets[key] = bk
            }
            var bestScore = -1.0
            for bk in buckets.values {
                let r = CGFloat(bk.rSum / Double(bk.count)) / 255.0
                let g = CGFloat(bk.gSum / Double(bk.count)) / 255.0
                let b = CGFloat(bk.bSum / Double(bk.count)) / 255.0
                var h: CGFloat = 0, s: CGFloat = 0, v: CGFloat = 0
                UIColor(red: r, green: g, blue: b, alpha: 1).getHue(&h, saturation: &s, brightness: &v, alpha: nil)
                let popWeight = Double(bk.count) / 1024.0
                let satWeight = Double(s) * 3.0
                let lumPenalty = (v > 0.12 && v < 0.94) ? 1.0 : 0.35
                let score = (popWeight + satWeight) * lumPenalty
                if score > bestScore {
                    bestScore = score
                    bestR = r; bestG = g; bestB = b
                }
            }
        }
        var h: CGFloat = 0, s: CGFloat = 0, v: CGFloat = 0
        UIColor(red: bestR, green: bestG, blue: bestB, alpha: 1).getHue(&h, saturation: &s, brightness: &v, alpha: nil)
        s = min(max(0.25, s), 0.80)
        v = min(max(0.35, v), 0.88)
        let clamped = UIColor(hue: h, saturation: s, brightness: v, alpha: 1)
        var rr: CGFloat = 0, gg: CGFloat = 0, bb: CGFloat = 0, aa: CGFloat = 0
        clamped.getRed(&rr, green: &gg, blue: &bb, alpha: &aa)
        let argb = (UInt32(0xFF) << 24)
            | (UInt32(min(max(0, Int(rr * 255)), 255)) << 16)
            | (UInt32(min(max(0, Int(gg * 255)), 255)) << 8)
            | UInt32(min(max(0, Int(bb * 255)), 255))
        paletteSrcId = id
        paletteOut = argb
        return argb
    }

    /// 1-bit ordered (Bayer) dither of the art into an `n`x`n` dot grid; true = dark dot. Cached per UIImage.
    func dither(_ src: UIImage, n: Int) -> [Bool] {
        let id = ObjectIdentifier(src)
        if id == ditherSrcId && n == ditherN, let out = ditherOut { return out }
        let lum = luminanceGrid(src, cols: n, rows: n)
        let lo = lum.min() ?? 0
        let hi = lum.max() ?? 1
        let bayer: [Float] = [0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5]
        let out = (0..<(n * n)).map { i -> Bool in
            let v = hi > lo ? (lum[i] - lo) / (hi - lo) : lum[i]
            let t = (bayer[(i / n % 4) * 4 + (i % n % 4)] + 0.5) / 16.0
            return v < t
        }
        ditherSrcId = id
        ditherN = n
        ditherOut = out
        return out
    }

    /// Luminance grid (0 = black, 1 = white) used for the newspaper halftone.
    func luminanceGrid(_ src: UIImage, cols: Int, rows: Int) -> [Float] {
        guard let cg = src.cgImage, let px = rgbaPixels(cg, width: cols, height: rows) else {
            return [Float](repeating: 0.5, count: cols * rows)
        }
        var out = [Float](repeating: 0, count: cols * rows)
        for i in 0..<(cols * rows) {
            let off = i * 4
            let r = Double(px[off])
            let g = Double(px[off + 1])
            let b = Double(px[off + 2])
            out[i] = Float((0.299 * r + 0.587 * g + 0.114 * b) / 255.0)
        }
        return out
    }

    /// Pixelate while keeping colors (8-bit console look).
    func pixelate(_ src: UIImage, size: Int, levels: Int = 4) -> UIImage {
        let id = ObjectIdentifier(src)
        if id == pixelateSrcId && size == pixelateSize && levels == pixelateLevels, let cached = pixelateOut { return cached }
        guard let cg = src.cgImage,
              var px = rgbaPixels(cg, width: size, height: size) else { return src }
        let step = 255 / max(1, levels - 1)
        func q(_ v: Int) -> UInt8 {
            UInt8(min(max(0, ((v + step / 2) / step) * step), 255))
        }
        for i in 0..<(size * size) {
            let off = i * 4
            px[off]     = q(Int(px[off]))
            px[off + 1] = q(Int(px[off + 1]))
            px[off + 2] = q(Int(px[off + 2]))
            px[off + 3] = 255
        }
        let res = imageFromRGBA(px, width: size, height: size) ?? src
        pixelateSrcId = id; pixelateSize = size; pixelateLevels = levels; pixelateOut = res
        return res
    }

    // MARK: - CG helpers

    private func resizedImage(_ cg: CGImage, width: Int, height: Int) -> UIImage? {
        guard let px = rgbaPixels(cg, width: width, height: height) else { return nil }
        return imageFromRGBA(px, width: width, height: height)
    }

    private func rgbaPixels(_ cg: CGImage, width: Int, height: Int) -> [UInt8]? {
        var bytes = [UInt8](repeating: 0, count: width * height * 4)
        let cs = CGColorSpaceCreateDeviceRGB()
        let bitmapInfo = CGImageAlphaInfo.premultipliedLast.rawValue | CGBitmapInfo.byteOrder32Big.rawValue
        guard let ctx = CGContext(data: &bytes, width: width, height: height, bitsPerComponent: 8, bytesPerRow: width * 4, space: cs, bitmapInfo: bitmapInfo) else {
            return nil
        }
        ctx.interpolationQuality = .medium
        ctx.draw(cg, in: CGRect(x: 0, y: 0, width: width, height: height))
        // Un-premultiply if needed? For opaque album covers alpha == 255. Clamp safely.
        return bytes
    }

    private func imageFromRGBA(_ bytes: [UInt8], width: Int, height: Int) -> UIImage? {
        let cs = CGColorSpaceCreateDeviceRGB()
        let bitmapInfo = CGImageAlphaInfo.premultipliedLast.rawValue | CGBitmapInfo.byteOrder32Big.rawValue
        var copy = bytes
        guard let ctx = CGContext(data: &copy, width: width, height: height, bitsPerComponent: 8, bytesPerRow: width * 4, space: cs, bitmapInfo: bitmapInfo),
              let cg = ctx.makeImage() else { return nil }
        return UIImage(cgImage: cg)
    }
}

