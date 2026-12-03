using CesiumForUnity;
using UnityEngine;

namespace Wayback.Proof
{
    /// <summary>
    /// Adds a real-world geographic base for the Phase 1 proof.
    ///
    /// With a configured Cesium ion token this streams global terrain and OSM buildings.
    /// The OpenStreetMap raster overlay supplies visible road, water, and place context.
    /// Without a token, the original public Delaware buildings tileset is retained as a
    /// safe fallback, above an ellipsoid with the same road/context overlay.
    /// </summary>
    internal static class WaybackCesiumEnvironmentBootstrap
    {
        private const long CesiumWorldTerrainAssetId = 1;
        private const long CesiumOsmBuildingsAssetId = 96188;
        private const string OpenStreetMapTemplate =
            "https://tile.openstreetmap.org/{z}/{x}/{reverseY}.png";

        public static void CreateWorldContext(
            CesiumGeoreference georeference,
            string publicBuildingsFallbackUrl)
        {
            if (HasCesiumIonToken())
            {
                var terrain = CreateIonTileset(
                    georeference,
                    "Cesium World Terrain — Live Geographic Context",
                    CesiumWorldTerrainAssetId,
                    18.0f,
                    256L * 1024L * 1024L);
                AddOpenStreetMapContext(terrain.gameObject);

                CreateIonTileset(
                    georeference,
                    "Cesium OSM Buildings — Live Geographic Context",
                    CesiumOsmBuildingsAssetId,
                    24.0f,
                    192L * 1024L * 1024L);

                CreateAttribution("Cesium World Terrain + Cesium OSM Buildings; map context © OpenStreetMap contributors");
                Debug.Log("WAYBACK is using live terrain, buildings, and OpenStreetMap road context.");
                return;
            }

            var ellipsoid = new GameObject("Ellipsoid — Open Map Context");
            ellipsoid.transform.SetParent(georeference.transform, false);
            var ellipsoidTileset = ellipsoid.AddComponent<Cesium3DTileset>();
            ellipsoidTileset.tilesetSource = CesiumDataSource.FromEllipsoid;
            ellipsoidTileset.maximumScreenSpaceError = 12.0f;
            ellipsoidTileset.maximumCachedBytes = 64L * 1024L * 1024L;
            AddOpenStreetMapContext(ellipsoid);

            var fallbackBuildings = new GameObject("Open 3D Tiles Sample — Proof Fallback");
            fallbackBuildings.transform.SetParent(georeference.transform, false);
            var fallbackTileset = fallbackBuildings.AddComponent<Cesium3DTileset>();
            fallbackTileset.tilesetSource = CesiumDataSource.FromUrl;
            fallbackTileset.url = publicBuildingsFallbackUrl;
            fallbackTileset.maximumScreenSpaceError = 24.0f;
            fallbackTileset.maximumCachedBytes = 128L * 1024L * 1024L;
            fallbackTileset.showCreditsOnScreen = true;

            CreateAttribution("Proof fallback: Delaware 3D Tiles; map context © OpenStreetMap contributors");
            Debug.LogWarning(
                "WAYBACK is using the preserved public proof fallback. Configure a Cesium ion token " +
                "to enable live global terrain and Cesium OSM Buildings.");
        }

        private static Cesium3DTileset CreateIonTileset(
            CesiumGeoreference georeference,
            string name,
            long assetId,
            float maximumScreenSpaceError,
            long cacheBytes)
        {
            var tilesetObject = new GameObject(name);
            tilesetObject.transform.SetParent(georeference.transform, false);
            var tileset = tilesetObject.AddComponent<Cesium3DTileset>();
            tileset.tilesetSource = CesiumDataSource.FromCesiumIon;
            tileset.ionAssetID = assetId;
            tileset.maximumScreenSpaceError = maximumScreenSpaceError;
            tileset.maximumCachedBytes = cacheBytes;
            tileset.maximumSimultaneousTileLoads = 12;
            tileset.showCreditsOnScreen = true;
            return tileset;
        }

        private static void AddOpenStreetMapContext(GameObject terrainObject)
        {
            var roads = terrainObject.AddComponent<CesiumUrlTemplateRasterOverlay>();
            roads.templateUrl = OpenStreetMapTemplate;
            roads.projection = CesiumUrlTemplateRasterOverlayProjection.WebMercator;
            roads.minimumLevel = 0;
            roads.maximumLevel = 18;
            roads.maximumScreenSpaceError = 2.0f;
            roads.maximumTextureSize = 1024;
            roads.maximumSimultaneousTileLoads = 8;
            roads.subTileCacheBytes = 32L * 1024L * 1024L;
            roads.showCreditsOnScreen = true;
        }

        private static bool HasCesiumIonToken()
        {
            var server = CesiumIonServer.defaultServer;
            return server != null && !string.IsNullOrWhiteSpace(server.defaultIonAccessToken);
        }

        private static void CreateAttribution(string text)
        {
            var attribution = new GameObject("WAYBACK Data Attribution");
            var display = attribution.AddComponent<WaybackDataAttribution>();
            display.Initialize(text);
        }
    }

    /// <summary>Small always-on-screen attribution for the direct OpenStreetMap tile request.</summary>
    internal sealed class WaybackDataAttribution : MonoBehaviour
    {
        private string _text;

        public void Initialize(string text)
        {
            _text = text;
        }

        private void OnGUI()
        {
            if (string.IsNullOrEmpty(_text))
            {
                return;
            }

            var style = new GUIStyle(GUI.skin.label)
            {
                alignment = TextAnchor.LowerRight,
                fontSize = 12,
                normal = { textColor = Color.white }
            };
            GUI.Label(new Rect(12, Screen.height - 30, Screen.width - 24, 20), _text, style);
        }
    }
}
