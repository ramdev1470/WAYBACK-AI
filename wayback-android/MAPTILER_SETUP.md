# MapLibre + MapTiler setup for WAYBACK

## What is already configured

- MapLibre Native Android `13.7.1` is declared in `app/build.gradle.kts`.
- MapLibre renders the map. MapTiler provides the initial live vector-map style only.
- The Android app has internet permission and hardware acceleration enabled.
- `MAPTILER_API_KEY` is read only from ignored `local.properties`, then made available at build time as `BuildConfig.MAPTILER_API_KEY`.
- The key is intentionally absent from this repository and from `local.defaults.properties`.

## One-time user action

1. Create a MapTiler account and create a restricted API key.
2. In this `wayback-android` folder, create `local.properties`.
3. Add `MAPTILER_API_KEY=your_key_here`.
4. Open `wayback-android` in Android Studio, run the `app` configuration, then choose **Live**. The map needs an internet connection to load its style and tiles.

## Verification completed

- The debug Android package was compiled and package-validated on 2 December 2026.
- The package targets Android API 36 and supports Android API 26 and later.
- On a physical device, verify that the map loads, can be panned and zoomed, and that the foreground location permission flow works.

## Intended visual design

Use a light, muted streets style with clear blue water, restrained park green, understated 3D buildings, and sparse labels. WAYBACK-owned elements remain visually distinct: chronological route gradient from purple to cyan, yellow replay cursor, and calm bottom-sheet controls. This is inspired by the clarity of modern native mapping products, not a copy of another provider's branding or assets.

## Privacy boundary

MapTiler supplies live basemap content. WAYBACK owns and stores only its user's consented trip points and Memory Points. Do not transmit full location history to Gemini or any third party as part of normal map rendering.
