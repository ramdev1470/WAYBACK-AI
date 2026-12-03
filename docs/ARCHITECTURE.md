# WAYBACK AI — Phase 0 Architecture & Feasibility

**Status:** revised for a no-Google-cost 3D prototype gate.

## Executive decision

Build the product shell natively in Kotlin and Jetpack Compose, but do **not** attach a Google billing account to answer whether Cesium can deliver the 3D experience. First build a contained Android 3D proof using **Cesium for Unity**, an Android-supported Cesium runtime, and non-Google 3D Tiles. This answers Risk A—rendering, streaming, route overlay, camera control, device performance, and lifecycle—without the Google data dependency.

Only if Risk A passes, decide Risk B independently: whether to enable the Google Map Tiles API's Photorealistic 3D Tiles. Google also has a native Maps 3D SDK for Android, but it is experimental and a distinct alternative; it must not prematurely determine the Cesium architecture decision. The eventual product retains a provider-neutral renderer interface and a standard 2D fallback.

## Provider evaluation

| Option | Suitability | Decision |
| --- | --- | --- |
| Cesium for Unity on Android | Supports ARM64/x86-64 Android Player builds; can load standards-based 3D Tiles. Requires a Unity module and native bridge. | **Risk A prototype** |
| Google Maps SDK for Android | Stable Android map, camera, route overlays, POIs and available 3D buildings. Billing setup is required before use. | **Later 2D fallback candidate** |
| Google Maps 3D SDK for Android | Native Android photorealistic 3D map, camera paths, markers, polylines and models. Pre-GA/experimental. | **Separate later comparison** |
| Google Map Tiles API / Photorealistic 3D Tiles | Compatible with Cesium, but requires billing, key, attribution, policy compliance, and network streaming. | **Risk B only after approval** |
| Mapbox Maps SDK Android | Strong native styling, terrain, 3D buildings and documented offline region support. Separate commercial terms, migration work, and provider consistency trade-offs. | **Contingency provider** |

### Non-negotiable provider constraints

- Google map/3D content must not be prefetched, indexed, extracted, or persisted for offline use. Honor provider cache headers and always display required Google Maps and data-provider attributions.
- Do not create, attach, or change a Google Cloud billing account during the Cesium proof. If Google is approved later, use a restricted Android API key in ignored local configuration; never source-control it.
- Maps 3D Android is experimental. Pin its version, run a compatibility test before every upgrade, and use remote configuration to disable it without an app release.
- 3D availability is not universal. Lack of coverage is a normal, honest fallback condition—not an error to conceal with fabricated geometry.

## System architecture

```text
Compose UI
  ├─ Map / Timeline / Memories / Search
  └─ Live, History, Replay, Explore view models
             │
Domain layer
  ├─ Location sampling + quality filter
  ├─ Trip & actual-route engine
  ├─ Stop/place engine
  ├─ Replay controller
  └─ Structured spatial query engine
             │
Data layer                                  World adapters
  ├─ Encrypted Room/SQLite                   ├─ CesiumUnityRenderer (Risk A)
  ├─ Keystore key manager                    ├─ Google3DTilesAdapter (Risk B, disabled)
  ├─ Local media vault                        └─ FutureProviderAdapter
  └─ Repositories
```

The renderer receives personal overlays as application-owned geometry and metadata. It never becomes the system of record. `WorldRenderer` exposes capabilities (`supportsPhotorealistic3D`, `supportsReplayCamera`, `isOnline`) so the UI chooses a truthful level of detail.

### Risk A — Cesium Android proof

Create a minimal Unity project using Cesium for Unity and package it as an Android library/player hosted by a Compose `AndroidView` bridge. Use a public standards-compliant 3D Tiles sample served from a controlled test endpoint or bundled sample where licensing permits; do not use Google or Cesium ion credentials. Kotlin supplies a small synthetic chronological route. Unity renders an origin-aligned polyline/cursor and accepts camera/playback commands.

Pass only if a physical ARM64 Android device demonstrates load/error states, free-look and follow camera, route-cursor interpolation, pause/speed/scrub, rotation/lifecycle recovery, and graceful network failure. Record APK size, memory, cold start, sustained frame pacing, and device temperature/battery observation. If it fails, evaluate native Google Maps 3D or a 2.5D map renderer instead; do not pay Google to mask a renderer failure.

| Phase 1A verification test | Pass condition |
| --- | --- |
| Cold start & APK size | APK installs and launches on a physical 64-bit ARM Android device without unreasonable size growth. Record the final APK size and cold-start observation. |
| Tileset streaming | Delaware 3D buildings stream over HTTPS through `Cesium3DTileset`. |
| Synthetic route & cursor | Purple/cyan route and animated yellow cursor render correctly above the streamed scene. |
| App lifecycle | Pause/resume and deliberate network interruption recover gracefully without a Cesium native tile-streaming-worker crash. |

### Risk B — Google 3D data decision

Google's Photorealistic 3D Tiles are an Enterprise SKU. Current global pricing lists **1,000 free monthly billable events**, then **US$6 per 1,000** in the first paid tier. A root tileset request is quota-counted; a timed session can make renderer tile requests for up to three hours. The current documentation requires billing plus an API key. No Google request is needed before Risk A passes. If approved later, use a restrictive daily quota and budget alert for a small explicit test allowance.

## Android and location design

### Permissions and service

1. Ask for foreground coarse/fine location only after the user starts the map or tracking feature.
2. Ask separately for background location only after the user enables “Track journeys in background” and sees a clear benefit/disclosure screen. Android 11+ rejects combined foreground/background requests.
3. While tracking, run a user-visible foreground service declared with `foregroundServiceType="location"`, with a persistent notification containing Pause and Stop actions.
4. If background permission is denied, track only during active foreground use. This is a supported product mode, not a failure.

### Adaptive sampling

| State | Request profile | Storage rule |
| --- | --- | --- |
| Stationary | balanced, batched / significant-change checks | save a confirmed dwell transition only |
| Walking/cycling | balanced, about 10–20 s with displacement gate | keep turns and quality samples |
| Vehicle | high accuracy, about 3–8 s with displacement gate | preserve curve/turn fidelity |
| Poor accuracy | do not infer a sharp route segment | retain diagnostic quality record only when needed |

The precise numbers are initial device-test hypotheses, not battery-performance claims. The engine uses accuracy, elapsed time, distance, bearing change, speed, and movement state to decide whether a point is meaningful. It rejects impossible jumps and smooths display coordinates with a lightweight Kalman filter; raw accepted measurements remain retained for auditability.

## Spatial data model

Use Room/SQLite with WGS84 coordinates stored as `REAL` latitude/longitude and an R-tree companion index for point/bounding-box queries. Keep geometry simple and owned by WAYBACK.

| Entity | Purpose / key fields |
| --- | --- |
| `Trip` | id, startedAt, endedAt, state, distanceM, source, privacyClass |
| `TripPoint` | tripId, sequence, time, lat, lon, accuracyM, altitudeM?, speedMps?, bearingDeg?, movementState |
| `RouteGeometry` | tripId, encoded simplified polyline, simplificationToleranceM, direction = chronological |
| `Stop` | tripId, arrivedAt, departedAt, centroid, confidence, dwellSeconds |
| `Place` | id, canonical centroid, user name, optional providerPlaceId, first/last visit, confidence |
| `Visit` | placeId, tripId, arrivedAt, departedAt, duration, confidence |
| `MemoryPoint` | id, coordinates, title, note, tags, createdAt, privacyClass |
| `Tag` / joins | normalized user-assigned metadata |
| `SearchIndex` | normalized local tokens and structured time/place references; optional embeddings later |

Provider place IDs may be stored if permitted, but provider names, addresses, photos, and place details are fetched/displayed subject to current provider terms. Personal labels and coordinates remain first-class even without an enriched provider match.

## Trip, stop, and place logic

- Start a candidate trip after sustained movement beyond an accuracy-adjusted displacement threshold.
- End it after a stationary dwell threshold, then finalize asynchronously only after a short grace period.
- Persist ordered accepted samples first. Generate a simplified polyline second; the polyline is merely a rendering projection of the actual record.
- Detect stops by grouping consecutive points within a radius scaled by accuracy and requiring a minimum dwell duration.
- Reconcile stops to places through spatial clustering (initially DBSCAN-like deterministic clustering with time/accuracy gates). Repeated observations raise confidence; uncertain candidates remain unlabeled until the user saves or dismisses them.

## Live, history, and replay

**Live:** render current filtered location, bearing, chronological route-so-far, and personal pins. The camera may follow only with explicit user control; manual pan exits follow mode.

**History:** load stored `TripPoint`/`RouteGeometry`, stops and visits. Never call a routing API to replace route geometry. A separately requested computed route must be visibly labelled “Suggested route,” not “Your historical route.”

**Replay:** interpolate by recorded timestamps (or rescaled elapsed time), move a route cursor chronologically, update camera bearing from the next meaningful segment, and synchronize stop/timeline events. Controls: play, pause, scrub, 0.5×/1×/2×/4×, reset, follow/free-look. If the 3D renderer is unavailable, retain identical replay semantics in 2D/tilted mode.

## Privacy and security

- Local-first by default; cloud sync is out of V0.1.
- Encrypt the database and personal media vault at rest with keys protected by Android Keystore. Require a user-chosen device lock for sensitive-mode setup; do not invent cryptography.
- Explicit tracking state, persistent notification, pause/stop controls, and clear retention/deletion controls are mandatory.
- Support deletion of a trip, place, Memory Point, date range, and all data; cascade and vacuum data safely. Export a portable, documented user-data bundle.
- Do not transmit raw history to an LLM. V0.1 search runs locally over structured data.
- Publish a privacy policy and complete Google Play Data Safety disclosures before distribution.

## AI spatial memory strategy

V0.1 implements deterministic query understanding plus structured retrieval: date/time phrase → time range; place/tag words → local index; “where did I go” → ranked trips/stops. Results include evidence (trip time, duration, coordinates/place label) and uncertainty.

An optional later LLM receives only retrieved, minimized records and must answer from them. Its response layer must return “I found several possibilities” when ranking confidence is low and must never invent a visit.

## V0.1 scope and acceptance tests

### In scope

1. Permission flow, visible tracking state, foreground and optional background tracking.
2. Current location, heading, actual travelled route, local persistence, and historical-trip list.
3. Manual Memory Points; conservative stop candidates.
4. Live/history/replay views in 2D baseline, with an optional 3D scene on eligible devices/coverage.
5. Local “Where did I go earlier?” retrieval for a stored trip.

### Acceptance gates

| Gate | Demonstrable result |
| --- | --- |
| Map alignment | On a real device, current position and heading are plausible against the visible map; no fabricated 3D claim. |
| Actual route | A walking or driving test trip stores chronological samples and shows its observed path after an app restart. |
| Stop/memory | A dwell stop becomes a reviewable candidate; a user can create, edit, find, and delete a Memory Point. |
| Replay | Playback follows the recorded direction with pause, speed, scrub, and stop markers in both baseline and available 3D modes. |
| Privacy | Tracking is obvious, pause works, denied background permission is handled, and deleted trip data no longer appears in search/map. |
| Resilience | Route recording survives temporary network loss; the UI uses map/3D fallback rather than losing personal data. |
| 3D prototype | On an eligible real device/location, the 3D SDK renders the world and personal route overlay with visible attribution and no unacceptable frame instability. |

## Delivery sequence

1. **Phase 1A:** Cesium-on-Android proof using non-Google 3D Tiles, a synthetic route, and physical-device measurements. No Google Cloud changes.
2. **Phase 1B (decision gate):** read-only review of existing Cloud billing state and the Google 3D Tiles allowance; only then approve or reject a constrained Google 3D trial.
3. **Phase 2:** foreground tracking, adaptive sampler, encrypted persistence, raw sample diagnostics.
4. **Phase 3:** trip segmentation, route generation, history map, replay controller.
5. **Phase 4:** stop/place engine, Memory Points, timeline and structured search.
6. **Phase 5:** provider-backed 3D only if both proof gates pass.
7. **Phase 6+:** optional grounded AI, familiarity, sync, provider alternatives.

Each phase ends with build verification, automated tests where feasible, real-device evidence where required, and an update to `DEVELOPMENT_STATUS.md`.

## Evidence consulted (20 August 2026)

- [Cesium for Unity Android support](https://cesium.com/learn/cesium-unity/ref-doc/supported-platforms.html) and [open 3D Tiles samples](https://github.com/CesiumGS/3d-tiles-samples)
- [Maps 3D SDK for Android](https://developers.google.com/maps/documentation/maps-3d/android-sdk) and its [experimental setup status](https://developers.google.com/maps/documentation/maps-3d/android-sdk/setup)
- [Maps 3D Android policies](https://developers.google.com/maps/documentation/maps-3d/android-sdk/policies-attributions) and [Play data-disclosure guidance](https://developers.google.com/maps/documentation/maps-3d/android-sdk/play-data-disclosure)
- [Google Maps Android configuration and 3D buildings](https://developers.google.com/maps/documentation/android-sdk/configure-map)
- [Photorealistic 3D Tiles renderer requirements](https://developers.google.com/maps/documentation/tile/3d-tiles), [policies](https://developers.google.com/maps/documentation/tile/policies), and [usage/billing](https://developers.google.com/maps/documentation/tile/usage-and-billing)
- [Android background-location guidance](https://developer.android.com/develop/sensors-and-location/location/background), [incremental permission requests](https://developer.android.com/develop/sensors-and-location/location/permissions/runtime), and [foreground-service restrictions](https://developer.android.com/develop/background-work/services/fgs/changes)
- [Mapbox Android 3D buildings](https://docs.mapbox.com/android/maps/examples/android-view/display-3d-buildings/) and [offline maps](https://docs.mapbox.com/android/maps/guides/offline/)
