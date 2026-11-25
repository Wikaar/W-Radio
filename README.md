<div align="center">

![Wikar Radio](docs/images/readme-banner-en.svg)

# Wikar Radio

**Internet radio from around the world — in one Android app.**

[Русская версия](README.ru.md) · [Roadmap](docs/ROADMAP.md) · [Releases](https://github.com/Wikaar/Online-radio-1.0/releases)

![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white)
![Media3](https://img.shields.io/badge/Playback-Android%20Media3-00A8E8)
![License](https://img.shields.io/badge/License-not%20specified-lightgrey)

</div>

## About

Wikar Radio is an Android internet radio player built with Kotlin and Jetpack Compose. It connects to the Radio Browser directory so you can discover stations, search by name, narrow results by country or continent, and keep your favorite stations close at hand.

The project is under active development. Features marked as implemented are present in the source code; Android Auto, the home-screen widget, notification controls and other platform integrations still require validation on compatible physical devices.

## Features

- **Worldwide station directory** powered by Radio Browser.
- **Search and discovery** by station name, with country and continent filters.
- **Favorites** stored locally with Room.
- **Background playback** using Android Media3.
- **Language selection**: English, Russian and German.
- **Appearance options**: light/dark theme and a custom wallpaper selected from the device gallery.
- **Station artwork** when a station provides a favicon.
- **Stream check** to make a basic connectivity request to a station stream (this is not a guarantee of audio quality or uninterrupted playback).
- **Android Auto media library integration** implemented in source; compatibility and browsing must be checked in a real vehicle/head unit.
- **Home-screen playback widget** implemented in source; launcher behavior must be checked on a real device. The current widget uses a generic title rather than live track metadata.

## Screenshots

Real application screenshots will be added here after the current build is restored and the screens are captured on a device. We are intentionally not using concept mockups as if they were screenshots of the running app.

## Technology stack

| Component | Technology |
|---|---|
| Language | Kotlin 2.0.21 |
| UI | Jetpack Compose + Material 3 |
| Playback | AndroidX Media3 / ExoPlayer |
| Background media session | Media3 MediaLibraryService |
| Local favorites | Room 2.6.1 |
| Station directory | Radio Browser API |
| Artwork loading | Coil 2.7.0 |
| Build | Gradle 8.9, Android Gradle Plugin 8.7.3, JDK 17 |

## Requirements

- Android 8.0 (API 26) or newer.
- Internet connection to browse the station directory and stream radio.

## Build from source

1. Clone this repository.
2. Open the project in Android Studio with JDK 17 configured.
3. Allow Gradle to sync.
4. Build the debug APK:

```bash
./gradlew assembleDebug
```

The APK is normally generated at `app/build/outputs/apk/debug/app-debug.apk`. GitHub Actions is configured to build a debug APK on pushes and pull requests. Check the Actions tab for the latest build result before installing an artifact.

## Project status

The current source snapshot is **0.4.0**. The Android Auto media library and home-screen widget have been added to the source, but device validation is still outstanding. See the [roadmap](docs/ROADMAP.md) for implemented items and pending checks.

## Privacy and network notes

Wikar Radio needs internet access to retrieve station listings and play streams. Station directory information is provided by Radio Browser. Some stations may still use plain HTTP; in that case stream traffic is not encrypted. The app's stream check only tests basic server reachability and does not certify the station or stream.

## License

No open-source license has been specified yet. Until a license is added, the repository should not be assumed to grant permission to reuse, modify or redistribute the code or artwork.

---

<div align="center">

**Wikar Radio** · Built for radio lovers.

</div>
