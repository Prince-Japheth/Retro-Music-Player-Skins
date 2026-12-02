import SwiftUI
import UIKit

/// How the phone is held / folded. The whole phone face *is* the device in every form.
enum Form: Equatable {
    case portrait
    case landscape
    case tabletop(hingeTop: CGFloat, hingeBottom: CGFloat)
}

@MainActor
protocol PlayerActions: AnyObject {
    func playPause()
    func next()
    func previous()
    func stop()
    func seekBy(_ deltaMs: Int64)
    func seekTo(_ positionMs: Int64)
    func volumeUp()
    func volumeDown()
    func openMenu()
    func toggleShuffle()
    func cycleRepeat()
    /// Cycle the device's colorway (e.g. SELECT on the handhelds).
    func nextVariant()
    /// Flip between the device-styled cover and the original image.
    func toggleRawArt()
}

struct SkinEnv {
    let np: NowPlaying
    let actions: any PlayerActions
    let form: Form
    let variant: Int
    /// User-picked (or album-derived) body color, overriding the colorway; nil = use the colorway.
    var custom: RDColor? = nil
    /// Show album art plainly instead of in the device's own style (toggled by tapping the art).
    var rawArt: Bool = false
    /// Skins report where their "open the theme menu" control is, for first-visit tips.
    var onMenuAnchor: (CGRect) -> Void = { _ in }
    /// Skins report where their tappable album art is (first-visit tips spotlight it).
    var onArtAnchor: (CGRect?) -> Void = { _ in }
}

struct Variant: Equatable {
    let name: String
    let swatch: RDColor
}

/// Colorway index meaning "the user's custom color".
let VARIANT_CUSTOM = -1
/// Colorway index meaning "follow the album art".
let VARIANT_DYNAMIC = -2

/// Body color override for a skin: custom pick, color from the album art, or nil (use the colorway).
func resolveBodyColor(variant: Int, customArgb: Int32?, art: UIImage?) -> RDColor? {
    switch variant {
    case VARIANT_CUSTOM:
        return customArgb.map { RDColor(argbInt32: $0) }
    case VARIANT_DYNAMIC:
        return art.map { RDColor(ArtCache.shared.dynamicColor($0)) }
    default:
        return nil
    }
}

extension Array where Element == Variant {
    /// The device's main color: the user's custom pick if set, else the selected colorway.
    func pick(variant: Int, custom: RDColor?) -> RDColor {
        if let custom { return custom }
        let n = count
        let idx = ((variant % n) + n) % n
        return self[idx].swatch
    }
}

extension RDColor {
    /// Perceived brightness 0..1, to pick contrasting print colors for custom bodies.
    func brightness() -> CGFloat {
        0.299 * red + 0.587 * green + 0.114 * blue
    }
}

struct Skin: Identifiable {
    let id: String
    let name: String
    let inspiredBy: String
    let era: String
    let variants: [Variant]
    let device: (SkinEnv) -> AnyView
    var tips: [String] = []
    var tipLook: TipLook? = nil
}

enum SkinCatalog {
    static let all: [Skin] = [
        PocketColorSkin,
        PocketBoySkin,
        ClickPodSkin,
        WalkTapeSkin,
        SideASkin,
        PocketPetSkin,
        SpinDiscSkin,
        StreetBoxSkin,
        AnalogWoodSkin,
        DailySpinSkin,
    ]

    static func byId(_ id: String) -> Skin {
        all.first { $0.id == id } ?? all.first!
    }
}

