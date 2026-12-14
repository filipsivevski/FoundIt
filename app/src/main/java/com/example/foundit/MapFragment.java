package com.example.foundit;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider;
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay;

public class MapFragment extends Fragment implements Refreshable {
    private static final String CARTO_KEY = "cb1_5iqg_1_dca653c4ed6dea4dbce70451";
    private static final GeoPoint SKOPJE = new GeoPoint(41.9981, 21.4254);

    private MapView map;
    private DatabaseHelper db;
    private MyLocationNewOverlay myLocation;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        MapUtils.init(requireContext());

        return inflater.inflate(R.layout.fragment_map, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        db = new DatabaseHelper(requireContext());

        map = view.findViewById(R.id.mapView);
        MapUtils.setup(map);
        map.getController().setZoom(15.0);

        if (ContextCompat.checkSelfPermission(requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            myLocation = new MyLocationNewOverlay(
                    new GpsMyLocationProvider(requireContext()), map);
            map.getOverlays().add(myLocation);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        map.onResume();
        if (myLocation != null) myLocation.enableMyLocation();
        loadMarkers();
    }

    @Override
    public void onPause() {
        super.onPause();
        map.onPause();
        if (myLocation != null) myLocation.disableMyLocation();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        map.onDetach();
    }

    private void loadMarkers() {
        map.getOverlays().removeIf(o -> o instanceof Marker);

        ItemFilter filter = ((MainActivity) requireActivity()).getFilter();
        for (Item item : db.searchItems(null, filter)) {
            if (!item.hasCoordinates()) continue;

            boolean lost = "LOST".equals(item.getType());

            Marker m = new Marker(map);
            m.setPosition(new GeoPoint(item.getLatitude(), item.getLongitude()));


            m.setIcon(ContextCompat.getDrawable(requireContext(),
                    lost ? R.drawable.ic_pin_lost : R.drawable.ic_pin_found));


            m.setAnchor(Marker.ANCHOR_CENTER, 22f / 24f);

            if (item.isReturned()) m.setAlpha(0.4f);


            m.setOnMarkerClickListener((marker, mapView) -> {
                Intent intent = new Intent(requireContext(), DetailsActivity.class);
                intent.putExtra("item_id", item.getId());
                startActivity(intent);
                return true;
            });

            map.getOverlays().add(m);
        }
        map.invalidate();
    }
    @Override
    public void refresh() {
        loadMarkers();
    }
}