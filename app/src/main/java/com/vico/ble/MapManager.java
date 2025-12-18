package com.vico.ble;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.location.Location;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.model.BitmapDescriptor;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.Circle;
import com.google.android.gms.maps.model.CircleOptions;
import com.vico.ble.model.BluetoothDevice;
import com.vico.ble.util.LocationManagerHelper;

import java.util.HashMap;
import java.util.Map;

/**
 * Manages Google Maps markers and visualization for Bluetooth devices
 */
public class MapManager {

    private GoogleMap googleMap;
    private Location userLocation;
    private Map<String, Marker> deviceMarkers = new HashMap<>();
    private Map<String, Circle> deviceCircles = new HashMap<>();
    private boolean showCircles = true;

    public MapManager(GoogleMap googleMap) {
        this.googleMap = googleMap;
        setupMap();
    }

    private void setupMap() {
        googleMap.setMapType(GoogleMap.MAP_TYPE_NORMAL);
        googleMap.getUiSettings().setZoomControlsEnabled(true);
        googleMap.getUiSettings().setMyLocationButtonEnabled(true);
        googleMap.getUiSettings().setCompassEnabled(true);
    }

    /**
     * Update user's location
     */
    public void updateUserLocation(Location location) {
        this.userLocation = location;
        if (location != null) {
            LatLng latLng = new LatLng(location.getLatitude(), location.getLongitude());
            googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(latLng, 18f));
        }
    }

    /**
     * Add or update a device marker on the map
     */
    public void updateDeviceMarker(BluetoothDevice device) {
        if (userLocation == null) {
            return; // Can't place devices without user location
        }

        // Calculate estimated distance from RSSI
        double estimatedDistance = LocationManagerHelper.estimateDistanceFromRSSI(device.getRssi());
        
        // Calculate bearing (direction) from user to device
        // Since we don't have device's actual location, we'll estimate it based on signal strength
        // For visualization, we'll place it at estimated distance in a direction
        // In a real implementation, you'd use trilateration with multiple readings
        
        // For now, we'll use a simple approach: place device markers in a circle around user
        // The actual direction would require multiple signal readings from different positions
        
        float bearing = calculateBearingForDevice(device, estimatedDistance);
        Location deviceLocation = calculateDeviceLocation(userLocation, bearing, estimatedDistance);
        
        LatLng deviceLatLng = new LatLng(deviceLocation.getLatitude(), deviceLocation.getLongitude());
        
        // Get or create marker
        Marker marker = deviceMarkers.get(device.getMacAddress());
        if (marker != null) {
            marker.setPosition(deviceLatLng);
            marker.setTitle(device.getName());
            marker.setSnippet("RSSI: " + device.getRssi() + " dBm\nDistance: ~" + 
                String.format("%.1f", estimatedDistance) + "m");
            marker.setIcon(getDeviceIcon(device));
        } else {
            MarkerOptions options = new MarkerOptions()
                .position(deviceLatLng)
                .title(device.getName())
                .snippet("RSSI: " + device.getRssi() + " dBm\nDistance: ~" + 
                    String.format("%.1f", estimatedDistance) + "m")
                .icon(getDeviceIcon(device));
            
            marker = googleMap.addMarker(options);
            deviceMarkers.put(device.getMacAddress(), marker);
        }

        // Add circle to show signal strength range
        if (showCircles) {
            updateSignalCircle(device, deviceLatLng, estimatedDistance);
        }
    }

    /**
     * Calculate bearing for device visualization
     * This is a simplified approach - in reality, you'd need trilateration
     */
    private float calculateBearingForDevice(BluetoothDevice device, double distance) {
        // Use a hash of MAC address to get consistent bearing for same device
        // This is just for visualization - real direction requires multiple readings
        int hash = device.getMacAddress().hashCode();
        return (hash % 360); // Distribute devices around user
    }

    /**
     * Calculate device location based on user location, bearing, and distance
     */
    private Location calculateDeviceLocation(Location userLoc, float bearing, double distance) {
        Location deviceLoc = new Location("estimated");
        
        double lat1 = Math.toRadians(userLoc.getLatitude());
        double lon1 = Math.toRadians(userLoc.getLongitude());
        double brng = Math.toRadians(bearing);
        double d = distance / 6371000; // Earth radius in meters
        
        double lat2 = Math.asin(Math.sin(lat1) * Math.cos(d) +
            Math.cos(lat1) * Math.sin(d) * Math.cos(brng));
        double lon2 = lon1 + Math.atan2(Math.sin(brng) * Math.sin(d) * Math.cos(lat1),
            Math.cos(d) - Math.sin(lat1) * Math.sin(lat2));
        
        deviceLoc.setLatitude(Math.toDegrees(lat2));
        deviceLoc.setLongitude(Math.toDegrees(lon2));
        
        return deviceLoc;
    }

    /**
     * Get icon for device based on type and signal strength
     */
    private BitmapDescriptor getDeviceIcon(BluetoothDevice device) {
        int color;
        float hue;
        
        // Color based on signal strength (RSSI)
        int rssi = device.getRssi();
        if (rssi > -50) {
            hue = BitmapDescriptorFactory.HUE_GREEN; // Strong signal
        } else if (rssi > -70) {
            hue = BitmapDescriptorFactory.HUE_YELLOW; // Medium signal
        } else {
            hue = BitmapDescriptorFactory.HUE_RED; // Weak signal
        }

        // Different icon based on device type
        if (device.getType() == BluetoothDevice.DeviceType.IBEACON) {
            return BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_ORANGE);
        } else if (device.getType() == BluetoothDevice.DeviceType.CLASSIC_BT) {
            return BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_BLUE);
        } else {
            return BitmapDescriptorFactory.defaultMarker(hue);
        }
    }

    /**
     * Update signal strength circle around device
     */
    private void updateSignalCircle(BluetoothDevice device, LatLng position, double estimatedDistance) {
        Circle circle = deviceCircles.get(device.getMacAddress());
        
        int rssi = device.getRssi();
        int color;
        float alpha = 0.3f;
        
        if (rssi > -50) {
            color = Color.GREEN;
        } else if (rssi > -70) {
            color = Color.YELLOW;
        } else {
            color = Color.RED;
        }
        
        double radius = Math.max(estimatedDistance, 5.0); // Minimum 5 meters
        
        if (circle != null) {
            circle.setCenter(position);
            circle.setRadius(radius);
            circle.setFillColor(Color.argb((int)(alpha * 255), Color.red(color), Color.green(color), Color.blue(color)));
            circle.setStrokeColor(color);
        } else {
            CircleOptions options = new CircleOptions()
                .center(position)
                .radius(radius)
                .fillColor(Color.argb((int)(alpha * 255), Color.red(color), Color.green(color), Color.blue(color)))
                .strokeColor(color)
                .strokeWidth(2f);
            
            circle = googleMap.addCircle(options);
            deviceCircles.put(device.getMacAddress(), circle);
        }
    }

    /**
     * Remove device marker
     */
    public void removeDeviceMarker(String macAddress) {
        Marker marker = deviceMarkers.remove(macAddress);
        if (marker != null) {
            marker.remove();
        }
        
        Circle circle = deviceCircles.remove(macAddress);
        if (circle != null) {
            circle.remove();
        }
    }

    /**
     * Clear all device markers
     */
    public void clearAllMarkers() {
        for (Marker marker : deviceMarkers.values()) {
            marker.remove();
        }
        deviceMarkers.clear();
        
        for (Circle circle : deviceCircles.values()) {
            circle.remove();
        }
        deviceCircles.clear();
    }

    /**
     * Toggle signal strength circles
     */
    public void setShowCircles(boolean show) {
        this.showCircles = show;
        if (!show) {
            for (Circle circle : deviceCircles.values()) {
                circle.setVisible(false);
            }
        } else {
            for (Circle circle : deviceCircles.values()) {
                circle.setVisible(true);
            }
        }
    }
}

