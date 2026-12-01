# RetroDeck

An Android app that shows whatever Spotify (or any music app) is playing on a retro device you can actually press, spin and scrub. It includes a matching home-screen widget.

It doesn't use the Spotify API. With the user's permission it reads Android's active media session through notification access, and sends play / pause / skip / seek back to the player. This means there's no 5-user developer limit and no Spotify approval needed.

## Skins

Every skin is full-bleed: the phone face *is* the device, like the Delta emulator. System bars are hidden (swipe from the edge to peek). Surfaces are drawn procedurally — grain, brushed and spun metal, soft and inner shadows, molded wells, glass glare — with no image assets. LCDs use a real 5×7 dot-matrix font and 7-segment digits.

| In app | Inspired by | Colorways |
|---|---|---|
| Pocket Color | Color handheld game system (Delta-style). SELECT cycles colorways, MENU opens skins. | Grape, Teal, Berry, Kiwi, Dandelion, Smoke |
| Pocket Boy | 1989 brick handheld. 4-shade pea-green LCD with posterized art. | Classic, Clear, Red, Black |
| ClickPod | Click-wheel MP3 player. 320×240 LCD with cover-art reflection; drag the wheel to scrub. | White, Black, Silver |
| Walk-Tape 84 | Cassette player. Real cassette behind smoked glass, rolling counter, latching keys, thumbwheel volume. | Cobalt, Crimson, Silver, Gold |
| Pocket Pet | Keychain virtual pet. 48×32 dot LCD, the pet dances or sleeps. RESET pinhole opens skins. | Bubblegum, Grape Soda, Mint, Sunny |
| SpinDisc 99 | Portable CD player. Spun-metal lid, disc coasts to a stop, amber 7-segment LCD, HOLD switch. | Silver, Graphite, Ice Blue |
| StreetBox 88 | Boombox. VFD spectrum analyzer, cassette deck, woofers pump to the beat. | Midnight, Chrome, Candy Red |
| Analog Wood 74 | 70s receiver. Walnut cheeks, backlit dial needle = song position, VU meters, knobs, toggles. | Silver, Champagne, Black |
| The Daily Spin | Newspaper front page. Long-press a classified box for skins. | Morning, Evening Pink, Financial |

**Visualizers are real:** EQ bars, VU meters, the boombox woofers and the pocket pet's dance read the phone's actual audio output (Android Visualizer API; needs the audio permission, nothing is recorded). With no permission or no sound they stay still.

**The Daily Spin** prints a different absurd story for every song (plus rare easter-egg editions), or the song's lyrics (from lrclib.net, with the line being sung highlighted when timing is available). Its widget fills its empty column with the lyrics.

**First visit tips:** each device shows what its controls do the first time you open it, with a ring around the button that opens the theme menu.

**Dynamic color:** the "A" swatch in a device's colors takes the body color from the current album art.

**Custom colors:** every skin's menu card ends with a rainbow swatch that opens a hue / saturation / brightness picker; the chosen color becomes that device's body (and its widget's).

**Album art** is shown on every skin in that device's own medium: pixelated on Pocket Color, 4-shade green on Pocket Boy, a cover with reflection on ClickPod, printed onto the cassette label on Walk-Tape and StreetBox, 1-bit dithered dots on Pocket Pet, the printed disc label (plus a faint ghost in the data surface) on SpinDisc, backlit through the dial glass on Analog Wood, and halftone on The Daily Spin. Tap the album art on any device to switch between the device-styled cover and the original image (ClickPod shows it full screen; SpinDisc becomes a picture disc).

Display names are original so the app can go on Google Play; don't use "iPod", "Walkman", "Game Boy" or "Spotify" in the store listing.

## Controls
Buttons that weren't made for music are repurposed and their new job is printed on the device.

| Skin | Play / pause | Prev / next | Shuffle | Repeat | Skins menu | Extras |
|---|---|---|---|---|---|---|
| Pocket Color | A | D-pad ◀ ▶ | B | START | MENU | D-pad ▲▼ volume, SELECT colorway |
| Pocket Boy | A | D-pad ◀ ▶ | B | START | SELECT | D-pad ▲▼ volume |
| ClickPod | ▶❚❚ on wheel | wheel ⏮ ⏭ | center button → Shuffle panel, turn wheel | center again → Repeat panel | MENU | drag the wheel to scrub |
| Walk-Tape 84 | PLAY key (latches) | REW / FF keys | SHUFFLE slide | REPEAT slide (off/all/one) | OPEN · SKINS | thumbwheel volume |
| Pocket Pet | middle button | left / right buttons | shuffle icon | repeat icon | gear icon | |
| SpinDisc 99 | blue key | SKIP keys | PLAY MODE | REPEAT | OPEN key below the lid | HOLD switch, volume |
| StreetBox 88 | red PLAY key | REW / F.FWD | SHUFFLE key | REPEAT key | SKINS key | volume keys |
| Analog Wood 74 | PLAY toggle / POWER | ◀◀ ▶▶ toggles | SHUFFLE toggle | REPEAT toggle | SKINS toggle | VOLUME + TUNING (scrub) knobs |
| The Daily Spin | STOP/START THE PRESSES | PREVIOUS / NEXT EDITION | SHUFFLE box | REPEAT box | SECTIONS box | |

Shuffle and repeat go through the player's media session (Spotify supports both). Battery readouts (ClickPod, SpinDisc LCDs; the handhelds' power/battery LEDs dim when low) use the phone's real battery level.

## Widget
One fixed size: full home-screen width × 2 rows. It's a miniature of the selected device in its colorway, drawn by the same code as the app. While music plays, the moving parts (reels, disc, dancing pet, EQ, woofers) animate using a pre-rendered frame loop in a ViewFlipper, sized to stay within Android's widget memory limit. Invisible tap targets sit over the drawn prev / play / next controls.

## Layouts
- **Portrait and landscape**: each skin has its own arrangement (e.g. Pocket Color goes Delta-style in landscape: D-pad left, screen center, A/B right).
- **Flip phones half-folded (tabletop)**: the display sits above the hinge, the controls below it.

## Build & run
Requirements: JDK 17 and an Android SDK (platform 35).

```bash
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Jump straight to a skin / colorway while testing:

```bash
adb shell am start -n com.retrodeck.app/.ui.MainActivity --es skin walktape --ei variant 1
```

Install with `--user 0` on phones with a work/dual-app profile (e.g. Samsung Dual Messenger), otherwise adb installs a copy into every profile:

```bash
adb install -r --user 0 app/build/outputs/apk/release/app-release.apk
```

The release APK is about 2 MB (debug builds are ~16 MB and much slower).

Skin ids: `clickpod pocketpet walktape console pocketboy spindisc streetbox analogwood dailyspin`

## Code map
- `media/MediaListenerService.kt` — notification-listener service. Picks the active session, preferring the one that's playing, then Spotify.
- `media/PlayerRepository.kt` — shared now-playing state and transport commands, plus demo mode.
- `ui/PlayerScreen.kt` — full-bleed host, skin + colorway picker, onboarding.
- `ui/render/*` — the realism engine: textures, shadows, materials, controls, dot-matrix and 7-segment text.
- `ui/skins/*` — one file per device (layout for each posture, live display painter, widget painter).
- `widget/RetroWidget.kt` — renders the selected device into the home-screen widget.
