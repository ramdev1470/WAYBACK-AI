package ai.wayback.app;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Looper;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

import ai.wayback.app.data.WaybackDatabase;
import ai.wayback.app.map.MapVisualStyle;
import ai.wayback.app.tracking.LocationTrackingService;
import org.maplibre.android.MapLibre;
import org.maplibre.android.camera.CameraPosition;
import org.maplibre.android.camera.CameraUpdateFactory;
import org.maplibre.android.geometry.LatLng;
import org.maplibre.android.location.LocationComponent;
import org.maplibre.android.location.LocationComponentActivationOptions;
import org.maplibre.android.location.modes.CameraMode;
import org.maplibre.android.location.modes.RenderMode;
import org.maplibre.android.maps.MapLibreMap;
import org.maplibre.android.maps.MapView;
import org.maplibre.android.maps.Style;

/** A small dependency-free product shell for the foreground-tracking V0.1 flow. */
public final class MainActivity extends Activity {
    private static final int LOCATION_REQUEST = 300;
    private static final int LOCATE_REQUEST = 302;
    private WaybackDatabase database;
    private LinearLayout content;
    private TextView status;
    private MapView mapView;
    private MapLibreMap mapLibreMap;
    private Style loadedStyle;
    private LocationListener pendingFixListener;
    private boolean mapLibreInitialized;

    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        database = new WaybackDatabase(this);
        renderShell();
        showLive();
    }

    private void renderShell() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(28, 32, 28, 24);
        root.setBackgroundColor(Color.rgb(250, 249, 255));
        TextView title = text("WAYBACK", 28); title.setTextColor(Color.rgb(56, 34, 120)); root.addView(title);
        status = text("Local-first spatial memory · no data leaves this device", 14); root.addView(status);
        LinearLayout tabs = new LinearLayout(this); tabs.setOrientation(LinearLayout.HORIZONTAL); tabs.setGravity(Gravity.CENTER_HORIZONTAL);
        addTab(tabs, "Live", v -> showLive()); addTab(tabs, "Trips", v -> showTrips()); addTab(tabs, "Memories", v -> showMemories()); addTab(tabs, "Search", v -> showSearch());
        root.addView(tabs);
        ScrollView scroll = new ScrollView(this); content = new LinearLayout(this); content.setOrientation(LinearLayout.VERTICAL); content.setPadding(0, 24, 0, 0); scroll.addView(content); root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
    }

    private void showLive() {
        clear();
        content.addView(text("Live journey", 22));
        addMap();
        content.addView(text("WAYBACK records your observed location only after you explicitly start tracking. A visible notification lets you pause or stop at any time.", 16));
        Button locate = button("Locate me"); locate.setOnClickListener(v -> locateMe()); content.addView(locate);
        Button start = button("Start foreground tracking"); start.setOnClickListener(v -> requestAndStart()); content.addView(start);
        Button pause = button("Pause tracking"); pause.setOnClickListener(v -> sendTrackingAction(LocationTrackingService.ACTION_PAUSE)); content.addView(pause);
        Button stop = button("Stop and save trip"); stop.setOnClickListener(v -> sendTrackingAction(LocationTrackingService.ACTION_STOP)); content.addView(stop);
        content.addView(text("3D remains an optional renderer proof. This screen records the personal route locally and does not depend on network coverage.", 14));
    }

    private void locateMe() {
        if (hasLocationPermission()) {
            enableLocationOnMap();
            centerOnUserLocation();
            return;
        }
        requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, LOCATE_REQUEST);
    }

    private void requestAndStart() {
        if (hasLocationPermission()) {
            enableLocationOnMap();
            centerOnUserLocation();
            startTracking();
            return;
        }
        requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, LOCATION_REQUEST);
    }

    private boolean hasLocationPermission() {
        return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
            || checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        boolean granted = false;
        for (int result : results) {
            if (result == PackageManager.PERMISSION_GRANTED) { granted = true; break; }
        }
        if (requestCode == LOCATION_REQUEST && granted) {
            enableLocationOnMap();
            centerOnUserLocation();
            startTracking();
        } else if (requestCode == LOCATE_REQUEST && granted) {
            enableLocationOnMap();
            centerOnUserLocation();
        } else if (requestCode == LOCATION_REQUEST || requestCode == LOCATE_REQUEST) {
            status.setText("Location permission was not granted. You can still browse local memories and trips.");
        }
    }

    private void startTracking() {
        if (android.os.Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 301);
        Intent service = new Intent(this, LocationTrackingService.class).setAction(LocationTrackingService.ACTION_START);
        startForegroundService(service); status.setText("Tracking started. Use the notification to pause or stop.");
    }

    private void sendTrackingAction(String action) { startService(new Intent(this, LocationTrackingService.class).setAction(action)); }

    private void showTrips() {
        clear(); content.addView(text("Your actual trips", 22));
        List<String> trips = database.tripSummaries();
        if (trips.isEmpty()) content.addView(text("No trips yet. Start foreground tracking, move around, then stop to save an observed route.", 16));
        for (String trip : trips) content.addView(text(trip, 16));
    }

    private void showMemories() {
        clear(); content.addView(text("Save a Memory Point", 22));
        EditText title = input("Name this place"); EditText note = input("Optional note"); EditText latitude = input("Latitude"); EditText longitude = input("Longitude");
        content.addView(title); content.addView(note); content.addView(latitude); content.addView(longitude);
        Button save = button("Save locally"); save.setOnClickListener(v -> {
            try { database.addMemory(title.getText().toString(), note.getText().toString(), Double.parseDouble(latitude.getText().toString()), Double.parseDouble(longitude.getText().toString()), System.currentTimeMillis()); showMemories(); }
            catch (RuntimeException error) { status.setText("Enter a name and valid latitude/longitude before saving."); }
        }); content.addView(save);
    }

    private void showSearch() {
        clear(); content.addView(text("Search your saved memories", 22));
        EditText query = input("Search title or note"); content.addView(query);
        LinearLayout results = new LinearLayout(this); results.setOrientation(LinearLayout.VERTICAL); content.addView(results);
        Button search = button("Search locally"); search.setOnClickListener(v -> { results.removeAllViews(); for (String memory : database.searchMemories(query.getText().toString())) results.addView(text(memory, 16)); }); content.addView(search, 1);
    }

    private void addMap() {
        if (BuildConfig.MAPTILER_API_KEY.isEmpty()) {
            content.addView(text("Map connection is ready. Add your local MapTiler key to show the live non-Google map.", 16));
            return;
        }
        if (!mapLibreInitialized) {
            MapLibre.getInstance(getApplicationContext());
            mapLibreInitialized = true;
        }
        mapView = new MapView(this);
        content.addView(mapView, new LinearLayout.LayoutParams(-1, dp(300)));
        String styleUrl = MapVisualStyle.INITIAL_STYLE + "?key=" + Uri.encode(BuildConfig.MAPTILER_API_KEY);
        mapView.getMapAsync(map -> {
            mapLibreMap = map;
            LatLng initialPosition = lastKnownMapPosition();
            boolean hasKnownPosition = initialPosition != null;
            if (!hasKnownPosition) initialPosition = new LatLng(20.5937, 78.9629);
            map.setCameraPosition(new CameraPosition.Builder()
                .target(initialPosition)
                .zoom(hasKnownPosition ? 15.0 : 3.6)
                .build());
            map.setStyle(styleUrl, style -> {
                loadedStyle = style;
                enableLocationOnMap();
            });
        });
        mapView.onStart();
        mapView.onResume();
    }

    private void enableLocationOnMap() {
        if (mapLibreMap == null || loadedStyle == null || !hasLocationPermission()) return;
        LocationComponent locationComponent = mapLibreMap.getLocationComponent();
        if (!locationComponent.isLocationComponentActivated()) {
            locationComponent.activateLocationComponent(
                LocationComponentActivationOptions.builder(this, loadedStyle)
                    .useDefaultLocationEngine(true)
                    .build()
            );
        }
        locationComponent.setLocationComponentEnabled(true);
        locationComponent.setCameraMode(CameraMode.TRACKING);
        locationComponent.setRenderMode(RenderMode.COMPASS);
    }

    private void centerOnUserLocation() {
        if (mapLibreMap == null || !hasLocationPermission()) return;
        LatLng known = lastKnownMapPosition();
        if (known != null) {
            mapLibreMap.animateCamera(CameraUpdateFactory.newLatLngZoom(known, 16.0));
        }
        LocationManager manager = (LocationManager) getSystemService(LOCATION_SERVICE);
        if (manager == null) return;
        stopPendingFixListener();
        pendingFixListener = new LocationListener() {
            @Override public void onLocationChanged(Location location) {
                stopPendingFixListener();
                if (mapLibreMap == null) return;
                if (loadedStyle != null && mapLibreMap.getLocationComponent().isLocationComponentActivated()) {
                    mapLibreMap.getLocationComponent().forceLocationUpdate(location);
                }
                mapLibreMap.animateCamera(CameraUpdateFactory.newLatLngZoom(
                    new LatLng(location.getLatitude(), location.getLongitude()), 16.0));
                status.setText("Located (" + Math.round(location.getAccuracy()) + " m accuracy)");
            }
        };
        if (manager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            manager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, pendingFixListener, Looper.getMainLooper());
        }
        if (manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
            manager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 1000L, 0f, pendingFixListener, Looper.getMainLooper());
        }
    }

    private void stopPendingFixListener() {
        if (pendingFixListener == null) return;
        LocationManager manager = (LocationManager) getSystemService(LOCATION_SERVICE);
        if (manager != null) manager.removeUpdates(pendingFixListener);
        pendingFixListener = null;
    }

    private LatLng lastKnownMapPosition() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
            && checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) return null;
        LocationManager manager = (LocationManager) getSystemService(LOCATION_SERVICE);
        Location gps = manager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
        Location network = manager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
        Location latest = gps;
        if (network != null && (latest == null || network.getTime() > latest.getTime())) latest = network;
        return latest == null ? null : new LatLng(latest.getLatitude(), latest.getLongitude());
    }

    private void addTab(LinearLayout tabs, String label, View.OnClickListener listener) { Button tab = new Button(this); tab.setText(label); tab.setOnClickListener(listener); tabs.addView(tab, new LinearLayout.LayoutParams(0, -2, 1)); }
    private Button button(String label) { Button button = new Button(this); button.setText(label); LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2); p.topMargin = 12; button.setLayoutParams(p); return button; }
    private TextView text(String value, int size) { TextView text = new TextView(this); text.setText(value); text.setTextSize(size); text.setPadding(8, 10, 8, 10); return text; }
    private EditText input(String hint) { EditText input = new EditText(this); input.setHint(hint); input.setSingleLine(false); return input; }
    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
    private void clear() { releaseMap(); content.removeAllViews(); }
    private void releaseMap() {
        stopPendingFixListener();
        mapLibreMap = null;
        loadedStyle = null;
        if (mapView != null) { mapView.onPause(); mapView.onStop(); mapView.onDestroy(); mapView = null; }
    }
    @Override protected void onStart() { super.onStart(); if (mapView != null) mapView.onStart(); }
    @Override protected void onResume() { super.onResume(); if (mapView != null) mapView.onResume(); }
    @Override protected void onPause() { if (mapView != null) mapView.onPause(); super.onPause(); }
    @Override protected void onStop() { if (mapView != null) mapView.onStop(); super.onStop(); }
    @Override public void onLowMemory() { super.onLowMemory(); if (mapView != null) mapView.onLowMemory(); }
    @Override protected void onDestroy() { releaseMap(); database.close(); super.onDestroy(); }
}
