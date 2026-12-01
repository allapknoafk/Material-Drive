# Material Drive

A driving dashboard with turn-by-turn navigation for Android, built without Google services. Live speed, trip info, a map, directions and music controls on one screen. It runs on an Android car box with a rotary knob, or on a phone.

![Drive mode](fastlane/metadata/android/en-US/images/phoneScreenshots/2.png)

## Why I made it

I wanted a real navigation dashboard for my car that didn't depend on Google. So I took Google's own design system and made a de-Googled navigation app with it. There are no Google services or Google APIs in the code, and nothing it does goes through Google's servers. The maps, search and directions all come from OpenStreetMap-based services.

If you'd rather finish a trip in another app, the destination can be handed off to Organic Maps, Google Maps or any map app you have installed. That's a standard `geo:` link, and it only happens when you tap it.

## Privacy

- No account, ads, analytics, crash reporting or tracking.
- No Google Play services, Firebase, Google Maps SDK or Google APIs. Location comes from Android's own `LocationManager`.
- Settings, trips and lifetime miles are stored on the device only. Android backup is turned off for the app.
- Your openrouteservice key stays on the device and is only sent to the routing server.

The app makes three kinds of network requests, and you can point each one at your own server in Settings:

| What | Default service | What it sees |
| --- | --- | --- |
| Map tiles | OpenFreeMap | The map area on screen |
| Search | Nominatim (OpenStreetMap) | The text you search, only when you press search |
| Directions | openrouteservice | Your start point and destination, and reroutes during a drive |

Like any web request, each of these also sees your IP address.

**Permissions**

- **Location:** speed, trip distance and navigation.
- **Internet:** the three services above.
- **Vibrate:** haptic feedback.
- **Notification access (optional):** lets the app control the music app that's playing. The listener ignores notifications; Android just requires this access to read media sessions.

Voice prompts use whatever text-to-speech engine is set on your phone. On many phones that's Google's, so pick another engine in Android's settings if you want to avoid it there too.

**Libraries.** The UI is built with Jetpack Compose and Material 3. These are open-source (Apache 2.0) libraries written by Google that run on the device; they aren't Google services and make no network calls. Everything else is Kotlin, OkHttp and MapLibre. The full list is in [NOTICE](NOTICE).

**Builds.** Release builds leave out the Google-encrypted dependency metadata block that the Android build adds by default. CI builds the release APK twice from clean and checks the two are identical.

## Features

- **Home:** speed, trip, lifetime miles and destination search, plus a button to open the destination in another map app.
- **Drive mode:** compact, music and full-screen map layouts. A wavy speed ring that moves faster as you do, and a map that turns with you, with a tilted 3D view.
- **Navigation:** turn-by-turn with voice prompts, a look one step ahead, and automatic rerouting.
- **Music:** play, pause, skip, progress and album art from whatever is playing.
- **Warnings:** optional speed alert, a notice when GPS drops out, and a turn banner that stands out as the turn gets close.
- **Look:** Mono, Ocean, Forest, Sunset, Rose or your wallpaper's color, in light, dark or AMOLED black. Animations and haptics can be turned off.

<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="49%"> <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5.png" width="49%">

## Getting started

1. Download the APK from [Releases](../../releases) and install it.
2. In Settings, paste a free [openrouteservice](https://openrouteservice.org) key to get directions. Without one, Drive mode still shows speed, trip and miles.
3. In Settings, tap **Grant access** if you want music controls.
4. Tap **Material Drive** on Home to just drive, or search a destination, pick a result and tap **drive in style**.

There's also a Demo drive in Settings that replays a scripted trip, for trying the app indoors.

## Known limits

- No traffic, speed limits or lane guidance.
- On touch screen car units, the first knob press after touching the screen only highlights a control, and a second press selects it. Knob-only units aren't affected.

## Building

```sh
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

Needs JDK 17+ and the Android SDK with platform 36. Notes on versions and building on arm64 Linux are in [docs/building.md](docs/building.md).

Tested on a Galaxy S26 Ultra running Android 17, plus 267 unit tests covering guidance, rerouting, warnings and trip tracking.

## Verify

Release APKs are signed with my key. Certificate SHA-256:

```
dd:0f:89:01:0d:f5:62:48:ae:a2:54:24:eb:a0:21:94:65:b1:30:6f:40:9c:b4:48:53:49:e2:3c:c7:08:e9:98
```

## License

Apache License 2.0, see [LICENSE](LICENSE). Third-party software and data are listed in [NOTICE](NOTICE).
