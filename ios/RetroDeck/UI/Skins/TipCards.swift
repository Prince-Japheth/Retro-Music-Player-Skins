import SwiftUI

struct TipLook {
    let title: String
    let button: String
    let accent: RDColor
    let pad: CGFloat
    let buttonH: CGFloat
}

enum TipLooks {
    static let PocketColor = TipLook(title: "HOW TO PLAY!", button: "OK", accent: RDColor(0xFF2A58C8), pad: 0.1, buttonH: 0.2)
    static let PocketBoy = TipLook(title: "HOW TO PLAY", button: "A", accent: RDColor(0xFF306230), pad: 0.1, buttonH: 0.24)
    static let ClickPod = TipLook(title: "Tips", button: "OK", accent: RDColor(0xFF2E7BD6), pad: 0.1, buttonH: 0.26)
    static let WalkTape = TipLook(title: "How to play this tape", button: "▶  PLAY", accent: RDColor(0xFFE8542F), pad: 0.11, buttonH: 0.18)
    static let PocketPet = TipLook(title: "HI FRIEND!", button: "OK", accent: RDColor(0xFF6B2F8A), pad: 0.12, buttonH: 0.24)
    static let SpinDisc = TipLook(title: "READ ME", button: "▶", accent: RDColor(0xFF6B4300), pad: 0.1, buttonH: 0.26)
    static let StreetBox = TipLook(title: "LISTEN UP!", button: "PLAY", accent: RDColor(0xFFFFB13B), pad: 0.1, buttonH: 0.2)
    static let AnalogWood = TipLook(title: "Operating Instructions", button: "POWER", accent: RDColor(0xFFFF6A2B), pad: 0.13, buttonH: 0.16)
    static let DailySpin = TipLook(title: "A READER'S GUIDE", button: "READ ON", accent: RDColor(0xFFB3261E), pad: 0.08, buttonH: 0.15)
}

