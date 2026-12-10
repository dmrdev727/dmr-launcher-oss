![DMR Launcher Feature Banner](/dmr_launcher_oss_feature.png)


# DMR Launcher OSS 

A clean, lightweight, and highly customisable open-source Android home screen launcher built with Kotlin and Jetpack Compose.

**DMR Launcher OSS** is designed for speed, accessibility, minimal battery and storage usage, and complete privacy: it declares no `INTERNET` permission, includes zero proprietary SDKs or analytics, and stores all customisations locally on your device. </br>

<!--[![Donate using Liberapay](donate.svg)](https://liberapay.com/dmrdev727/donate)
-->

<p align="center">
  <a href="https://liberapay.com/dmrdev727/donate" target="_blank" rel="noopener noreferrer">
    <img src="https://liberapay.com/assets/widgets/donate.svg" alt="Donate" width="100">
  </a>
</p>

## Key Features

- **Customisable Home Dock & Folders**: Configure 3–7 dock slots across 0–10 rows, create nested dock folders with configurable column grids, and toggle empty slot visibility or quick action buttons.
- **Multi-Widget Home Support**: Host Android system and third-party widgets with Single, Carousel, Stacked, Side-by-Side, 2x2 Grid, or 1+2 Grid layouts, plus live widget previewing in Settings.
- **Flexible App Drawer**: Switch between Horizontal Grid, Vertical Grid, and Vertical List layouts with custom portrait/landscape row and column counts, customisable app categories, and pinned or hidden applications.
- **Fast Local Search**: Search installed apps, dynamic/pinned app shortcuts, website shortcuts, launcher settings, device settings, and deep app activities locally. Web queries delegate directly to your default browser (with DuckDuckGo fallback).
- **Website & Pinned Shortcuts**: Create custom website bookmarks in your drawer or dock and accept `Add to Home` pinned shortcuts and PWAs from browsers.
- **Visual Customisation & Accessibility**: Supports dark/light/system themes, solid colours, system wallpaper with gradient tinting, adaptive icon shapes (Circle, Squircle, Rounded Square, Hexagon, Flower, Teardrop, Square), monochrome themed icons, custom font sizing, TalkBack semantics, and full D-pad/keyboard/controller navigation.
- **Wellbeing & Display Protection**: Optional OLED burn-in pixel shifting and configurable icon saturation deterrent for frequently launched apps.
- **Privacy-First Notification Indicators**: Optional on-device notification dot or icon outline badges via Android's `NotificationListenerService` with per-category and per-app filtering.
- **Full JSON Backup & Restore**: Export and import your complete dock, folders, categories, website shortcuts, hidden apps, and preferences locally.

## Privacy & Open-Source Guarantees

- **Zero Proprietary Dependencies**: Built exclusively with open-source AndroidX, Jetpack Compose, Room, and Kotlin libraries. No Google Play Services, no Firebase, and no closed-source binaries.
- **No Tracking or Telemetry**: Zero analytics, crash reporting, or advertising SDKs.
- **Offline by Design**: The app requests no network permission (`INTERNET`). Web searches and external links open via standard Android intents in your chosen browser.

## Building from Source

1. Clone the repository and check out the latest tagged release for a stable, reproducible build (`main` may contain untested work-in-progress changes):
   ```bash
   git clone https://github.com/dmrdev727/dmr-launcher-oss.git
   cd dmr-launcher-oss
   git checkout "$(git tag --sort=-v:refname | head -n 1)"
   ```
2. Open the project in Android Studio or build with Gradle (JDK 17+ / Android SDK 36):
   ```bash
   # Unsigned release APK (matches the reproducible F-Droid build)
   ./gradlew assembleRelease

   # Or build an installable debug APK
   ./gradlew assembleDebug
   ```
3. Run the local Robolectric unit test suite:
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```

## Support Development

If you find DMR Launcher OSS useful and would like to support ongoing maintenance and development, you can donate via [Liberapay](https://liberapay.com/dmrdev727).

## Licence

DMR Launcher OSS is free software licensed under the **GNU General Public License v3.0 (GPLv3)**. See the [LICENSE](LICENSE) file for details.


