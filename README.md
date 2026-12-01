# RetroDeck

An Android app that shows whatever Spotify (or any music app) is playing on a retro device you can actually press, spin and scrub. It includes a matching home-screen widget.

It doesn't use the Spotify API. With the user's permission it reads Android's active media session through notification access, and sends play / pause / skip / seek back to the player. This means there's no 5-user developer limit and no Spotify approval needed.

## Skins

| In app | Inspired by |
|---|---|
| ClickPod | Click-wheel MP3 player. Drag around the wheel to scrub. MENU opens skins. |
| Pocket Pet | 90s keychain LCD toy. A pixel pet dances while music plays and sleeps when paused. |
| Walk-Tape 84 | Portable cassette player. The reels spin and the tape moves from reel to reel as the song plays. |
| RetroPad 85 | 8-bit home console and controller. D-pad, SELECT (skins) and START. |
| Pocket Boy | Brick handheld. 4-shade green LCD with posterized album art. |
| SpinDisc 99 | Portable CD player. The disc coasts to a stop when paused. HOLD switch. |
| StreetBox 88 | Boombox. Speakers pump to the beat, with LED EQ. Widescreen layout on wide displays. |
| Analog Wood 74 | 70s hi-fi. The FM-dial needle shows song progress, with VU meters, knobs and toggles. |
| The Daily Spin | Newspaper. The song is the headline, the artist is the byline, and the cover is shown as a halftone. |

The display names are original so the app can go on Google Play. Don't use "iPod", "Walkman", "Game Boy" or "Spotify" in the store listing.

## Layouts
- **Phones:** portrait and landscape. Each skin has its own portrait and wide proportions.
- **Flip phones half-folded (tabletop):** the screen goes above the hinge and the controls go below it.
- **Book foldables half-open:** the screen is on the left and the controls are on the right.

These use `androidx.window` `FoldingFeature`. On normal phones they have no effect.

## Build & run
Requirements: JDK 17 and an Android SDK (platform 35).

```bash
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Testing shortcuts (the demo plays fake tracks, so no Spotify is needed):

```bash
adb shell am start -n com.retrodeck.app/.ui.MainActivity --ez demo true --es skin walktape
```

Skin ids: `clickpod pocketpet walktape console pocketboy spindisc streetbox analogwood dailyspin`

## Code map
- `media/MediaListenerService.kt` — notification-listener service. Picks the active session, preferring the one that's playing, then Spotify.
- `media/PlayerRepository.kt` — shared now-playing state and transport commands, plus demo mode.
- `ui/PlayerScreen.kt` — hinge-aware skin host, skin picker and onboarding.
- `ui/skins/*` — one file per skin, plus shared parts (`Common.kt`, `GameParts.kt`).
- `widget/RetroWidget.kt` — Glance home-screen widget, styled per skin.
