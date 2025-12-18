package com.vico.ble;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import android.location.Location;

import com.vico.ble.adapter.DeviceAdapter;
import com.vico.ble.adapter.ViewPagerAdapter;
import com.vico.ble.fragment.ListFragment;
import com.vico.ble.fragment.MapFragment;
import com.vico.ble.model.BluetoothDevice;
import com.vico.ble.util.LocationManagerHelper;
import com.vico.ble.util.PermissionHelper;

public class MainActivity extends AppCompatActivity {

    private BluetoothScanManager scanManager;
    private DeviceAdapter deviceAdapter;
    private MapManager mapManager;
    private LocationManagerHelper locationManager;
    private TextView tvStatus;
    private Button btnScanClassic;
    private Button btnScanBLE;
    private Button btnStopScan;
    
    private ViewPager2 viewPager;
    private TabLayout tabLayout;
    private ViewPagerAdapter viewPagerAdapter;
    private MapFragment mapFragment;
    private ListFragment listFragment;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initViews();
        initLocationManager();
        initViewPager();
        initScanManager();

        // Check permissions
        if (!PermissionHelper.hasAllPermissions(this)) {
            PermissionHelper.requestPermissions(this);
        } else {
            PermissionHelper.checkLocationServices(this);
        }
    }
    
    private void initLocationManager() {
        locationManager = new LocationManagerHelper(this);
        locationManager.setLocationListener(new LocationManagerHelper.LocationListener() {
            @Override
            public void onLocationChanged(Location location) {
                // Update device adapter with user location for direction calculation
                if (deviceAdapter != null) {
                    deviceAdapter.setUserLocation(location);
                }
            }

            @Override
            public void onHeadingChanged(float heading) {
                // Could be used for device orientation
            }
        });
        locationManager.startLocationUpdates();
    }

    private void initViews() {
        tvStatus = findViewById(R.id.tvStatus);
        btnScanClassic = findViewById(R.id.btnScanClassic);
        btnScanBLE = findViewById(R.id.btnScanBLE);
        btnStopScan = findViewById(R.id.btnStopScan);
        viewPager = findViewById(R.id.viewPager);
        tabLayout = findViewById(R.id.tabLayout);

        btnScanClassic.setOnClickListener(v -> startClassicBtScan());
        btnScanBLE.setOnClickListener(v -> startBLEScan());
        btnStopScan.setOnClickListener(v -> stopScan());
    }

    private void initViewPager() {
        viewPagerAdapter = new ViewPagerAdapter(this);
        viewPager.setAdapter(viewPagerAdapter);

        // Connect TabLayout with ViewPager2
        new TabLayoutMediator(tabLayout, viewPager, (tab, position) -> {
            if (position == 0) {
                tab.setText("Map");
            } else {
                tab.setText("List");
            }
        }).attach();

        // Get fragment references - fragments are created lazily, so we need to check periodically
        // or ensure they're created by preloading
        viewPager.setOffscreenPageLimit(1); // Preload both fragments
        
        viewPager.post(() -> {
            updateFragmentReferences();
        });
        
        // Also update when page changes to ensure we have the latest references
        viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                super.onPageSelected(position);
                updateFragmentReferences();
            }
        });
    }
    
    private void updateFragmentReferences() {
        mapFragment = viewPagerAdapter.getMapFragment();
        listFragment = viewPagerAdapter.getListFragment();

        if (mapFragment != null) {
            mapFragment.setMapReadyListener(mapManager -> {
                MainActivity.this.mapManager = mapManager;
            });
        }

        if (listFragment != null) {
            DeviceAdapter newAdapter = listFragment.getDeviceAdapter();
            if (newAdapter != null) {
                deviceAdapter = newAdapter;
                // If we already have devices, add them to the new adapter
                if (deviceAdapter.getItemCount() == 0 && scanManager != null) {
                    // Adapter is ready, future devices will be added
                }
            }
        }
    }

    private void initScanManager() {
        scanManager = new BluetoothScanManager(this);
        scanManager.setScanListener(new BluetoothScanManager.ScanListener() {
            @Override
            public void onDeviceFound(BluetoothDevice device) {
                runOnUiThread(() -> {
                    // Ensure we have the latest adapter reference
                    if (listFragment != null && deviceAdapter == null) {
                        deviceAdapter = listFragment.getDeviceAdapter();
                    }
                    
                    // Add to list adapter
                    if (deviceAdapter != null) {
                        deviceAdapter.addDevice(device);
                        if (listFragment != null) {
                            listFragment.updateEmptyState();
                        }
                    }

                    // Add to map
                    if (mapManager != null) {
                        mapManager.updateDeviceMarker(device);
                    }
                });
            }

            @Override
            public void onScanStarted() {
                runOnUiThread(() -> {
                    tvStatus.setText("Scanning...");
                    btnScanClassic.setEnabled(false);
                    btnScanBLE.setEnabled(false);
                    btnStopScan.setEnabled(true);
                });
            }

            @Override
            public void onScanStopped() {
                runOnUiThread(() -> {
                    tvStatus.setText("Scan stopped");
                    btnScanClassic.setEnabled(true);
                    btnScanBLE.setEnabled(true);
                    btnStopScan.setEnabled(false);
                });
            }

            @Override
            public void onScanError(String error) {
                runOnUiThread(() -> {
                    tvStatus.setText("Error: " + error);
                    Toast.makeText(MainActivity.this, error, Toast.LENGTH_SHORT).show();
                    btnScanClassic.setEnabled(true);
                    btnScanBLE.setEnabled(true);
                    btnStopScan.setEnabled(false);
                });
            }
        });
    }

    private void startClassicBtScan() {
        if (!PermissionHelper.hasAllPermissions(this)) {
            Toast.makeText(this, R.string.permission_required, Toast.LENGTH_SHORT).show();
            PermissionHelper.requestPermissions(this);
            return;
        }

        if (!PermissionHelper.isLocationEnabled(this)) {
            Toast.makeText(this, R.string.location_services_off, Toast.LENGTH_LONG).show();
            return;
        }

        if (!scanManager.isBluetoothAvailable()) {
            Toast.makeText(this, "Please enable Bluetooth", Toast.LENGTH_SHORT).show();
            return;
        }

        clearDevices();
        scanManager.clearCache();
        scanManager.startClassicBtScan();
    }

    private void startBLEScan() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP) {
            Toast.makeText(this, "BLE scanning requires Android 5.0+", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!PermissionHelper.hasAllPermissions(this)) {
            Toast.makeText(this, R.string.permission_required, Toast.LENGTH_SHORT).show();
            PermissionHelper.requestPermissions(this);
            return;
        }

        if (!PermissionHelper.isLocationEnabled(this)) {
            Toast.makeText(this, R.string.location_services_off, Toast.LENGTH_LONG).show();
            return;
        }

        if (!scanManager.isBluetoothAvailable()) {
            Toast.makeText(this, "Please enable Bluetooth", Toast.LENGTH_SHORT).show();
            return;
        }

        clearDevices();
        scanManager.clearCache();
        scanManager.startBLEScan();
    }

    private void stopScan() {
        scanManager.stopAllScans();
    }

    private void clearDevices() {
        if (deviceAdapter != null) {
            deviceAdapter.clearDevices();
        }
        if (mapManager != null) {
            mapManager.clearAllMarkers();
        }
        if (listFragment != null) {
            listFragment.updateEmptyState();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PermissionHelper.PERMISSION_REQUEST_CODE) {
            boolean allGranted = true;
            for (int result : grantResults) {
                if (result != PackageManager.PERMISSION_GRANTED) {
                    allGranted = false;
                    break;
                }
            }

            if (allGranted) {
                Toast.makeText(this, "Permissions granted", Toast.LENGTH_SHORT).show();
                PermissionHelper.checkLocationServices(this);
            } else {
                Toast.makeText(this, "Permissions are required for Bluetooth scanning", Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (scanManager != null) {
            scanManager.stopAllScans();
        }
        if (locationManager != null) {
            locationManager.stopLocationUpdates();
        }
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        if (locationManager != null) {
            locationManager.startLocationUpdates();
        }
    }
    
    @Override
    protected void onPause() {
        super.onPause();
        if (locationManager != null) {
            locationManager.stopLocationUpdates();
        }
    }
}
