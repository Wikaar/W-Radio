<div align="center">

<img src="docs/images/wikar-radio-logo.png" alt="Wikar Radio" width="160" />

# W-Radio

**Android Internet Radio Player**

*Listen to radio from all over the world.*

![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![Media3](https://img.shields.io/badge/Media3-ExoPlayer-19BDEB)
![Room](https://img.shields.io/badge/Room-2.6-071525)
![License](https://img.shields.io/badge/License-MIT-yellow)
![GitHub](https://img.shields.io/badge/GitHub-Wikaar%2FOnline--radio--1.0-181717?logo=github)

[Русская версия](README.md) · [Roadmap](docs/ROADMAP.md) · [Releases](https://github.com/Wikaar/Online-radio-1.0/releases)

</div>

---

## 📡 About

**Wikar Radio** is an Android internet radio player. It is simple, fast and capable, built around easy search, reliable background playback and plenty of ways to personalize the look.

## ⚙️ Features

- ✅ Thousands of stations ([Radio Browser](https://www.radio-browser.info/)): World → continent → country → region and genre
- ✅ Search by name and genre with history, quick genres and paging
- ✅ Favorites with your own order (drag & drop) and recently played
- ✅ Honest player states, automatic reconnect, previous/next station
- ✅ Last station restored, optional autoplay, sleep timer
- ✅ Background playback with notification controls
- ✅ Android Auto: favorites, recent, popular, countries, voice search
- ✅ Home-screen widget that resumes the last station
- ✅ Light / dark / system theme, built-in wallpapers or your own image
- ✅ Language: system, Русский, Deutsch, English
- ✅ HTTPS first, HLS support, stream availability check
- ✅ Now playing track in the player, notification, Android Auto and widget
- ✅ Equalizer with presets
- ✅ Favorites export and import

## 🖼️ Screenshots

Screenshots of the running app will be added here once they are captured on a device.

## 🧩 Tech stack

- **Kotlin**
- **Jetpack Compose** (Material 3)
- **Android Media3** (ExoPlayer)
- **Room Database**
- **Radio Browser API**
- **Coil** (image loading)
- **Android Auto** (MediaLibraryService)
- **Widget** (home-screen widget)

## ⬇️ Installation

1. Open [Releases](https://github.com/Wikaar/Online-radio-1.0/releases) (or the [Actions](https://github.com/Wikaar/Online-radio-1.0/actions) tab: the `wikar-radio-debug` artifact of the latest successful build).
2. Download the latest APK.
3. Install it on Android 8.0+. From version 1.1.3 on, updates install over the previous version.

### Building from source

Requires JDK 17 and Gradle 8.9 (there is no Gradle Wrapper in the repository):

```bash
gradle :app:assembleDebug
```

The APK ends up in `app/build/outputs/apk/debug/app-debug.apk`. GitHub Actions builds it automatically on every push to `main` and for pull requests.

## 🚀 Roadmap

- [ ] Current track title (ICY metadata) in player and widget
- [ ] Equalizer and sound settings
- [ ] Favorites sync (optional)

Details: [docs/ROADMAP.md](docs/ROADMAP.md).

## ⚖️ License

Released under the [MIT License](LICENSE): free to use, modify and distribute, including commercially, as long as **the author is credited** by keeping the `Copyright (c) 2026 Wikaar` notice and the license text in all copies.

## 🔗 Links

- Repository: [github.com/Wikaar/Online-radio-1.0](https://github.com/Wikaar/Online-radio-1.0)
- Releases: [github.com/Wikaar/Online-radio-1.0/releases](https://github.com/Wikaar/Online-radio-1.0/releases)
