# Development Status

## Completed

- Requirements reviewed and product boundaries captured.
- Phase 0 feasibility research completed for Google Maps Platform, Google 3D Tiles, Cesium Android rendering, Android location policy, and Mapbox as an alternative.
- Initial architecture, privacy model, spatial schema, route/replay design, and V0.1 acceptance tests documented.
- Added `wayback-android`, an independent native Android V0.1 foundation with an explicit foreground-location flow, local SQLite trip/point persistence, pause/stop notification actions, trip history, manual Memory Points, and local text search.
- Strictly compiled the Android runtime Java sources against Android API 36 and linked the manifest/resources with Android's `aapt2`; both checks pass without warnings or errors.
- Selected MapTiler as the non-Google primary map provider. The Android module now declares the MapTiler SDK, secure ignored local-key loading, internet/hardware-acceleration requirements, and a provider-neutral Apple-Maps-like visual contract. No MapTiler key has been stored in the project.

## Currently working

- Preparing the no-Google-cost Cesium-on-Android renderer proof (Risk A). No Google Cloud billing/account configuration will be created or changed.
- Tooling audit completed: Unity 6000.5.9f1 with Android Build Support, Android SDK/NDK, OpenJDK, and ADB is installed and available through the Unity editor.
- Created `cesium-proof`, an isolated Unity project with an open 3D Tiles test scene and a synthetic route replay. Unity project initialization succeeded.
- Added an additive Cesium world-context bootstrap: configured Cesium ion projects stream World Terrain, OSM Buildings, and OpenStreetMap road/place imagery; the original public Delaware tileset remains the no-token fallback.
- Added renderer-independent location-sample contracts only. No device location, Android permission, tracking, persistence, AI, or VR feature has been enabled.
- Phase 1A physical-device verification gates have been defined: cold start/APK size, HTTPS tileset streaming, synthetic route/cursor rendering, and lifecycle/network recovery.
- Editor-level rendering has passed: the public 3D Tiles scene, purple/cyan synthetic route, and animated yellow cursor render together in Unity. This is not yet a physical Android pass.
- Full Android APK packaging is pending because no complete local Gradle distribution is installed. The official Gradle download reached its redirect but the GitHub transfer was reset; no partial tool is treated as usable.

## Known issues / risks

- A Unity-hosted Cesium module adds application size, lifecycle, and Kotlin/Unity bridge complexity; it is a prototype gate, not yet an approved production dependency.
- No current local tooling blocker for the Phase 1A Cesium Android proof.
- Unity Hub currently has no activated license, preventing a new Unity editor/package-manager build verification of the Cesium proof.
- The current project cache includes Cesium and a prior Android build log records a successful build. A fresh batch Unity package-resolution attempt previously failed when it could not reach GitHub, so a fresh compile must be verified with normal network access.
- Google Maps 3D SDK for Android is experimental (pre-GA), so it remains a separate candidate, not the current baseline.
- Photorealistic/3D coverage, device GPU capability, connectivity, and provider availability vary by location.
- Android/Google Play background-location approval requires a core, clearly disclosed use case; it cannot be assumed during release.
- Offline use can preserve personal route data but cannot imply offline availability of Google 3D/map content.

## Architectural decisions

- Preserve raw and simplified *actual* route samples; never substitute a newly calculated route for historical travel.
- Keep personal data local-first and encrypted. Provider content remains transient and subject to provider terms.
- Separate rendering validation (Cesium + non-Google 3D Tiles) from geographic-provider validation (Google 3D data).
- Start stop/place detection with deterministic dwell-time and spatial-clustering logic, not an LLM or neural model.
- Use structured spatial retrieval before any optional AI response generation.

## Next tasks

1. Obtain a complete Gradle distribution, build/install `wayback-android`, then run the real-device foreground-location acceptance checklist.
2. Add encrypted database-key management, trip-stop segmentation, replay, and date/place structured retrieval after device-level recording is verified.
3. Configure a restricted Cesium ion development token and verify the live terrain/buildings/road stack in Editor and on a physical Android device once Unity is licensed.
4. Inspect (read-only) whether an existing Google Cloud project already has billing attached; do not enable billing.
