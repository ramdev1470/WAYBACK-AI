using CesiumForUnity;
using Unity.Mathematics;
using UnityEngine;

namespace Wayback.Proof
{
    /// <summary>
    /// A disposable Phase 1A scene. It visualizes no device or user location.
    /// The route below is synthetic and is deliberately separate from any future location engine.
    /// </summary>
    public static class WaybackCesiumProofBootstrap
    {
        private const double Longitude = -75.523;
        private const double Latitude = 39.158;
        private const double CameraHeightMetres = 180.0;
        private const string OpenTilesetUrl =
            "https://bertt.github.io/cesium_3dtiles_samples/samples/delaware/tileset.json";

        [RuntimeInitializeOnLoadMethod(RuntimeInitializeLoadType.AfterSceneLoad)]
        private static void CreateProofScene()
        {
            if (Object.FindAnyObjectByType<CesiumGeoreference>() != null)
            {
                return;
            }

            var georeferenceObject = new GameObject("WAYBACK Proof Georeference");
            var georeference = georeferenceObject.AddComponent<CesiumGeoreference>();
            georeference.SetOriginLongitudeLatitudeHeight(Longitude, Latitude, CameraHeightMetres);

            WaybackCesiumEnvironmentBootstrap.CreateWorldContext(
                georeference,
                OpenTilesetUrl);

            var route = new SyntheticRouteReplay(georeference);
            route.Create();
            CreateCamera(route);
        }

        private static void CreateCamera(SyntheticRouteReplay route)
        {
            var cameraObject = new GameObject("Proof Camera");
            var camera = cameraObject.AddComponent<Camera>();
            camera.clearFlags = CameraClearFlags.Skybox;
            camera.nearClipPlane = 0.1f;
            camera.farClipPlane = 100000.0f;

            var controller = cameraObject.AddComponent<ProofCameraController>();
            controller.Initialize(camera, route);
        }
    }

    internal sealed class SyntheticRouteReplay
    {
        private readonly CesiumGeoreference _georeference;
        private readonly double3[] _routeLongitudeLatitudeHeight =
        {
            new(-75.5232, 39.1577, 18.0),
            new(-75.5228, 39.1579, 18.0),
            new(-75.5223, 39.1582, 18.0),
            new(-75.5219, 39.1586, 18.0),
            new(-75.5215, 39.1589, 18.0)
        };

        private Vector3[] _localRoute;
        private Transform _cursor;

        public SyntheticRouteReplay(CesiumGeoreference georeference)
        {
            _georeference = georeference;
        }

        public Vector3 Focus => _localRoute[_localRoute.Length / 2];

        public void Create()
        {
            _localRoute = new Vector3[_routeLongitudeLatitudeHeight.Length];
            for (var index = 0; index < _routeLongitudeLatitudeHeight.Length; index++)
            {
                _localRoute[index] = ToLocal(_routeLongitudeLatitudeHeight[index]);
            }

            var lineObject = new GameObject("Synthetic Route — Not GPS");
            lineObject.transform.SetParent(_georeference.transform, false);
            var line = lineObject.AddComponent<LineRenderer>();
            line.useWorldSpace = false;
            line.positionCount = _localRoute.Length;
            line.widthMultiplier = 4.0f;
            line.material = new Material(Shader.Find("Sprites/Default"));
            line.startColor = new Color(0.67f, 0.30f, 1.0f, 1.0f);
            line.endColor = new Color(0.20f, 0.85f, 1.0f, 1.0f);
            line.SetPositions(_localRoute);

            var cursorObject = GameObject.CreatePrimitive(PrimitiveType.Sphere);
            cursorObject.name = "Synthetic Replay Cursor — Not User Location";
            cursorObject.transform.SetParent(_georeference.transform, false);
            cursorObject.transform.localScale = Vector3.one * 12.0f;
            var renderer = cursorObject.GetComponent<Renderer>();
            renderer.material.color = new Color(1.0f, 0.84f, 0.1f, 1.0f);
            _cursor = cursorObject.transform;

            var animator = cursorObject.AddComponent<ProofRouteAnimator>();
            animator.Initialize(_localRoute, _cursor);
        }

        private Vector3 ToLocal(double3 longitudeLatitudeHeight)
        {
            var ecef = CesiumWgs84Ellipsoid.LongitudeLatitudeHeightToEarthCenteredEarthFixed(longitudeLatitudeHeight);
            var local = _georeference.TransformEarthCenteredEarthFixedPositionToUnity(ecef);
            return new Vector3((float)local.x, (float)local.y, (float)local.z);
        }
    }

    internal sealed class ProofRouteAnimator : MonoBehaviour
    {
        private Vector3[] _points;
        private Transform _cursor;

        public void Initialize(Vector3[] points, Transform cursor)
        {
            _points = points;
            _cursor = cursor;
        }

        private void Update()
        {
            if (_points == null || _points.Length < 2)
            {
                return;
            }

            var phase = Mathf.PingPong(Time.time * 0.12f, 1.0f) * (_points.Length - 1);
            var segment = Mathf.Min(Mathf.FloorToInt(phase), _points.Length - 2);
            var progress = phase - segment;
            _cursor.localPosition = Vector3.Lerp(_points[segment], _points[segment + 1], progress);
        }
    }

    internal sealed class ProofCameraController : MonoBehaviour
    {
        private Camera _camera;
        private SyntheticRouteReplay _route;

        public void Initialize(Camera camera, SyntheticRouteReplay route)
        {
            _camera = camera;
            _route = route;
            transform.localPosition = route.Focus + new Vector3(0.0f, 110.0f, -170.0f);
            transform.LookAt(route.Focus);
        }

        private void LateUpdate()
        {
            if (_camera == null || _route == null)
            {
                return;
            }

            transform.LookAt(_route.Focus);
        }
    }
}
