# Wikar Radio roadmap

## Milestone 1 — foundation
- [x] Android project skeleton (Kotlin, Compose, Media3)
- [x] API 26 minimum SDK
- [x] Radio Browser popular stations catalog
- [x] HTTPS preferred with HTTP compatibility fallback
- [x] MediaSession playback service
- [x] GitHub Actions debug APK workflow

## Milestone 2 — product features
- [x] Persist favorites with Room
- [x] Search stations through Radio Browser API
- [x] Country filter
- [x] Persist light/dark theme
- [ ] Continent filter
- [ ] Russian, German, English and system locale
- [ ] Custom wallpapers and image picker

## Milestone 3 — integrations
- [ ] Android Auto browse tree and automotive validation
- [ ] Playback notification polish and media artwork
- [ ] Home screen widget
- [ ] Stream health checks and station diagnostics

## Notes
HTTP is enabled as a compatibility fallback for stations without HTTPS. HTTPS URLs are preferred. Cleartext streams are not secure.
