# WAYBACK implementation handoff

## Current scope

The Unity/Cesium proof remains intact as a separate 3D experiment. The Android module is the product foundation: a local-first location recorder with a MapLibre live-map screen. It intentionally does not include AI, VR, cloud sync, background location, or a Google Maps dependency.

## Implemented map layer

- `app/build.gradle.kts` declares MapLibre Native Android 13.7.1 and passes the local MapTiler style key to the app at build time.
- `app/src/main/AndroidManifest.xml` declares the network permission and hardware acceleration required for live map rendering, in addition to the foreground location permissions.
- `app/src/main/java/ai/wayback/app/MainActivity.java` creates and disposes the MapLibre view with the activity lifecycle, requests a MapTiler streets style, and starts at the last permitted device location (or a safe overview while no location is available).
- `app/src/main/java/ai/wayback/app/map/MapVisualStyle.java` holds the product visual direction and initial provider style endpoint.
- `local.properties` is the only place for the real `MAPTILER_API_KEY`. It is ignored. `local.defaults.properties` is deliberately blank.

## Supporting Android foundation

- `app/src/main/java/ai/wayback/app/tracking/LocationTrackingService.java` records foreground-only samples after the user starts tracking.
- `app/src/main/java/ai/wayback/app/data/WaybackDatabase.java` stores trips, samples, and manually-created Memory Points locally.
- `.gitignore` prevents local keys, build output, and Gradle cache data from being committed.

## Verification completed

On 2 December 2026, the app was compiled offline after dependencies were resolved:

```text
:app:assembleDebug — BUILD SUCCESSFUL
```

The resulting package is `app/build/outputs/apk/debug/app-debug.apk`. Android package validation confirms application id `ai.wayback.app`, minimum Android API 26, target API 36, the expected permissions, and native libraries for common Android device architectures.

## Real-device smoke test

1. Open `wayback-android` in Android Studio and run the `app` configuration on a phone with Android 8.0 or newer.
2. Grant precise/approximate location and notification permission when prompted.
3. Open **Live**. With internet available, the map should load and start near the last known phone location; it can be panned and zoomed.
4. Start foreground tracking, move briefly, then stop. Confirm the trip appears under **Trips**.
5. Add a Memory Point and find it through **Search**.
