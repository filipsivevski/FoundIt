package com.example.foundit;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import org.osmdroid.api.IGeoPoint;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import android.Manifest;
import android.annotation.SuppressLint;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import androidx.core.content.ContextCompat;

public class PickLocationActivity extends AppCompatActivity {

    public static final String EXTRA_LAT = "lat";
    public static final String EXTRA_LNG = "lng";

    @SuppressLint("MissingPermission")
    private GeoPoint lastKnownPosition() {
        boolean allowed = ContextCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        if (!allowed) return null;

        LocationManager lm = (LocationManager) getSystemService(LOCATION_SERVICE);
        for (String provider : new String[]{LocationManager.GPS_PROVIDER,
                LocationManager.NETWORK_PROVIDER}) {
            Location loc = lm.getLastKnownLocation(provider);
            if (loc != null) return new GeoPoint(loc.getLatitude(), loc.getLongitude());
        }
        return null;
    }
    private MapView map;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        MapUtils.init(this);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_pick_location);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        map = findViewById(R.id.mapView);
        MapUtils.setup(map);

        map.getController().setZoom(18.0);

        double lat = getIntent().getDoubleExtra(EXTRA_LAT, 0);
        double lng = getIntent().getDoubleExtra(EXTRA_LNG, 0);
        if (lat != 0 || lng != 0) {
            map.getController().setCenter(new GeoPoint(lat, lng));
        } else {
            GeoPoint last = lastKnownPosition();
            if (last != null) map.getController().setCenter(last);
        }
        findViewById(R.id.btnConfirm).setOnClickListener(v -> {
            IGeoPoint center = map.getMapCenter();
            Intent result = new Intent();
            result.putExtra(EXTRA_LAT, center.getLatitude());
            result.putExtra(EXTRA_LNG, center.getLongitude());
            setResult(RESULT_OK, result);
            finish();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        map.onResume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        map.onPause();
    }
}