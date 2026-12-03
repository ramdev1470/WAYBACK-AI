# WAYBACK AI

WAYBACK AI is an Android-first, privacy-first personal spatial-memory app. It records the device owner's consented location history, preserves the route actually travelled, and overlays that history onto an interactive geographic world.

> You may forget the place. WAYBACK remembers how you got there.

## Current state

The repository contains two deliberately separate workstreams:

- `cesium-proof/` — a Unity/Cesium Android renderer proof with a synthetic route. It is not the product system of record.
- `wayback-android/` — the native Android V0.1 foundation: foreground-only consented tracking, local trip-point storage, trip history, manual Memory Points, and local memory search.

The approved technical direction, product boundaries, data model, and V0.1 acceptance criteria are in [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## Proposed V0.1 stack

- Kotlin, Jetpack Compose, Android SDK 26+ (target current Play requirement at implementation time)
- Google Maps SDK for Android as a later stable 2D/tilted-building fallback
- Cesium for Unity, embedded as an Android 3D module, for a non-Google-cost rendering proof
- Fused Location Provider and a user-visible location foreground service
- Room/SQLite with encrypted application data; Android Keystore-managed database key
- Hilt, Coroutines/Flow, WorkManager, and DataStore

First prove Cesium can render, follow a geographic route, and replay it on Android using non-Google 3D Tiles. The product must remain useful with a normal map fallback when 3D is unavailable or fails.

## Implementation prerequisites

No Google Cloud billing account or API key is needed for the initial Cesium rendering proof. Google access is a later decision gate only after that proof succeeds.

Potential later Google services:

- Maps SDK for Android
- Maps 3D SDK for Android (experimental; gated)
- Places SDK for Android (only when place enrichment is enabled)

## Build and test

Open `wayback-android/` in Android Studio with JDK 17 and Android SDK Platform 36, then build `app`. Its Java source and Android resources have been checked directly against the installed Android 36 SDK with warnings promoted to errors. A physical Android device is still required for location, notification, lifecycle, battery, and route-alignment verification.

## Product boundaries

WAYBACK is not a camera, AR, SLAM, computer-vision, or building-reconstruction product. It stores personal location-derived data only after explicit consent; provider map/3D content is rendered live and is not copied into the personal database.
