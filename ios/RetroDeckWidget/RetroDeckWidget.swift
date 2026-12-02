import AppIntents
import SwiftUI
import WidgetKit

/// In the extension the intents do nothing themselves: being AudioPlaybackIntents that also exist in the app,
/// iOS runs them in the app's process, where `WidgetActionHandler` controls the player.
enum WidgetActionHandler {
    @MainActor static func perform(_ action: WidgetAction) async {}
}

struct DeckEntry: TimelineEntry {
    let date: Date
    let image: UIImage?
    let buttons: [CGRect]
}

struct DeckProvider: TimelineProvider {
    func placeholder(in context: Context) -> DeckEntry {
        DeckEntry(date: Date(), image: nil, buttons: [])
    }

    func getSnapshot(in context: Context, completion: @escaping (DeckEntry) -> Void) {
        completion(load(context))
    }

    func getTimeline(in context: Context, completion: @escaping (Timeline<DeckEntry>) -> Void) {
        // the app redraws the picture and reloads this timeline whenever anything changes
        completion(Timeline(entries: [load(context)], policy: .never))
    }

    private func load(_ context: Context) -> DeckEntry {
        WidgetStore.writeSize(context.displaySize)
        let image = WidgetStore.imageURL.flatMap { UIImage(contentsOfFile: $0.path) }
        var buttons: [CGRect] = []
        if let url = WidgetStore.layoutURL, let data = try? Data(contentsOf: url),
           let layout = try? JSONDecoder().decode(WidgetLayout.self, from: data) {
            buttons = layout.buttons.compactMap { b in b.count == 4 ? CGRect(x: b[0], y: b[1], width: b[2], height: b[3]) : nil }
        }
        return DeckEntry(date: Date(), image: image, buttons: buttons)
    }
}

struct DeckWidgetView: View {
    let entry: DeckEntry

    var body: some View {
        GeometryReader { geo in
            ZStack(alignment: .topLeading) {
                if let image = entry.image {
                    Image(uiImage: image)
                        .resizable()
                        .frame(width: geo.size.width, height: geo.size.height)
                } else {
                    VStack(spacing: 6) {
                        Text("RetroDeck").font(.headline).foregroundStyle(.white)
                        Text("Open the app once to set up this widget").font(.caption).foregroundStyle(.white.opacity(0.7))
                    }
                    .frame(width: geo.size.width, height: geo.size.height)
                }
                ForEach(Array(entry.buttons.enumerated()), id: \.offset) { i, r in
                    key(i)
                        .frame(width: r.width * geo.size.width, height: r.height * geo.size.height)
                        .position(x: r.midX * geo.size.width, y: r.midY * geo.size.height)
                }
            }
        }
        .containerBackground(for: .widget) { Color.black }
    }

    @ViewBuilder
    private func key(_ i: Int) -> some View {
        let face = Color.white.opacity(0.001).contentShape(Rectangle())
        switch i {
        case 0: Button(intent: PreviousTrackIntent()) { face }.buttonStyle(.plain)
        case 1: Button(intent: PlayPauseIntent()) { face }.buttonStyle(.plain)
        default: Button(intent: NextTrackIntent()) { face }.buttonStyle(.plain)
        }
    }
}

struct RetroDeckWidget: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: WidgetStore.kind, provider: DeckProvider()) { entry in
            DeckWidgetView(entry: entry)
        }
        .configurationDisplayName("RetroDeck")
        .description("What's playing, on your retro device.")
        .supportedFamilies([.systemMedium])
        .contentMarginsDisabled()
    }
}

@main
struct RetroDeckWidgets: WidgetBundle {
    var body: some Widget {
        RetroDeckWidget()
    }
}
