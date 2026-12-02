import CoreGraphics
import Foundation
import SwiftUI

/// Classic 5x7 dot-matrix font (ASCII 32..126), column-major, bit 0 = top row.
/// Used for every LCD so screens look like real segment/dot-matrix panels, not phone text.
enum PixelFont {
    private static let data: [Int] = [
        0x00, 0x00, 0x00, 0x00, 0x00, // space
        0x00, 0x00, 0x5F, 0x00, 0x00, // !
        0x00, 0x07, 0x00, 0x07, 0x00, // "
        0x14, 0x7F, 0x14, 0x7F, 0x14, // #
        0x24, 0x2A, 0x7F, 0x2A, 0x12, // $
        0x23, 0x13, 0x08, 0x64, 0x62, // %
        0x36, 0x49, 0x56, 0x20, 0x50, // &
        0x00, 0x05, 0x03, 0x00, 0x00, // '
        0x00, 0x1C, 0x22, 0x41, 0x00, // (
        0x00, 0x41, 0x22, 0x1C, 0x00, // )
        0x2A, 0x1C, 0x7F, 0x1C, 0x2A, // *
        0x08, 0x08, 0x3E, 0x08, 0x08, // +
        0x00, 0x50, 0x30, 0x00, 0x00, // ,
        0x08, 0x08, 0x08, 0x08, 0x08, // -
        0x00, 0x60, 0x60, 0x00, 0x00, // .
        0x20, 0x10, 0x08, 0x04, 0x02, // /
        0x3E, 0x51, 0x49, 0x45, 0x3E, // 0
        0x00, 0x42, 0x7F, 0x40, 0x00, // 1
        0x42, 0x61, 0x51, 0x49, 0x46, // 2
        0x21, 0x41, 0x45, 0x4B, 0x31, // 3
        0x18, 0x14, 0x12, 0x7F, 0x10, // 4
        0x27, 0x45, 0x45, 0x45, 0x39, // 5
        0x3C, 0x4A, 0x49, 0x49, 0x30, // 6
        0x01, 0x71, 0x09, 0x05, 0x03, // 7
        0x36, 0x49, 0x49, 0x49, 0x36, // 8
        0x06, 0x49, 0x49, 0x29, 0x1E, // 9
        0x00, 0x36, 0x36, 0x00, 0x00, // :
        0x00, 0x56, 0x36, 0x00, 0x00, // ;
        0x08, 0x14, 0x22, 0x41, 0x00, // <
        0x14, 0x14, 0x14, 0x14, 0x14, // =
        0x00, 0x41, 0x22, 0x14, 0x08, // >
        0x02, 0x01, 0x51, 0x09, 0x06, // ?
        0x32, 0x49, 0x79, 0x41, 0x3E, // @
        0x7E, 0x11, 0x11, 0x11, 0x7E, // A
        0x7F, 0x49, 0x49, 0x49, 0x36, // B
        0x3E, 0x41, 0x41, 0x41, 0x22, // C
        0x7F, 0x41, 0x41, 0x22, 0x1C, // D
        0x7F, 0x49, 0x49, 0x49, 0x41, // E
        0x7F, 0x09, 0x09, 0x09, 0x01, // F
        0x3E, 0x41, 0x49, 0x49, 0x7A, // G
        0x7F, 0x08, 0x08, 0x08, 0x7F, // H
        0x00, 0x41, 0x7F, 0x41, 0x00, // I
        0x20, 0x40, 0x41, 0x3F, 0x01, // J
        0x7F, 0x08, 0x14, 0x22, 0x41, // K
        0x7F, 0x40, 0x40, 0x40, 0x40, // L
        0x7F, 0x02, 0x0C, 0x02, 0x7F, // M
        0x7F, 0x04, 0x08, 0x10, 0x7F, // N
        0x3E, 0x41, 0x41, 0x41, 0x3E, // O
        0x7F, 0x09, 0x09, 0x09, 0x06, // P
        0x3E, 0x41, 0x51, 0x21, 0x5E, // Q
        0x7F, 0x09, 0x19, 0x29, 0x46, // R
        0x46, 0x49, 0x49, 0x49, 0x31, // S
        0x01, 0x01, 0x7F, 0x01, 0x01, // T
        0x3F, 0x40, 0x40, 0x40, 0x3F, // U
        0x1F, 0x20, 0x40, 0x20, 0x1F, // V
        0x3F, 0x40, 0x38, 0x40, 0x3F, // W
        0x63, 0x14, 0x08, 0x14, 0x63, // X
        0x07, 0x08, 0x70, 0x08, 0x07, // Y
        0x61, 0x51, 0x49, 0x45, 0x43, // Z
        0x00, 0x7F, 0x41, 0x41, 0x00, // [
        0x02, 0x04, 0x08, 0x10, 0x20, // \
        0x00, 0x41, 0x41, 0x7F, 0x00, // ]
        0x04, 0x02, 0x01, 0x02, 0x04, // ^
        0x40, 0x40, 0x40, 0x40, 0x40, // _
        0x00, 0x01, 0x02, 0x04, 0x00, // `
        0x20, 0x54, 0x54, 0x54, 0x78, // a
        0x7F, 0x48, 0x44, 0x44, 0x38, // b
        0x38, 0x44, 0x44, 0x44, 0x20, // c
        0x38, 0x44, 0x44, 0x48, 0x7F, // d
        0x38, 0x54, 0x54, 0x54, 0x18, // e
        0x08, 0x7E, 0x09, 0x01, 0x02, // f
        0x0C, 0x52, 0x52, 0x52, 0x3E, // g
        0x7F, 0x08, 0x04, 0x04, 0x78, // h
        0x00, 0x44, 0x7D, 0x40, 0x00, // i
        0x20, 0x40, 0x44, 0x3D, 0x00, // j
        0x7F, 0x10, 0x28, 0x44, 0x00, // k
        0x00, 0x41, 0x7F, 0x40, 0x00, // l
        0x7C, 0x04, 0x18, 0x04, 0x78, // m
        0x7C, 0x08, 0x04, 0x04, 0x78, // n
        0x38, 0x44, 0x44, 0x44, 0x38, // o
        0x7C, 0x14, 0x14, 0x14, 0x08, // p
        0x08, 0x14, 0x14, 0x18, 0x7C, // q
        0x7C, 0x08, 0x04, 0x04, 0x08, // r
        0x48, 0x54, 0x54, 0x54, 0x20, // s
        0x04, 0x3F, 0x44, 0x40, 0x20, // t
        0x3C, 0x40, 0x40, 0x20, 0x7C, // u
        0x1C, 0x20, 0x40, 0x20, 0x1C, // v
        0x3C, 0x40, 0x30, 0x40, 0x3C, // w
        0x44, 0x28, 0x10, 0x28, 0x44, // x
        0x0C, 0x50, 0x50, 0x50, 0x3C, // y
        0x44, 0x64, 0x54, 0x4C, 0x44, // z
        0x00, 0x08, 0x36, 0x41, 0x00, // {
        0x00, 0x00, 0x7F, 0x00, 0x00, // |
        0x00, 0x41, 0x36, 0x08, 0x00, // }
        0x08, 0x04, 0x08, 0x10, 0x08, // ~
    ]

    /// Strip accents and map unsupported characters so any song title renders.
    static func clean(_ s: String) -> String {
        let decomposed = s.decomposedStringWithCanonicalMapping
        var out = ""
        out.reserveCapacity(decomposed.count)
        for ch in decomposed {
            if let scalar = ch.unicodeScalars.first, scalar.properties.generalCategory == .nonspacingMark {
                continue
            }
            let code = ch.unicodeScalars.first?.value ?? 63
            if code >= 32 && code <= 126 && ch.unicodeScalars.count == 1 {
                out.append(ch)
            } else {
                switch ch {
                case "’", "‘": out.append("'")
                case "“", "”": out.append("\"")
                case "–", "—": out.append("-")
                case "…": out.append("...")
                case "·", "•": out.append("-")
                case "▶", "►": out.append(">")
                case "◀", "◄": out.append("<")
                default:
                    // Strip combining marks attached to base char
                    let baseScalars = ch.unicodeScalars.filter { $0.properties.generalCategory != .nonspacingMark }
                    if let first = baseScalars.first, first.value >= 32 && first.value <= 126 {
                        out.append(Character(first))
                    } else {
                        out.append("?")
                    }
                }
            }
        }
        return out
    }

    static func glyph(_ ch: Character) -> [Int] {
        let ascii = Int(ch.asciiValue ?? 63)
        let idx = (ascii >= 32 && ascii <= 126 ? ascii : 63) - 32
        return (0..<5).map { data[idx * 5 + $0] }
    }

    static func cells(_ s: String) -> Int {
        s.isEmpty ? 0 : s.count * 6 - 1
    }

    static func width(_ s: String, px: CGFloat) -> CGFloat {
        CGFloat(cells(s)) * px
    }

    static func drawPixelText(_ scope: DrawScope, _ s: String, origin: CGPoint, px: CGFloat, color: RDColor, ghost: RDColor? = nil, dot: CGFloat = 0.86) {
        let d = px * dot
        let shadow = color.copy(alpha: color.alpha * 0.18)
        var x = origin.x
        for ch in s {
            let ascii = Int(ch.asciiValue ?? 63)
            let idx = (ascii >= 32 && ascii <= 126 ? ascii : 63) - 32
            for col in 0..<5 {
                let bits = data[idx * 5 + col]
                for row in 0..<7 {
                    let on = ((bits >> row) & 1) == 1
                    let tl = CGPoint(x: x + CGFloat(col) * px, y: origin.y + CGFloat(row) * px)
                    if on {
                        scope.drawRect(shadow, topLeft: tl + CGPoint(x: px * 0.35, y: px * 0.45), size: CGSize(width: d, height: d))
                        scope.drawRect(color, topLeft: tl, size: CGSize(width: d, height: d))
                    } else if let ghost {
                        scope.drawRect(ghost, topLeft: tl, size: CGSize(width: d, height: d))
                    }
                }
            }
            x += px * 6
        }
    }
}

/// Seven-segment digits (0-9, '-', ':', ' ') with unlit "ghost" segments and a glow.
enum SevenSeg {
    private static let map: [Character: Int] = [
        "0": 0b1111110, "1": 0b0110000, "2": 0b1101101, "3": 0b1111001, "4": 0b0110011,
        "5": 0b1011011, "6": 0b1011111, "7": 0b1110000, "8": 0b1111111, "9": 0b1111011,
        "-": 0b0000001, " ": 0, "P": 0b1100111, "E": 0b1001111, "L": 0b0001110, "H": 0b0110111,
        "A": 0b1110111, "r": 0b0000101, "n": 0b0010101, "o": 0b0011101, "d": 0b0111101,
    ]

    static func drawSevenSeg(_ scope: DrawScope, _ s: String, origin: CGPoint, h: CGFloat, on: RDColor, off: RDColor, slant: CGFloat = 0.12) {
        let w = h * 0.55
        let t = h * 0.12
        var x = origin.x
        for ch in s {
            if ch == ":" || ch == "." {
                let r = t * 0.55
                if ch == ":" {
                    scope.drawCircle(on, radius: r, center: CGPoint(x: x + t, y: origin.y + h * 0.3))
                    scope.drawCircle(on, radius: r, center: CGPoint(x: x + t - slant * h * 0.4, y: origin.y + h * 0.72))
                } else {
                    scope.drawCircle(on, radius: r, center: CGPoint(x: x + t - slant * h, y: origin.y + h - r))
                }
                x += t * 2.4
                continue
            }
            let bits = map[ch] ?? 0
            for seg in 0..<7 {
                let lit = ((bits >> (6 - seg)) & 1) == 1
                scope.drawPath(segment(seg, x: x, y: origin.y, w: w, h: h, t: t, slant: slant), color: lit ? on : off)
            }
            x += w + t * 1.8
        }
    }

    static func width(_ s: String, h: CGFloat) -> CGFloat {
        let w = h * 0.55
        let t = h * 0.12
        var total: CGFloat = 0
        for ch in s {
            total += (ch == ":" || ch == ".") ? (t * 2.4) : (w + t * 1.8)
        }
        return total
    }

    private static func segment(_ i: Int, x: CGFloat, y: CGFloat, w: CGFloat, h: CGFloat, t: CGFloat, slant: CGFloat) -> Path {
        let half = h / 2
        func sk(_ px: CGFloat, _ py: CGFloat) -> CGPoint {
            CGPoint(x: px + (h - (py - y)) * slant, y: py)
        }
        func horiz(_ cy: CGFloat) -> Path {
            var p = Path()
            p.move(to: sk(x + t * 0.5, cy))
            p.addLine(to: sk(x + t, cy - t / 2))
            p.addLine(to: sk(x + w - t, cy - t / 2))
            p.addLine(to: sk(x + w - t * 0.5, cy))
            p.addLine(to: sk(x + w - t, cy + t / 2))
            p.addLine(to: sk(x + t, cy + t / 2))
            p.closeSubpath()
            return p
        }
        func vert(_ cx: CGFloat, _ y0: CGFloat, _ y1: CGFloat) -> Path {
            var p = Path()
            p.move(to: sk(cx, y0 + t * 0.5))
            p.addLine(to: sk(cx + t / 2, y0 + t))
            p.addLine(to: sk(cx + t / 2, y1 - t))
            p.addLine(to: sk(cx, y1 - t * 0.5))
            p.addLine(to: sk(cx - t / 2, y1 - t))
            p.addLine(to: sk(cx - t / 2, y0 + t))
            p.closeSubpath()
            return p
        }
        switch i {
        case 0: return horiz(y + t / 2)
        case 1: return vert(x + w - t / 2, y + t / 2, y + half)
        case 2: return vert(x + w - t / 2, y + half, y + h - t / 2)
        case 3: return horiz(y + h - t / 2)
        case 4: return vert(x + t / 2, y + half, y + h - t / 2)
        case 5: return vert(x + t / 2, y + t / 2, y + half)
        default: return horiz(y + half)
        }
    }
}

