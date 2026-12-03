using System;

namespace Wayback.Location
{
    /// <summary>
    /// A raw, consented geographic observation. It deliberately contains no renderer,
    /// Android API, cloud, or AI dependency so the future location service can be tested
    /// independently from the Cesium proof.
    /// </summary>
    [Serializable]
    public readonly struct LocationSample
    {
        public LocationSample(
            double latitude,
            double longitude,
            double altitudeMetres,
            float horizontalAccuracyMetres,
            float speedMetresPerSecond,
            long recordedAtUnixMilliseconds)
        {
            Latitude = latitude;
            Longitude = longitude;
            AltitudeMetres = altitudeMetres;
            HorizontalAccuracyMetres = horizontalAccuracyMetres;
            SpeedMetresPerSecond = speedMetresPerSecond;
            RecordedAtUnixMilliseconds = recordedAtUnixMilliseconds;
        }

        public double Latitude { get; }
        public double Longitude { get; }
        public double AltitudeMetres { get; }
        public float HorizontalAccuracyMetres { get; }
        public float SpeedMetresPerSecond { get; }
        public long RecordedAtUnixMilliseconds { get; }

        public bool HasValidCoordinates =>
            Latitude >= -90.0 && Latitude <= 90.0 &&
            Longitude >= -180.0 && Longitude <= 180.0;
    }
}
