import CoreGraphics
import SwiftUI
import UIKit

// MARK: - Display Scale & Pixel-Coordinate Helpers

let rdDisplayScale: CGFloat = {
    let s = UIScreen.main.scale
    return s > 0 ? s : 3.0
}()

// MARK: - RDColor

struct RDColor: Equatable, Hashable, Sendable {
    var red: CGFloat
    var green: CGFloat
    var blue: CGFloat
    var alpha: CGFloat

    static let white = RDColor(r: 1, g: 1, b: 1, a: 1)
    static let black = RDColor(r: 0, g: 0, b: 0, a: 1)
    static let transparent = RDColor(r: 0, g: 0, b: 0, a: 0)
    static let redColor = RDColor(r: 1, g: 0, b: 0, a: 1)
    static let yellowColor = RDColor(r: 1, g: 1, b: 0, a: 1)
    static let greenColor = RDColor(r: 0, g: 1, b: 0, a: 1)
    static let cyanColor = RDColor(r: 0, g: 1, b: 1, a: 1)
    static let blueColor = RDColor(r: 0, g: 0, b: 1, a: 1)
    static let magentaColor = RDColor(r: 1, g: 0, b: 1, a: 1)

    init(r: CGFloat, g: CGFloat, b: CGFloat, a: CGFloat = 1) {
        self.red = r
        self.green = g
        self.blue = b
        self.alpha = a
    }

    init(_ argb: UInt32) {
        self.alpha = CGFloat((argb >> 24) & 0xFF) / 255.0
        self.red   = CGFloat((argb >> 16) & 0xFF) / 255.0
        self.green = CGFloat((argb >> 8) & 0xFF) / 255.0
        self.blue  = CGFloat(argb & 0xFF) / 255.0
    }

    init(argbInt32: Int32) {
        self.init(UInt32(bitPattern: argbInt32))
    }

    static func hsv(_ hue: CGFloat, _ saturation: CGFloat, _ value: CGFloat, alpha: CGFloat = 1) -> RDColor {
        let ui = UIColor(hue: (hue.truncatingRemainder(dividingBy: 360) + 360).truncatingRemainder(dividingBy: 360) / 360.0,
                         saturation: min(max(0, saturation), 1),
                         brightness: min(max(0, value), 1),
                         alpha: alpha)
        var r: CGFloat = 0, g: CGFloat = 0, b: CGFloat = 0, a: CGFloat = 0
        ui.getRed(&r, green: &g, blue: &b, alpha: &a)
        return RDColor(r: r, g: g, b: b, a: a)
    }

    func toHSV() -> (h: CGFloat, s: CGFloat, v: CGFloat) {
        var h: CGFloat = 0, s: CGFloat = 0, v: CGFloat = 0, a: CGFloat = 0
        uiColor.getHue(&h, saturation: &s, brightness: &v, alpha: &a)
        return (h * 360.0, s, v)
    }

    func toArgb() -> Int32 {
        let a = UInt32(min(max(0, Int((alpha * 255).rounded())), 255))
        let r = UInt32(min(max(0, Int((red * 255).rounded())), 255))
        let g = UInt32(min(max(0, Int((green * 255).rounded())), 255))
        let b = UInt32(min(max(0, Int((blue * 255).rounded())), 255))
        return Int32(bitPattern: (a << 24) | (r << 16) | (g << 8) | b)
    }

    var swiftUI: Color {
        Color(.sRGB, red: Double(red), green: Double(green), blue: Double(blue), opacity: Double(alpha))
    }

    var uiColor: UIColor {
        UIColor(red: red, green: green, blue: blue, alpha: alpha)
    }

    var cgColor: CGColor {
        uiColor.cgColor
    }

    func copy(alpha: CGFloat) -> RDColor {
        RDColor(r: red, g: green, b: blue, a: alpha)
    }

    func lighten(_ f: CGFloat) -> RDColor {
        RDColor(r: red + (1 - red) * f, g: green + (1 - green) * f, b: blue + (1 - blue) * f, a: alpha)
    }

    func darken(_ f: CGFloat) -> RDColor {
        RDColor(r: red * (1 - f), g: green * (1 - f), b: blue * (1 - f), a: alpha)
    }

    func luminance() -> CGFloat {
        0.299 * red + 0.587 * green + 0.114 * blue
    }

    static func lerp(_ a: RDColor, _ b: RDColor, _ t: CGFloat) -> RDColor {
        let f = min(max(0, t), 1)
        return RDColor(
            r: a.red + (b.red - a.red) * f,
            g: a.green + (b.green - a.green) * f,
            b: a.blue + (b.blue - a.blue) * f,
            a: a.alpha + (b.alpha - a.alpha) * f
        )
    }
}

// MARK: - RDBrush & Shading

enum RDBrush {
    case solid(RDColor)
    case verticalGradient([RDColor], startY: CGFloat? = nil, endY: CGFloat? = nil)
    case horizontalGradient([RDColor], startX: CGFloat? = nil, endX: CGFloat? = nil)
    case linearGradient([RDColor], start: CGPoint? = nil, end: CGPoint? = nil)
    case radialGradient([RDColor], center: CGPoint? = nil, radius: CGFloat? = nil)
    case sweepGradient([RDColor], center: CGPoint? = nil)
    case tiled(CGImage)

    func shading(in bounds: CGRect) -> GraphicsContext.Shading {
        switch self {
        case .solid(let c):
            return .color(c.swiftUI)
        case .verticalGradient(let cols, let sy, let ey):
            let s = CGPoint(x: bounds.midX, y: sy ?? bounds.minY)
            let e = CGPoint(x: bounds.midX, y: ey ?? bounds.maxY)
            return .linearGradient(Gradient(colors: cols.map(\.swiftUI)), startPoint: s, endPoint: e)
        case .horizontalGradient(let cols, let sx, let ex):
            let s = CGPoint(x: sx ?? bounds.minX, y: bounds.midY)
            let e = CGPoint(x: ex ?? bounds.maxX, y: bounds.midY)
            return .linearGradient(Gradient(colors: cols.map(\.swiftUI)), startPoint: s, endPoint: e)
        case .linearGradient(let cols, let st, let en):
            let s = st ?? CGPoint(x: bounds.minX, y: bounds.minY)
            let e = en ?? CGPoint(x: bounds.maxX, y: bounds.maxY)
            return .linearGradient(Gradient(colors: cols.map(\.swiftUI)), startPoint: s, endPoint: e)
        case .radialGradient(let cols, let c, let r):
            let ctr = c ?? CGPoint(x: bounds.midX, y: bounds.midY)
            let rad = max(0.001, r ?? max(bounds.width, bounds.height) / 2)
            return .radialGradient(Gradient(colors: cols.map(\.swiftUI)), center: ctr, startRadius: 0, endRadius: rad)
        case .sweepGradient(let cols, let c):
            let ctr = c ?? CGPoint(x: bounds.midX, y: bounds.midY)
            return .conicGradient(Gradient(colors: cols.map(\.swiftUI)), center: ctr, angle: .zero)
        case .tiled(let cg):
            return .tiledImage(Image(decorative: cg, scale: 1.0))
        }
    }
}

enum RDBlendMode {
    case srcOver, overlay, multiply, screen, dstIn, clear

    var swiftUI: GraphicsContext.BlendMode {
        switch self {
        case .srcOver: return .normal
        case .overlay: return .overlay
        case .multiply: return .multiply
        case .screen: return .screen
        case .dstIn: return .destinationIn
        case .clear: return .clear
        }
    }
}

enum DrawStyle {
    case fill
    case stroke(width: CGFloat = 1, cap: CGLineCap = .butt, join: CGLineJoin = .miter)
}

enum RDColorFilter {
    case colorMatrix([Float])
}

// MARK: - Path Helpers

func rrect(_ rect: CGRect, _ r: CGFloat) -> Path {
    Path(roundedRect: rect, cornerRadius: max(0, r))
}

func rrect(_ rect: CGRect, _ tl: CGFloat, _ tr: CGFloat, _ br: CGFloat, _ bl: CGFloat) -> Path {
    Path(roundedRect: rect, cornerRadii: RectangleCornerRadii(
        topLeading: max(0, tl),
        bottomLeading: max(0, bl),
        bottomTrailing: max(0, br),
        topTrailing: max(0, tr)
    ))
}

func circlePath(_ c: CGPoint, _ r: CGFloat) -> Path {
    Path(ellipseIn: CGRect(x: c.x - r, y: c.y - r, width: r * 2, height: r * 2))
}

extension CGRect {
    init(center: CGPoint, radius: CGFloat) {
        self.init(x: center.x - radius, y: center.y - radius, width: radius * 2, height: radius * 2)
    }
    var topLeft: CGPoint { CGPoint(x: minX, y: minY) }
    var bottomRight: CGPoint { CGPoint(x: maxX, y: maxY) }
    var center: CGPoint { CGPoint(x: midX, y: midY) }
    var left: CGFloat { minX }
    var top: CGFloat { minY }
    var right: CGFloat { maxX }
    var bottom: CGFloat { maxY }
    var maxDimension: CGFloat { max(width, height) }
    var minDimension: CGFloat { min(width, height) }
    func inflate(_ delta: CGFloat) -> CGRect { insetBy(dx: -delta, dy: -delta) }
    func deflate(_ delta: CGFloat) -> CGRect { insetBy(dx: delta, dy: delta) }
    func translate(_ dx: CGFloat, _ dy: CGFloat) -> CGRect { offsetBy(dx: dx, dy: dy) }
}

extension CGSize {
    var maxDimension: CGFloat { max(width, height) }
    var minDimension: CGFloat { min(width, height) }
}

extension CGPoint {
    static func + (l: CGPoint, r: CGPoint) -> CGPoint { CGPoint(x: l.x + r.x, y: l.y + r.y) }
    static func - (l: CGPoint, r: CGPoint) -> CGPoint { CGPoint(x: l.x - r.x, y: l.y - r.y) }
    static func * (l: CGPoint, s: CGFloat) -> CGPoint { CGPoint(x: l.x * s, y: l.y * s) }
    func getDistance() -> CGFloat { hypot(x, y) }
}

// MARK: - Typography

enum Align { case left, center, right }

enum RDFace {
    case sans, sansBold, sansBlackItalic, sansBlack, condensed
    case serif, serifBold, serifItalic, serifBoldItalic
    case mono, cursive

    func uiFont(size: CGFloat) -> UIFont {
        let sz = max(1, size)
        switch self {
        case .sans:
            return UIFont.systemFont(ofSize: sz, weight: .regular)
        case .sansBold:
            return UIFont.systemFont(ofSize: sz, weight: .bold)
        case .sansBlack:
            return UIFont.systemFont(ofSize: sz, weight: .black)
        case .sansBlackItalic:
            let base = UIFont.systemFont(ofSize: sz, weight: .black)
            let desc = base.fontDescriptor.withMatrix(CGAffineTransform(a: 1, b: 0, c: 0.2, d: 1, tx: 0, ty: 0))
            return UIFont(descriptor: desc, size: sz)
        case .condensed:
            return UIFont(name: "HelveticaNeue-CondensedBold", size: sz)
                ?? UIFont.systemFont(ofSize: sz, weight: .bold, width: .condensed)
        case .serif:
            return UIFont(name: "Georgia", size: sz) ?? UIFont.systemFont(ofSize: sz)
        case .serifBold:
            return UIFont(name: "Georgia-Bold", size: sz) ?? UIFont.boldSystemFont(ofSize: sz)
        case .serifItalic:
            return UIFont(name: "Georgia-Italic", size: sz) ?? UIFont.italicSystemFont(ofSize: sz)
        case .serifBoldItalic:
            return UIFont(name: "Georgia-BoldItalic", size: sz) ?? UIFont.boldSystemFont(ofSize: sz)
        case .mono:
            return UIFont.monospacedSystemFont(ofSize: sz, weight: .bold)
        case .cursive:
            return UIFont(name: "Noteworthy-Bold", size: sz)
                ?? UIFont(name: "SnellRoundhand-Bold", size: sz)
                ?? UIFont.italicSystemFont(ofSize: sz)
        }
    }
}

enum Faces {
    static let sans = RDFace.sans
    static let sansBold = RDFace.sansBold
    static let sansBlackItalic = RDFace.sansBlackItalic
    static let sansBlack = RDFace.sansBlack
    static let condensed = RDFace.condensed
    static let serif = RDFace.serif
    static let serifBold = RDFace.serifBold
    static let serifItalic = RDFace.serifItalic
    static let serifBoldItalic = RDFace.serifBoldItalic
    static let mono = RDFace.mono
    static let cursive = RDFace.cursive
}

/// Symbols such as ▶ ◀ ⏮ ⏭ ⏏ ♥ default to emoji pictures on iOS. Android draws them as plain monochrome
/// glyphs, so every string we draw asks for the text style (U+FE0E) after any emoji-capable symbol.
func plainSymbols(_ s: String) -> String {
    let scalars = Array(s.unicodeScalars)
    var out = String.UnicodeScalarView()
    for (i, u) in scalars.enumerated() {
        if u.value == 0xFE0F { continue } // never the emoji style
        out.append(u)
        let next = i + 1 < scalars.count ? scalars[i + 1].value : 0
        if u.value > 0x7F && u.properties.isEmoji && next != 0xFE0E { out.append(Unicode.Scalar(0xFE0E)!) }
    }
    return String(out)
}

func measureText(_ s: String, sizePx: CGFloat, face: RDFace = Faces.sansBold, spacing: CGFloat = 0) -> CGFloat {
    let s = plainSymbols(s)
    let font = face.uiFont(size: sizePx)
    let attrs: [NSAttributedString.Key: Any] = [
        .font: font,
        .kern: spacing * sizePx,
    ]
    return NSAttributedString(string: s, attributes: attrs).size().width
}

// MARK: - DrawScope

final class DrawScope {
    var ctx: GraphicsContext
    var size: CGSize

    var center: CGPoint { CGPoint(x: size.width / 2, y: size.height / 2) }

    init(ctx: GraphicsContext, size: CGSize) {
        self.ctx = ctx
        self.size = size
    }

    // MARK: Primitives

    private func renderPath(_ path: Path, shading: GraphicsContext.Shading, style: DrawStyle, alpha: CGFloat, blend: RDBlendMode) {
        // Opacity and blend mode must be set on the context that receives the paint (like an Android Paint's
        // alpha / blend mode). Setting them inside a drawLayer only affects drawing within that empty layer,
        // which composited the overlay textures as plain gray and washed out every textured body color.
        var c = ctx
        if alpha < 0.999 { c.opacity = Double(alpha) }
        if blend != .srcOver { c.blendMode = blend.swiftUI }
        switch style {
        case .fill:
            c.fill(path, with: shading)
        case .stroke(let w, let cap, let join):
            c.stroke(path, with: shading, style: StrokeStyle(lineWidth: w, lineCap: cap, lineJoin: join))
        }
    }

    func drawRect(_ color: RDColor, topLeft: CGPoint = .zero, size rectSize: CGSize? = nil, alpha: CGFloat = 1, style: DrawStyle = .fill, blend: RDBlendMode = .srcOver) {
        let r = CGRect(origin: topLeft, size: rectSize ?? self.size)
        renderPath(Path(r), shading: .color(color.swiftUI), style: style, alpha: alpha, blend: blend)
    }

    func drawRect(_ brush: RDBrush, topLeft: CGPoint = .zero, size rectSize: CGSize? = nil, alpha: CGFloat = 1, style: DrawStyle = .fill, blend: RDBlendMode = .srcOver) {
        let r = CGRect(origin: topLeft, size: rectSize ?? self.size)
        renderPath(Path(r), shading: brush.shading(in: r), style: style, alpha: alpha, blend: blend)
    }

    func drawRoundRect(_ color: RDColor, topLeft: CGPoint = .zero, size rectSize: CGSize? = nil, cornerRadius: CGFloat, alpha: CGFloat = 1, style: DrawStyle = .fill) {
        let r = CGRect(origin: topLeft, size: rectSize ?? self.size)
        renderPath(rrect(r, cornerRadius), shading: .color(color.swiftUI), style: style, alpha: alpha, blend: .srcOver)
    }

    func drawCircle(_ color: RDColor, radius: CGFloat, center: CGPoint? = nil, alpha: CGFloat = 1, style: DrawStyle = .fill, blend: RDBlendMode = .srcOver) {
        let c = center ?? self.center
        renderPath(circlePath(c, radius), shading: .color(color.swiftUI), style: style, alpha: alpha, blend: blend)
    }

    func drawCircle(_ brush: RDBrush, radius: CGFloat, center: CGPoint? = nil, alpha: CGFloat = 1, style: DrawStyle = .fill, blend: RDBlendMode = .srcOver) {
        let c = center ?? self.center
        let r = CGRect(center: c, radius: radius)
        renderPath(circlePath(c, radius), shading: brush.shading(in: r), style: style, alpha: alpha, blend: blend)
    }

    func drawOval(_ brush: RDBrush, topLeft: CGPoint, size rectSize: CGSize, alpha: CGFloat = 1) {
        let r = CGRect(origin: topLeft, size: rectSize)
        renderPath(Path(ellipseIn: r), shading: brush.shading(in: r), style: .fill, alpha: alpha, blend: .srcOver)
    }

    func drawLine(_ color: RDColor, start: CGPoint, end: CGPoint, strokeWidth: CGFloat = 1, cap: CGLineCap = .butt) {
        var p = Path()
        p.move(to: start)
        p.addLine(to: end)
        ctx.stroke(p, with: .color(color.swiftUI), style: StrokeStyle(lineWidth: strokeWidth, lineCap: cap))
    }

    func drawLine(_ brush: RDBrush, start: CGPoint, end: CGPoint, strokeWidth: CGFloat = 1, cap: CGLineCap = .butt) {
        var p = Path()
        p.move(to: start)
        p.addLine(to: end)
        let b = CGRect(x: min(start.x, end.x) - strokeWidth, y: min(start.y, end.y) - strokeWidth,
                       width: max(1, abs(end.x - start.x) + strokeWidth * 2), height: max(1, abs(end.y - start.y) + strokeWidth * 2))
        ctx.stroke(p, with: brush.shading(in: b), style: StrokeStyle(lineWidth: strokeWidth, lineCap: cap))
    }

    /// Screen-coordinate arc matching Compose `drawArc` (`0°` = 3 o'clock, `+90°` = 6 o'clock clockwise).
    func drawArc(_ color: RDColor, startAngle: CGFloat, sweepAngle: CGFloat, useCenter: Bool, topLeft: CGPoint, size rectSize: CGSize, style: DrawStyle = .fill) {
        let rx = rectSize.width / 2
        let ry = rectSize.height / 2
        let cx = topLeft.x + rx
        let cy = topLeft.y + ry
        let startRad = startAngle * .pi / 180
        let endRad = (startAngle + sweepAngle) * .pi / 180
        let bezier = UIBezierPath(arcCenter: CGPoint(x: cx, y: cy), radius: min(rx, ry), startAngle: startRad, endAngle: endRad, clockwise: sweepAngle >= 0)
        var p = Path()
        if useCenter {
            // a pie wedge: center -> arc -> back to center. (Appending the arc as a separate path dropped the
            // center point, leaving only a thin segment at the rim.) UIKit's clockwise is the inverse of CGPath's.
            let wedge = CGMutablePath()
            wedge.move(to: CGPoint(x: cx, y: cy))
            wedge.addArc(center: CGPoint(x: cx, y: cy), radius: min(rx, ry), startAngle: startRad, endAngle: endRad, clockwise: sweepAngle < 0)
            wedge.closeSubpath()
            p = Path(wedge)
        } else {
            p = Path(bezier.cgPath)
        }
        // Handle non-square ellipses if rx != ry
        if abs(rx - ry) > 0.5 && rx > 0 && ry > 0 {
            let m = min(rx, ry)
            let sx = rx / m
            let sy = ry / m
            let t = CGAffineTransform(translationX: cx, y: cy)
                .scaledBy(x: sx, y: sy)
                .translatedBy(x: -cx, y: -cy)
            p = p.applying(t)
        }
        renderPath(p, shading: .color(color.swiftUI), style: style, alpha: 1, blend: .srcOver)
    }

    func drawPath(_ path: Path, color: RDColor, alpha: CGFloat = 1, style: DrawStyle = .fill, blend: RDBlendMode = .srcOver) {
        renderPath(path, shading: .color(color.swiftUI), style: style, alpha: alpha, blend: blend)
    }

    func drawPath(_ path: Path, brush: RDBrush, alpha: CGFloat = 1, style: DrawStyle = .fill, blend: RDBlendMode = .srcOver) {
        let bounds = path.boundingRect
        let safeBounds = bounds.isNull || bounds.isEmpty ? CGRect(origin: .zero, size: size) : bounds
        renderPath(path, shading: brush.shading(in: safeBounds), style: style, alpha: alpha, blend: blend)
    }

    func drawImage(
        _ cgImage: CGImage,
        srcOffset: CGPoint? = nil,
        srcSize: CGSize? = nil,
        dstOffset: CGPoint = .zero,
        dstSize: CGSize? = nil,
        alpha: CGFloat = 1,
        colorFilter: RDColorFilter? = nil,
        blendMode: RDBlendMode = .srcOver,
        pixelated: Bool = false
    ) {
        let cropped: CGImage
        if let so = srcOffset, let ss = srcSize {
            let r = CGRect(origin: so, size: ss)
            cropped = cgImage.cropping(to: r) ?? cgImage
        } else {
            cropped = cgImage
        }
        let target = CGRect(origin: dstOffset, size: dstSize ?? CGSize(width: cropped.width, height: cropped.height))
        let swImage = Image(decorative: cropped, scale: 1.0)
            .interpolation(pixelated ? .none : .medium)

        let needLayer = (alpha < 0.999) || (colorFilter != nil) || (blendMode != .srcOver)
        if needLayer {
            // the layer (with its color filter) is composited onto the canvas with this opacity / blend mode
            var outer = ctx
            if alpha < 0.999 { outer.opacity = Double(alpha) }
            if blendMode != .srcOver { outer.blendMode = blendMode.swiftUI }
            outer.drawLayer { layer in
                if case .colorMatrix(let m) = colorFilter, m.count == 20 {
                    var cm = ColorMatrix()
                    cm.r1 = m[0]; cm.r2 = m[1]; cm.r3 = m[2]; cm.r4 = m[3]; cm.r5 = m[4] / 255.0
                    cm.g1 = m[5]; cm.g2 = m[6]; cm.g3 = m[7]; cm.g4 = m[8]; cm.g5 = m[9] / 255.0
                    cm.b1 = m[10]; cm.b2 = m[11]; cm.b3 = m[12]; cm.b4 = m[13]; cm.b5 = m[14] / 255.0
                    cm.a1 = m[15]; cm.a2 = m[16]; cm.a3 = m[17]; cm.a4 = m[18]; cm.a5 = m[19] / 255.0
                    layer.addFilter(.colorMatrix(cm))
                }
                layer.draw(swImage, in: target)
            }
        } else {
            ctx.draw(swImage, in: target)
        }
    }

    // MARK: Context Transforms & Clipping

    func clipRect(_ left: CGFloat, _ top: CGFloat, _ right: CGFloat, _ bottom: CGFloat, _ block: () -> Void) {
        let saved = ctx
        ctx.clip(to: Path(CGRect(x: left, y: top, width: max(0, right - left), height: max(0, bottom - top))))
        block()
        ctx = saved
    }

    func clipRect(_ rect: CGRect? = nil, _ block: () -> Void) {
        let r = rect ?? CGRect(origin: .zero, size: size)
        let saved = ctx
        ctx.clip(to: Path(r))
        block()
        ctx = saved
    }

    func clipPath(_ path: Path, _ block: () -> Void) {
        let saved = ctx
        ctx.clip(to: path)
        block()
        ctx = saved
    }

    func translate(_ dx: CGFloat, _ dy: CGFloat, _ block: () -> Void) {
        let saved = ctx
        ctx.translateBy(x: dx, y: dy)
        block()
        ctx = saved
    }

    func rotate(_ degrees: CGFloat, pivot: CGPoint? = nil, _ block: () -> Void) {
        let p = pivot ?? center
        let saved = ctx
        ctx.translateBy(x: p.x, y: p.y)
        ctx.rotate(by: .degrees(Double(degrees)))
        ctx.translateBy(x: -p.x, y: -p.y)
        block()
        ctx = saved
    }

    func scale(_ sx: CGFloat, _ sy: CGFloat, pivot: CGPoint = .zero, _ block: () -> Void) {
        let saved = ctx
        ctx.translateBy(x: pivot.x, y: pivot.y)
        ctx.scaleBy(x: sx, y: sy)
        ctx.translateBy(x: -pivot.x, y: -pivot.y)
        block()
        ctx = saved
    }

    func drawLayer(_ block: () -> Void) {
        ctx.drawLayer { layerCtx in
            let saved = ctx
            ctx = layerCtx
            block()
            ctx = saved
        }
    }

    // MARK: Shadows & Effects

    func dropShadow(_ shape: Path, color: RDColor = RDColor.black.copy(alpha: 0.45), blur: CGFloat, dx: CGFloat = 0, dy: CGFloat = 0) {
        ctx.drawLayer { layer in
            layer.addFilter(.shadow(color: color.swiftUI, radius: max(0, blur * 1.1), x: dx, y: dy, options: .shadowOnly))
            layer.fill(shape, with: .color(.white))
        }
    }

    func innerShadow(_ shape: Path, color: RDColor = RDColor.black.copy(alpha: 0.6), blur: CGFloat, dx: CGFloat = 0, dy: CGFloat = 0) {
        ctx.drawLayer { layer in
            layer.clip(to: shape)
            var ring = Path()
            ring.addRect(CGRect(x: -size.width, y: -size.height, width: size.width * 3, height: size.height * 3))
            ring.addPath(shape)
            layer.addFilter(.shadow(color: color.swiftUI, radius: max(0, blur * 1.1), x: dx, y: dy, options: .shadowOnly))
            layer.fill(ring, with: .color(.white), style: FillStyle(eoFill: true))
        }
    }

    func glow(_ c: CGPoint, _ r: CGFloat, _ color: RDColor) {
        drawCircle(.radialGradient([color.copy(alpha: color.alpha * 0.55), .transparent], center: c, radius: r), radius: r, center: c)
    }

    // MARK: Surfaces

    func plastic(_ shape: Path, base: RDColor, light: CGFloat = 0.10, grain: CGFloat = 0.35, gloss: CGFloat = 0) {
        let b = shape.boundingRect
        drawPath(shape, color: base)
        drawPath(shape, brush: .verticalGradient([RDColor.white.copy(alpha: light), .transparent, RDColor.black.copy(alpha: light * 1.2)], startY: b.minY, endY: b.maxY))
        if grain > 0 {
            drawPath(shape, brush: Textures.grainBrush, alpha: grain, blend: .overlay)
        }
        if gloss > 0 {
            clipPath(shape) {
                drawRect(
                    .linearGradient(
                        [RDColor.white.copy(alpha: gloss), RDColor.white.copy(alpha: gloss * 0.25), .transparent],
                        start: CGPoint(x: b.minX, y: b.minY),
                        end: CGPoint(x: b.minX + b.width * 0.55, y: b.minY + b.height * 0.45)
                    ),
                    topLeft: b.topLeft, size: b.size
                )
            }
        }
    }

    func brushedMetal(_ shape: Path, tint: RDColor, strength: CGFloat = 0.55) {
        let b = shape.boundingRect
        drawPath(shape, color: tint)
        drawPath(shape, brush: Textures.brushedBrush, alpha: strength, blend: .overlay)
        drawPath(
            shape,
            brush: .verticalGradient(
                [RDColor.white.copy(alpha: 0.18), .transparent, RDColor.white.copy(alpha: 0.06), RDColor.black.copy(alpha: 0.18)],
                startY: b.minY, endY: b.maxY
            )
        )
    }

    func spunMetal(_ c: CGPoint, radius r: CGFloat, tint: RDColor) {
        drawCircle(tint, radius: r, center: c)
        drawImage(Textures.spun, dstOffset: CGPoint(x: c.x - r, y: c.y - r), dstSize: CGSize(width: r * 2, height: r * 2), alpha: 0.9)
        drawCircle(
            .sweepGradient([
                RDColor.white.copy(alpha: 0), RDColor.white.copy(alpha: 0.45), RDColor.white.copy(alpha: 0), RDColor.black.copy(alpha: 0.15),
                RDColor.white.copy(alpha: 0), RDColor.white.copy(alpha: 0.40), RDColor.white.copy(alpha: 0), RDColor.black.copy(alpha: 0.15), RDColor.white.copy(alpha: 0),
            ], center: c),
            radius: r, center: c
        )
    }

    func bevel(_ shape: Path, width: CGFloat, light: CGFloat = 0.5, dark: CGFloat = 0.35) {
        let b = shape.boundingRect
        drawPath(
            shape,
            brush: .linearGradient([RDColor.white.copy(alpha: light), .transparent, RDColor.black.copy(alpha: dark)], start: b.topLeft, end: b.bottomRight),
            style: .stroke(width: width)
        )
    }

    func recess(_ shape: Path, fill: RDColor, depth: CGFloat) {
        drawPath(shape, color: fill)
        innerShadow(shape, color: RDColor.black.copy(alpha: 0.65), blur: depth * 1.4, dy: depth * 0.8)
        let b = shape.boundingRect
        drawPath(
            shape,
            brush: .verticalGradient([.transparent, .transparent, RDColor.white.copy(alpha: 0.18)], startY: b.minY, endY: b.maxY),
            style: .stroke(width: depth * 0.35)
        )
    }

    func glassGlare(_ shape: Path, strength: CGFloat = 1) {
        let b = shape.boundingRect
        clipPath(shape) {
            drawRect(
                .linearGradient(
                    [RDColor.white.copy(alpha: 0.16 * strength), RDColor.white.copy(alpha: 0.04 * strength), .transparent],
                    start: b.topLeft, end: CGPoint(x: b.minX + b.width * 0.7, y: b.minY + b.height * 0.7)
                ),
                topLeft: b.topLeft, size: b.size
            )
            var band = Path()
            band.move(to: CGPoint(x: b.minX + b.width * 0.55, y: b.minY))
            band.addLine(to: CGPoint(x: b.minX + b.width * 0.72, y: b.minY))
            band.addLine(to: CGPoint(x: b.minX + b.width * 0.30, y: b.maxY))
            band.addLine(to: CGPoint(x: b.minX + b.width * 0.13, y: b.maxY))
            band.closeSubpath()
            drawPath(
                band,
                brush: .horizontalGradient(
                    [.transparent, RDColor.white.copy(alpha: 0.07 * strength), .transparent],
                    startX: b.minX + b.width * 0.13, endX: b.minX + b.width * 0.72
                )
            )
        }
    }

    func lcdGrid(_ rect: CGRect, pitch: CGFloat, color: RDColor) {
        guard pitch > 0.5 else { return }
        var x = rect.minX
        while x < rect.maxX { drawLine(color, start: CGPoint(x: x, y: rect.minY), end: CGPoint(x: x, y: rect.maxY), strokeWidth: 1); x += pitch }
        var y = rect.minY
        while y < rect.maxY { drawLine(color, start: CGPoint(x: rect.minX, y: y), end: CGPoint(x: rect.maxX, y: y), strokeWidth: 1); y += pitch }
    }

    func screw(_ c: CGPoint, radius r: CGFloat, angle: CGFloat = 30) {
        drawCircle(RDColor.black.copy(alpha: 0.35), radius: r * 1.15, center: c + CGPoint(x: 0, y: r * 0.15))
        drawCircle(
            .radialGradient([RDColor(0xFFEDEDED), RDColor(0xFF8E9096), RDColor(0xFF5A5C61)], center: c + CGPoint(x: -r * 0.3, y: -r * 0.3), radius: r * 1.6),
            radius: r, center: c
        )
        rotate(angle, pivot: c) {
            drawLine(RDColor(0xFF3A3B3F), start: c - CGPoint(x: r * 0.7, y: 0), end: c + CGPoint(x: r * 0.7, y: 0), strokeWidth: r * 0.25, cap: .round)
            drawLine(RDColor.white.copy(alpha: 0.5), start: c - CGPoint(x: r * 0.7, y: -r * 0.14), end: c + CGPoint(x: r * 0.7, y: r * 0.14), strokeWidth: r * 0.07)
        }
    }

    func speakerHoles(_ rect: CGRect, pitch: CGFloat, holeR: CGFloat, base: RDColor, circular: Bool = false, diagonal: Bool = false) {
        guard pitch > 0.5 else { return }
        let c = rect.center
        let rr = min(rect.width, rect.height) / 2
        var row = 0
        var y = rect.minY + pitch / 2
        while y < rect.maxY {
            var x = rect.minX + pitch / 2 + (diagonal && row % 2 == 1 ? pitch / 2 : 0)
            while x < rect.maxX {
                let inside = !circular || (x - c.x) * (x - c.x) + (y - c.y) * (y - c.y) < (rr - holeR) * (rr - holeR)
                if inside {
                    drawCircle(RDColor.white.copy(alpha: 0.22), radius: holeR, center: CGPoint(x: x, y: y + holeR * 0.35))
                    drawCircle(base.darken(0.75), radius: holeR, center: CGPoint(x: x, y: y))
                    drawCircle(RDColor.black.copy(alpha: 0.6), radius: holeR * 0.7, center: CGPoint(x: x, y: y - holeR * 0.15))
                }
                x += pitch
            }
            y += pitch
            row += 1
        }
    }

    // MARK: Controls

    func domeButton(_ c: CGPoint, radius r: CGFloat, color: RDColor, pressed: Bool, well: Bool = true, gloss: CGFloat = 0.55) {
        if well {
            let wp = circlePath(c, r * 1.14)
            drawPath(wp, color: RDColor.black.copy(alpha: 0.28))
            innerShadow(wp, color: RDColor.black.copy(alpha: 0.7), blur: r * 0.14, dy: r * 0.08)
        }
        let cc = pressed ? c + CGPoint(x: 0, y: r * 0.04) : c
        if !pressed {
            dropShadow(circlePath(cc, r), color: RDColor.black.copy(alpha: 0.55), blur: r * 0.2, dy: r * 0.14)
        }
        drawCircle(
            .radialGradient([color.lighten(0.28), color, color.darken(0.42)], center: cc + CGPoint(x: -r * 0.32, y: -r * 0.38), radius: r * 1.55),
            radius: r, center: cc
        )
        drawCircle(
            .verticalGradient([RDColor.white.copy(alpha: 0.30), .transparent, RDColor.black.copy(alpha: 0.35)], startY: cc.y - r, endY: cc.y + r),
            radius: r - r * 0.035, center: cc, style: .stroke(width: r * 0.07)
        )
        if gloss > 0 {
            drawOval(
                .radialGradient([RDColor.white.copy(alpha: gloss), .transparent], center: cc + CGPoint(x: -r * 0.22, y: -r * 0.5), radius: r * 0.55),
                topLeft: cc + CGPoint(x: -r * 0.72, y: -r * 0.86), size: CGSize(width: r * 1.0, height: r * 0.62)
            )
        }
        if pressed { drawCircle(RDColor.black.copy(alpha: 0.12), radius: r, center: cc) }
    }

    func rubberPill(_ rect: CGRect, color: RDColor, pressed: Bool) {
        let r = rect.height / 2
        let well = rrect(CGRect(x: rect.minX - r * 0.35, y: rect.minY - r * 0.35, width: rect.width + r * 0.7, height: rect.height + r * 0.7), r * 1.35)
        drawPath(well, color: RDColor.black.copy(alpha: 0.22))
        innerShadow(well, color: RDColor.black.copy(alpha: 0.6), blur: r * 0.35, dy: r * 0.2)
        let body = rrect(pressed ? rect.translate(0, r * 0.1) : rect, r)
        if !pressed {
            dropShadow(body, color: RDColor.black.copy(alpha: 0.5), blur: r * 0.4, dy: r * 0.3)
        }
        drawPath(body, brush: .verticalGradient([color.lighten(0.18), color, color.darken(0.3)], startY: rect.minY, endY: rect.maxY))
        drawPath(body, brush: Textures.grainBrush, alpha: 0.5, blend: .overlay)
        drawPath(body, brush: .verticalGradient([RDColor.white.copy(alpha: 0.25), .transparent], startY: rect.minY, endY: rect.midY), style: .stroke(width: r * 0.12))
    }

    func dpad(_ rect: CGRect, color: RDColor, pressedArm: Int) {
        let s = min(rect.width, rect.height)
        let o = CGPoint(x: rect.midX - s / 2, y: rect.midY - s / 2)
        let arm = s / 3.0
        let cr = arm * 0.16
        func cross(_ inflate: CGFloat, shift: CGPoint = .zero) -> Path {
            let v = rrect(CGRect(x: o.x + arm - inflate, y: o.y - inflate, width: arm + inflate * 2, height: s + inflate * 2).translate(shift.x, shift.y), cr + inflate)
            let h = rrect(CGRect(x: o.x - inflate, y: o.y + arm - inflate, width: s + inflate * 2, height: arm + inflate * 2).translate(shift.x, shift.y), cr + inflate)
            return Path(v.cgPath.union(h.cgPath))
        }
        let well = cross(s * 0.045)
        drawPath(well, color: RDColor.black.copy(alpha: 0.3))
        innerShadow(well, color: RDColor.black.copy(alpha: 0.75), blur: s * 0.03, dy: s * 0.02)
        let tilt: CGPoint = switch pressedArm {
        case 0: CGPoint(x: 0, y: 1) * (s * 0.012)
        case 1: CGPoint(x: -1, y: 0) * (s * 0.012)
        case 2: CGPoint(x: 0, y: -1) * (s * 0.012)
        case 3: CGPoint(x: 1, y: 0) * (s * 0.012)
        default: .zero
        }
        let body = cross(0)
        dropShadow(body, color: RDColor.black.copy(alpha: pressedArm >= 0 ? 0.35 : 0.55), blur: s * 0.04, dx: -tilt.x, dy: s * 0.035 - tilt.y)
        drawPath(body, brush: .linearGradient([color.lighten(0.18), color, color.darken(0.35)], start: o, end: CGPoint(x: o.x + s, y: o.y + s)))
        drawPath(body, brush: Textures.grainBrush, alpha: 0.35, blend: .overlay)
        bevel(body, width: s * 0.018, light: 0.35, dark: 0.5)
        if pressedArm >= 0 {
            let armRect: CGRect = switch pressedArm {
            case 0: CGRect(x: o.x + arm, y: o.y, width: arm, height: arm)
            case 1: CGRect(x: o.x + arm * 2, y: o.y + arm, width: arm, height: arm)
            case 2: CGRect(x: o.x + arm, y: o.y + arm * 2, width: arm, height: arm)
            default: CGRect(x: o.x, y: o.y + arm, width: arm, height: arm)
            }
            clipPath(body) {
                drawRect(RDColor.black.copy(alpha: 0.22), topLeft: armRect.topLeft, size: armRect.size)
            }
        }
        let c = CGPoint(x: o.x + s / 2, y: o.y + s / 2)
        drawCircle(.radialGradient([RDColor.black.copy(alpha: 0.35), .transparent], center: c, radius: arm * 0.42), radius: arm * 0.42, center: c)
        drawCircle(RDColor.white.copy(alpha: 0.08), radius: arm * 0.38, center: c + CGPoint(x: 0, y: arm * 0.05), style: .stroke(width: 1.5))

        func tri(_ cx: CGFloat, _ cy: CGFloat, _ dir: Int) -> Path {
            var p = Path()
            let k = arm * 0.17
            switch dir {
            case 0:
                p.move(to: CGPoint(x: cx, y: cy - k))
                p.addLine(to: CGPoint(x: cx + k, y: cy + k * 0.6))
                p.addLine(to: CGPoint(x: cx - k, y: cy + k * 0.6))
            case 1:
                p.move(to: CGPoint(x: cx + k, y: cy))
                p.addLine(to: CGPoint(x: cx - k * 0.6, y: cy + k))
                p.addLine(to: CGPoint(x: cx - k * 0.6, y: cy - k))
            case 2:
                p.move(to: CGPoint(x: cx, y: cy + k))
                p.addLine(to: CGPoint(x: cx + k, y: cy - k * 0.6))
                p.addLine(to: CGPoint(x: cx - k, y: cy - k * 0.6))
            default:
                p.move(to: CGPoint(x: cx - k, y: cy))
                p.addLine(to: CGPoint(x: cx + k * 0.6, y: cy + k))
                p.addLine(to: CGPoint(x: cx + k * 0.6, y: cy - k))
            }
            p.closeSubpath()
            return p
        }
        let tris = [
            tri(c.x, o.y + arm * 0.5, 0),
            tri(o.x + s - arm * 0.5, c.y, 1),
            tri(c.x, o.y + s - arm * 0.5, 2),
            tri(o.x + arm * 0.5, c.y, 3),
        ]
        for t in tris {
            drawPath(t.offsetBy(dx: 0, dy: 1.2), color: RDColor.white.copy(alpha: 0.10))
            drawPath(t, color: RDColor.black.copy(alpha: 0.35))
        }
    }

    func pianoKey(_ rect: CGRect, face: RDColor, pressed: Bool, depth: CGFloat? = nil, latched: Bool = false) {
        let dep = depth ?? (rect.height * 0.16)
        let d = pressed ? dep * 0.25 : (latched ? dep * 0.45 : dep)
        let top = CGRect(x: rect.minX, y: rect.minY + (dep - d), width: rect.width, height: max(1, rect.height - dep))
        let front = CGRect(x: rect.minX, y: top.maxY - 2, width: rect.width, height: max(1, d + 2))
        let r = min(rect.width, rect.height) * 0.08
        let slot = rrect(rect.inflate(3), r + 2)
        drawPath(slot, color: RDColor.black.copy(alpha: 0.55))
        innerShadow(slot, color: RDColor.black.copy(alpha: 0.8), blur: 6, dy: 3)
        drawPath(rrect(front, 0, 0, r, r), brush: .verticalGradient([face.darken(0.35), face.darken(0.55)], startY: front.minY, endY: front.maxY))
        let tp = rrect(top, r)
        drawPath(tp, brush: .verticalGradient([face.lighten(0.25), face, face.darken(0.12)], startY: top.minY, endY: top.maxY))
        drawPath(tp, brush: Textures.brushedBrush, alpha: 0.3, blend: .overlay)
        drawLine(RDColor.white.copy(alpha: 0.55), start: CGPoint(x: top.minX + r, y: top.minY + 1.5), end: CGPoint(x: top.maxX - r, y: top.minY + 1.5), strokeWidth: 2)
        if pressed { drawPath(tp, color: RDColor.black.copy(alpha: 0.08)) }
    }

    func knob(_ c: CGPoint, radius r: CGFloat, rotation: CGFloat, cap: RDColor = RDColor(0xFFD9D9DC), pointer: RDColor = RDColor(0xFF2B1A10)) {
        dropShadow(circlePath(c, r), color: RDColor.black.copy(alpha: 0.6), blur: r * 0.25, dy: r * 0.18)
        drawCircle(.verticalGradient([cap.darken(0.1), cap.darken(0.55)], startY: c.y - r, endY: c.y + r), radius: r, center: c)
        rotate(rotation, pivot: c) {
            for i in 0..<60 {
                let a = CGFloat(i * 6) * .pi / 180
                drawLine(
                    i % 2 == 0 ? RDColor.black.copy(alpha: 0.35) : RDColor.white.copy(alpha: 0.18),
                    start: CGPoint(x: c.x + cos(a) * r * 0.86, y: c.y + sin(a) * r * 0.86),
                    end: CGPoint(x: c.x + cos(a) * r, y: c.y + sin(a) * r),
                    strokeWidth: 2
                )
            }
        }
        spunMetal(c, radius: r * 0.8, tint: cap)
        drawCircle(RDColor.black.copy(alpha: 0.25), radius: r * 0.8, center: c, style: .stroke(width: 1.5))
        rotate(rotation, pivot: c) {
            drawLine(pointer, start: CGPoint(x: c.x, y: c.y - r * 0.72), end: CGPoint(x: c.x, y: c.y - r * 0.38), strokeWidth: r * 0.07, cap: .round)
        }
    }

    // MARK: Text

    func text(
        _ s: String,
        _ x: CGFloat,
        _ y: CGFloat,
        _ sizePx: CGFloat,
        _ color: RDColor,
        _ face: RDFace = Faces.sansBold,
        _ align: Align = .left,
        spacing: CGFloat = 0,
        italic: Bool = false,
        maxWidth: CGFloat = .greatestFiniteMagnitude,
        emboss: CGFloat = 0
    ) {
        guard !s.isEmpty, sizePx > 0.5 else { return }
        var str = plainSymbols(s)
        if maxWidth < .greatestFiniteMagnitude {
            if measureText(str, sizePx: sizePx, face: face, spacing: spacing) > maxWidth {
                while !str.isEmpty && measureText("\(str)…", sizePx: sizePx, face: face, spacing: spacing) > maxWidth {
                    str.removeLast()
                }
                str = "\(str)…"
            }
        }
        let uiFont = face.uiFont(size: sizePx)
        let kern = spacing * sizePx
        let inf = CGSize(width: CGFloat.infinity, height: CGFloat.infinity)

        func drawPass(_ passColor: RDColor, atX px: CGFloat, baselineY py: CGFloat) {
            let styled = Text(str)
                .font(Font(uiFont))
                .kerning(kern)
                .foregroundStyle(passColor.swiftUI)
            let resolved = ctx.resolve(styled)
            let metrics = resolved.measure(in: inf)
            let baseline = resolved.firstBaseline(in: inf)
            let drawX: CGFloat = switch align {
            case .left: px
            case .center: px - metrics.width / 2
            case .right: px - metrics.width
            }
            let drawY = py - baseline
            if italic {
                ctx.drawLayer { layer in
                    layer.translateBy(x: px, y: py)
                    layer.concatenate(CGAffineTransform(a: 1, b: 0, c: -0.2, d: 1, tx: 0, ty: 0))
                    layer.translateBy(x: -px, y: -py)
                    layer.draw(resolved, at: CGPoint(x: drawX, y: drawY), anchor: .topLeading)
                }
            } else {
                ctx.draw(resolved, at: CGPoint(x: drawX, y: drawY), anchor: .topLeading)
            }
        }

        if emboss > 0 {
            drawPass(RDColor.white.copy(alpha: 0.35), atX: x, baselineY: y + emboss)
            drawPass(RDColor.black.copy(alpha: 0.35), atX: x, baselineY: y - emboss * 0.6)
        }
        drawPass(color, atX: x, baselineY: y)
    }
}

func dpadArmAt(_ local: CGPoint, size: CGSize) -> Int {
    let dx = local.x - size.width / 2
    let dy = local.y - size.height / 2
    if abs(dx) > abs(dy) {
        return dx > 0 ? 1 : 3
    } else {
        return dy > 0 ? 2 : 0
    }
}

// MARK: - PixelCanvas

/// Renders a `DrawScope` closure in physical-pixel units (`ptSize * rdDisplayScale`).
struct PixelCanvas: View {
    let draw: (DrawScope) -> Void

    /// Android canvases don't clip: shadows, glows and button edges spill past their bounds.
    /// SwiftUI's Canvas does clip, so it's drawn into a larger layer (this many points of overflow on
    /// every side) while layout and hit-testing keep the original frame.
    static let overflow: CGFloat = 48

    init(_ draw: @escaping (DrawScope) -> Void) {
        self.draw = draw
    }

    var body: some View {
        Color.clear.overlay(
            Canvas { ctx, ptSize in
                let s = rdDisplayScale
                let m = PixelCanvas.overflow
                var scaledCtx = ctx
                scaledCtx.translateBy(x: m, y: m)
                scaledCtx.scaleBy(x: 1.0 / s, y: 1.0 / s)
                let inner = CGSize(width: max(0, ptSize.width - 2 * m) * s, height: max(0, ptSize.height - 2 * m) * s)
                draw(DrawScope(ctx: scaledCtx, size: inner))
            }
            .padding(-PixelCanvas.overflow)
            .allowsHitTesting(false)
        )
    }
}

