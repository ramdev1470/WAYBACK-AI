package ai.wayback.app.map;

/**
 * Product-owned visual direction for the future MapTiler screen. This is a
 * design contract, not a provider style URL, so changing providers never
 * changes the meaning of a personal route or Memory Point.
 */
public final class MapVisualStyle {
    public static final String BASE_STYLE = "soft, low-contrast streets; pale water; muted parks";
    public static final String BUILDINGS = "subtle neutral extrusions with natural sunlight";
    public static final String PERSONAL_ROUTE = "purple-to-cyan chronological line with a warm-yellow replay cursor";
    public static final String UI = "minimal floating controls with a calm rounded bottom sheet";
    public static final String INITIAL_STYLE = "https://api.maptiler.com/maps/streets-v2/style.json";

    private MapVisualStyle() { }
}
