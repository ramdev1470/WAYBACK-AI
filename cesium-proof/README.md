# WAYBACK Cesium Android Proof

This is Phase 1A: a deliberately isolated Android rendering proof for Risk A.

It verifies whether Cesium can stream a standards-based, non-Google 3D Tiles scene on Android while rendering a synthetic route and replay cursor. It contains no Google Cloud configuration, API key, camera permission, location permission, user tracking, or personal location data.

## Data source

The preserved no-token fallback references the public Delaware sample tileset published by the `bertt/cesium_3dtiles_samples` project. It can be changed in `WaybackCesiumProofBootstrap.cs`. This sample is strictly test data, not a WAYBACK world-data provider.

## Real-world environment layer

The proof now has an additive world-context layer. When the project has a Cesium ion token configured, Play mode streams:

- Cesium World Terrain (asset `1`) for genuine elevation and terrain.
- Cesium OSM Buildings (asset `96188`) for real building footprints and heights where available.
- OpenStreetMap raster tiles draped over terrain for roads, water, and place context.

Cesium's on-screen credits and a visible OpenStreetMap attribution are enabled. This is live streamed provider content, not data copied into the WAYBACK project or a user history store.

### Configure a development token

1. In Unity, choose **Cesium > Cesium ion** and sign in (or open `Assets/CesiumSettings/Resources/CesiumIonServers/ion.cesium.com.asset` and set the project's restricted development token).
2. Use a token restricted to the app/package and the Cesium assets above. Do not commit a personal unrestricted token.
3. Enter Play mode. The Console should report that WAYBACK is using live terrain, buildings, and OpenStreetMap road context.

With no token, the original Delaware public-buildings proof remains available and is rendered above a globe with OpenStreetMap context. This fallback proves that the old Phase 1 scene has not been removed, but it is not a substitute for production global terrain.

OpenStreetMap's public tile service is suitable only for light development/testing traffic. Choose a licensed, usage-appropriate map/road provider before a public release.

## Location foundation

`Assets/Scripts/Location/` contains only a renderer-independent `LocationSample` contract and source interface. It does not request Android permissions, read GPS, store trips, transmit data, or connect to the synthetic route. It creates the seam for the later consented Android foreground location service without expanding this renderer proof into a tracking product.

## Open in Unity

1. Open `cesium-proof` in Unity 6000.5.9f1.
2. Unity Package Manager will resolve Cesium for Unity from `https://unity.pkg.cesium.com/`.
3. Open `Assets/Scenes/Proof.unity` and enter Play mode.
4. Configure a Cesium ion token if you want the full terrain/buildings/roads stack, then enter Play mode.
5. Wait for streamed geographic content and the synthetic purple route to appear.

## Android test

Build to an ARM64 Android device with internet access. Test: load/error state, camera movement, route cursor animation, background/foreground recovery, and a deliberate network interruption. Record APK size, cold start, sustained frame timing, memory, temperature, and battery observation.

## Expected result

This proof is successful only when the open tileset and synthetic route render on a real Android device. A successful editor compile or emulator launch is not sufficient evidence.

## Phase 1A verification gates

| Test | Pass condition |
| --- | --- |
| Cold start & APK size | The APK installs and launches on a physical 64-bit ARM Android device without unreasonable size growth. Record the final APK size and cold-start observation. |
| Tileset streaming | Delaware 3D buildings stream over HTTPS through `Cesium3DTileset`. |
| Synthetic route & cursor | The purple/cyan line and animated yellow cursor render correctly above the streamed terrain/buildings. |
| App lifecycle | Pause/resume and deliberate network interruption recover gracefully without a crash in Cesium's native tile-streaming worker. |
| Real-world context | With a valid token, terrain elevation, OSM buildings, and OSM road context appear around the Delaware proof coordinates. |
