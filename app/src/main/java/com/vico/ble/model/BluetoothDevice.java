package com.vico.ble.model;

import java.util.UUID;

public class BluetoothDevice {
    private String name;
    private String macAddress;
    private int rssi;
    private DeviceType type;
    private IBeaconData iBeaconData;
    private long lastSeen;

    public enum DeviceType {
        CLASSIC_BT,
        BLE,
        IBEACON
    }

    public BluetoothDevice(String name, String macAddress, int rssi, DeviceType type) {
        this.name = name != null ? name : "Unknown Device";
        this.macAddress = macAddress;
        this.rssi = rssi;
        this.type = type;
        this.lastSeen = System.currentTimeMillis();
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getMacAddress() {
        return macAddress;
    }

    public void setMacAddress(String macAddress) {
        this.macAddress = macAddress;
    }

    public int getRssi() {
        return rssi;
    }

    public void setRssi(int rssi) {
        this.rssi = rssi;
    }

    public DeviceType getType() {
        return type;
    }

    public void setType(DeviceType type) {
        this.type = type;
    }

    public IBeaconData getIBeaconData() {
        return iBeaconData;
    }

    public void setIBeaconData(IBeaconData iBeaconData) {
        this.iBeaconData = iBeaconData;
        if (iBeaconData != null) {
            this.type = DeviceType.IBEACON;
        }
    }

    public long getLastSeen() {
        return lastSeen;
    }

    public void updateLastSeen() {
        this.lastSeen = System.currentTimeMillis();
    }

    public static class IBeaconData {
        private UUID uuid;
        private int major;
        private int minor;
        private int txPower;

        public IBeaconData(UUID uuid, int major, int minor, int txPower) {
            this.uuid = uuid;
            this.major = major;
            this.minor = minor;
            this.txPower = txPower;
        }

        public UUID getUuid() {
            return uuid;
        }

        public int getMajor() {
            return major;
        }

        public int getMinor() {
            return minor;
        }

        public int getTxPower() {
            return txPower;
        }
    }
}


