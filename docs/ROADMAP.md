# Wikar Radio roadmap

## Milestone 1 — foundation
- [x] Android project skeleton (Kotlin, Compose, Media3)
- [x] API 26 minimum SDK
- [x] Radio Browser popular stations catalog
- [x] HTTPS preferred with HTTP compatibility fallback
- [x] MediaSession playback service
- [x] GitHub Actions debug APK workflow

## Milestone 2 — product features
- [ ] Persist favorites with Room
- [ ] Search, country and continent filters
- [ ] Russian, German, English and system locale
- [ ] Light, dark and system theme persistence
- [ ] Custom wallpapers and image picker

## Milestone 3 — integrations
- [ ] Android Auto browse tree and automotive validation
- [ ] Playback notification polish and media artwork
- [ ] Home screen widget
- [ ] Stream health checks and station diagnostics

HTTP is enabled as a compatibility fallback for stations without HTTPS. HTTPS URLs are preferred. Cleartext streams are not secure.
