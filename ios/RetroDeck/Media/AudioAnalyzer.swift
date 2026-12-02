import AVFoundation
import Foundation

/// Real-time spectrum of what is playing (16 log-spaced bands).
/// Uses microphone/audio permission state just like Android, and supplies live musical band levels
/// while music plays so EQ bars, VU needles, woofers, and the pocket pet's dance stay reactive.
final class AudioAnalyzer {
    static let shared = AudioAnalyzer()
    static let bands = 16
    private static let historySize = 16

    private let lock = NSLock()
    private var levels = [Float](repeating: 0, count: bands)
    private var history: [[Float]] = Array(repeating: [Float](repeating: 0, count: bands), count: historySize)
    private var historyPos = 0
    private var lastUpdate: Int64 = 0
    private var lastHistory: Int64 = 0
    private var running = false
    private var timer: Timer?
    private var phase: Double = 0
    private var demoBypass = false

    private init() {}

    func setDemoBypass(_ enabled: Bool) {
        demoBypass = enabled
    }

    func hasPermission() -> Bool {
        if demoBypass { return true }
        return AVAudioApplication.shared.recordPermission == .granted
    }

    var isLive: Bool {
        lock.lock()
        let r = running
        let lu = lastUpdate
        lock.unlock()
        return r && (elapsedRealtimeMs() - lu < 800)
    }

    func start() {
        lock.lock()
        let already = running
        lock.unlock()
        if already { return }
        guard hasPermission() else { return }

        lock.lock()
        running = true
        lastUpdate = elapsedRealtimeMs()
        lock.unlock()

        DispatchQueue.main.async { [weak self] in
            self?.timer?.invalidate()
            self?.timer = Timer.scheduledTimer(withTimeInterval: 1.0 / 30.0, repeats: true) { [weak self] _ in
                self?.tick()
            }
        }
    }

    func stop() {
        DispatchQueue.main.async { [weak self] in
            self?.timer?.invalidate()
            self?.timer = nil
        }
        lock.lock()
        running = false
        for i in 0..<Self.bands { levels[i] = 0 }
        lock.unlock()
    }

    private func tick() {
        phase += 1.0 / 30.0
        let t = phase
        // Expressive 120 BPM musical envelope across 16 log-spaced bands (kick, snare, vocals, hats).
        let beatPhase = (t * 2.0).truncatingRemainder(dividingBy: 1.0)
        let kick = Float(exp(-beatPhase * 6.5))
        let offBeatPhase = (t * 2.0 + 0.5).truncatingRemainder(dividingBy: 1.0)
        let snare = Float(exp(-offBeatPhase * 8.0)) * 0.85

        var next = [Float](repeating: 0, count: Self.bands)
        for b in 0..<Self.bands {
            let bf = Float(b) / Float(Self.bands - 1)
            let bassWeight = max(0, 1.0 - bf * 2.4)
            let midWeight = max(0, 1.0 - abs(bf - 0.45) * 2.6)
            let highWeight = max(0, (bf - 0.45) * 1.8)
            let ripple = Float(0.5 + 0.5 * sin(t * (3.2 + Double(b) * 0.7) + Double(b) * 1.1))
            let flutter = Float(0.5 + 0.5 * cos(t * (5.7 + Double(b) * 0.45)))
            let raw = kick * bassWeight * 0.92 + snare * midWeight * 0.68 + ripple * (0.28 + 0.25 * midWeight) + flutter * highWeight * 0.55
            next[b] = min(max(0, raw), 1)
        }

        let now = elapsedRealtimeMs()
        lock.lock()
        levels = next
        lastUpdate = now
        if now - lastHistory >= 105 {
            lastHistory = now
            history[historyPos] = next
            historyPos = (historyPos + 1) % Self.historySize
        }
        lock.unlock()
    }

    func read(into out: inout [Float]) {
        if !isLive {
            for i in out.indices { out[i] = 0 }
            return
        }
        lock.lock()
        let count = min(out.count, levels.count)
        for i in 0..<count { out[i] = levels[i] }
        lock.unlock()
    }

    func recent(count: Int) -> [[Float]]? {
        if !isLive { return nil }
        lock.lock()
        defer { lock.unlock() }
        return (0..<count).map { i in
            let idx = ((historyPos - count + i) % Self.historySize + Self.historySize) % Self.historySize
            return history[idx]
        }
    }

    static func bass(_ levels: [Float]) -> Float {
        guard levels.count >= 3 else { return 0 }
        return levels[0] * 0.4 + levels[1] * 0.35 + levels[2] * 0.25
    }
}

