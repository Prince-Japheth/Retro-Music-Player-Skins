import SwiftUI

extension DrawScope {
    /// Shuffle glyph (two crossing arrows) drawn as paths.
    func shuffleIcon(_ c: CGPoint, _ s: CGFloat, _ color: RDColor) {
        let w = s * 0.11
        let st = DrawStyle.stroke(width: w, cap: .round, join: .round)
        let l = c.x - s / 2
        let r = c.x + s / 2
        let t = c.y - s * 0.28
        let b = c.y + s * 0.28

        var p1 = Path()
        p1.move(to: CGPoint(x: l, y: b))
        p1.addLine(to: CGPoint(x: l + s * 0.25, y: b))
        p1.addCurve(to: CGPoint(x: r - s * 0.2, y: t), control1: CGPoint(x: c.x, y: b), control2: CGPoint(x: c.x, y: t))
        drawPath(p1, color: color, style: st)

        var p2 = Path()
        p2.move(to: CGPoint(x: l, y: t))
        p2.addLine(to: CGPoint(x: l + s * 0.25, y: t))
        p2.addCurve(to: CGPoint(x: r - s * 0.2, y: b), control1: CGPoint(x: c.x, y: t), control2: CGPoint(x: c.x, y: b))
        drawPath(p2, color: color, style: st)

        for y in [t, b] {
            var arr = Path()
            arr.move(to: CGPoint(x: r, y: y))
            arr.addLine(to: CGPoint(x: r - s * 0.24, y: y - s * 0.16))
            arr.addLine(to: CGPoint(x: r - s * 0.24, y: y + s * 0.16))
            arr.closeSubpath()
            drawPath(arr, color: color)
        }
    }

    /// Repeat glyph (looping arrows); `one` adds the little "1".
    func repeatIcon(_ c: CGPoint, _ s: CGFloat, _ color: RDColor, one: Bool = false) {
        let w = s * 0.11
        let st = DrawStyle.stroke(width: w, cap: .round, join: .round)
        let l = c.x - s * 0.42
        let r = c.x + s * 0.42
        let t = c.y - s * 0.26
        let b = c.y + s * 0.26

        var p1 = Path()
        p1.move(to: CGPoint(x: l, y: c.y + s * 0.05))
        p1.addLine(to: CGPoint(x: l, y: t))
        p1.addLine(to: CGPoint(x: r - s * 0.18, y: t))
        drawPath(p1, color: color, style: st)

        var p2 = Path()
        p2.move(to: CGPoint(x: r, y: c.y - s * 0.05))
        p2.addLine(to: CGPoint(x: r, y: b))
        p2.addLine(to: CGPoint(x: l + s * 0.18, y: b))
        drawPath(p2, color: color, style: st)

        var a1 = Path()
        a1.move(to: CGPoint(x: r, y: t))
        a1.addLine(to: CGPoint(x: r - s * 0.22, y: t - s * 0.15))
        a1.addLine(to: CGPoint(x: r - s * 0.22, y: t + s * 0.15))
        a1.closeSubpath()
        drawPath(a1, color: color)

        var a2 = Path()
        a2.move(to: CGPoint(x: l, y: b))
        a2.addLine(to: CGPoint(x: l + s * 0.22, y: b - s * 0.15))
        a2.addLine(to: CGPoint(x: l + s * 0.22, y: b + s * 0.15))
        a2.closeSubpath()
        drawPath(a2, color: color)

        if one {
            text("1", c.x, c.y + s * 0.13, s * 0.36, color, Faces.sansBlack, .center)
        }
    }

    /// Battery gauge with the phone's real level, optional percentage and charging bolt.
    func batteryGauge(_ r: CGRect, _ b: Battery, _ outline: RDColor, fill: RDColor? = nil, showPercent: Bool = true) {
        let fillColor = fill ?? (b.percent <= 20 ? RDColor(0xFFE5402F) : RDColor(0xFF4CC33A))
        let body = CGRect(x: r.minX, y: r.minY, width: r.width - r.width * 0.08, height: r.height)
        drawRect(outline, topLeft: body.topLeft, size: body.size, style: .stroke(width: r.height * 0.1))
        drawRect(outline, topLeft: CGPoint(x: body.maxX, y: r.minY + r.height * 0.3), size: CGSize(width: r.width * 0.08, height: r.height * 0.4))
        let pad = r.height * 0.18
        let inner = CGRect(x: body.minX + pad, y: body.minY + pad, width: max(0, body.width - pad * 2), height: max(0, body.height - pad * 2))
        drawRect(
            .verticalGradient([fillColor.lighten(0.35), fillColor, fillColor.darken(0.2)], startY: inner.minY, endY: inner.maxY),
            topLeft: inner.topLeft, size: CGSize(width: inner.width * CGFloat(b.percent) / 100.0, height: inner.height)
        )
        if b.charging {
            let c = body.center
            let h = r.height * 0.42
            var bolt = Path()
            bolt.move(to: CGPoint(x: c.x + h * 0.15, y: c.y - h))
            bolt.addLine(to: CGPoint(x: c.x - h * 0.45, y: c.y + h * 0.1))
            bolt.addLine(to: CGPoint(x: c.x, y: c.y + h * 0.1))
            bolt.addLine(to: CGPoint(x: c.x - h * 0.15, y: c.y + h))
            bolt.addLine(to: CGPoint(x: c.x + h * 0.45, y: c.y - h * 0.1))
            bolt.addLine(to: CGPoint(x: c.x, y: c.y - h * 0.1))
            bolt.closeSubpath()
            drawPath(bolt, color: outline)
        }
        if showPercent {
            text("\(b.percent)%", r.minX - r.height * 0.3, r.maxY - r.height * 0.12, r.height * 0.95, outline, Faces.sansBold, .right)
        }
    }
}

/// Small rubber key with an indicator LED and a printed caption — the "extra function" buttons
/// real players had (SHUFFLE, REPEAT, MODE...).
struct RubberKey: View {
    let onClick: () -> Void
    let face: RDColor
    let caption: String
    let captionColor: RDColor
    var lit: Bool? = nil
    var led: RDColor = RDColor(0xFF4CFF6A)
    var icon: ((DrawScope, CGPoint, CGFloat, RDColor) -> Void)? = nil

    var body: some View {
        Pressable(onClick: onClick) { scope, pressed in
            let size = scope.size
            let keyH = size.height * 0.62
            let rect = CGRect(x: size.width * 0.06, y: 0, width: size.width * 0.88, height: keyH)
            scope.rubberPill(CGRect(x: rect.minX, y: rect.minY + keyH * 0.15, width: rect.width, height: rect.height - keyH * 0.3), color: face, pressed: pressed)
            let c = CGPoint(x: rect.midX, y: rect.midY + (pressed ? keyH * 0.04 : 0))
            let ink = (face.red + face.green + face.blue < 1.2) ? RDColor.white.copy(alpha: 0.85) : RDColor(0xFF22252B)
            icon?(scope, c, keyH * 0.42, ink)
            if let lit {
                let lc = CGPoint(x: rect.maxX - keyH * 0.35, y: rect.midY)
                scope.drawCircle(RDColor.black.copy(alpha: 0.5), radius: keyH * 0.11, center: lc)
                scope.drawCircle(lit ? led : led.darken(0.75), radius: keyH * 0.08, center: lc)
                if lit { scope.glow(lc, keyH * 0.35, led) }
            }
            scope.text(caption, size.width / 2, size.height * 0.95, size.height * 0.24, captionColor, Faces.sansBold, .center, spacing: 0.1)
        }
    }
}

/// Multi-position slide switch; tapping advances one position (wraps).
struct SlideSelector: View {
    let index: Int
    let labels: [String]
    let onClick: () -> Void
    let track: RDColor
    let knob: RDColor
    let labelColor: RDColor

    var body: some View {
        Pressable(onClick: onClick) { scope, _ in
            let size = scope.size
            let th = size.height * 0.42
            let tr = CGRect(x: 0, y: 0, width: size.width, height: th)
            let tp = rrect(tr, th / 2)
            scope.drawPath(tp, color: track)
            scope.innerShadow(tp, blur: th * 0.35, dy: th * 0.2)
            let n = labels.count
            let slot = size.width / CGFloat(n)
            let kc = CGPoint(x: slot * (CGFloat(index) + 0.5), y: th / 2)
            let kr = CGRect(x: kc.x - slot * 0.42, y: 2, width: slot * 0.84, height: th - 4)
            scope.dropShadow(rrect(kr, th / 2), blur: th * 0.3, dy: th * 0.15)
            scope.drawPath(rrect(kr, th / 2), brush: .verticalGradient([knob.lighten(0.4), knob, knob.darken(0.25)], startY: kr.minY, endY: kr.maxY))
            for i in -1...1 {
                scope.drawLine(RDColor.black.copy(alpha: 0.25), start: CGPoint(x: kc.x + CGFloat(i) * th * 0.18, y: th * 0.25), end: CGPoint(x: kc.x + CGFloat(i) * th * 0.18, y: th * 0.75), strokeWidth: 1.5)
            }
            for (i, l) in labels.enumerated() {
                scope.text(l, slot * (CGFloat(i) + 0.5), size.height * 0.95, size.height * 0.3, i == index ? labelColor : labelColor.copy(alpha: 0.55), Faces.sansBold, .center)
            }
        }
    }
}

