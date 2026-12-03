# WAYBACK Android V0.1

The native Android product shell for WAYBACK. It is deliberately separate from `../cesium-proof`, which remains a disposable 3D renderer proof.

## Included in this foundation

- Explicit foreground-location permission request and a visible, pausable foreground tracking service.
- Local SQLite storage for actual chronological trip samples and manual Memory Points.
- Conservative sample-quality gate; it rejects poor accuracy and avoids writing duplicate near-identical samples.
- A live status screen, local trip history, memory-point creation/deletion, and local text search.
- No background-location request, cloud sync, AI transmission, provider API key, Google Cloud change, or user data upload.

## MapLibre map layer

WAYBACK uses **MapLibre Native** as its non-Google map renderer. MapTiler is initially used only for live vector tiles and styling. This keeps the app free to migrate to another tile provider or self-hosted/offline tiles later. Cesium remains an optional 3D renderer proof only.

The MapLibre dependency is declared, while the MapTiler style key is intentionally not in source control. To enable live maps, create `local.properties` in this folder and add:

```properties
MAPTILER_API_KEY=your_key_here
```

Use a restricted MapTiler key. Do not paste it into chat or commit it. Until a key is present, the app still builds but does not attempt to render provider map data.

## Important limits

This is a source-complete Phase 2 foundation, not a finished Play Store release. Real-device testing is still mandatory for location, battery, notification, lifecycle, and route alignment. The separate Cesium proof cannot be verified until the Unity license/package manager issue is resolved.

## Build and test

Open the `wayback-android` folder in Android Studio with JDK 17 and Android SDK Platform 36, then run the `app` configuration on an Android 8.0+ device or emulator. Grant location and notification permission when asked, open **Live**, and confirm that the map appears and can be panned/zoomed.

A debug package has been built and package-validated at `app/build/outputs/apk/debug/app-debug.apk`. The live basemap requires your local MapTiler key and an internet connection; the local trip and Memory Point records never leave the device.
