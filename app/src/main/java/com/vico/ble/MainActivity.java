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
import androidx.core.app.ActivityCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.vico.ble.adapter.DeviceAdapter;
import com.vico.ble.model.BluetoothDevice;
import com.vico.ble.util.PermissionHelper;

public class MainActivity extends AppCompatActivity {

    private BluetoothScanManager scanManager;
    private DeviceAdapter deviceAdapter;
    private RecyclerView recyclerView;
    private TextView tvStatus;
    private TextView tvEmpty;
    private Button btnScanClassic;
    private Button btnScanBLE;
    private Button btnStopScan;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initViews();
        initRecyclerView();
        initScanManager();

        // Check permissions
        if (!PermissionHelper.hasAllPermissions(this)) {
            PermissionHelper.requestPermissions(this);
        } else {
            PermissionHelper.checkLocationServices(this);
        }
    }

    private void initViews() {
        recyclerView = findViewById(R.id.recyclerView);
        tvStatus = findViewById(R.id.tvStatus);
        tvEmpty = findViewById(R.id.tvEmpty);
        btnScanClassic = findViewById(R.id.btnScanClassic);
        btnScanBLE = findViewById(R.id.btnScanBLE);
        btnStopScan = findViewById(R.id.btnStopScan);

        btnScanClassic.setOnClickListener(v -> startClassicBtScan());
        btnScanBLE.setOnClickListener(v -> startBLEScan());
        btnStopScan.setOnClickListener(v -> stopScan());
    }

    private void initRecyclerView() {
        deviceAdapter = new DeviceAdapter();
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(deviceAdapter);
    }

    private void initScanManager() {
        scanManager = new BluetoothScanManager(this);
        scanManager.setScanListener(new BluetoothScanManager.ScanListener() {
            @Override
            public void onDeviceFound(BluetoothDevice device) {
                deviceAdapter.addDevice(device);
                updateEmptyState();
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

        deviceAdapter.clearDevices();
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

        deviceAdapter.clearDevices();
        scanManager.clearCache();
        scanManager.startBLEScan();
    }

    private void stopScan() {
        scanManager.stopAllScans();
    }

    private void updateEmptyState() {
        runOnUiThread(() -> {
            if (deviceAdapter.getItemCount() == 0) {
                tvEmpty.setVisibility(View.VISIBLE);
                recyclerView.setVisibility(View.GONE);
            } else {
                tvEmpty.setVisibility(View.GONE);
                recyclerView.setVisibility(View.VISIBLE);
            }
        });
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
    }
}

