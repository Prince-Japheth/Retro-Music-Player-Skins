import Foundation
import UIKit

enum RepeatMode: Int, CaseIterable, Equatable, Hashable, Sendable {
    case off = 0
    case all = 1
    case one = 2

    var ordinal: Int { rawValue }
}

func elapsedRealtimeMs() -> Int64 {
    Int64(ProcessInfo.processInfo.systemUptime * 1000.0)
}

/// Snapshot of whatever is playing on the phone right now (Apple Music / any player / simulator queue).
struct NowPlaying: Equatable {
    var title: String = ""
    var artist: String = ""
    var album: String = ""
    var art: UIImage? = nil
    var isPlaying: Bool = false
    var durationMs: Int64 = 0
    var positionMs: Int64 = 0
    /// elapsedRealtimeMs() at which `positionMs` was sampled, used to extrapolate the live position.
    var positionSampledAt: Int64 = elapsedRealtimeMs()
    var speed: Float = 1.0
    var sourcePackage: String? = nil
    var sourceLabel: String? = nil
    /// Increments whenever the track changes, handy for animations and "issue numbers".
    var trackSerial: Int = 0
    var shuffle: Bool = false
    var repeatMode: RepeatMode = .off

    var hasTrack: Bool { !title.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty }

    func livePosition(now: Int64 = elapsedRealtimeMs()) -> Int64 {
        let elapsed = Double(now - positionSampledAt) * Double(speed)
        let pos = isPlaying ? positionMs + Int64(elapsed) : positionMs
        if durationMs > 0 {
            return min(max(0, pos), durationMs)
        } else {
            return max(0, pos)
        }
    }

    func progress(now: Int64 = elapsedRealtimeMs()) -> Float {
        if durationMs <= 0 { return 0 }
        return min(max(0, Float(livePosition(now: now)) / Float(durationMs)), 1)
    }

    static let empty = NowPlaying()

    static func == (lhs: NowPlaying, rhs: NowPlaying) -> Bool {
        lhs.title == rhs.title &&
        lhs.artist == rhs.artist &&
        lhs.album == rhs.album &&
        lhs.art === rhs.art &&
        lhs.isPlaying == rhs.isPlaying &&
        lhs.durationMs == rhs.durationMs &&
        lhs.positionMs == rhs.positionMs &&
        lhs.positionSampledAt == rhs.positionSampledAt &&
        lhs.speed == rhs.speed &&
        lhs.sourcePackage == rhs.sourcePackage &&
        lhs.sourceLabel == rhs.sourceLabel &&
        lhs.trackSerial == rhs.trackSerial &&
        lhs.shuffle == rhs.shuffle &&
        lhs.repeatMode == rhs.repeatMode
    }
}

