import SwiftUI
import UIKit

enum Haptics {
    private static let downGen = UIImpactFeedbackGenerator(style: .medium)
    private static let upGen = UIImpactFeedbackGenerator(style: .light)
    private static let tickGen = UISelectionFeedbackGenerator()

    static func clickDown() {
        downGen.prepare()
        downGen.impactOccurred(intensity: 0.75)
    }

    static func clickUp() {
        upGen.prepare()
        upGen.impactOccurred(intensity: 0.45)
    }

    static func tick() {
        tickGen.prepare()
        tickGen.selectionChanged()
    }
}

/// A quick tap goes down and up within a frame or two, so a pressed look that only lasts while the finger is
/// down never gets drawn. Pressed visuals therefore stay on for at least this long; the action itself still
/// fires immediately on release.
enum PressVisual {
    static let minimum: TimeInterval = 0.15

    /// Runs `reset` once the press has been visible for `minimum`, unless a newer press (`token` changed) took over.
    static func release(startedAt start: Date, token: Int, currentToken: @escaping () -> Int, reset: @escaping () -> Void) {
        let rest = minimum - Date().timeIntervalSince(start)
        if rest <= 0 { reset(); return }
        DispatchQueue.main.asyncAfter(deadline: .now() + rest) {
            if currentToken() == token { reset() }
        }
    }
}

/// A pressable surface: reports press state for drawing, gives a physical haptic click on
/// press and release, and fires `onClick` on release inside.
struct Pressable: View {
    let onClick: () -> Void
    var enabled: Bool = true
    var onLongPress: (() -> Void)? = nil
    let draw: (DrawScope, Bool) -> Void

    @State private var pressed = false
    /// What's drawn: true from touch-down until release, and for at least `PressVisual.minimum`.
    @State private var lit = false
    @State private var litToken = 0
    @State private var pressStart = Date.distantPast
    @State private var longPressTriggered = false
    @State private var longPressTask: Task<Void, Never>? = nil

    var body: some View {
        PixelCanvas { scope in
            draw(scope, pressed || lit)
        }
        .contentShape(Rectangle())
        .gesture(
            DragGesture(minimumDistance: 0)
                .onChanged { value in
                    guard enabled else { return }
                    if !pressed {
                        pressed = true
                        lit = true
                        litToken += 1
                        pressStart = Date()
                        longPressTriggered = false
                        Haptics.clickDown()
                        if let onLongPress {
                            longPressTask?.cancel()
                            longPressTask = Task { @MainActor in
                                try? await Task.sleep(nanoseconds: 500_000_000)
                                if !Task.isCancelled && pressed {
                                    longPressTriggered = true
                                    Haptics.clickDown()
                                    onLongPress()
                                }
                            }
                        }
                    }
                    _ = value
                }
                .onEnded { value in
                    longPressTask?.cancel()
                    longPressTask = nil
                    guard enabled else {
                        pressed = false
                        return
                    }
                    let wasPressed = pressed
                    pressed = false
                    PressVisual.release(startedAt: pressStart, token: litToken, currentToken: { litToken }) { lit = false }
                    Haptics.clickUp()
                    if wasPressed && !longPressTriggered {
                        onClick()
                    }
                    longPressTriggered = false
                    _ = value
                }
        )
    }
}

/// Convex round button in a well, with an optional molded label printed on its face.
struct DomeButton: View {
    let onClick: () -> Void
    let color: RDColor
    var label: String? = nil
    var labelColor: RDColor = RDColor.black.copy(alpha: 0.35)
    var gloss: CGFloat = 0.5
    var well: Bool = true
    var enabled: Bool = true

    var body: some View {
        Pressable(onClick: onClick, enabled: enabled) { scope, pressed in
            let r = scope.size.minDimension / 2 / (well ? 1.16 : 1.05)
            scope.domeButton(scope.center, radius: r, color: color, pressed: pressed, well: well, gloss: gloss)
            if let label {
                let dy = pressed ? r * 0.04 : 0
                scope.text(label, scope.center.x, scope.center.y + r * 0.22 + dy, r * 0.62, labelColor, Faces.sansBold, .center, emboss: 1.2)
            }
        }
    }
}

/// Rubber pill (SELECT/START/MENU). Draw area should be ~3.4:1.
struct PillButton: View {
    let onClick: () -> Void
    let color: RDColor

    var body: some View {
        Pressable(onClick: onClick) { scope, pressed in
            let size = scope.size
            let h = size.height * 0.62
            let rect = CGRect(x: size.width * 0.12, y: (size.height - h) / 2, width: size.width * 0.76, height: h)
            scope.rubberPill(rect, color: color, pressed: pressed)
        }
    }
}

/// D-pad. Calls `onArm` with 0 up, 1 right, 2 down, 3 left on release.
struct DPadControl: View {
    let color: RDColor
    var painter: ((DrawScope, CGRect, Int) -> Void)? = nil
    let onArm: (Int) -> Void

    @State private var pressedArm = -1
    /// The arm drawn pressed: stays visible for at least `PressVisual.minimum` after a quick tap.
    @State private var litArm = -1
    @State private var litToken = 0
    @State private var pressStart = Date.distantPast

    var body: some View {
        GeometryReader { geo in
            PixelCanvas { scope in
                let r = CGRect(origin: .zero, size: scope.size)
                let shown = pressedArm >= 0 ? pressedArm : litArm
                if let painter {
                    painter(scope, r, shown)
                } else {
                    scope.dpad(r, color: color, pressedArm: shown)
                }
            }
            .contentShape(Rectangle())
            .gesture(
                DragGesture(minimumDistance: 0)
                    .onChanged { value in
                        if pressedArm == -1 {
                            let s = rdDisplayScale
                            let p = CGPoint(x: value.location.x * s, y: value.location.y * s)
                            let sz = CGSize(width: geo.size.width * s, height: geo.size.height * s)
                            pressedArm = dpadArmAt(p, size: sz)
                            litArm = pressedArm
                            litToken += 1
                            pressStart = Date()
                            Haptics.clickDown()
                        }
                    }
                    .onEnded { value in
                        let arm = pressedArm
                        pressedArm = -1
                        PressVisual.release(startedAt: pressStart, token: litToken, currentToken: { litToken }) { litArm = -1 }
                        Haptics.clickUp()
                        let inside = value.location.x >= -10 && value.location.y >= -10
                            && value.location.x <= geo.size.width + 10 && value.location.y <= geo.size.height + 10
                        if arm >= 0 && inside {
                            onArm(arm)
                        }
                    }
            )
        }
    }
}

/// Mechanical piano key with a glyph printed on the top face.
struct KeyControl: View {
    let onClick: () -> Void
    let face: RDColor
    let glyph: String
    var glyphColor: RDColor = RDColor(0xFF1C2230)
    var latched: Bool = false
    var caption: String? = nil

    var body: some View {
        Pressable(onClick: onClick) { scope, pressed in
            let size = scope.size
            let depth = size.height * 0.16
            scope.pianoKey(CGRect(origin: .zero, size: size), face: face, pressed: pressed, depth: depth, latched: latched)
            let d = pressed ? depth * 0.75 : (latched ? depth * 0.55 : 0)
            let cy = (size.height - depth) / 2 + d
            let gs = min(size.width * 0.32, size.height * 0.3)
            scope.text(glyph, size.width / 2, cy + gs * 0.36 - (caption != nil ? gs * 0.25 : 0), gs, glyphColor, Faces.sansBlack, .center)
            if let caption {
                scope.text(caption, size.width / 2, cy + gs * 0.95, gs * 0.42, glyphColor.copy(alpha: 0.8), Faces.condensed, .center, spacing: 0.08)
            }
        }
    }
}

/// Rotary knob you turn by dragging around it; `onStep` gets +/-1 per `stepDegrees`.
struct KnobControl: View {
    let stepDegrees: CGFloat
    var cap: RDColor = RDColor(0xFFD9D9DC)
    let onStep: (Int) -> Void

    @State private var rotation: CGFloat = 0
    @State private var lastAngle: CGFloat? = nil
    @State private var acc: CGFloat = 0

    var body: some View {
        GeometryReader { geo in
            PixelCanvas { scope in
                scope.knob(scope.center, radius: scope.size.minDimension / 2 * 0.9, rotation: rotation, cap: cap)
            }
            .contentShape(Rectangle())
            .gesture(
                DragGesture(minimumDistance: 0)
                    .onChanged { value in
                        let c = CGPoint(x: geo.size.width / 2, y: geo.size.height / 2)
                        let a = atan2(value.location.y - c.y, value.location.x - c.x) * 180 / .pi
                        guard let prev = lastAngle else {
                            lastAngle = a
                            acc = 0
                            return
                        }
                        var d = a - prev
                        if d > 180 { d -= 360 }
                        if d < -180 { d += 360 }
                        lastAngle = a
                        rotation += d
                        acc += d
                        while acc >= stepDegrees { acc -= stepDegrees; onStep(1); Haptics.tick() }
                        while acc <= -stepDegrees { acc += stepDegrees; onStep(-1); Haptics.tick() }
                    }
                    .onEnded { _ in
                        lastAngle = nil
                        acc = 0
                    }
            )
        }
    }
}

/// Bat-handle toggle switch (hi-fi).
struct ToggleControl: View {
    let onClick: () -> Void
    let up: Bool
    var plate: RDColor = RDColor(0xFF1C130B)

    var body: some View {
        Pressable(onClick: onClick) { scope, pressed in
            let size = scope.size
            let c = scope.center
            let w = size.width
            scope.dropShadow(circlePath(c, w * 0.34), blur: w * 0.08, dy: w * 0.05)
            scope.drawCircle(.radialGradient([RDColor(0xFFF4F4F4), RDColor(0xFF8C8C90), RDColor(0xFF55565B)], center: c + CGPoint(x: -w * 0.1, y: -w * 0.1), radius: w * 0.45), radius: w * 0.34, center: c)
            scope.drawCircle(plate, radius: w * 0.16, center: c)
            let dir: CGFloat = pressed ? 0 : (up ? -1 : 1)
            let tip = c + CGPoint(x: 0, y: dir * size.height * 0.36)
            scope.drawLine(RDColor.black.copy(alpha: 0.35), start: c + CGPoint(x: w * 0.06, y: w * 0.08), end: tip + CGPoint(x: w * 0.06, y: w * 0.1), strokeWidth: w * 0.14, cap: .round)
            scope.drawLine(.horizontalGradient([RDColor(0xFF9A9A9E), .white, RDColor(0xFF8A8A8E)], startX: c.x - w * 0.07, endX: c.x + w * 0.07), start: c, end: tip, strokeWidth: w * 0.14, cap: .round)
            scope.drawCircle(.radialGradient([.white, RDColor(0xFFA0A0A4)], center: tip + CGPoint(x: -w * 0.04, y: -w * 0.04), radius: w * 0.14), radius: w * 0.11, center: tip)
        }
    }
}

/// Small sliding switch (HOLD).
struct SlideSwitch: View {
    let on: Bool
    let onToggle: () -> Void
    let track: RDColor
    let knobColor: RDColor
    let onColor: RDColor

    var body: some View {
        Pressable(onClick: onToggle) { scope, _ in
            let size = scope.size
            let r = size.height / 2
            let trackPath = rrect(CGRect(origin: .zero, size: size), r)
            scope.drawPath(trackPath, color: on ? onColor : track)
            scope.innerShadow(trackPath, blur: r * 0.5, dy: r * 0.3)
            let kx = on ? size.width - r : r
            let kc = CGPoint(x: kx, y: r)
            scope.dropShadow(circlePath(kc, r * 0.82), blur: r * 0.3, dy: r * 0.2)
            scope.drawCircle(.radialGradient([knobColor.lighten(0.4), knobColor, knobColor.darken(0.3)], center: kc + CGPoint(x: -r * 0.3, y: -r * 0.3), radius: r * 1.3), radius: r * 0.82, center: kc)
            for i in -1...1 {
                scope.drawLine(RDColor.black.copy(alpha: 0.25), start: kc + CGPoint(x: CGFloat(i) * r * 0.22, y: -r * 0.35), end: kc + CGPoint(x: CGFloat(i) * r * 0.22, y: r * 0.35), strokeWidth: 1.5)
            }
        }
    }
}
