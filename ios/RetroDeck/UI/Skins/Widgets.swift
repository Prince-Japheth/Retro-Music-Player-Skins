import SwiftUI
import UIKit

// Home-screen widget painters: each skin draws a miniature of its device into a bitmap (same designs as the
// Android widgets). The app renders that bitmap and hands it to the WidgetKit extension through the App Group.

/// Where a widget's display and its three tap targets (previous, play/pause, next) sit, in px.
struct WidgetGeometry {
    let screen: CGRect
    let buttons: [CGRect]
}

/// Everything a widget painter needs.
struct WidgetFrame {
    let np: NowPlaying
    let variant: Int
    let geo: WidgetGeometry
    /// Music time in seconds (reels, discs): a still frame, so any value works.
    var t: CGFloat = 0
    /// Wall-clock ms for blinking / scrolling bits.
    var timeMs: Int64 = Int64(Date().timeIntervalSince1970 * 1000)
    var battery: Battery = Battery(percent: 100, charging: false)
    var custom: RDColor? = nil
    var phase: CGFloat = 0
    var rawArt: Bool = false
    /// Current lyrics (the newspaper widget prints them).
    var lyrics: LyricsRepository.State = LyricsRepository.State()
}

struct SkinWidget {
    let layout: (CGFloat, CGFloat) -> WidgetGeometry
    let draw: (DrawScope, WidgetFrame) -> Void
}

enum SkinWidgets {
    static func forSkin(_ id: String) -> SkinWidget? {
        switch id {
        case "console": return pocketColorWidget
        case "pocketboy": return pocketBoyWidget
        case "clickpod": return clickPodWidget
        case "walktape": return walkTapeWidget
        case "sidea": return sideAWidget
        case "pocketpet": return pocketPetWidget
        case "spindisc": return spinDiscWidget
        case "streetbox": return streetBoxWidget
        case "analogwood": return analogWoodWidget
        case "dailyspin": return dailySpinWidget
        default: return nil
        }
    }
}

func rectAround(_ c: CGPoint, _ r: CGFloat) -> CGRect {
    CGRect(x: c.x - r, y: c.y - r, width: r * 2, height: r * 2)
}

extension DrawScope {
    /// Runs `block` with the scope's size temporarily set to `s`, so full-size LCD painters can be reused.
    func drawIntoLcd(_ s: CGSize, _ block: () -> Void) {
        let old = size
        size = s
        block()
        size = old
    }
}

// ------------------------------------------------------------------ shared: mini landscape handheld

/// LCD in the middle, D-pad left (left/right arms = prev/next), A right = play.
func handheldWidgetGeo(_ w: CGFloat, _ h: CGFloat) -> WidgetGeometry {
    let lcdH = min(h * 0.72, w * 0.44 * 0.9)
    let lcdW = lcdH / 0.9
    let lcd = CGRect(x: w / 2 - lcdW / 2, y: h * 0.08, width: lcdW, height: lcdH)
    let sideW = lcd.minX - lcdW * 0.1
    let ds = min(sideW * 0.74, h * 0.5)
    let dpad = rectAround(CGPoint(x: sideW / 2, y: h * 0.56), ds / 2)
    let prev = CGRect(x: dpad.minX, y: dpad.minY, width: dpad.width / 2, height: dpad.height)
    let next = CGRect(x: dpad.midX, y: dpad.minY, width: dpad.width / 2, height: dpad.height)
    let r = min(sideW * 0.25, h * 0.16)
    let a = rectAround(CGPoint(x: w - sideW / 2, y: h * 0.54), r)
    return WidgetGeometry(screen: lcd, buttons: [prev, a, next])
}

func drawHandheldWidget(
    _ s: DrawScope, _ f: WidgetFrame,
    body: RDColor, bezel: RDColor, buttonColor: RDColor, dpadColor: RDColor, ink: RDColor,
    lcd: (DrawScope) -> Void
) {
    let size = s.size
    let shell = rrect(CGRect(origin: .zero, size: size), size.height * 0.16)
    s.plastic(shell, base: body, light: 0.16, grain: 0.45, gloss: 0.14)
    let l = f.geo.screen
    let bz = CGRect(x: l.minX - l.width * 0.1, y: 0, width: l.width * 1.2, height: l.maxY + size.height * 0.08)
    let bzShape = rrect(bz, 0, 0, size.height * 0.1, size.height * 0.1)
    s.drawPath(bzShape, brush: .verticalGradient([bezel.lighten(0.1), bezel.darken(0.2)], startY: bz.minY, endY: bz.maxY))
    s.recess(rrect(l.inflate(2), 3), fill: .black, depth: 4)
    s.translate(l.minX, l.minY) {
        s.clipRect(0, 0, l.width, l.height) { s.drawIntoLcd(l.size) { lcd(s) } }
    }
    s.glassGlare(bzShape, strength: 0.6)
    let ledC = CGPoint(x: (bz.minX + l.minX) / 2, y: l.minY + l.height * 0.3)
    s.drawCircle(f.np.isPlaying ? RDColor(0xFFFF3B30) : RDColor(0xFF4A1512), radius: size.height * 0.018, center: ledC)
    if f.np.isPlaying { s.glow(ledC, size.height * 0.06, RDColor(0xFFFF3B30)) }
    let prev = f.geo.buttons[0]
    s.dpad(CGRect(x: prev.minX, y: prev.minY, width: prev.width * 2, height: prev.height), color: dpadColor, pressedArm: -1)
    let a = f.geo.buttons[1]
    s.domeButton(a.center, radius: a.width / 2 / 1.16, color: buttonColor, pressed: false, gloss: 0.4)
    s.text("PLAY", a.midX, a.maxY + size.height * 0.07, size.height * 0.055, ink, Faces.sansBold, .center, spacing: 0.1)
    let pillW = l.width * 0.2
    s.rubberPill(CGRect(x: size.width / 2 - pillW / 2, y: bz.maxY + size.height * 0.035, width: pillW, height: pillW * 0.3), color: RDColor(0xFF6E6B66), pressed: false)
}
