# Wikar Radio roadmap

## Completed
- [x] Kotlin + Jetpack Compose Android application
- [x] Radio Browser popular station catalog and remote name search
- [x] HTTPS preference with HTTP compatibility fallback
- [x] Media3 background playback session
- [x] Persistent favorites with Room
- [x] Country and continent filters
- [x] Persistent light/dark theme
- [x] English, Russian and German UI language selector
- [x] Custom wallpaper picker with persisted image permission
- [x] On-demand stream connectivity check
- [x] Station artwork/favicon display when provided by directory

## Next integration milestone
- [ ] Android Auto media library browsing and head-unit validation
- [ ] Home-screen widget with playback controls
- [ ] Playback notification polish and end-to-end controls validation
- [ ] Full localization and accessibility review
- [ ] Stream diagnostics: codec, bitrate, response latency and retry guidance

HTTP streams are a compatibility fallback and are not encrypted. The stream check sends a small ranged GET request; it verifies server response, not continuous audio quality. Continent assignment uses a local country-name mapping and may classify uncommon country spellings as Other.
