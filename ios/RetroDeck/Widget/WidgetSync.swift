import Combine
import SwiftUI
import UIKit
import WidgetKit

/// Runs the widget's button intents inside the app (the extension has its own no-op version).
enum WidgetActionHandler {
    @MainActor static func perform(_ action: WidgetAction) async {
        // RetroDeck drops its Spotify link in the background, so a widget tap reconnects first
        if SpotifyRemote.shared.linked { _ = await SpotifyRemote.shared.ensureConnected() }
        switch action {
        case .previous: PlayerRepository.shared.previous()
        case .playPause: PlayerRepository.shared.playPause()
        case .next: PlayerRepository.shared.next()
        }
        // iOS suspends the app again as soon as the intent returns, so redraw the widget before returning
        // (after a moment for the player to report its new state).
        try? await Task.sleep(nanoseconds: 450_000_000)
        WidgetSync.shared.render(force: true)
    }
}

/// Keeps the home-screen widget's picture in step with the app: whenever the track, play state, skin,
/// colors, battery or lyrics change, it redraws the current device's miniature into the App Group and
/// asks WidgetKit to reload. While music plays it also refreshes every few seconds (progress, lyric line).
@MainActor
final class WidgetSync {
    static let shared = WidgetSync()

    private var bag = Set<AnyCancellable>()
    private var pending: DispatchWorkItem?
    private var ticker: Timer?
    private var lastSignature = ""
    /// Whether a RetroDeck widget is on the home screen; nothing is drawn when there isn't one.
    private var widgetInstalled = true
    private var lastInstallCheck = Date.distantPast

    private init() {}

    func start() {
        guard bag.isEmpty else { return }
        let poke: (Any) -> Void = { [weak self] _ in self?.refreshSoon() }
        PlayerRepository.shared.$state.sink(receiveValue: poke).store(in: &bag)
        SkinPrefs.shared.objectWillChange.sink(receiveValue: poke).store(in: &bag)
        LyricsRepository.shared.$state.sink(receiveValue: poke).store(in: &bag)
        BatteryMonitor.shared.$state.sink(receiveValue: poke).store(in: &bag)
        ticker = Timer.scheduledTimer(withTimeInterval: 15, repeats: true) { _ in
            Task { @MainActor in
                if PlayerRepository.shared.state.isPlaying { WidgetSync.shared.render(force: true) }
            }
        }
        refreshSoon()
    }

    /// Coalesces bursts of changes into one redraw.
    func refreshSoon() {
        pending?.cancel()
        let work = DispatchWorkItem { [weak self] in self?.render(force: false) }
        pending = work
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.25, execute: work)
    }

    /// Asks WidgetKit (at most once a minute) whether our widget is placed anywhere.
    private func checkInstalled() {
        guard Date().timeIntervalSince(lastInstallCheck) > 60 else { return }
        lastInstallCheck = Date()
        WidgetCenter.shared.getCurrentConfigurations { result in
            let installed = (try? result.get())?.contains { $0.kind == WidgetStore.kind } ?? true
            Task { @MainActor in
                let wasInstalled = WidgetSync.shared.widgetInstalled
                WidgetSync.shared.widgetInstalled = installed
                if installed && !wasInstalled { WidgetSync.shared.render(force: true) }
            }
        }
    }

    func render(force: Bool) {
        checkInstalled()
        // drawing the widget is a full-resolution render on the main thread: skip it when nobody can see it
        guard widgetInstalled else { return }
        guard let imageURL = WidgetStore.imageURL, let layoutURL = WidgetStore.layoutURL else { return }
        let prefs = SkinPrefs.shared
        let skinId = prefs.skinId
        guard let painter = SkinWidgets.forSkin(skinId) else { return }
        let np = PlayerRepository.shared.state

        let pt = WidgetStore.readSize()
        let scale = max(2, UIScreen.main.scale)
        let w = (pt.width * scale).rounded()
        let h = (pt.height * scale).rounded()

        let variant = prefs.variantOf(skinId)
        let lyrics = LyricsRepository.shared.state
        // skip identical redraws (SkinPrefs fires for unrelated flags, the ticker fires while paused, ...)
        let signature = [skinId, "\(variant)", "\(prefs.customColors[skinId] ?? 0)", "\(prefs.flag("raw_" + skinId))", "\(prefs.flag("sa_full"))",
                         np.title, np.artist, "\(np.isPlaying)", "\(np.shuffle)", "\(np.repeatMode)", "\(np.trackSerial)", "\(np.art != nil)",
                         lyrics.key, "\(lyrics.status)", "\(BatteryMonitor.shared.state.percent)", "\(w)x\(h)"].joined(separator: "|")
        if !force && signature == lastSignature { return }
        lastSignature = signature

        let geo = painter.layout(w, h)
        var frame = WidgetFrame(np: np, variant: variant, geo: geo)
        frame.custom = resolveBodyColor(variant: variant, customArgb: prefs.customColors[skinId], art: np.art)
        frame.rawArt = prefs.flag("raw_" + skinId)
        frame.battery = BatteryMonitor.shared.state
        frame.lyrics = lyrics
        let f = frame

        let canvas = Canvas { ctx, size in
            painter.draw(DrawScope(ctx: ctx, size: size), f)
        }
        .frame(width: w, height: h)
        let renderer = ImageRenderer(content: canvas)
        renderer.scale = 1
        renderer.isOpaque = false
        guard let png = renderer.uiImage?.pngData() else { return }

        let layout = WidgetLayout(buttons: geo.buttons.map { r in
            [Double(r.minX / w), Double(r.minY / h), Double(r.width / w), Double(r.height / h)]
        })
        do {
            try png.write(to: imageURL, options: .atomic)
            try JSONEncoder().encode(layout).write(to: layoutURL, options: .atomic)
        } catch {
            return
        }
        WidgetCenter.shared.reloadTimelines(ofKind: WidgetStore.kind)
    }
}
