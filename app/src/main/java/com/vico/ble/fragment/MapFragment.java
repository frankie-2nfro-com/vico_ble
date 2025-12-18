package com.vico.ble.fragment;

import android.Manifest;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.fragment.app.Fragment;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.vico.ble.MapManager;
import com.vico.ble.R;
import com.vico.ble.util.LocationManagerHelper;

public class MapFragment extends Fragment implements OnMapReadyCallback {

    private GoogleMap googleMap;
    private MapManager mapManager;
    private LocationManagerHelper locationManager;
    private FloatingActionButton fabCenterLocation;

    public interface MapReadyListener {
        void onMapReady(MapManager mapManager);
    }

    private MapReadyListener mapReadyListener;

    public void setMapReadyListener(MapReadyListener listener) {
        this.mapReadyListener = listener;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_map, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        SupportMapFragment mapFragment = (SupportMapFragment) getChildFragmentManager()
            .findFragmentById(R.id.mapFragment);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        fabCenterLocation = view.findViewById(R.id.fabCenterLocation);
        fabCenterLocation.setOnClickListener(v -> centerOnUserLocation());

        locationManager = new LocationManagerHelper(requireContext());
        locationManager.setLocationListener(new LocationManagerHelper.LocationListener() {
            @Override
            public void onLocationChanged(Location location) {
                if (mapManager != null) {
                    mapManager.updateUserLocation(location);
                }
            }

            @Override
            public void onHeadingChanged(float heading) {
                // Could be used for device orientation
            }
        });
    }

    @Override
    public void onMapReady(@NonNull GoogleMap map) {
        googleMap = map;
        
        // Enable my location layer
        if (ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) 
                == PackageManager.PERMISSION_GRANTED ||
            ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION) 
                == PackageManager.PERMISSION_GRANTED) {
            try {
                googleMap.setMyLocationEnabled(true);
            } catch (SecurityException e) {
                // Permission was revoked between check and use
            }
        }

        mapManager = new MapManager(googleMap);
        
        // Start location updates
        locationManager.startLocationUpdates();
        
        // Notify parent that map is ready
        if (mapReadyListener != null) {
            mapReadyListener.onMapReady(mapManager);
        }
    }

    private void centerOnUserLocation() {
        Location location = locationManager.getCurrentLocation();
        if (location != null && googleMap != null) {
            LatLng latLng = new LatLng(location.getLatitude(), location.getLongitude());
            googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(latLng, 18f));
        }
    }

    public MapManager getMapManager() {
        return mapManager;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (locationManager != null) {
            locationManager.startLocationUpdates();
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        if (locationManager != null) {
            locationManager.stopLocationUpdates();
        }
    }
}

