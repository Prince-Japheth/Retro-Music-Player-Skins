import SwiftUI
import UIKit

struct PlayerScreen: View {
    let np: NowPlaying
    let skinId: String
    let variants: [String: Int]
    let customs: [String: Int32]
    let accessGranted: Bool
    let audioGranted: Bool
    let onGrantAccess: () -> Void
    let onRequestAudio: () -> Void
    let onAddWidget: (() -> Void)?

    @ObservedObject private var prefs = SkinPrefs.shared
    @State private var pickerOpen = false
    @State private var menuAnchor: CGRect? = nil
    @State private var artAnchor: CGRect? = nil
    @State private var showShareSheet = false

    private var skin: Skin { SkinCatalog.byId(skinId) }

    @MainActor
    private var actions: PlayerActionsBridge {
        PlayerActionsBridge(openMenuHandler: { pickerOpen = true })
    }

    var body: some View {
        ZStack {
            Color.black.ignoresSafeArea()

            // Full-bleed skin host with 350ms crossfade between skins
            GeometryReader { geo in
                let isLandscape = geo.size.width > geo.size.height
                let form: Form = isLandscape ? .landscape : .portrait
                let v = variants[skin.id] ?? 0
                let env = SkinEnv(
                    np: np,
                    actions: actions,
                    form: form,
                    variant: v,
                    custom: resolveBodyColor(variant: v, customArgb: customs[skin.id], art: np.art),
                    rawArt: prefs.flag("raw_\(skin.id)"),
                    onMenuAnchor: { rect in menuAnchor = rect },
                    onArtAnchor: { rect in if rect != artAnchor { artAnchor = rect } }
                )
                skin.device(env)
                    .id(skin.id)
                    .transition(.opacity)
            }
            .ignoresSafeArea()
            .animation(.easeInOut(duration: 0.35), value: skin.id)

            // First-run flow: notification/media access -> visualizer permission -> this skin's tips.
            if !pickerOpen {
                if !accessGranted && !np.hasTrack {
                    OnboardingView(onGrant: onGrantAccess)
                } else if !audioGranted && !prefs.flag("asked_audio") {
                    AudioPromptView(
                        onAllow: {
                            prefs.setFlag("asked_audio", true)
                            onRequestAudio()
                        },
                        onSkip: {
                            prefs.setFlag("asked_audio", true)
                        }
                    )
                } else if !prefs.flag("tips_\(skin.id)") {
                    let steps = buildCoachSteps()
                    if !steps.isEmpty {
                        CoachMarksView(skinKey: skin.id, steps: steps) {
                            prefs.setFlag("tips_\(skin.id)", true)
                        }
                    }
                }
            }

            if pickerOpen {
                SkinPickerView(
                    current: skinId,
                    variants: variants,
                    customs: customs,
                    art: np.art,
                    accessGranted: accessGranted,
                    onPick: { id in
                        prefs.select(id)
                        pickerOpen = false
                    },
                    onVariant: { id, v in
                        prefs.select(id)
                        prefs.selectVariant(id, v)
                        pickerOpen = false
                    },
                    onCustom: { id, argb in
                        prefs.select(id)
                        prefs.setCustomColor(id, argb: argb)
                        pickerOpen = false
                    },
                    onDismiss: { pickerOpen = false },
                    onAddWidget: onAddWidget,
                    onGrantAccess: onGrantAccess,
                    onShowTips: {
                        prefs.setFlag("tips_\(skinId)", false)
                        pickerOpen = false
                    },
                    onShare: { showShareSheet = true }
                )
                .transition(.opacity.combined(with: .move(edge: .bottom)))
            }
        }
        .animation(.easeInOut(duration: 0.25), value: pickerOpen)
        .sheet(isPresented: $showShareSheet) {
            ShareSheet(items: [
                "Turn your phone into a retro music player — click wheels, cassettes, Game-style handhelds and more, for whatever you're playing. RetroDeck!"
            ])
        }
    }

    private func buildCoachSteps() -> [(CGRect, String)] {
        var out: [(CGRect, String)] = []
        if let menuAnchor {
            out.append((menuAnchor, "Themes, colors & your home-screen widget live here."))
        }
        if let artAnchor, np.art != nil {
            out.append((artAnchor, "Tap the cover to switch between this look and the original art."))
        }
        return out
    }
}

@MainActor
private final class PlayerActionsBridge: PlayerActions {
    let openMenuHandler: () -> Void
    init(openMenuHandler: @escaping () -> Void) { self.openMenuHandler = openMenuHandler }
    func playPause() { PlayerRepository.shared.playPause() }
    func next() { PlayerRepository.shared.next() }
    func previous() { PlayerRepository.shared.previous() }
    func stop() { PlayerRepository.shared.pause() }
    func seekBy(_ deltaMs: Int64) { PlayerRepository.shared.seekBy(deltaMs) }
    func seekTo(_ positionMs: Int64) { PlayerRepository.shared.seekTo(positionMs) }
    func volumeUp() { PlayerRepository.shared.volumeUp() }
    func volumeDown() { PlayerRepository.shared.volumeDown() }
    func openMenu() { openMenuHandler() }
    func toggleShuffle() { PlayerRepository.shared.toggleShuffle() }
    func cycleRepeat() { PlayerRepository.shared.cycleRepeat() }
    func toggleRawArt() { SkinPrefs.shared.toggleFlag("raw_" + SkinPrefs.shared.skinId) }
    func nextVariant() {
        let s = SkinCatalog.byId(SkinPrefs.shared.skinId)
        let cur = SkinPrefs.shared.variantOf(s.id)
        if s.variants.count > 1 {
            SkinPrefs.shared.selectVariant(s.id, cur < 0 ? 0 : (cur + 1) % s.variants.count)
        }
    }
}

// MARK: - Overlay Components (matching PlayerScreen.kt)

private struct ChipView: View {
    let text: String
    var highlight: Bool = false
    let onClick: () -> Void

    var body: some View {
        Button(action: onClick) {
            Txt(text, color: .white, size: 13, weight: .semibold)
                .padding(.horizontal, 14)
                .padding(.vertical, 8)
                .background(highlight ? Color(red: 1.0, green: 0x5A / 255.0, blue: 0x36 / 255.0) : Color.white.opacity(0.1))
                .clipShape(Capsule())
        }
        .buttonStyle(.plain)
    }
}

private struct ModalCard<Content: View>: View {
    @ViewBuilder let content: () -> Content

    var body: some View {
        ZStack {
            Color.black.opacity(0.72)
                .ignoresSafeArea()
                .onTapGesture {}
            VStack(spacing: 0) {
                content()
            }
            .frame(maxWidth: 420)
            .padding(24)
            .background(Color(red: 0x1C / 255.0, green: 0x1D / 255.0, blue: 0x22 / 255.0))
            .clipShape(RoundedRectangle(cornerRadius: 24))
            .padding(24)
        }
    }
}

private struct PrimaryButtonView: View {
    let text: String
    let onClick: () -> Void

    var body: some View {
        Button(action: onClick) {
            Txt(text, color: .white, size: 16, weight: .bold)
                .frame(maxWidth: .infinity)
                .padding(.vertical, 14)
                .background(Color(red: 1.0, green: 0x5A / 255.0, blue: 0x36 / 255.0))
                .clipShape(RoundedRectangle(cornerRadius: 14))
        }
        .buttonStyle(.plain)
    }
}

private struct SecondaryButtonView: View {
    let text: String
    let onClick: () -> Void

    var body: some View {
        Button(action: onClick) {
            Txt(text, color: .white, size: 15, weight: .regular)
                .frame(maxWidth: .infinity)
                .padding(.vertical, 14)
                .overlay(
                    RoundedRectangle(cornerRadius: 14)
                        .stroke(Color(red: 0x3A / 255.0, green: 0x3C / 255.0, blue: 0x44 / 255.0), lineWidth: 1)
                )
        }
        .buttonStyle(.plain)
    }
}

private let bodyTextColor = Color(red: 0xCF / 255.0, green: 0xD2 / 255.0, blue: 0xDA / 255.0)
private let smallTextColor = Color(red: 0x8E / 255.0, green: 0x93 / 255.0, blue: 0xA0 / 255.0)

private struct OnboardingView: View {
    let onGrant: () -> Void

    var body: some View {
        ModalCard {
            Txt("RetroDeck", color: .white, size: 28, weight: .black)
            Spacer().frame(height: 10)
            Txt(
                "Play music in Spotify and your phone becomes a retro device you can actually press, spin and scrub.",
                color: bodyTextColor, size: 15, alignment: .center, lineHeight: 21, maxLines: 6
            )
            Spacer().frame(height: 10)
            Txt(
                "Connect Spotify once: it opens Spotify so you can approve RetroDeck, then brings you right back. Apple Music works too.",
                color: smallTextColor, size: 13, alignment: .center, lineHeight: 18, maxLines: 6
            )
            Spacer().frame(height: 20)
            PrimaryButtonView(text: "Connect Spotify", onClick: { SpotifyRemote.shared.link() })
            Spacer().frame(height: 10)
            SecondaryButtonView(text: "Use Apple Music", onClick: onGrant)
        }
    }
}

private struct AudioPromptView: View {
    let onAllow: () -> Void
    let onSkip: () -> Void

    var body: some View {
        ModalCard {
            Txt("Make it move to your music", color: .white, size: 22, weight: .black, alignment: .center, maxLines: 2)
            Spacer().frame(height: 10)
            Txt(
                "EQ bars, VU needles, boombox woofers and the pocket pet's dance all react to the real sound — not random wiggles.",
                color: bodyTextColor, size: 15, alignment: .center, lineHeight: 21, maxLines: 6
            )
            Spacer().frame(height: 10)
            Txt(
                "Android calls this a microphone/audio permission. RetroDeck only reads the level of what your phone is playing; nothing is recorded, saved or sent.",
                color: smallTextColor, size: 13, alignment: .center, lineHeight: 18, maxLines: 6
            )
            Spacer().frame(height: 20)
            PrimaryButtonView(text: "Allow", onClick: onAllow)
            Spacer().frame(height: 10)
            SecondaryButtonView(text: "Not now", onClick: onSkip)
        }
    }
}

// MARK: - CoachMarks

private struct CoachMarksView: View {
    let skinKey: String
    let steps: [(CGRect, String)]
    let onDone: () -> Void

    @State private var index = 0
    @State private var pulse: CGFloat = 0

    var body: some View {
        let step = min(index, steps.count - 1)
        let (target, msg) = steps[step]
        let isLast = step == steps.count - 1
        let ring = Color(red: 1.0, green: 0xB1 / 255.0, blue: 0x3B / 255.0)
        let s = rdDisplayScale

        GeometryReader { geo in
            ZStack(alignment: .topLeading) {
                Canvas { ctx, _ in
                    let centerPt = CGPoint(x: target.midX / s, y: target.midY / s)
                    let baseR = (max(target.width, target.height) * 0.6 + 10) / s
                    ctx.stroke(Path(ellipseIn: CGRect(x: centerPt.x - baseR, y: centerPt.y - baseR, width: baseR * 2, height: baseR * 2)),
                               with: .color(ring), lineWidth: 4 / s)
                    let pr = baseR + pulse * (30 / s)
                    ctx.stroke(Path(ellipseIn: CGRect(x: centerPt.x - pr, y: centerPt.y - pr, width: pr * 2, height: pr * 2)),
                               with: .color(ring.opacity(Double(1 - pulse))), lineWidth: 3 / s)
                }
                .allowsHitTesting(false)

                let bubbleW = min(geo.size.width - 32, 280)
                let estH: CGFloat = 86
                let rPt = (max(target.width, target.height) * 0.6 + 22) / s
                let cx = target.midX / s
                let cy = target.midY / s
                let below = cy + rPt + estH < geo.size.height - 16
                let x = min(max(16, cx - bubbleW / 2), geo.size.width - bubbleW - 16)
                let y = below ? cy + rPt + 8 : max(16, cy - rPt - estH - 8)

                VStack(alignment: .leading, spacing: 6) {
                    Txt(msg, color: .white, size: 14, lineHeight: 19, maxLines: 3)
                    HStack {
                        if steps.count > 1 {
                            Txt("\(step + 1) / \(steps.count)", color: smallTextColor, size: 12)
                        }
                        Spacer()
                        Txt(isLast ? "Got it" : "Next", color: ring, size: 14, weight: .bold)
                    }
                }
                .padding(.horizontal, 14)
                .padding(.vertical, 12)
                .frame(width: bubbleW)
                .background(Color(red: 0x1C / 255.0, green: 0x1D / 255.0, blue: 0x22 / 255.0).opacity(0.94))
                .clipShape(RoundedRectangle(cornerRadius: 16))
                .overlay(RoundedRectangle(cornerRadius: 16).stroke(ring.opacity(0.6), lineWidth: 1))
                .offset(x: x, y: y)
                .onTapGesture { advance() }
            }
        }
        .ignoresSafeArea()
        .onAppear {
            withAnimation(.linear(duration: 1.2).repeatForever(autoreverses: false)) {
                pulse = 1
            }
        }
        .task(id: "\(skinKey)_\(step)") {
            try? await Task.sleep(nanoseconds: 7_000_000_000)
            if !Task.isCancelled { advance() }
        }
    }

    private func advance() {
        if index >= steps.count - 1 {
            onDone()
        } else {
            index += 1
        }
    }
}

// MARK: - SkinPicker

private let rainbowColors: [Color] = [.red, .yellow, .green, .cyan, .blue, .purple, .red]
private let accentOrange = Color(red: 1.0, green: 0x5A / 255.0, blue: 0x36 / 255.0)

private struct SkinPickerView: View {
    let current: String
    let variants: [String: Int]
    let customs: [String: Int32]
    let art: UIImage?
    let accessGranted: Bool
    let onPick: (String) -> Void
    let onVariant: (String, Int) -> Void
    let onCustom: (String, Int32) -> Void
    let onDismiss: () -> Void
    let onAddWidget: (() -> Void)?
    let onGrantAccess: () -> Void
    let onShowTips: () -> Void
    let onShare: () -> Void

    @ObservedObject private var prefs = SkinPrefs.shared
    @ObservedObject private var spotify = SpotifyRemote.shared
    @State private var editing: String? = nil

    var body: some View {
        ZStack(alignment: .bottom) {
            Color.black.opacity(0.78)
                .ignoresSafeArea()
                .onTapGesture(perform: onDismiss)

            VStack(alignment: .leading, spacing: 0) {
                Txt("Choose your device", color: .white, size: 20, weight: .black)

                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 8) {
                        // Spotify needs a one-time approval in the Spotify app; after that it reconnects by itself
                        if !spotify.connected { ChipView(text: spotify.linked ? "Reconnect Spotify" : "Connect Spotify", highlight: !accessGranted, onClick: { spotify.link() }) }
                        if !accessGranted { ChipView(text: "Apple Music", onClick: onGrantAccess) }
                        if let onAddWidget { ChipView(text: "+ Home widget", onClick: onAddWidget) }
                        ChipView(text: "? Tips", onClick: onShowTips)
                        ChipView(text: "Share", onClick: onShare)
                    }
                    .padding(.top, 8)
                    .padding(.bottom, 12)
                }

                ScrollViewReader { proxy in
                    ScrollView(showsIndicators: false) {
                        EqualHeightGrid(minCell: 160, spacing: 10) {
                            ForEach(SkinCatalog.all) { s in
                                SkinCard(
                                    skin: s,
                                    selected: s.id == current,
                                    variantIndex: variants[s.id] ?? 0,
                                    customArgb: customs[s.id],
                                    art: art,
                                    saFull: prefs.flag("sa_full"),
                                    onPick: { onPick(s.id) },
                                    onVariant: { i in onVariant(s.id, i) },
                                    onEditCustom: { editing = s.id },
                                    onToggleSaFull: { isClassic in prefs.setFlag("sa_full", !isClassic) }
                                )
                                .id(s.id)
                            }
                        }
                    }
                    .frame(maxHeight: 560)
                    .onAppear {
                        DispatchQueue.main.async {
                            proxy.scrollTo(current, anchor: .center)
                        }
                    }
                }

                Txt(
                    "A = colors from the album art · rainbow = your own color",
                    color: Color(red: 0x6E / 255.0, green: 0x73 / 255.0, blue: 0x80 / 255.0),
                    size: 11
                )
                .padding(.top, 10)
            }
            .frame(maxWidth: 760)
            .padding(16)
            .background(Color(red: 0x16 / 255.0, green: 0x17 / 255.0, blue: 0x1B / 255.0))
            .clipShape(RoundedRectangle(cornerRadius: 24))
            .padding(12)
            .onTapGesture {}

            if let editId = editing {
                let initial = customs[editId].map { RDColor(argbInt32: $0) } ?? SkinCatalog.byId(editId).variants.first!.swatch
                ColorPickerDialogView(
                    initial: initial,
                    onDismiss: { editing = nil },
                    onApply: { c in
                        editing = nil
                        onCustom(editId, c.toArgb())
                    }
                )
            }
        }
    }
}

private struct SkinCard: View {
    let skin: Skin
    let selected: Bool
    let variantIndex: Int
    let customArgb: Int32?
    let art: UIImage?
    let saFull: Bool
    let onPick: () -> Void
    let onVariant: (Int) -> Void
    let onEditCustom: () -> Void
    let onToggleSaFull: (Bool) -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 2) {
            Txt(skin.name, color: .white, size: 15, weight: .bold)
            Txt("\(skin.inspiredBy) · \(skin.era)", color: smallTextColor, size: 11, maxLines: 2)

            FlowLayout(spacing: 6) {
                ForEach(Array(skin.variants.enumerated()), id: \.offset) { i, variant in
                    Circle()
                        .fill(variant.swatch.swiftUI)
                        .frame(width: 24, height: 24)
                        .overlay(
                            Circle().stroke(i == variantIndex ? Color.white : Color.white.opacity(0.15), lineWidth: 2)
                        )
                        .onTapGesture { onVariant(i) }
                }

                // Dynamic: color follows the album art
                ZStack {
                    if let art {
                        Image(uiImage: art)
                            .resizable()
                            .scaledToFill()
                            .frame(width: 24, height: 24)
                            .clipShape(Circle())
                    } else {
                        Circle()
                            .fill(LinearGradient(colors: [accentOrange, Color(red: 0x6C / 255.0, green: 0x3C / 255.0, blue: 0xE0 / 255.0)], startPoint: .topLeading, endPoint: .bottomTrailing))
                            .frame(width: 24, height: 24)
                    }
                    Txt("A", color: .white, size: 11, weight: .black)
                }
                .overlay(
                    Circle().stroke(variantIndex == VARIANT_DYNAMIC ? Color.white : Color.white.opacity(0.15), lineWidth: 2)
                )
                .onTapGesture { onVariant(VARIANT_DYNAMIC) }

                // Custom color: rainbow ring
                let customColor = customArgb.map { RDColor(argbInt32: $0).swiftUI }
                ZStack {
                    Circle()
                        .fill(AngularGradient(colors: rainbowColors, center: .center))
                        .frame(width: 24, height: 24)
                        .overlay(
                            Circle().stroke(variantIndex == VARIANT_CUSTOM ? Color.white : Color.clear, lineWidth: 2)
                        )
                    Circle()
                        .fill(customColor ?? Color(red: 0x22 / 255.0, green: 0x24 / 255.0, blue: 0x2A / 255.0))
                        .frame(width: 14, height: 14)
                    if customColor == nil {
                        Txt("+", color: .white, size: 11, weight: .black)
                    }
                }
                .onTapGesture(perform: onEditCustom)
            }
            .padding(.top, 10)

            if skin.id == "sidea" {
                let classic = !saFull
                HStack(spacing: 3) {
                    ForEach([(label: "Classic", isClassic: true), (label: "Full height", isClassic: false)], id: \.label) { item in
                        let on = classic == item.isClassic
                        Txt(item.label, color: on ? .white : smallTextColor, size: 11, weight: .bold)
                            .padding(.horizontal, 9)
                            .padding(.vertical, 5)
                            .background(on ? accentOrange : Color.clear)
                            .clipShape(RoundedRectangle(cornerRadius: 8))
                            .onTapGesture { onToggleSaFull(item.isClassic) }
                    }
                }
                .padding(3)
                .background(Color(red: 0x15 / 255.0, green: 0x16 / 255.0, blue: 0x1A / 255.0))
                .clipShape(RoundedRectangle(cornerRadius: 10))
                .padding(.top, 10)
            }

            Spacer(minLength: 0)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        .padding(12)
        .background(Color(red: 0x22 / 255.0, green: 0x24 / 255.0, blue: 0x2A / 255.0))
        .clipShape(RoundedRectangle(cornerRadius: 16))
        .overlay(
            RoundedRectangle(cornerRadius: 16)
                .stroke(selected ? accentOrange : Color.clear, lineWidth: 2)
        )
        .contentShape(Rectangle())
        .onTapGesture(perform: onPick)
    }
}

// MARK: - Custom Color Picker

private struct ColorPickerDialogView: View {
    let initial: RDColor
    let onDismiss: () -> Void
    let onApply: (RDColor) -> Void

    @State private var hue: CGFloat
    @State private var sat: CGFloat
    @State private var value: CGFloat

    private let presets: [UInt32] = [0xFFE53935, 0xFFFB8C00, 0xFFFDD835, 0xFF43A047, 0xFF00ACC1, 0xFF3949AB, 0xFF8E24AA, 0xFF212121, 0xFFF5F5F5]

    init(initial: RDColor, onDismiss: @escaping () -> Void, onApply: @escaping (RDColor) -> Void) {
        self.initial = initial
        self.onDismiss = onDismiss
        self.onApply = onApply
        let hsv = initial.toHSV()
        _hue = State(initialValue: hsv.h)
        _sat = State(initialValue: hsv.s)
        _value = State(initialValue: hsv.v)
    }

    var body: some View {
        let color = RDColor.hsv(hue, sat, value)
        ZStack {
            Color.black.opacity(0.6)
                .ignoresSafeArea()
                .onTapGesture(perform: onDismiss)

            VStack(alignment: .leading, spacing: 14) {
                HStack(spacing: 14) {
                    Circle()
                        .fill(color.swiftUI)
                        .frame(width: 52, height: 52)
                        .overlay(Circle().stroke(Color.white.opacity(0.3), lineWidth: 2))
                    VStack(alignment: .leading, spacing: 2) {
                        Txt("Custom color", color: .white, size: 18, weight: .black)
                        Txt(String(format: "#%06X", UInt32(bitPattern: color.toArgb()) & 0xFFFFFF), color: smallTextColor, size: 13)
                    }
                }

                GradientBar(
                    label: "Hue",
                    fraction: hue / 360.0,
                    gradient: LinearGradient(colors: rainbowColors, startPoint: .leading, endPoint: .trailing),
                    onChange: { hue = $0 * 360.0 }
                )
                GradientBar(
                    label: "Saturation",
                    fraction: sat,
                    gradient: LinearGradient(colors: [RDColor.hsv(hue, 0, value).swiftUI, RDColor.hsv(hue, 1, value).swiftUI], startPoint: .leading, endPoint: .trailing),
                    onChange: { sat = $0 }
                )
                GradientBar(
                    label: "Brightness",
                    fraction: value,
                    gradient: LinearGradient(colors: [.black, RDColor.hsv(hue, sat, 1).swiftUI], startPoint: .leading, endPoint: .trailing),
                    onChange: { value = $0 }
                )

                HStack(spacing: 8) {
                    ForEach(presets, id: \.self) { argb in
                        Circle()
                            .fill(RDColor(argb).swiftUI)
                            .frame(width: 26, height: 26)
                            .overlay(Circle().stroke(Color.white.opacity(0.25), lineWidth: 1))
                            .onTapGesture {
                                let hsv = RDColor(argb).toHSV()
                                hue = hsv.h; sat = hsv.s; value = hsv.v
                            }
                    }
                }

                HStack(spacing: 10) {
                    SecondaryButtonView(text: "Cancel", onClick: onDismiss)
                    PrimaryButtonView(text: "Use this color", onClick: { onApply(color) })
                }
            }
            .frame(maxWidth: 420)
            .padding(20)
            .background(Color(red: 0x1C / 255.0, green: 0x1D / 255.0, blue: 0x22 / 255.0))
            .clipShape(RoundedRectangle(cornerRadius: 24))
            .padding(24)
            .onTapGesture {}
        }
    }
}

private struct GradientBar: View {
    let label: String
    let fraction: CGFloat
    let gradient: LinearGradient
    let onChange: (CGFloat) -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 6) {
            Txt(label, color: bodyTextColor, size: 13)
            GeometryReader { geo in
                ZStack(alignment: .leading) {
                    RoundedRectangle(cornerRadius: 14)
                        .fill(gradient)
                    let h = geo.size.height
                    let x = min(max(h / 2, fraction * geo.size.width), geo.size.width - h / 2)
                    Circle()
                        .stroke(Color.white, lineWidth: 3)
                        .frame(width: h * 0.84, height: h * 0.84)
                        .position(x: x, y: h / 2)
                }
                .contentShape(Rectangle())
                .gesture(
                    DragGesture(minimumDistance: 0)
                        .onChanged { v in
                            onChange(min(max(0, v.location.x / max(1, geo.size.width)), 1))
                        }
                )
            }
            .frame(height: 28)
        }
    }
}

// MARK: - EqualHeightGrid & FlowLayout

private struct EqualHeightGrid: Layout {
    let minCell: CGFloat
    let spacing: CGFloat

    func sizeThatFits(proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) -> CGSize {
        let maxWidth = proposal.width ?? 360
        let cols = max(1, Int((maxWidth + spacing) / (minCell + spacing)))
        let cw = (maxWidth - spacing * CGFloat(cols - 1)) / CGFloat(cols)
        let rowH = subviews.map { $0.sizeThatFits(ProposedViewSize(width: cw, height: nil)).height }.max() ?? 0
        let rows = (subviews.count + cols - 1) / cols
        let totalH = CGFloat(rows) * rowH + CGFloat(max(0, rows - 1)) * spacing
        return CGSize(width: maxWidth, height: totalH)
    }

    func placeSubviews(in bounds: CGRect, proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) {
        let cols = max(1, Int((bounds.width + spacing) / (minCell + spacing)))
        let cw = (bounds.width - spacing * CGFloat(cols - 1)) / CGFloat(cols)
        let rowH = subviews.map { $0.sizeThatFits(ProposedViewSize(width: cw, height: nil)).height }.max() ?? 0
        for (i, sub) in subviews.enumerated() {
            let x = bounds.minX + CGFloat(i % cols) * (cw + spacing)
            let y = bounds.minY + CGFloat(i / cols) * (rowH + spacing)
            sub.place(at: CGPoint(x: x, y: y), proposal: ProposedViewSize(width: cw, height: rowH))
        }
    }
}

private struct FlowLayout: Layout {
    let spacing: CGFloat

    func sizeThatFits(proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) -> CGSize {
        let maxW = proposal.width ?? 200
        var x: CGFloat = 0
        var y: CGFloat = 0
        var lineH: CGFloat = 0
        for sub in subviews {
            let sz = sub.sizeThatFits(.unspecified)
            if x > 0 && x + sz.width > maxW {
                x = 0
                y += lineH + spacing
                lineH = 0
            }
            lineH = max(lineH, sz.height)
            x += sz.width + spacing
        }
        return CGSize(width: maxW, height: y + lineH)
    }

    func placeSubviews(in bounds: CGRect, proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) {
        var x = bounds.minX
        var y = bounds.minY
        var lineH: CGFloat = 0
        for sub in subviews {
            let sz = sub.sizeThatFits(.unspecified)
            if x > bounds.minX && x + sz.width > bounds.maxX {
                x = bounds.minX
                y += lineH + spacing
                lineH = 0
            }
            sub.place(at: CGPoint(x: x, y: y), proposal: ProposedViewSize(sz))
            lineH = max(lineH, sz.height)
            x += sz.width + spacing
        }
    }
}

private struct ShareSheet: UIViewControllerRepresentable {
    let items: [Any]
    func makeUIViewController(context: Context) -> UIActivityViewController {
        UIActivityViewController(activityItems: items, applicationActivities: nil)
    }
    func updateUIViewController(_ vc: UIActivityViewController, context: Context) {}
}

