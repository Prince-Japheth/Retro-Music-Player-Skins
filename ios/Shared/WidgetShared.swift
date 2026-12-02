import AppIntents
import Foundation

// Shared by the app and the widget extension.
//
// The app draws the widget (a miniature of the current device) into widget.png in the App Group, plus
// widget.json with where its PREV / PLAY / NEXT keys are. The extension just shows that picture and puts
// real buttons over the keys. Their intents are AudioPlaybackIntents, so iOS runs them inside the app,
// which owns the player, and the app then redraws the widget.

enum WidgetStore {
    static let appGroup = "group.com.retrodeck.app"
    static let kind = "RetroDeckWidget"

    static var directory: URL? {
        FileManager.default.containerURL(forSecurityApplicationGroupIdentifier: appGroup)
    }
    static var imageURL: URL? { directory?.appendingPathComponent("widget.png") }
    static var layoutURL: URL? { directory?.appendingPathComponent("widget.json") }
    /// The widget's size in points, written by the extension so the app renders at exactly that size.
    static var sizeURL: URL? { directory?.appendingPathComponent("widget-size.json") }

    /// Medium widget on a 6.3" iPhone, used until the extension has reported the real size.
    static let fallbackSize = CGSize(width: 338, height: 158)

    static func readSize() -> CGSize {
        guard let url = sizeURL, let data = try? Data(contentsOf: url),
              let s = try? JSONDecoder().decode(WidgetSize.self, from: data), s.width > 10, s.height > 10
        else { return fallbackSize }
        return CGSize(width: s.width, height: s.height)
    }

    static func writeSize(_ size: CGSize) {
        guard let url = sizeURL, size.width > 10, size.height > 10 else { return }
        if readSize() == size { return }
        try? JSONEncoder().encode(WidgetSize(width: size.width, height: size.height)).write(to: url, options: .atomic)
    }
}

struct WidgetSize: Codable {
    var width: Double
    var height: Double
}

/// Tap targets as fractions (0...1) of the widget: [x, y, width, height] for previous, play/pause, next.
struct WidgetLayout: Codable {
    var buttons: [[Double]]
}

enum WidgetAction: String {
    case previous, playPause, next
}

struct PreviousTrackIntent: AudioPlaybackIntent {
    static var title: LocalizedStringResource = "Previous Track"
    static var isDiscoverable: Bool = false
    init() {}
    func perform() async throws -> some IntentResult {
        await WidgetActionHandler.perform(.previous)
        return .result()
    }
}

struct PlayPauseIntent: AudioPlaybackIntent {
    static var title: LocalizedStringResource = "Play / Pause"
    static var isDiscoverable: Bool = false
    init() {}
    func perform() async throws -> some IntentResult {
        await WidgetActionHandler.perform(.playPause)
        return .result()
    }
}

struct NextTrackIntent: AudioPlaybackIntent {
    static var title: LocalizedStringResource = "Next Track"
    static var isDiscoverable: Bool = false
    init() {}
    func perform() async throws -> some IntentResult {
        await WidgetActionHandler.perform(.next)
        return .result()
    }
}
