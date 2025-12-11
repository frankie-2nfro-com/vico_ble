package com.vico.ble.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.vico.ble.R;
import com.vico.ble.model.BluetoothDevice;

import java.util.ArrayList;
import java.util.List;

public class DeviceAdapter extends RecyclerView.Adapter<DeviceAdapter.DeviceViewHolder> {

    private List<BluetoothDevice> devices = new ArrayList<>();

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
        holder.bind(device);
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
            layoutIBeacon = itemView.findViewById(R.id.layoutIBeacon);
            tvUUID = itemView.findViewById(R.id.tvUUID);
            tvMajor = itemView.findViewById(R.id.tvMajor);
            tvMinor = itemView.findViewById(R.id.tvMinor);
            tvTxPower = itemView.findViewById(R.id.tvTxPower);
        }

        public void bind(BluetoothDevice device) {
            tvDeviceName.setText(device.getName());
            tvMacAddress.setText("MAC: " + device.getMacAddress());
            tvRSSI.setText("RSSI: " + device.getRssi() + " dBm");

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

