package com.vico.ble.util;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Looper;

import androidx.core.app.ActivityCompat;

import java.util.ArrayList;
import java.util.List;

/**
 * Manages device location and heading for map visualization
 */
public class LocationManagerHelper {
    
    public interface LocationListener {
        void onLocationChanged(Location location);
        void onHeadingChanged(float heading);
    }

    private Context context;
    private android.location.LocationManager locationManager;
    private LocationListener listener;
    private Location currentLocation;
    private float currentHeading = 0f;
    
    private android.location.LocationListener gpsLocationListener = new android.location.LocationListener() {
        @Override
        public void onLocationChanged(Location location) {
            currentLocation = location;
            if (listener != null) {
                listener.onLocationChanged(location);
            }
        }

        @Override
        public void onStatusChanged(String provider, int status, Bundle extras) {}

        @Override
        public void onProviderEnabled(String provider) {}

        @Override
        public void onProviderDisabled(String provider) {}
    };

    public LocationManagerHelper(Context context) {
        this.context = context;
        locationManager = (android.location.LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
    }

    public void setLocationListener(LocationListener listener) {
        this.listener = listener;
    }

    /**
     * Start location updates
     */
    public void startLocationUpdates() {
        if (ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) 
                != PackageManager.PERMISSION_GRANTED &&
            ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) 
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        // Request location updates from GPS and Network providers
        try {
            if (locationManager.isProviderEnabled(android.location.LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(
                    android.location.LocationManager.GPS_PROVIDER,
                    1000, // 1 second
                    1f, // 1 meter
                    gpsLocationListener,
                    Looper.getMainLooper()
                );
            }

            if (locationManager.isProviderEnabled(android.location.LocationManager.NETWORK_PROVIDER)) {
                locationManager.requestLocationUpdates(
                    android.location.LocationManager.NETWORK_PROVIDER,
                    1000,
                    1f,
                    gpsLocationListener,
                    Looper.getMainLooper()
                );
            }

            // Get last known location
            Location lastKnownLocation = null;
            if (locationManager.isProviderEnabled(android.location.LocationManager.GPS_PROVIDER)) {
                lastKnownLocation = locationManager.getLastKnownLocation(android.location.LocationManager.GPS_PROVIDER);
            }
            if (lastKnownLocation == null && locationManager.isProviderEnabled(android.location.LocationManager.NETWORK_PROVIDER)) {
                lastKnownLocation = locationManager.getLastKnownLocation(android.location.LocationManager.NETWORK_PROVIDER);
            }
            
            if (lastKnownLocation != null) {
                currentLocation = lastKnownLocation;
                if (listener != null) {
                    listener.onLocationChanged(lastKnownLocation);
                }
            }
        } catch (SecurityException e) {
            // Permission was revoked between check and use
        }
        

    }

    /**
     * Stop location updates
     */
    public void stopLocationUpdates() {
        if (locationManager != null) {
            locationManager.removeUpdates(gpsLocationListener);
        }
    }

    /**
     * Get current location
     */
    public Location getCurrentLocation() {
        return currentLocation;
    }

    /**
     * Calculate distance between two locations in meters
     */
    public static float calculateDistance(Location loc1, Location loc2) {
        if (loc1 == null || loc2 == null) {
            return Float.MAX_VALUE;
        }
        return loc1.distanceTo(loc2);
    }

    /**
     * Calculate bearing (direction) from location1 to location2 in degrees
     */
    public static float calculateBearing(Location from, Location to) {
        if (from == null || to == null) {
            return 0f;
        }
        return from.bearingTo(to);
    }

    /**
     * Estimate distance from RSSI (signal strength)
     * This is an approximation based on the path loss model
     */
    public static double estimateDistanceFromRSSI(int rssi, int txPower) {
        // Path loss model: distance = 10^((TxPower - RSSI) / (10 * N))
        // N is the path loss exponent (typically 2 for free space, 2-4 for indoor)
        double n = 2.0; // Path loss exponent
        if (rssi == 0) {
            return -1.0; // Unknown
        }
        double ratio = (txPower - rssi) / (10.0 * n);
        double distance = Math.pow(10, ratio);
        return distance; // in meters
    }

    /**
     * Estimate distance from RSSI with default TX power
     */
    public static double estimateDistanceFromRSSI(int rssi) {
        // Default TX power for BLE is typically around -59 dBm at 1 meter
        return estimateDistanceFromRSSI(rssi, -59);
    }
}

