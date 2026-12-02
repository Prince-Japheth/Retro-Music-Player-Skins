import Combine
import MediaPlayer
import UIKit

/// Single source of truth for "what's playing" across the app UI.
/// Uses MPMusicPlayerController.systemMusicPlayer when authorized and falls back cleanly in Simulator
/// when no system media session is active and the user hits Play/Next/Prev.
@MainActor
final class PlayerRepository: ObservableObject {
    static let shared = PlayerRepository()

    @Published private(set) var state = NowPlaying.empty
    @Published private(set) var accessGranted: Bool = false

    private let systemPlayer = MPMusicPlayerController.systemMusicPlayer
    private var observers: [NSObjectProtocol] = []
    private var serial = 0
    private var lastTrackKey: String?
    private var volumeLevel: Float = 0.65

    // Simulator / no-active-session interactive fallback queue
    private struct DemoTrack {
        let title: String
        let artist: String
        let album: String
        let durationMs: Int64
        let colors: (UInt32, UInt32, UInt32)
    }

    private let demoQueue: [DemoTrack] = [
        DemoTrack(title: "Midnight City", artist: "M83", album: "Hurry Up, We're Dreaming", durationMs: 243_000, colors: (0xFF2E145A, 0xFFE84A8A, 0xFFF7B23B)),
        DemoTrack(title: "Instant Crush", artist: "Daft Punk", album: "Random Access Memories", durationMs: 337_000, colors: (0xFF141824, 0xFFD99838, 0xFF5CE0E6)),
        DemoTrack(title: "Dreams", artist: "Fleetwood Mac", album: "Rumours", durationMs: 257_000, colors: (0xFFF2E6D0, 0xFF3A2B20, 0xFFC84630)),
        DemoTrack(title: "Take On Me", artist: "a-ha", album: "Hunting High and Low", durationMs: 225_000, colors: (0xFF1F386B, 0xFFE6E9F0, 0xFF52B6FF)),
        DemoTrack(title: "Breathe (In the Air)", artist: "Pink Floyd", album: "The Dark Side of the Moon", durationMs: 169_000, colors: (0xFF101014, 0xFF4CC33A, 0xFFFF5A36)),
    ]
    private var demoIndex = 0
    private var usingDemoQueue = false
    private var demoArtCache: [Int: UIImage] = [:]

    private init() {
        refreshAccess()
    }

    func refreshAccess() {
        let status = MPMediaLibrary.authorizationStatus()
        let userGranted = SkinPrefs.shared.flag("granted_media_access")
        accessGranted = (status == .authorized) || userGranted
        if status == .authorized {
            attachSystemPlayer()
        }
    }

    func requestAccess() {
        SkinPrefs.shared.setFlag("granted_media_access", true)
        accessGranted = true
        MPMediaLibrary.requestAuthorization { [weak self] status in
            Task { @MainActor in
                guard let self else { return }
                self.accessGranted = (status == .authorized) || SkinPrefs.shared.flag("granted_media_access")
                if status == .authorized {
                    self.attachSystemPlayer()
                }
            }
        }
    }

    func activateDemoTrack(playing: Bool = true) {
        usingDemoQueue = true
        let track = demoQueue[demoIndex]
        serial += 1
        let art = demoCover(index: demoIndex, track: track)
        state = NowPlaying(
            title: track.title,
            artist: track.artist,
            album: track.album,
            art: art,
            isPlaying: playing,
            durationMs: track.durationMs,
            positionMs: 42_000,
            positionSampledAt: elapsedRealtimeMs(),
            speed: 1.0,
            sourcePackage: "com.retrodeck.demo",
            sourceLabel: "Demo",
            trackSerial: serial,
            shuffle: state.shuffle,
            repeatMode: state.repeatMode
        )
    }

    private func attachSystemPlayer() {
        guard observers.isEmpty else {
            publishFromSystemPlayer()
            return
        }
        systemPlayer.beginGeneratingPlaybackNotifications()
        let nc = NotificationCenter.default
        observers.append(nc.addObserver(forName: .MPMusicPlayerControllerNowPlayingItemDidChange, object: systemPlayer, queue: .main) { [weak self] _ in
            Task { @MainActor in self?.publishFromSystemPlayer() }
        })
        observers.append(nc.addObserver(forName: .MPMusicPlayerControllerPlaybackStateDidChange, object: systemPlayer, queue: .main) { [weak self] _ in
            Task { @MainActor in self?.publishFromSystemPlayer() }
        })
        publishFromSystemPlayer()
    }

    private func publishFromSystemPlayer() {
        guard let item = systemPlayer.nowPlayingItem else {
            if !usingDemoQueue {
                state = .empty
                lastTrackKey = nil
            }
            return
        }
        usingDemoQueue = false
        let title = item.title ?? ""
        let artist = item.artist ?? item.albumArtist ?? ""
        let album = item.albumTitle ?? ""
        let key = "\(title)|\(artist)|\(album)"
        if key != lastTrackKey {
            lastTrackKey = key
            serial += 1
        }
        let art = item.artwork?.image(at: CGSize(width: 512, height: 512)).map { ArtCache.shared.shrink($0) }
        let pb = systemPlayer.playbackState
        let playing = (pb == .playing)
        let durMs = Int64(max(0, item.playbackDuration) * 1000.0)
        let posMs = Int64(max(0, systemPlayer.currentPlaybackTime) * 1000.0)
        let shuffle = systemPlayer.shuffleMode != .off && systemPlayer.shuffleMode != .default
        let repeatMode: RepeatMode = switch systemPlayer.repeatMode {
        case .one: .one
        case .all: .all
        default: .off
        }
        state = NowPlaying(
            title: title,
            artist: artist,
            album: album,
            art: art ?? (state.trackSerial == serial ? state.art : nil),
            isPlaying: playing,
            durationMs: durMs,
            positionMs: posMs,
            positionSampledAt: elapsedRealtimeMs(),
            speed: systemPlayer.currentPlaybackRate > 0 ? systemPlayer.currentPlaybackRate : 1.0,
            sourcePackage: "com.apple.Music",
            sourceLabel: "Apple Music",
            trackSerial: serial,
            shuffle: shuffle,
            repeatMode: repeatMode
        )
    }

    // MARK: - Transport Commands

    func playPause() {
        if systemPlayer.nowPlayingItem != nil && !usingDemoQueue {
            if state.isPlaying { systemPlayer.pause() } else { systemPlayer.play() }
            publishFromSystemPlayer()
            return
        }
        if !state.hasTrack {
            activateDemoTrack(playing: true)
            return
        }
        let live = state.livePosition()
        state.positionMs = live
        state.positionSampledAt = elapsedRealtimeMs()
        state.isPlaying.toggle()
    }

    func pause() {
        if systemPlayer.nowPlayingItem != nil && !usingDemoQueue {
            systemPlayer.pause()
            publishFromSystemPlayer()
            return
        }
        if state.hasTrack {
            state.positionMs = state.livePosition()
            state.positionSampledAt = elapsedRealtimeMs()
            state.isPlaying = false
        }
    }

    func next() {
        if systemPlayer.nowPlayingItem != nil && !usingDemoQueue {
            systemPlayer.skipToNextItem()
            publishFromSystemPlayer()
            return
        }
        demoIndex = (demoIndex + 1) % demoQueue.count
        activateDemoTrack(playing: state.isPlaying || !state.hasTrack)
        state.positionMs = 0
        state.positionSampledAt = elapsedRealtimeMs()
    }

    func previous() {
        if systemPlayer.nowPlayingItem != nil && !usingDemoQueue {
            systemPlayer.skipToPreviousItem()
            publishFromSystemPlayer()
            return
        }
        demoIndex = (demoIndex - 1 + demoQueue.count) % demoQueue.count
        activateDemoTrack(playing: state.isPlaying || !state.hasTrack)
        state.positionMs = 0
        state.positionSampledAt = elapsedRealtimeMs()
    }

    func toggleShuffle() {
        let on = !state.shuffle
        if systemPlayer.nowPlayingItem != nil && !usingDemoQueue {
            systemPlayer.shuffleMode = on ? .songs : .off
        }
        state.shuffle = on
    }

    func cycleRepeat() {
        let next: RepeatMode = switch state.repeatMode {
        case .off: .all
        case .all: .one
        case .one: .off
        }
        if systemPlayer.nowPlayingItem != nil && !usingDemoQueue {
            systemPlayer.repeatMode = switch next {
            case .off: .none
            case .all: .all
            case .one: .one
            }
        }
        state.repeatMode = next
    }

    func seekTo(_ positionMs: Int64) {
        let target: Int64 = state.durationMs > 0 ? min(max(0, positionMs), state.durationMs) : max(0, positionMs)
        if systemPlayer.nowPlayingItem != nil && !usingDemoQueue {
            systemPlayer.currentPlaybackTime = TimeInterval(target) / 1000.0
        }
        state.positionMs = target
        state.positionSampledAt = elapsedRealtimeMs()
    }

    func seekBy(_ deltaMs: Int64) {
        seekTo(state.livePosition() + deltaMs)
    }

    func volumeUp() {
        volumeLevel = min(1.0, volumeLevel + 0.08)
    }

    func volumeDown() {
        volumeLevel = max(0.0, volumeLevel - 0.08)
    }

    // MARK: - Procedural Album Cover Art for Fallback Queue

    private func demoCover(index: Int, track: DemoTrack) -> UIImage {
        if let cached = demoArtCache[index] { return cached }
        let s = 256
        let renderer = UIGraphicsImageRenderer(size: CGSize(width: s, height: s))
        let img = renderer.image { ctx in
            let cg = ctx.cgContext
            func ui(_ argb: UInt32) -> UIColor {
                UIColor(
                    red: CGFloat((argb >> 16) & 0xFF) / 255.0,
                    green: CGFloat((argb >> 8) & 0xFF) / 255.0,
                    blue: CGFloat(argb & 0xFF) / 255.0,
                    alpha: 1.0
                )
            }
            let c0 = ui(track.colors.0)
            let c1 = ui(track.colors.1)
            let c2 = ui(track.colors.2)
            let grad = CGGradient(colorsSpace: CGColorSpaceCreateDeviceRGB(), colors: [c0.cgColor, c1.cgColor] as CFArray, locations: [0, 1])!
            cg.drawLinearGradient(grad, start: .zero, end: CGPoint(x: s, y: s), options: [])

            // Geometric retro vinyl / sleeve motif
            cg.setFillColor(c2.withAlphaComponent(0.9).cgColor)
            cg.fillEllipse(in: CGRect(x: 44, y: 44, width: 168, height: 168))
            cg.setFillColor(c0.cgColor)
            cg.fillEllipse(in: CGRect(x: 78, y: 78, width: 100, height: 100))
            cg.setFillColor(c1.cgColor)
            cg.fillEllipse(in: CGRect(x: 110, y: 110, width: 36, height: 36))
            // Diagonal stripe
            cg.setFillColor(UIColor.white.withAlphaComponent(0.18).cgColor)
            cg.beginPath()
            cg.move(to: CGPoint(x: 0, y: 180))
            cg.addLine(to: CGPoint(x: 180, y: 0))
            cg.addLine(to: CGPoint(x: 220, y: 0))
            cg.addLine(to: CGPoint(x: 0, y: 220))
            cg.closePath()
            cg.fillPath()
        }
        demoArtCache[index] = img
        return img
    }
}

