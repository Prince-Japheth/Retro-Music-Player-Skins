import Combine
import Foundation
import Security
import SpotifyiOS
import UIKit

/// Connects to the Spotify app through Spotify's App Remote SDK, the only way an iOS app may see what Spotify
/// is playing (iOS gives no system-wide now-playing access). Spotify must be installed on the phone.
///
/// Flow: "Connect Spotify" opens Spotify once to approve RetroDeck; Spotify sends the user back through
/// `retrodeck://spotify-login-callback` with an access token, which is kept in the Keychain. From then on
/// RetroDeck reconnects by itself whenever it comes to the front, as long as Spotify is running.
@MainActor
final class SpotifyRemote: NSObject, ObservableObject {
    static let shared = SpotifyRemote()

    static let redirectURL = URL(string: "retrodeck://spotify-login-callback")!

    /// Spotify app's Client ID, set as SPOTIFY_CLIENT_ID in project.yml (developer.spotify.com/dashboard).
    var clientID: String {
        let id = (Bundle.main.object(forInfoDictionaryKey: "SpotifyClientID") as? String ?? "").trimmingCharacters(in: .whitespaces)
        return id.hasPrefix("$(") ? "" : id
    }
    var isConfigured: Bool { !clientID.isEmpty }
    var spotifyInstalled: Bool { UIApplication.shared.canOpenURL(URL(string: "spotify:")!) }

    @Published private(set) var connected = false
    /// The user has approved RetroDeck in Spotify at least once.
    @Published private(set) var linked = UserDefaults.standard.bool(forKey: "spotify_linked")
    /// A message for the user when connecting fails (shown once, then cleared by the UI).
    @Published var problem: String?

    private var appRemote: SPTAppRemote?
    private var connectWaiters: [CheckedContinuation<Bool, Never>] = []
    private var lastImageKey: String?

    private override init() {
        super.init()
    }

    private func remote() -> SPTAppRemote? {
        if let appRemote { return appRemote }
        guard isConfigured else { return nil }
        let config = SPTConfiguration(clientID: clientID, redirectURL: Self.redirectURL)
        let r = SPTAppRemote(configuration: config, logLevel: .error)
        r.delegate = self
        r.connectionParameters.accessToken = Keychain.read("spotify_token")
        appRemote = r
        return r
    }

    // MARK: Connecting

    /// "Connect Spotify": opens Spotify so the user can approve RetroDeck (and it starts playing).
    func link() {
        guard isConfigured else {
            problem = "Spotify isn't set up in this build yet: it needs the app's Spotify Client ID."
            return
        }
        guard spotifyInstalled else {
            problem = "Install the Spotify app first, then tap Connect Spotify again."
            return
        }
        remote()?.authorizeAndPlayURI("") { [weak self] ok in
            if !ok { Task { @MainActor in self?.problem = "Couldn't open Spotify." } }
        }
    }

    /// Spotify sends the user back here after approving RetroDeck.
    func handle(url: URL) -> Bool {
        guard url.scheme == Self.redirectURL.scheme, let r = remote() else { return false }
        let params = r.authorizationParameters(from: url)
        if let token = params?[SPTAppRemoteAccessTokenKey] {
            Keychain.write("spotify_token", token)
            r.connectionParameters.accessToken = token
            linked = true
            UserDefaults.standard.set(true, forKey: "spotify_linked")
            r.connect()
        } else if let err = params?[SPTAppRemoteErrorDescriptionKey] {
            problem = "Spotify said: \(err)"
        }
        return true
    }

    /// Reconnects with the saved token (app came to the front). Spotify has to be running.
    func reconnect() {
        guard linked, let r = remote(), !r.isConnected, r.connectionParameters.accessToken != nil else { return }
        r.connect()
    }

    /// Spotify asks apps to drop the connection while in the background.
    func suspend() {
        if let r = appRemote, r.isConnected { r.disconnect() }
    }

    /// For widget buttons pressed while RetroDeck is in the background: connect, waiting up to ~3 s.
    func ensureConnected() async -> Bool {
        if connected { return true }
        guard linked, let r = remote(), r.connectionParameters.accessToken != nil else { return false }
        return await withCheckedContinuation { (c: CheckedContinuation<Bool, Never>) in
            connectWaiters.append(c)
            if connectWaiters.count == 1 { r.connect() }
            Task { @MainActor in
                try? await Task.sleep(nanoseconds: 3_000_000_000)
                self.finishWaiters(self.connected)
            }
        }
    }

    private func finishWaiters(_ ok: Bool) {
        let waiters = connectWaiters
        connectWaiters.removeAll()
        waiters.forEach { $0.resume(returning: ok) }
    }

    // MARK: Controls (only while connected)

    func playPause() {
        let player = appRemote?.playerAPI
        if PlayerRepository.shared.state.isPlaying { player?.pause(nil) } else { player?.resume(nil) }
    }
    func next() { appRemote?.playerAPI?.skip(toNext: nil) }
    func previous() { appRemote?.playerAPI?.skip(toPrevious: nil) }
    func setShuffle(_ on: Bool) { appRemote?.playerAPI?.setShuffle(on, callback: nil) }
    func setRepeat(_ mode: RepeatMode) {
        let m: SPTAppRemotePlaybackOptionsRepeatMode = switch mode {
        case .off: .off
        case .all: .context
        case .one: .track
        }
        appRemote?.playerAPI?.setRepeatMode(m, callback: nil)
    }
    func seek(to ms: Int64) { appRemote?.playerAPI?.seek(toPosition: Int(ms), callback: nil) }

    // MARK: Player state -> RetroDeck

    private func publish(_ s: SPTAppRemotePlayerState) {
        let track = s.track
        let repeatMode: RepeatMode = switch s.playbackOptions.repeatMode {
        case .track: .one
        case .context: .all
        default: .off
        }
        PlayerRepository.shared.applySpotify(
            title: track.name,
            artist: track.artist.name,
            album: track.album.name,
            uri: track.uri,
            isPlaying: !s.isPaused,
            durationMs: Int64(track.duration),
            positionMs: Int64(s.playbackPosition),
            speed: s.playbackSpeed > 0 ? s.playbackSpeed : 1,
            shuffle: s.playbackOptions.isShuffling,
            repeatMode: repeatMode
        )
        // cover art: fetched once per track
        if lastImageKey != track.uri {
            lastImageKey = track.uri
            appRemote?.imageAPI?.fetchImage(forItem: track, with: CGSize(width: 512, height: 512)) { image, _ in
                guard let img = image as? UIImage else { return }
                Task { @MainActor in PlayerRepository.shared.applySpotifyArt(img, uri: track.uri) }
            }
        }
    }
}

extension SpotifyRemote: SPTAppRemoteDelegate, SPTAppRemotePlayerStateDelegate {
    nonisolated func appRemoteDidEstablishConnection(_ appRemote: SPTAppRemote) {
        Task { @MainActor in
            self.connected = true
            self.problem = nil
            appRemote.playerAPI?.delegate = self
            appRemote.playerAPI?.subscribe(toPlayerState: nil)
            appRemote.playerAPI?.getPlayerState { state, _ in
                if let s = state as? SPTAppRemotePlayerState { Task { @MainActor in self.publish(s) } }
            }
            self.finishWaiters(true)
        }
    }

    nonisolated func appRemote(_ appRemote: SPTAppRemote, didFailConnectionAttemptWithError error: Error?) {
        Task { @MainActor in
            self.connected = false
            self.finishWaiters(false)
            PlayerRepository.shared.spotifyDisconnected()
        }
    }

    nonisolated func appRemote(_ appRemote: SPTAppRemote, didDisconnectWithError error: Error?) {
        Task { @MainActor in
            self.connected = false
            PlayerRepository.shared.spotifyDisconnected()
        }
    }

    nonisolated func playerStateDidChange(_ playerState: SPTAppRemotePlayerState) {
        Task { @MainActor in self.publish(playerState) }
    }
}

/// Minimal Keychain storage for the Spotify access token.
enum Keychain {
    private static func query(_ key: String) -> [String: Any] {
        [kSecClass as String: kSecClassGenericPassword, kSecAttrService as String: "com.retrodeck.app", kSecAttrAccount as String: key]
    }

    static func write(_ key: String, _ value: String) {
        SecItemDelete(query(key) as CFDictionary)
        var q = query(key)
        q[kSecValueData as String] = Data(value.utf8)
        q[kSecAttrAccessible as String] = kSecAttrAccessibleAfterFirstUnlock
        SecItemAdd(q as CFDictionary, nil)
    }

    static func read(_ key: String) -> String? {
        var q = query(key)
        q[kSecReturnData as String] = true
        q[kSecMatchLimit as String] = kSecMatchLimitOne
        var out: AnyObject?
        guard SecItemCopyMatching(q as CFDictionary, &out) == errSecSuccess, let d = out as? Data else { return nil }
        return String(data: d, encoding: .utf8)
    }
}
