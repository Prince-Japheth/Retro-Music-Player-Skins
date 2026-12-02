import Combine
import Foundation

/// Song lyrics from LRCLIB (lrclib.net — free, open, no key). Only the track's title, artist,
/// album and length are sent. Used by The Daily Spin.
@MainActor
final class LyricsRepository: ObservableObject {
    static let shared = LyricsRepository()

    struct Line: Equatable {
        let timeMs: Int64
        let text: String
    }

    enum Status: Equatable {
        case idle, loading, found, instrumental, missing
    }

    struct State: Equatable {
        var key: String = ""
        var status: Status = .idle
        var plain: [String] = []
        /// Time-stamped lines when available (lets the page highlight the line being sung).
        var synced: [Line] = []

        var lines: [String] { synced.isEmpty ? plain : synced.map(\.text) }

        /// Index of the line being sung at `posMs` (synced), or an estimate from song progress (plain).
        func currentIndex(posMs: Int64, durationMs: Int64) -> Int {
            if !synced.isEmpty {
                return max(0, synced.lastIndex(where: { $0.timeMs <= posMs }) ?? 0)
            }
            if plain.isEmpty || durationMs <= 0 { return 0 }
            let idx = Int((Float(posMs) / Float(durationMs)) * Float(plain.count))
            return min(max(0, idx), plain.count - 1)
        }
    }

    @Published private(set) var state = State()
    private var cache: [String: State] = [:]
    private var cacheOrder: [String] = []

    private init() {}

    nonisolated static func keyOf(title: String, artist: String) -> String {
        "\(artist.lowercased())|\(title.lowercased())"
    }

    func load(title: String, artist: String, album: String, durationMs: Int64) async {
        let key = Self.keyOf(title: title, artist: artist)
        if state.key == key && state.status != .missing { return }
        if let cached = cache[key] {
            state = cached
            return
        }
        state = State(key: key, status: .loading)
        let result = await fetch(key: key, title: title, artist: artist, album: album, durationMs: durationMs) ?? State(key: key, status: .missing)
        storeCache(key: key, result: result)
        if state.key == key { state = result }
    }

    private func storeCache(key: String, result: State) {
        cache[key] = result
        cacheOrder.removeAll { $0 == key }
        cacheOrder.append(key)
        if cacheOrder.count > 40 {
            let oldest = cacheOrder.removeFirst()
            cache.removeValue(forKey: oldest)
        }
    }

    private func fetch(key: String, title: String, artist: String, album: String, durationMs: Int64) async -> State? {
        let mainArtist = splitFirstArtist(artist)
        let cleaned = cleanTitle(title)
        var items = [
            URLQueryItem(name: "track_name", value: cleaned),
            URLQueryItem(name: "artist_name", value: mainArtist),
        ]
        if !album.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
            items.append(URLQueryItem(name: "album_name", value: album))
        }
        if durationMs > 0 {
            items.append(URLQueryItem(name: "duration", value: "\(durationMs / 1000)"))
        }
        var comps = URLComponents(string: "https://lrclib.net/api/get")!
        comps.queryItems = items
        if let url = comps.url, let data = await http(url),
           let obj = try? JSONSerialization.jsonObject(with: data) as? [String: Any] {
            return parse(key: key, obj: obj)
        }
        var searchComps = URLComponents(string: "https://lrclib.net/api/search")!
        searchComps.queryItems = [
            URLQueryItem(name: "track_name", value: cleaned),
            URLQueryItem(name: "artist_name", value: mainArtist),
        ]
        if let url = searchComps.url, let data = await http(url),
           let arr = try? JSONSerialization.jsonObject(with: data) as? [[String: Any]] {
            for obj in arr {
                let s = parse(key: key, obj: obj)
                if s.status == .found || s.status == .instrumental { return s }
            }
        }
        return State(key: key, status: .missing)
    }

    private func splitFirstArtist(_ artist: String) -> String {
        let seps = [",", " feat.", " ft.", " & ", " x "]
        var first = artist
        for sep in seps {
            if let r = first.range(of: sep) {
                first = String(first[..<r.lowerBound])
            }
        }
        return first.trimmingCharacters(in: .whitespacesAndNewlines)
    }

    private func cleanTitle(_ t: String) -> String {
        var s = t
        let patterns = [
            #"\s*[\(\[](feat\.?|ft\.?|featuring|with)\s[^)\]]*[\)\]]"#,
            #"\s*[\(\[][^)\]]*(remaster|live|version|edit|mix)[^)\]]*[\)\]]"#,
            #"\s+-\s+.*(remaster|live|version|edit|mix).*$"#
        ]
        for p in patterns {
            if let rx = try? NSRegularExpression(pattern: p, options: [.caseInsensitive]) {
                s = rx.stringByReplacingMatches(in: s, range: NSRange(s.startIndex..., in: s), withTemplate: "")
            }
        }
        return s.trimmingCharacters(in: .whitespacesAndNewlines)
    }

    private func parse(key: String, obj: [String: Any]) -> State {
        if (obj["instrumental"] as? Bool) == true {
            return State(key: key, status: .instrumental)
        }
        let syncedRaw = (obj["syncedLyrics"] as? String).flatMap { $0.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty || $0 == "null" ? nil : $0 }
        let plainRaw = (obj["plainLyrics"] as? String).flatMap { $0.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty || $0 == "null" ? nil : $0 }
        let synced = syncedRaw.map(parseLrc) ?? []
        let plain = plainRaw?.components(separatedBy: .newlines).map { $0.trimmingCharacters(in: .whitespaces) } ?? []
        if synced.isEmpty && plain.isEmpty {
            return State(key: key, status: .missing)
        }
        return State(key: key, status: .found, plain: plain, synced: synced)
    }

    private func parseLrc(_ lrc: String) -> [Line] {
        guard let rx = try? NSRegularExpression(pattern: #"\[(\d+):(\d+(?:\.\d+)?)\]"#) else { return [] }
        var out: [Line] = []
        for raw in lrc.components(separatedBy: .newlines) {
            let ns = raw as NSString
            let matches = rx.matches(in: raw, range: NSRange(location: 0, length: ns.length))
            var times: [Int64] = []
            for m in matches {
                let mins = Int64(ns.substring(with: m.range(at: 1))) ?? 0
                let secs = Double(ns.substring(with: m.range(at: 2))) ?? 0
                times.append(mins * 60_000 + Int64(secs * 1000.0))
            }
            let text = rx.stringByReplacingMatches(in: raw, range: NSRange(location: 0, length: ns.length), withTemplate: "")
                .trimmingCharacters(in: .whitespacesAndNewlines)
            for tm in times { out.append(Line(timeMs: tm, text: text)) }
        }
        return out.sorted { $0.timeMs < $1.timeMs }
    }

    private func http(_ url: URL) async -> Data? {
        var req = URLRequest(url: url, timeoutInterval: 8.0)
        req.setValue("RetroDeck/0.1 (iOS music skin app)", forHTTPHeaderField: "User-Agent")
        do {
            let (data, resp) = try await URLSession.shared.data(for: req)
            if let http = resp as? HTTPURLResponse, http.statusCode == 200 { return data }
            return nil
        } catch {
            return nil
        }
    }
}

