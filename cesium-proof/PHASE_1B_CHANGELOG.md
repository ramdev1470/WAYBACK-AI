# Phase 1B — Geographic World Context

Date: 2026-10-06

## Starting point inspected

- Unity `6000.5.9f1`; Cesium for Unity `1.25.0`.
- One intentionally empty scene (`Assets/Scenes/Proof.unity`) populated at runtime by `WaybackCesiumProofBootstrap`.
- Public Delaware 3D Tiles sample, synthetic purple/cyan route, yellow replay cursor, and an ARM64 proof APK already existed.
- The APK is 66,811,415 bytes and is dated 2026-08-31. The saved Android build log says `Build Successful`.
- No Cesium ion token, Android location permission, GPS code, camera code, cloud configuration, or user-location data was found.

## Safe preservation

`../cesium-proof-backup-before-world-context-20261006.zip` contains the pre-change Assets, Packages, ProjectSettings, and proof README. The existing scene, original bootstrap, public sample URL, synthetic route, and Android build script were retained. No synchronized material in `../sources/` was changed.

## Changed files

- Modified `Assets/Scripts/WaybackCesiumProofBootstrap.cs` to delegate world creation to the new additive bootstrap while retaining its georeference, synthetic route, cursor, and camera.
- Added `Assets/Scripts/WaybackCesiumEnvironmentBootstrap.cs`, which chooses the live Cesium-ion stack when the configured ion server has a token:
  - Cesium World Terrain (asset 1)
  - Cesium OSM Buildings (asset 96188)
  - OpenStreetMap raster overlay using the standard XYZ `reverseY` mapping for roads, water, and labels
- When no token exists, it creates an OSM-context ellipsoid and reloads the original Delaware 3D Tiles test data. This preserves a usable no-token proof without pretending that it is global terrain.
- Added visible OpenStreetMap attribution and kept Cesium attribution enabled.
- Added `Assets/Scripts/Location/LocationSample.cs` and `ILocationSampleSource.cs`: compile-time contracts only for a future consented Android location service.
- Updated this proof README and the workspace development-status record.
- Generated `world-context-compile.log` during the Unity batch verification attempt; it records the Package Manager startup failure and is not a project runtime asset.

## What was intentionally not built

- Android GPS permission, background/foreground service, or device location reads.
- Personal route persistence, spatial memory, place detection, sync, AI, VR, or camera features.
- A public/release OSM tile plan; the direct OSM URL is strictly for light proof development.

## Verification performed

- Inspected the installed Cesium 1.25 package APIs used by the new script: `Cesium3DTileset`, `CesiumUrlTemplateRasterOverlay`, `CesiumIonServer`, and `CesiumDataSource` all exist in the local package cache.
- Confirmed the pre-existing Android build log reports success and that the proof APK exists.
- Started Unity 6000.5.9f1 in batch mode after the changes. Unity reached the project but exited before compilation because its local Package Manager service failed to start (`attempt to write a readonly database`, then package-manager IPC failure). No C# compile diagnostic was emitted.
- Independently compiled all four runtime scripts (`WaybackCesiumProofBootstrap`, `WaybackCesiumEnvironmentBootstrap`, `LocationSample`, and `ILocationSampleSource`) against the cached Cesium and Unity 6000.5 assemblies. That type-check completed with no diagnostics.

## Re-test when Unity's package service is available

1. Open `cesium-proof` with Unity 6000.5.9f1.
2. Let Package Manager finish resolving, then set a restricted Cesium ion token through the Cesium window.
3. Open `Assets/Scenes/Proof.unity`, enter Play mode, and inspect the Console for the live-world message.
4. Confirm terrain relief, 3D buildings, and OSM roads render at the Delaware proof coordinates, with the purple/cyan synthetic route and yellow cursor still present.
5. Build with `WAYBACK > Build Phase 1A Android Proof` and repeat on an ARM64 Android device with internet access.
