package ai.wayback.app.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.location.Location;

import java.util.ArrayList;
import java.util.List;

/** Local-only storage. Provider map content and raw location never leave this database. */
public final class WaybackDatabase extends SQLiteOpenHelper {
    private static final String NAME = "wayback.db";
    private static final int VERSION = 1;

    public WaybackDatabase(Context context) {
        super(context, NAME, null, VERSION);
    }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE trips (id INTEGER PRIMARY KEY, started_at INTEGER NOT NULL, ended_at INTEGER, state TEXT NOT NULL)");
        db.execSQL("CREATE TABLE trip_points (id INTEGER PRIMARY KEY, trip_id INTEGER NOT NULL, recorded_at INTEGER NOT NULL, latitude REAL NOT NULL, longitude REAL NOT NULL, accuracy_m REAL NOT NULL, altitude_m REAL, speed_mps REAL, bearing_deg REAL, FOREIGN KEY(trip_id) REFERENCES trips(id))");
        db.execSQL("CREATE INDEX trip_points_by_trip_time ON trip_points(trip_id, recorded_at)");
        db.execSQL("CREATE TABLE memory_points (id INTEGER PRIMARY KEY, title TEXT NOT NULL, note TEXT, latitude REAL NOT NULL, longitude REAL NOT NULL, created_at INTEGER NOT NULL)");
    }

    @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) { }

    public long startTrip(long timeMillis) {
        ContentValues values = new ContentValues();
        values.put("started_at", timeMillis);
        values.put("state", "recording");
        return getWritableDatabase().insertOrThrow("trips", null, values);
    }

    public void finishTrip(long tripId, long timeMillis) {
        ContentValues values = new ContentValues();
        values.put("ended_at", timeMillis);
        values.put("state", "complete");
        getWritableDatabase().update("trips", values, "id=?", new String[]{String.valueOf(tripId)});
    }

    public void insertPoint(long tripId, Location location) {
        ContentValues values = new ContentValues();
        values.put("trip_id", tripId);
        values.put("recorded_at", location.getTime());
        values.put("latitude", location.getLatitude());
        values.put("longitude", location.getLongitude());
        values.put("accuracy_m", location.getAccuracy());
        if (location.hasAltitude()) values.put("altitude_m", location.getAltitude());
        if (location.hasSpeed()) values.put("speed_mps", location.getSpeed());
        if (location.hasBearing()) values.put("bearing_deg", location.getBearing());
        getWritableDatabase().insertOrThrow("trip_points", null, values);
    }

    public long addMemory(String title, String note, double latitude, double longitude, long createdAt) {
        ContentValues values = new ContentValues();
        values.put("title", title.trim());
        values.put("note", note == null ? "" : note.trim());
        values.put("latitude", latitude);
        values.put("longitude", longitude);
        values.put("created_at", createdAt);
        return getWritableDatabase().insertOrThrow("memory_points", null, values);
    }

    public void deleteMemory(long id) {
        getWritableDatabase().delete("memory_points", "id=?", new String[]{String.valueOf(id)});
    }

    public List<String> tripSummaries() {
        List<String> result = new ArrayList<>();
        try (Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT t.id, t.started_at, t.ended_at, COUNT(p.id) FROM trips t LEFT JOIN trip_points p ON p.trip_id=t.id GROUP BY t.id ORDER BY t.started_at DESC", null)) {
            while (cursor.moveToNext()) {
                result.add("Trip #" + cursor.getLong(0) + " · " + cursor.getLong(3) + " accepted samples\nStarted " + cursor.getLong(1) + (cursor.isNull(2) ? " · recording" : " · complete"));
            }
        }
        return result;
    }

    public List<String> searchMemories(String query) {
        List<String> result = new ArrayList<>();
        String like = "%" + query.replace("%", "\\%").replace("_", "\\_") + "%";
        try (Cursor cursor = getReadableDatabase().query("memory_points", new String[]{"id", "title", "note", "latitude", "longitude"}, "title LIKE ? ESCAPE '\\' OR note LIKE ? ESCAPE '\\'", new String[]{like, like}, null, null, "created_at DESC")) {
            while (cursor.moveToNext()) {
                result.add("#" + cursor.getLong(0) + "  " + cursor.getString(1) + "\n" + cursor.getString(2) + "\n" + cursor.getDouble(3) + ", " + cursor.getDouble(4));
            }
        }
        return result;
    }
}
