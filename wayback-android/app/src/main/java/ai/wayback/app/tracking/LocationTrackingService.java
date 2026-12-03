package ai.wayback.app.tracking;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.IBinder;
import android.os.SystemClock;

import ai.wayback.app.MainActivity;
import ai.wayback.app.data.WaybackDatabase;

/** Foreground-only recorder. Background operation is intentionally not requested in V0.1 foundation. */
public final class LocationTrackingService extends Service implements LocationListener {
    public static final String ACTION_START = "ai.wayback.app.action.START";
    public static final String ACTION_PAUSE = "ai.wayback.app.action.PAUSE";
    public static final String ACTION_STOP = "ai.wayback.app.action.STOP";
    private static final String CHANNEL_ID = "wayback_tracking";
    private static final int NOTIFICATION_ID = 42;

    private WaybackDatabase database;
    private LocationManager locationManager;
    private long tripId = -1L;
    private Location lastAccepted;
    private long lastAcceptedElapsed;

    @Override public void onCreate() {
        super.onCreate();
        database = new WaybackDatabase(this);
        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
        createChannel();
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? ACTION_START : intent.getAction();
        if (ACTION_STOP.equals(action)) {
            finishTracking();
            stopSelf();
            return START_NOT_STICKY;
        }
        if (ACTION_PAUSE.equals(action)) {
            pauseTracking();
            return START_NOT_STICKY;
        }
        startForeground(NOTIFICATION_ID, notification("Recording your route", true));
        beginTracking();
        return START_NOT_STICKY;
    }

    private void beginTracking() {
        if (tripId < 0) tripId = database.startTrip(System.currentTimeMillis());
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            stopSelf();
            return;
        }
        locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 10_000L, 10f, this);
        locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 15_000L, 20f, this);
    }

    private void pauseTracking() {
        locationManager.removeUpdates(this);
        getSystemService(NotificationManager.class).notify(NOTIFICATION_ID, notification("Tracking paused", false));
    }

    private void finishTracking() {
        locationManager.removeUpdates(this);
        if (tripId >= 0) database.finishTrip(tripId, System.currentTimeMillis());
        tripId = -1L;
        stopForeground(STOP_FOREGROUND_REMOVE);
    }

    @Override public void onLocationChanged(Location location) {
        if (tripId < 0 || !shouldStore(location)) return;
        database.insertPoint(tripId, location);
        lastAccepted = new Location(location);
        lastAcceptedElapsed = SystemClock.elapsedRealtime();
        getSystemService(NotificationManager.class).notify(NOTIFICATION_ID, notification("Recording route · accuracy " + Math.round(location.getAccuracy()) + " m", true));
    }

    private boolean shouldStore(Location candidate) {
        if (!candidate.hasAccuracy() || candidate.getAccuracy() > 100f) return false;
        if (lastAccepted == null) return true;
        long elapsed = SystemClock.elapsedRealtime() - lastAcceptedElapsed;
        float distance = lastAccepted.distanceTo(candidate);
        return elapsed >= 20_000L || distance >= Math.max(12f, candidate.getAccuracy());
    }

    private Notification notification(String text, boolean recording) {
        PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Intent actionIntent = new Intent(this, LocationTrackingService.class).setAction(recording ? ACTION_PAUSE : ACTION_START);
        PendingIntent action = PendingIntent.getService(this, 1, actionIntent, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification.Builder builder = new Notification.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_menu_mylocation)
                .setContentTitle("WAYBACK")
                .setContentText(text)
                .setContentIntent(open)
                .setOngoing(recording)
                .addAction(new Notification.Action.Builder(null, recording ? "Pause" : "Resume", action).build())
                .addAction(new Notification.Action.Builder(null, "Stop", PendingIntent.getService(this, 2, new Intent(this, LocationTrackingService.class).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT)).build());
        return builder.build();
    }

    private void createChannel() {
        NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "Journey tracking", NotificationManager.IMPORTANCE_LOW);
        getSystemService(NotificationManager.class).createNotificationChannel(channel);
    }

    @Override public void onProviderDisabled(String provider) { }
    @Override public void onProviderEnabled(String provider) { }
    @Override public void onDestroy() { finishTracking(); database.close(); super.onDestroy(); }
    @Override public IBinder onBind(Intent intent) { return null; }
}
