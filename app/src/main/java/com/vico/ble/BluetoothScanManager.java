package com.vico.ble;

import android.Manifest;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothManager;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanFilter;
import android.bluetooth.le.ScanResult;
import android.bluetooth.le.ScanSettings;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.RequiresApi;

import com.vico.ble.model.BluetoothDevice;
import com.vico.ble.util.IBeaconParser;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Manages both Classic Bluetooth and BLE scanning
 */
public class BluetoothScanManager {

    public interface ScanListener {
        void onDeviceFound(BluetoothDevice device);
        void onScanStarted();
        void onScanStopped();
        void onScanError(String error);
    }

    private Context context;
    private BluetoothAdapter bluetoothAdapter;
    private BluetoothLeScanner bleScanner;
    private ScanListener listener;
    private Handler mainHandler;

    // Classic BT
    private BroadcastReceiver classicBtReceiver;
    private boolean isScanningClassicBt = false;

    // BLE
    private ScanCallback bleScanCallback;
    private boolean isScanningBLE = false;
    private long lastScanStartTime = 0;
    private static final long MIN_SCAN_INTERVAL_MS = 30000; // 30 seconds minimum between scans

    // Device cache to avoid duplicates
    private Map<String, BluetoothDevice> deviceCache = new HashMap<>();

    public BluetoothScanManager(Context context) {
        this.context = context;
        this.mainHandler = new Handler(Looper.getMainLooper());

        BluetoothManager bluetoothManager = (BluetoothManager) context.getSystemService(Context.BLUETOOTH_SERVICE);
        if (bluetoothManager != null) {
            bluetoothAdapter = bluetoothManager.getAdapter();
        }
    }

    /**
     * Set the scan listener
     */
    public void setScanListener(ScanListener listener) {
        this.listener = listener;
    }

    /**
     * Check if Bluetooth is available and enabled
     */
    public boolean isBluetoothAvailable() {
        return bluetoothAdapter != null && bluetoothAdapter.isEnabled();
    }

    /**
     * Start scanning for Classic Bluetooth devices
     */
    public void startClassicBtScan() {
        if (!isBluetoothAvailable()) {
            notifyError("Bluetooth is not available or not enabled");
            return;
        }

        if (isScanningClassicBt) {
            return;
        }

        if (bluetoothAdapter.isDiscovering()) {
            try {
                bluetoothAdapter.cancelDiscovery();
            } catch (SecurityException e) {
                // Permission denied
            }
        }

        // Register receiver for Classic BT discovery
        classicBtReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                String action = intent.getAction();
                if (android.bluetooth.BluetoothDevice.ACTION_FOUND.equals(action)) {
                    android.bluetooth.BluetoothDevice device = intent.getParcelableExtra(android.bluetooth.BluetoothDevice.EXTRA_DEVICE);
                    if (device != null) {
                        int rssi = intent.getShortExtra(android.bluetooth.BluetoothDevice.EXTRA_RSSI, Short.MIN_VALUE);
                        handleClassicBtDevice(device, rssi);
                    }
                } else if (BluetoothAdapter.ACTION_DISCOVERY_FINISHED.equals(action)) {
                    stopClassicBtScan();
                }
            }
        };

        IntentFilter filter = new IntentFilter();
        filter.addAction(android.bluetooth.BluetoothDevice.ACTION_FOUND);
        filter.addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED);
        context.registerReceiver(classicBtReceiver, filter);

        isScanningClassicBt = true;
        notifyScanStarted();

        // Start discovery
        try {
            boolean started = bluetoothAdapter.startDiscovery();
            if (!started) {
                notifyError("Failed to start Classic BT scan");
                stopClassicBtScan();
            }
        } catch (SecurityException e) {
            notifyError("Permission denied: " + e.getMessage());
            stopClassicBtScan();
        }
    }

    /**
     * Stop scanning for Classic Bluetooth devices
     */
    public void stopClassicBtScan() {
        if (!isScanningClassicBt) {
            return;
        }

        if (bluetoothAdapter != null && bluetoothAdapter.isDiscovering()) {
            try {
                bluetoothAdapter.cancelDiscovery();
            } catch (SecurityException e) {
                // Permission denied
            }
        }

        if (classicBtReceiver != null) {
            try {
                context.unregisterReceiver(classicBtReceiver);
            } catch (Exception e) {
                // Receiver might not be registered
            }
            classicBtReceiver = null;
        }

        isScanningClassicBt = false;
        notifyScanStopped();
    }

    /**
     * Start scanning for BLE devices
     */
    @RequiresApi(api = Build.VERSION_CODES.LOLLIPOP)
    public void startBLEScan() {
        if (!isBluetoothAvailable()) {
            notifyError("Bluetooth is not available or not enabled");
            return;
        }

        if (isScanningBLE) {
            return;
        }

        // Check scan frequency throttling
        long timeSinceLastScan = System.currentTimeMillis() - lastScanStartTime;
        if (timeSinceLastScan < MIN_SCAN_INTERVAL_MS && lastScanStartTime > 0) {
            notifyError("Please wait before starting another scan (throttling protection)");
            return;
        }

        if (bleScanner == null) {
            try {
                bleScanner = bluetoothAdapter.getBluetoothLeScanner();
                if (bleScanner == null) {
                    notifyError("BLE Scanner not available");
                    return;
                }
            } catch (SecurityException e) {
                notifyError("Permission denied: " + e.getMessage());
                return;
            }
        }

        // Create scan callback
        bleScanCallback = new ScanCallback() {
            @Override
            public void onScanResult(int callbackType, ScanResult result) {
                handleBLEDevice(result);
            }

            @Override
            public void onBatchScanResults(List<ScanResult> results) {
                for (ScanResult result : results) {
                    handleBLEDevice(result);
                }
            }

            @Override
            public void onScanFailed(int errorCode) {
                String error;
                switch (errorCode) {
                    case SCAN_FAILED_APPLICATION_REGISTRATION_FAILED:
                        error = "Application registration failed";
                        break;
                    case SCAN_FAILED_FEATURE_UNSUPPORTED:
                        error = "BLE scanning not supported";
                        break;
                    case SCAN_FAILED_INTERNAL_ERROR:
                        error = "Internal error";
                        break;
                    case SCAN_FAILED_OUT_OF_HARDWARE_RESOURCES:
                        error = "Out of hardware resources";
                        break;
                    case SCAN_FAILED_SCANNING_TOO_FREQUENTLY:
                        error = "Scanning too frequently (throttled)";
                        break;
                    default:
                        error = "Unknown error: " + errorCode;
                }
                notifyError(error);
                stopBLEScan();
            }
        };

        // Configure scan settings
        ScanSettings.Builder settingsBuilder = new ScanSettings.Builder();
        settingsBuilder.setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            settingsBuilder.setCallbackType(ScanSettings.CALLBACK_TYPE_ALL_MATCHES);
            settingsBuilder.setMatchMode(ScanSettings.MATCH_MODE_AGGRESSIVE);
        }

        // Start scan
        try {
            bleScanner.startScan(new ArrayList<ScanFilter>(), settingsBuilder.build(), bleScanCallback);
            isScanningBLE = true;
            lastScanStartTime = System.currentTimeMillis();
            notifyScanStarted();
        } catch (SecurityException e) {
            notifyError("Permission denied: " + e.getMessage());
        } catch (Exception e) {
            notifyError("Failed to start BLE scan: " + e.getMessage());
        }
    }

    /**
     * Stop scanning for BLE devices
     */
    @RequiresApi(api = Build.VERSION_CODES.LOLLIPOP)
    public void stopBLEScan() {
        if (!isScanningBLE || bleScanner == null || bleScanCallback == null) {
            return;
        }

        try {
            bleScanner.stopScan(bleScanCallback);
        } catch (SecurityException e) {
            // Ignore
        } catch (Exception e) {
            // Ignore
        }

        bleScanCallback = null;
        isScanningBLE = false;
        notifyScanStopped();
    }

    /**
     * Stop all scanning
     */
    public void stopAllScans() {
        stopClassicBtScan();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            stopBLEScan();
        }
    }

    /**
     * Check if currently scanning
     */
    public boolean isScanning() {
        return isScanningClassicBt || isScanningBLE;
    }

    /**
     * Clear device cache
     */
    public void clearCache() {
        deviceCache.clear();
    }

    /**
     * Handle Classic BT device discovery
     */
    private void handleClassicBtDevice(android.bluetooth.BluetoothDevice device, int rssi) {
        String address = device.getAddress();
        String name = device.getName();

        BluetoothDevice btDevice = new BluetoothDevice(
            name,
            address,
            rssi,
            BluetoothDevice.DeviceType.CLASSIC_BT
        );

        // Update cache or add new device
        if (deviceCache.containsKey(address)) {
            BluetoothDevice existing = deviceCache.get(address);
            existing.setRssi(rssi);
            existing.updateLastSeen();
            if (name != null) {
                existing.setName(name);
            }
            btDevice = existing;
        } else {
            deviceCache.put(address, btDevice);
        }

        notifyDeviceFound(btDevice);
    }

    /**
     * Handle BLE device scan result
     */
    private void handleBLEDevice(ScanResult result) {
        android.bluetooth.BluetoothDevice device = result.getDevice();
        String address = device.getAddress();
        String name = device.getName();
        int rssi = result.getRssi();

        BluetoothDevice btDevice;

        // Check if we already have this device
        if (deviceCache.containsKey(address)) {
            btDevice = deviceCache.get(address);
            btDevice.setRssi(rssi);
            btDevice.updateLastSeen();
            if (name != null) {
                btDevice.setName(name);
            }
        } else {
            btDevice = new BluetoothDevice(
                name,
                address,
                rssi,
                BluetoothDevice.DeviceType.BLE
            );
            deviceCache.put(address, btDevice);
        }

        // Try to parse iBeacon data
        if (result.getScanRecord() != null) {
            BluetoothDevice.IBeaconData iBeaconData = IBeaconParser.parse(result.getScanRecord());
            if (iBeaconData != null) {
                btDevice.setIBeaconData(iBeaconData);
            }
        }

        notifyDeviceFound(btDevice);
    }

    /**
     * Notify listener on main thread
     */
    private void notifyDeviceFound(BluetoothDevice device) {
        if (listener != null) {
            mainHandler.post(() -> listener.onDeviceFound(device));
        }
    }

    private void notifyScanStarted() {
        if (listener != null) {
            mainHandler.post(() -> listener.onScanStarted());
        }
    }

    private void notifyScanStopped() {
        if (listener != null) {
            mainHandler.post(() -> listener.onScanStopped());
        }
    }

    private void notifyError(String error) {
        if (listener != null) {
            mainHandler.post(() -> listener.onScanError(error));
        }
    }
}

