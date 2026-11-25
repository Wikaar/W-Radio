# Wikar Radio roadmap

## Implemented in source
- [x] Radio Browser catalog, remote search, country and continent filters
- [x] Persistent favorites with Room
- [x] English, Russian and German language selector
- [x] Persistent light/dark theme and custom wallpaper
- [x] Stream connectivity check and station artwork
- [x] Media3 playback service with MediaLibraryService browse tree for Android Auto
- [x] Android Auto media app manifest declaration
- [x] Home-screen widget with app launch and play/pause command

## Device validation still required
- [ ] Verify Android Auto discovery and browsing on a compatible head unit
- [ ] Verify widget add flow and play/pause behavior on Android launchers
- [ ] Verify lock-screen and notification controls on Android 8–15
- [ ] Validate media artwork, Bluetooth controls and audio focus on physical devices

The media library exposes Favorites (from Room) and Popular stations (Radio Browser). The widget is a compact launcher/control surface; it currently displays a generic title rather than live station metadata. HTTP streams remain a non-encrypted compatibility fallback.
