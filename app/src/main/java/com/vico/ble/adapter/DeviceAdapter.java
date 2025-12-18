package com.vico.ble.adapter;

import android.location.Location;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.vico.ble.R;
import com.vico.ble.model.BluetoothDevice;
import com.vico.ble.util.LocationManagerHelper;

import java.util.ArrayList;
import java.util.List;

public class DeviceAdapter extends RecyclerView.Adapter<DeviceAdapter.DeviceViewHolder> {

    private List<BluetoothDevice> devices = new ArrayList<>();
    private Location userLocation;

    public void setUserLocation(Location location) {
        this.userLocation = location;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public DeviceViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
            .inflate(R.layout.item_device, parent, false);
        return new DeviceViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DeviceViewHolder holder, int position) {
        BluetoothDevice device = devices.get(position);
        holder.bind(device, userLocation);
    }

    @Override
    public int getItemCount() {
        return devices.size();
    }

    public void addDevice(BluetoothDevice device) {
        // Check if device already exists (by MAC address)
        for (int i = 0; i < devices.size(); i++) {
            if (devices.get(i).getMacAddress().equals(device.getMacAddress())) {
                // Update existing device
                devices.set(i, device);
                notifyItemChanged(i);
                return;
            }
        }
        // Add new device
        devices.add(device);
        notifyItemInserted(devices.size() - 1);
    }

    public void clearDevices() {
        devices.clear();
        notifyDataSetChanged();
    }

    public List<BluetoothDevice> getDevices() {
        return new ArrayList<>(devices);
    }

    static class DeviceViewHolder extends RecyclerView.ViewHolder {
        private TextView tvDeviceName;
        private TextView tvDeviceType;
        private TextView tvMacAddress;
        private TextView tvRSSI;
        private TextView tvSignalStrength;
        private ProgressBar progressSignal;
        private TextView tvDirection;
        private TextView tvBearing;
        private TextView tvDistance;
        private LinearLayout layoutIBeacon;
        private TextView tvUUID;
        private TextView tvMajor;
        private TextView tvMinor;
        private TextView tvTxPower;

        public DeviceViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDeviceName = itemView.findViewById(R.id.tvDeviceName);
            tvDeviceType = itemView.findViewById(R.id.tvDeviceType);
            tvMacAddress = itemView.findViewById(R.id.tvMacAddress);
            tvRSSI = itemView.findViewById(R.id.tvRSSI);
            tvSignalStrength = itemView.findViewById(R.id.tvSignalStrength);
            progressSignal = itemView.findViewById(R.id.progressSignal);
            tvDirection = itemView.findViewById(R.id.tvDirection);
            tvBearing = itemView.findViewById(R.id.tvBearing);
            tvDistance = itemView.findViewById(R.id.tvDistance);
            layoutIBeacon = itemView.findViewById(R.id.layoutIBeacon);
            tvUUID = itemView.findViewById(R.id.tvUUID);
            tvMajor = itemView.findViewById(R.id.tvMajor);
            tvMinor = itemView.findViewById(R.id.tvMinor);
            tvTxPower = itemView.findViewById(R.id.tvTxPower);
        }

        public void bind(BluetoothDevice device, Location userLocation) {
            tvDeviceName.setText(device.getName());
            tvMacAddress.setText("MAC: " + device.getMacAddress());
            
            // RSSI and Signal Strength
            int rssi = device.getRssi();
            tvRSSI.setText("RSSI: " + rssi + " dBm");
            
            // Calculate signal strength percentage (RSSI ranges from -100 to 0, with 0 being strongest)
            int signalPercent = Math.max(0, Math.min(100, (rssi + 100) * 100 / 100));
            progressSignal.setProgress(signalPercent);
            
            // Set signal strength color and indicator
            int signalColor;
            String signalText;
            if (rssi > -50) {
                signalColor = itemView.getContext().getResources().getColor(R.color.green);
                signalText = "●"; // Strong
            } else if (rssi > -70) {
                signalColor = itemView.getContext().getResources().getColor(R.color.orange);
                signalText = "●"; // Medium
            } else {
                signalColor = itemView.getContext().getResources().getColor(R.color.red);
                signalText = "●"; // Weak
            }
            tvSignalStrength.setText(signalText);
            tvSignalStrength.setTextColor(signalColor);
            progressSignal.setProgressTintList(android.content.res.ColorStateList.valueOf(signalColor));
            
            // Direction and Distance
            if (userLocation != null) {
                // Estimate distance from RSSI
                double estimatedDistance = LocationManagerHelper.estimateDistanceFromRSSI(rssi);
                tvDistance.setText("Distance: ~" + String.format("%.1f", estimatedDistance) + "m");
                tvDistance.setVisibility(View.VISIBLE);
                
                // Calculate bearing (simplified - using hash for consistent visualization)
                // In real implementation, you'd use trilateration with multiple readings
                int hash = device.getMacAddress().hashCode();
                float bearing = (hash % 360);
                if (bearing < 0) bearing += 360;
                
                // Convert bearing to compass direction
                String[] directions = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
                int index = (int) Math.round(bearing / 45.0) % 8;
                String direction = directions[index];
                
                tvDirection.setText(direction);
                tvBearing.setText(String.format("%.0f°", bearing));
                tvDirection.setVisibility(View.VISIBLE);
                tvBearing.setVisibility(View.VISIBLE);
            } else {
                tvDistance.setVisibility(View.GONE);
                tvDirection.setVisibility(View.GONE);
                tvBearing.setVisibility(View.GONE);
            }

            // Set device type badge
            String typeText;
            int typeColor;
            switch (device.getType()) {
                case CLASSIC_BT:
                    typeText = "Classic BT";
                    typeColor = itemView.getContext().getResources().getColor(R.color.green);
                    break;
                case IBEACON:
                    typeText = "iBeacon";
                    typeColor = itemView.getContext().getResources().getColor(R.color.orange);
                    break;
                case BLE:
                default:
                    typeText = "BLE";
                    typeColor = itemView.getContext().getResources().getColor(R.color.blue);
                    break;
            }
            tvDeviceType.setText(typeText);
            tvDeviceType.setBackgroundColor(typeColor);

            // Show/hide iBeacon data
            BluetoothDevice.IBeaconData iBeaconData = device.getIBeaconData();
            if (iBeaconData != null) {
                layoutIBeacon.setVisibility(View.VISIBLE);
                tvUUID.setText("UUID: " + iBeaconData.getUuid().toString());
                tvMajor.setText("Major: " + iBeaconData.getMajor());
                tvMinor.setText("Minor: " + iBeaconData.getMinor());
                tvTxPower.setText("TX Power: " + iBeaconData.getTxPower() + " dBm");
            } else {
                layoutIBeacon.setVisibility(View.GONE);
            }
        }
    }
}


