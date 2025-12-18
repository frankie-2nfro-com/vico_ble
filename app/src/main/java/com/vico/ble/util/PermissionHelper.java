package com.vico.ble.util;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.LocationManager;
import android.os.Build;
import android.widget.Toast;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.vico.ble.R;

import java.util.ArrayList;
import java.util.List;

/**
 * Helper class to handle Bluetooth and Location permissions
 * for different Android versions
 */
public class PermissionHelper {

    public static final int PERMISSION_REQUEST_CODE = 1001;

    /**
     * Check if all required permissions are granted
     */
    public static boolean hasAllPermissions(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // Android 12+ requires BLUETOOTH_SCAN and BLUETOOTH_CONNECT
            return hasPermission(context, Manifest.permission.BLUETOOTH_SCAN) &&
                   hasPermission(context, Manifest.permission.BLUETOOTH_CONNECT) &&
                   hasPermission(context, Manifest.permission.ACCESS_FINE_LOCATION);
        } else {
            // Android 11 and below require BLUETOOTH, BLUETOOTH_ADMIN, and ACCESS_FINE_LOCATION
            return hasPermission(context, Manifest.permission.BLUETOOTH) &&
                   hasPermission(context, Manifest.permission.BLUETOOTH_ADMIN) &&
                   hasPermission(context, Manifest.permission.ACCESS_FINE_LOCATION);
        }
    }

    /**
     * Check if a specific permission is granted
     */
    private static boolean hasPermission(Context context, String permission) {
        return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED;
    }

    /**
     * Request all required permissions
     */
    public static void requestPermissions(Activity activity) {
        List<String> permissionsToRequest = new ArrayList<>();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // Android 12+
            if (!hasPermission(activity, Manifest.permission.BLUETOOTH_SCAN)) {
                permissionsToRequest.add(Manifest.permission.BLUETOOTH_SCAN);
            }
            if (!hasPermission(activity, Manifest.permission.BLUETOOTH_CONNECT)) {
                permissionsToRequest.add(Manifest.permission.BLUETOOTH_CONNECT);
            }
        } else {
            // Android 11 and below
            if (!hasPermission(activity, Manifest.permission.BLUETOOTH)) {
                permissionsToRequest.add(Manifest.permission.BLUETOOTH);
            }
            if (!hasPermission(activity, Manifest.permission.BLUETOOTH_ADMIN)) {
                permissionsToRequest.add(Manifest.permission.BLUETOOTH_ADMIN);
            }
        }

        // Location permission is always needed
        if (!hasPermission(activity, Manifest.permission.ACCESS_FINE_LOCATION)) {
            permissionsToRequest.add(Manifest.permission.ACCESS_FINE_LOCATION);
        }

        if (!permissionsToRequest.isEmpty()) {
            ActivityCompat.requestPermissions(
                activity,
                permissionsToRequest.toArray(new String[0]),
                PERMISSION_REQUEST_CODE
            );
        }
    }

    /**
     * Check if location services are enabled
     */
    public static boolean isLocationEnabled(Context context) {
        LocationManager locationManager = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        if (locationManager == null) {
            return false;
        }
        return locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
               locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER);
    }

    /**
     * Show a toast if location services are disabled
     */
    public static void checkLocationServices(Activity activity) {
        if (!isLocationEnabled(activity)) {
            Toast.makeText(activity, R.string.location_services_off, Toast.LENGTH_LONG).show();
        }
    }
}


