package com.example.foundit;

import android.content.Context;
import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.XYTileSource;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.util.MapTileIndex;
import org.osmdroid.views.MapView;

public final class MapUtils {

    public static final GeoPoint SKOPJE = new GeoPoint(41.9981, 21.4254);
    private static final String CARTO_KEY = "cb1_5iqg_1_dca653c4ed6dea4dbce70451";

    private MapUtils() {}

    public static void init(Context context) {
        Context ctx = context.getApplicationContext();
        Configuration.getInstance().load(ctx,
                ctx.getSharedPreferences("osmdroid", Context.MODE_PRIVATE));
        Configuration.getInstance().setUserAgentValue("FoundIt-FINKI/1.0 (student project)");
    }

    public static void setup(MapView map) {
        map.setTileSource(new XYTileSource(
                "CartoVoyagerKey", 0, 19, 256, ".png",
                new String[]{"https://basemaps.cartocdn.com/rastertiles/voyager/"},
                "© OpenStreetMap contributors © CARTO") {
            @Override
            public String getTileURLString(long pMapTileIndex) {
                return getBaseUrl()
                        + MapTileIndex.getZoom(pMapTileIndex) + "/"
                        + MapTileIndex.getX(pMapTileIndex) + "/"
                        + MapTileIndex.getY(pMapTileIndex)
                        + mImageFilenameEnding
                        + "?key=" + CARTO_KEY;
            }
        });
        map.setMultiTouchControls(true);
        map.getController().setZoom(13.0);
        map.getController().setCenter(SKOPJE);
    }
}