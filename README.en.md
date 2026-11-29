<div align="center">

<img src="docs/images/w-radio-logo.png" alt="W Radio" width="260" />

# W Radio

**Android Internet Radio Player**

*Listen to radio from all over the world.*

![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![Media3](https://img.shields.io/badge/Media3-ExoPlayer-19BDEB)
![Room](https://img.shields.io/badge/Room-2.6-071525)
![License](https://img.shields.io/badge/License-MIT-yellow)
![GitHub](https://img.shields.io/badge/GitHub-Wikaar%2FOnline--radio--1.0-181717?logo=github)

<a href="https://github.com/Wikaar/Online-radio-1.0/releases/latest"><img src="https://img.shields.io/badge/⬇_Download_APK-v1.5.7-FF7A00?style=for-the-badge&labelColor=1A1A1F" alt="Download APK" /></a>

[Русская версия](README.md) · [Roadmap](docs/ROADMAP.md) · [Releases](https://github.com/Wikaar/Online-radio-1.0/releases)

<br />

<img src="docs/screenshots/banner-en.png" alt="W Radio — regions, player, equalizer" width="100%" />

</div>

---

## 📡 About

**W Radio** is an Android internet radio player. It is simple, fast and capable, built around easy search, reliable background playback and plenty of ways to personalize the look.

## ⚙️ Features

| | What it does |
|:-:|---|
| 🌍 | **Thousands of stations** from [Radio Browser](https://www.radio-browser.info/): World → continent → country → region and genre |
| 🔎 | **Search** by name and genre — with history, quick genres and paging |
| ❤️ | **Favorites** in your own order (drag & drop), recently played, export and import |
| 📶 | **Reliable player**: honest states, automatic reconnect, previous/next station |
| 🎵 | **Now playing** track in the player, notification, Android Auto and widget |
| 🌙 | **Sleep timer**, last station restored, optional autoplay |
| 🔔 | **Background playback** with notification controls |
| 🚗 | **Android Auto**: favorites, recent, popular, genres, countries, voice search, favorite button |
| 🧩 | **Home-screen widget** that resumes the last station |
| 🎚️ | **Equalizer** with presets: Flat, Bass boost, Rock, Pop, Voice, Jazz, Classical |
| 🎨 | **Themes** light / dark / system, built-in wallpapers or your own image |
| 🌐 | **Language**: system, Русский, Deutsch, English |
| 🔒 | **HTTPS first**, HLS support, stream availability check |

## 🖼️ Screenshots

<div align="center">
<table>
  <tr>
    <td align="center"><img src="docs/screenshots/en-player.png" width="200" alt="Player" /><br /><sub><b>Player</b></sub></td>
    <td align="center"><img src="docs/screenshots/en-regions.png" width="200" alt="World regions" /><br /><sub><b>World regions</b></sub></td>
    <td align="center"><img src="docs/screenshots/en-equalizer.png" width="200" alt="Equalizer" /><br /><sub><b>Equalizer</b></sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/en-drawer.png" width="200" alt="Menu" /><br /><sub><b>Menu</b></sub></td>
    <td align="center"><img src="docs/screenshots/en-wallpaper.png" width="200" alt="Wallpapers" /><br /><sub><b>Wallpapers</b></sub></td>
    <td align="center"><img src="docs/screenshots/en-language.png" width="200" alt="Language" /><br /><sub><b>Language</b></sub></td>
  </tr>
</table>
</div>

> The interface switches between English, German and Russian right in the settings — Russian screenshots are in [README.md](README.md).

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

1. Open [Releases](https://github.com/Wikaar/Online-radio-1.0/releases) (or the [Actions](https://github.com/Wikaar/Online-radio-1.0/actions) tab: the `wikar-radio` artifact with the APK of the latest successful build).
2. Download the latest APK.
3. Install it on Android 8.0+. From version 1.1.3 on, updates install over the previous version.

### Building from source

Requires JDK 17 and Gradle 8.9 (there is no Gradle Wrapper in the repository):

```bash
gradle :app:assembleDebug
```

The APK ends up in `app/build/outputs/apk/debug/app-debug.apk`. GitHub Actions builds it automatically on every push to `main` and for pull requests.

## 🚀 Roadmap

- [ ] Listening statistics
- [ ] Favorites sync (optional)

Details: [docs/ROADMAP.md](docs/ROADMAP.md).

## ⚖️ License

Released under the [MIT License](LICENSE): free to use, modify and distribute, including commercially, as long as **the author is credited** by keeping the `Copyright (c) 2026 Wikaar` notice and the license text in all copies.

## 🔗 Links

- Repository: [github.com/Wikaar/Online-radio-1.0](https://github.com/Wikaar/Online-radio-1.0)
- Releases: [github.com/Wikaar/Online-radio-1.0/releases](https://github.com/Wikaar/Online-radio-1.0/releases)

---

<div align="center">

<sub>Made with 🧡 by <a href="https://github.com/Wikaar">Wikaar</a> · 2026</sub>

</div>
