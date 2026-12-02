import Combine
import UIKit

struct Battery: Equatable {
    var percent: Int
    var charging: Bool
}

/// The phone's real battery level, for skins whose screens show a battery gauge.
@MainActor
final class BatteryMonitor: ObservableObject {
    static let shared = BatteryMonitor()

    @Published private(set) var state = Battery(percent: 100, charging: false)

    private var observers: [NSObjectProtocol] = []

    private init() {}

    func start() {
        guard observers.isEmpty else { return }
        UIDevice.current.isBatteryMonitoringEnabled = true
        update()
        let nc = NotificationCenter.default
        observers.append(nc.addObserver(forName: UIDevice.batteryLevelDidChangeNotification, object: nil, queue: .main) { [weak self] _ in
            Task { @MainActor in self?.update() }
        })
        observers.append(nc.addObserver(forName: UIDevice.batteryStateDidChangeNotification, object: nil, queue: .main) { [weak self] _ in
            Task { @MainActor in self?.update() }
        })
    }

    private func update() {
        let rawLevel = UIDevice.current.batteryLevel
        let pct = rawLevel >= 0 ? min(max(0, Int((rawLevel * 100).rounded())), 100) : 100
        let st = UIDevice.current.batteryState
        let chg = (st == .charging || st == .full)
        let b = Battery(percent: pct, charging: chg)
        if b != state { state = b }
    }
}

