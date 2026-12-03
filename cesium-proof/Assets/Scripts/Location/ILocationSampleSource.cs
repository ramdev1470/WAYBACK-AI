using System;

namespace Wayback.Location
{
    /// <summary>
    /// Future Android code will implement this only after consent, foreground-service,
    /// permission, and retention work are designed. The Cesium proof never subscribes to it.
    /// </summary>
    public interface ILocationSampleSource
    {
        event Action<LocationSample> SampleReceived;
        bool IsRunning { get; }
        void Start();
        void Stop();
    }
}
