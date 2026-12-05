import Combine
import SwiftUI
import UIKit

/// Which skin (and colorway per skin) is selected.
@MainActor
final class SkinPrefs: ObservableObject {
    static let shared = SkinPrefs()
    static let defaultSkin = "console"

    private let keySkin = "skin"
    private let variantPrefix = "variant_"
    private let customPrefix = "custom_"
    private let keyFlags = "flags"

    @Published private(set) var skinId: String = SkinPrefs.defaultSkin
    @Published private(set) var variants: [String: Int] = [:]
    @Published private(set) var customColors: [String: Int32] = [:]
    /// Small on/off settings: "raw_<skin>" (plain cover art), "tips_<skin>" (tips seen), "ds_story" (newspaper shows its story instead of the lyrics, which are the default).
    @Published private(set) var flags: Set<String> = []

    private init() {
        let ud = UserDefaults.standard
        skinId = ud.string(forKey: keySkin) ?? Self.defaultSkin
        let dict = ud.dictionaryRepresentation()
        var vMap: [String: Int] = [:]
        var cMap: [String: Int32] = [:]
        for (k, val) in dict {
            if k.hasPrefix(variantPrefix), let num = val as? Int {
                vMap[String(k.dropFirst(variantPrefix.count))] = num
            } else if k.hasPrefix(customPrefix), let num = val as? Int {
                cMap[String(k.dropFirst(customPrefix.count))] = Int32(truncatingIfNeeded: num)
            }
        }
        variants = vMap
        customColors = cMap
        flags = Set(ud.stringArray(forKey: keyFlags) ?? [])
    }

    func variantOf(_ id: String) -> Int {
        variants[id] ?? 0
    }

    func flag(_ key: String) -> Bool {
        flags.contains(key)
    }

    func setFlag(_ key: String, _ on: Bool) {
        if on { flags.insert(key) } else { flags.remove(key) }
        UserDefaults.standard.set(Array(flags), forKey: keyFlags)
    }

    func toggleFlag(_ key: String) {
        setFlag(key, !flag(key))
    }

    func select(_ id: String) {
        skinId = id
        UserDefaults.standard.set(id, forKey: keySkin)
    }

    /// Saves a custom color for `id` and switches that skin to it.
    func setCustomColor(_ id: String, argb: Int32) {
        customColors[id] = argb
        UserDefaults.standard.set(Int(argb), forKey: customPrefix + id)
        selectVariant(id, VARIANT_CUSTOM)
    }

    func selectVariant(_ id: String, _ variant: Int) {
        variants[id] = variant
        UserDefaults.standard.set(variant, forKey: variantPrefix + id)
    }
}

@main
struct RetroDeckApp: App {
    @StateObject private var player = PlayerRepository.shared
    @StateObject private var prefs = SkinPrefs.shared
    @StateObject private var battery = BatteryMonitor.shared
    @StateObject private var spotify = SpotifyRemote.shared
    @Environment(\.scenePhase) private var scenePhase

    @State private var audioGranted = AudioAnalyzer.shared.hasPermission()
    @State private var widgetHelp = false
    private var audioStopWork: DispatchWorkItem? = nil

    init() {
        applyLaunchArguments()
    }

    var body: some Scene {
        WindowGroup {
            PlayerScreen(
                np: player.state,
                skinId: prefs.skinId,
                variants: prefs.variants,
                customs: prefs.customColors,
                accessGranted: player.accessGranted,
                audioGranted: audioGranted,
                onGrantAccess: { player.requestAccess() },
                onRequestAudio: { requestAudioPermission() },
                onAddWidget: { widgetHelp = true }
            )
            // iOS doesn't let apps place widgets themselves, so the chip explains where to find it
            .alert("Spotify", isPresented: Binding(get: { spotify.problem != nil }, set: { if !$0 { spotify.problem = nil } })) {
                Button("OK", role: .cancel) {}
            } message: {
                Text(spotify.problem ?? "")
            }
            .alert("Add the RetroDeck widget", isPresented: $widgetHelp) {
                Button("OK", role: .cancel) {}
            } message: {
                Text("Touch and hold an empty spot on your Home Screen, tap Edit, then Add Widget. Search for RetroDeck and add the wide widget. It always shows the device you picked here.")
            }
            .preferredColorScheme(.dark)
            .statusBarHidden(true)
            .persistentSystemOverlays(.hidden)
            .onAppear {
                UIApplication.shared.isIdleTimerDisabled = true
                battery.start()
                player.refreshAccess()
                audioGranted = AudioAnalyzer.shared.hasPermission()
                syncAudioAnalyzer(playing: player.state.isPlaying)
                syncLyricsIfNeeded()
                WidgetSync.shared.start()
                SpotifyRemote.shared.reconnect()
            }
            // Spotify sends the user back here after they approve RetroDeck
            .onOpenURL { url in _ = SpotifyRemote.shared.handle(url: url) }
            .onChange(of: scenePhase) { _, phase in
                if phase == .background { SpotifyRemote.shared.suspend() }
                if phase == .active {
                    SpotifyRemote.shared.reconnect()
                    UIApplication.shared.isIdleTimerDisabled = true
                    player.refreshAccess()
                    audioGranted = AudioAnalyzer.shared.hasPermission()
                    syncAudioAnalyzer(playing: player.state.isPlaying)
                }
            }
            .onChange(of: player.state.isPlaying) { _, playing in
                syncAudioAnalyzer(playing: playing)
            }
            .onChange(of: prefs.skinId) { _, _ in
                syncLyricsIfNeeded()
            }
            .onChange(of: player.state.title) { _, _ in
                syncLyricsIfNeeded()
            }
            .onChange(of: player.state.artist) { _, _ in
                syncLyricsIfNeeded()
            }
        }
    }

    private func requestAudioPermission() {
        AVAudioApplication.requestRecordPermission { granted in
            Task { @MainActor in
                audioGranted = granted || AudioAnalyzer.shared.hasPermission()
                if audioGranted && player.state.isPlaying {
                    AudioAnalyzer.shared.start()
                }
            }
        }
    }

    private func syncAudioAnalyzer(playing: Bool) {
        if playing {
            AudioAnalyzer.shared.start()
        } else {
            DispatchQueue.main.asyncAfter(deadline: .now() + 1.5) {
                if !PlayerRepository.shared.state.isPlaying {
                    AudioAnalyzer.shared.stop()
                }
            }
        }
    }

    private func syncLyricsIfNeeded() {
        let s = player.state
        if prefs.skinId == "dailyspin" && s.hasTrack {
            Task {
                await LyricsRepository.shared.load(
                    title: s.title,
                    artist: s.artist,
                    album: s.album,
                    durationMs: s.durationMs
                )
            }
        }
    }

    private func applyLaunchArguments() {
        let args = ProcessInfo.processInfo.arguments
        if let idx = args.firstIndex(of: "-skin"), idx + 1 < args.count {
            SkinPrefs.shared.select(args[idx + 1])
        }
        if let idx = args.firstIndex(of: "-variant"), idx + 1 < args.count, let v = Int(args[idx + 1]) {
            SkinPrefs.shared.selectVariant(SkinPrefs.shared.skinId, v)
        }
        if let idx = args.firstIndex(of: "-tips"), idx + 1 < args.count {
            let show = (args[idx + 1] as NSString).boolValue
            SkinPrefs.shared.setFlag("tips_" + SkinPrefs.shared.skinId, !show)
        }
        if args.contains("-demoTrack") {
            SkinPrefs.shared.setFlag("granted_media_access", true)
            SkinPrefs.shared.setFlag("asked_audio", true)
            AudioAnalyzer.shared.setDemoBypass(true)
            PlayerRepository.shared.refreshAccess()
            PlayerRepository.shared.activateDemoTrack(playing: true)
        }
    }
}

import AVFoundation

