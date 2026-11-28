# W Radio — Premium Black & Orange design system

## Product
W Radio — Android internet radio for stations around the world.
Tagline: “Твоё радио. Весь мир в одном приложении”.
Visual direction: Premium Black & Orange.

## Screen map
01 Splash
02 Home / Now Playing
03 World overview
04 Continents
05 Countries
06 Regions
07 Cities
08 Station list
09 Station details
10 Global search
11 Filters
12 Favorites
13 Recently played
14 Language
15 Theme
16 Wallpaper gallery
17 Player settings
18 Sleep timer
19 Equalizer
20 Notification
21 Android Auto
22 Widget
23 About

## Core visual behavior
- Background #08090B; surface #171A20; raised surface #20242B.
- Orange #FF7A00 and amber #FFB02E are reserved for active states and accents.
- Primary text #F5F6F7; secondary text #AEB4BE; silver #D8DDE5; divider #303640.
- Use orange/amber glow only on active controls; no pink or unrelated accent colors.
- Keep typography readable, controls accessible, and spacing comfortable.
- Player artwork sits in a rounded frame with an orange-to-amber edge.
- The player includes station artwork, station/country/genre metadata, playback state, favorite/share/sleep timer/equalizer actions, transport controls, volume, and an audio visualizer.
- Support idle, connecting, buffering, playing, paused, error, and offline states.
- Secondary screens retain a compact mini-player while audio is active.

## Navigation
Bottom-level destinations: Home, World, Search, Favorites, Settings.
A mini-player appears above navigation when a station is playing.
World catalogue hierarchy: World → Continent → Country → Region → City → Stations.

## Catalog and data
Use Radio Browser API data. Do not fabricate station counts, ratings, or metadata.
Use lazy loading, debounce search, visible active filter chips, reset/retry actions, and explicit empty/error states.
Filter only by fields actually supplied by the API: country, region, language, genre/tag, codec/bitrate, protocol, and availability.

## Persistence and settings
- Room for favorites and recently played stations.
- Export/import with validation and clear errors.
- Language: System / Русский / Deutsch / English.
- Theme: System / Light / Dark.
- Built-in and user wallpapers.
- Player recovery and buffering settings.
- Sleep timer presets: 15 / 30 / 45 / 60 / 90 minutes.
- Equalizer controls only when a real Android AudioEffect is available.

## Components
WBrandMark, StationArtwork, AudioVisualizer, PrimaryPlayButton, StationRow, MiniPlayer, FilterChip, SectionHeader, EmptyState, ErrorState, LoadingSkeleton, SettingsRow.

## Android implementation assumptions
Kotlin, Jetpack Compose, Material 3, Media3, MediaLibraryService, Room, DataStore, Coil, Radio Browser API. Min SDK 26. Prefer HTTPS; support HTTP streams through the existing network security configuration.
