# Alarms

An Android alarm clock where every alarm sits on one week grid: days across the top, hours down the side. Built from the "Alarm App Reimagined" design (Dusk style).

- **Tap** an empty spot to add an alarm; **press and hold, then drag** to pick the exact time.
- **Dots**: a ring rings once, a single dot is weekly, a row of dots repeats (daily, weekdays or chosen days).
- **Edit**: drag a selected dot to change the time, tap dots to pick days, ± to fine-tune, rename, Once / Weekly / Daily / Weekdays.
- **Skip, don't switch off**: dismiss the next ring or skip public holidays (country detected from the phone, changeable in Settings); the alarm turns itself back on afterwards.
- **Upcoming**: a silent notification for each alarm in the next 24 hours, with Dismiss.
- **Ringing**: full-screen over the lock screen, one-tap snooze, swipe to dismiss. Tones are synthesized on device (Sunrise fades in gently).
- Portrait only, including the ring screen.
- Dusk and Light themes, 12/24-hour clock, vibration, undo for discarded/deleted alarms.

## Build

Requirements: JDK 17 and the Android SDK (platform 35).

```sh
./gradlew assembleDebug          # app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest      # alarm timing tests
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Minimum Android version: 8.0 (API 26).

## Licenses

The Outfit typeface is bundled under the SIL Open Font License 1.1, see [licenses/Outfit-OFL.txt](licenses/Outfit-OFL.txt).

## Web prototype

`docs/` holds the interactive design prototype, served by GitHub Pages at
<https://johnedwarda.github.io/alarms/>. `docs/prototype/Main.dc.html` is the design file
exported from the design canvas; `docs/dc-lite.js` is a small React-based renderer that runs it as a static page.
`?view=intro|empty|edit|skip|settings` picks the starting state.
To try it locally: `python3 -m http.server -d docs` and open <http://localhost:8000>.
