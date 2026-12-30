# Nobi Launcher (The Void, Time Code edition)

An almost empty Android home screen: your wallpaper and a live geometric clock.

## Using it
| Gesture (default) | Action |
|---|---|
| Swipe down / double tap | Search apps |
| Swipe up or draw a circle | All apps |
| Long press | Clock Studio |
| Two-finger tap | Off |
| Hold 3 seconds | Nobi settings (always works, cannot be changed) |

"Nobi Launcher" in the app list also opens its settings.

## Gallery and Phone (2.0)
**Nobi Gallery:** photos by date, albums, videos, favorites, search, multi-select share/delete, zoom, slideshow, info, set as Nobi wallpaper, and an editor (rotate, filters, brightness, square crop) that saves a copy.

**Nobi Phone:** keypad with name search, recents, contacts, SIM choice, and its own call screen (answer, decline, mute, speaker, Bluetooth, hold, swap, tones). The call screen is used only after you make Nobi the default phone app; switch back any time in Settings → Apps → Default apps → Phone app.

Not included: conference merge, video calls, blocking, recording, SMS, and no trash bin (delete is permanent).

## Code map (`app/src/main/java/com/nobi/launcher`)
`launcher/` activity, view model, home and settings · `clock/` time formatting and live clock ·
`clock/render/` glyphs and Canvas renderer · `clock/settings/` Clock Studio · `wallpaper/` picker and drawing ·
`gestures/` recogniser, Gesture Studio, drawn shapes · `apps/` discovery, launch, lists · `search/` filtering ·
`data/` settings model, codec, DataStore · `ui/` theme and controls

## Build
- **GitHub:** every push runs the unit tests, builds the APK (artifact `NobiLauncher-apk`), then runs an emulator smoke test.
- **Android Studio:** open the folder, let it sync (JDK 17, SDK 36), press Run.
- **Command line:** `./gradlew testDebugUnitTest assembleDebug` → `app/build/outputs/apk/debug/app-debug.apk`

## Install and set as default
1. Open the APK and allow installs from that app.
2. Open Nobi Launcher, hold the screen for 3 seconds, choose **Set or change default launcher**.
3. To go back, use the same button and pick your old launcher.

## OPPO / ColorOS notes (not verified on an F27)
Menu names differ between ColorOS versions.
- Default launcher: Settings → Apps → Default apps → Home screen.
- If the launcher reloads often, allow background activity for it in its battery settings.
- Gesture navigation owns the bottom and side edges; start swipes away from them.
- If installing is blocked, ColorOS may ask to verify or scan the APK first.

## Device checklist
- [ ] Can be chosen as default home; Home button returns to the empty screen
- [ ] Back does nothing on home and returns from every other screen
- [ ] Search and library open real apps
- [ ] Clock is correct after a minute, after screen off/on, and after a time zone change
- [ ] 12/24 hour, seconds, all five styles, size and position apply
- [ ] Settings and wallpaper survive a phone restart
- [ ] Remapped gestures work; 3 second hold still opens settings
- [ ] Old launcher can be restored
- [ ] Battery use looks normal after a day

## Known limitations
- Custom photos are still images; use the system wallpaper for live wallpapers.
- One wallpaper image on the home screen; the lock screen is not changed. There is no lock screen of its own.
- Work profile apps and app shortcuts are not listed.
- Date format is chosen from three presets. The status bar stays visible.
- Debug-signed build, for personal use (not Play Store ready).
