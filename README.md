# Material Drive


A Material 3 driving dashboard for Android that works without google. It features live speed, trip info, a map with turn-by-turn navigation, and music controls. It was designed to run on an android car box controlled with a rotary knob, or by itself on a phone. It works on touch screen units-- but you should refer to the known limits section if that is the case.

# Purpose


I developed material drive because I wanted a fully functional navigation system dashboard that worked without google services. So, I took google's own design system, and made a de-googled navigation app. At the same time, I wanted to make it accessible to those who appreciate convenience over the challenge of not using google, so the option for google maps is included. 



![The Home screen in Mono, Ocean, Forest, Sunset and Rose](docs/screenshots/colorways.png)
The Home screen colors: Mono, Ocean, Forest, Sunset and Rose.

![Light mode in Ocean, Forest, Sunset and Rose](docs/screenshots/colorways-light.png)
Light mode: Ocean, Forest, Sunset and Rose.

![Drive mode: the compact and music layouts, in dark and light](docs/screenshots/layouts.png)
Drive mode: Pictured is the compact layout and the music layout. These were taken indoors with no GPS fix yet, so the speed shows a dash, the GPS notice is showing, and no music is playing.

<img src="docs/screenshots/settings.png" alt="Settings: dark and AMOLED modes, haptics, units and speed alert" width="360">
Settings screen

## What it does


- **Home:** Shows speed, trip, lifetime miles, and a destination search. It has a button to link you to another map app.
  
- **Drive mode:** It has a compact view, a music view and a full-screen map view. A wavy speed ring moves faster as you do, with odometer style digits in the middle. The map is automatically directional facing, with a button for a tilted 3D view.
  
- **Music:** The app reads the active media session. It includes play, pause, skip, and a progress bar. It shows the album art when connected to a music source.
  
- **Warnings:** You can enable an optional speed alert. There is a notice when the GPS goes quiet. The turn banner stands out as the turn gets close. Each includes a slight screen shake.
  
- **Look and feel:** Colorways (Mono, Ocean, Forest, Sunset, Rose, and Wallpaper). Options for dark mode, and AMOLED. Animation mode includes a spring motion, button jiggle, and haptics. Animations can be switched off.


## Status


Tested on a Galaxy S26 ultra running Android 17 (GPS, map, routing, music, layouts, colors, knob keys) and by 200+ unit tests covering guidance, rerouting, warnings, and trip tracking.


## Build


Open the project in Android Studio, or run:

```sh
./gradlew :app:assembleDebug       # app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:testDebugUnitTest
```

Needs JDK 17+ and the Android SDK with platform 36.

On arm64 Linux (my setup), run `source tools/env.sh` first. It uses a local toolchain in `toolchain/` (gitignored, not in the repo): JDK 21, Gradle 8.13, Android platforms 35 and 36, build-tools 35.0.0, and an arm64 `aapt2`.
The machine is aarch64 and AGP's Maven `aapt2` is x86-64 only, so `tools/env.sh` points `android.aapt2FromMavenOverride` at `toolchain/aapt2/aapt2`, a wrapper that runs a third-party arm64 build (Commit451/android-arm-build-tools `platform-tools-35.0.1`, SHA-256 `c57d02d2…8cf0`, checked against the release's `SHA256SUMS`) inside a bubblewrap sandbox: read-only system, no network, writable project and `/tmp` only.


## Versions


AGP 8.11.1, Kotlin 2.2.0, Compose BOM 2025.09.00 with `material3` pinned to 1.4.0 (the BOM alone resolves 1.3.2), `compileSdk 36`, `targetSdk 35`, `minSdk 26`.

The Material 3 Expressive APIs are internal in `material3` 1.4.0, and 1.5.0-beta02 needs AGP 9.1+ and Compose 1.12. The expressive behaviors are therefore built by hand on stable APIs: spring motion (`ui/theme/Theme.kt`), the button press jiggle (`ui/components/Jiggle.kt`), the button press shape-morph (`ui/components/DriveButton.kt`), the wavy speed ring (`ui/components/SpeedGauge.kt`) and the odometer digits (`ui/components/OdometerText.kt`).


## Colors


The themes are built from hand-tuned recipes (`ui/theme/Palette.kt`): Done in the HCT color space.


## Using it


1. Download the APK from [Releases](../../releases) and install it.
2. Settings: paste a free openrouteservice key (openrouteservice.org) to get directions. Without one, drive mode still shows speed, trip and miles.
3. Settings: tap **Grant access** once so Material Drive can control the music app that is playing (Android's Notification access).
4. **Material Drive** on the Home screen starts Drive mode with no destination. Search a destination, pick a result, then **drive in style** for turn-by-turn.


## Services and data


The app needs a connection for the map, search and routing. It uses public services within their limits:

- **Map tiles:** OpenFreeMap, with data from OpenStreetMap contributors (ODbL) in the OpenMapTiles schema. The attribution is shown on every map.
- **Search:** Nominatim, at most one request per second and only on submit.
- **Routing:** openrouteservice with your own free key (2,000 directions a day, 40 a minute). The app limits its own reroutes to protect that quota.


## Known limits


- No traffic, speed limits, or lane guidance (although it shows you one step ahead which helps).
- For touch screen units: After touching the screen, the first arrow-key press highlights the selection, and you have to confirm with a second touch. (a knob-only screen is not affected). Didn't develop it because it isn't my use case. 


## Verify


The release APK is signed with my key. Certificate SHA-256:

```
dd:0f:89:01:0d:f5:62:48:ae:a2:54:24:eb:a0:21:94:65:b1:30:6f:40:9c:b4:48:53:49:e2:3c:c7:08:e9:98
```


## License


Apache License 2.0, see `LICENSE`. Third-party software and data are listed in `NOTICE`.
