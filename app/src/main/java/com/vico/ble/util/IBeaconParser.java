package com.vico.ble.util;

import android.bluetooth.le.ScanRecord;
import com.vico.ble.model.BluetoothDevice;

import java.util.UUID;

/**
 * Parser for iBeacon advertising packets.
 * iBeacon format: https://developer.apple.com/ibeacon/
 * 
 * iBeacon packet structure:
 * - Company ID: 0x004C (Apple)
 * - Data Type: 0x02 (iBeacon)
 * - Data Length: 0x15 (21 bytes)
 * - UUID: 16 bytes
 * - Major: 2 bytes (big-endian)
 * - Minor: 2 bytes (big-endian)
 * - TX Power: 1 byte (signed)
 */
public class IBeaconParser {

    private static final int APPLE_COMPANY_ID = 0x004C;
    private static final int IBEACON_TYPE = 0x02;
    private static final int IBEACON_DATA_LENGTH = 0x15;

    /**
     * Parses iBeacon data from BLE scan record
     * @param scanRecord The scan record from BLE scan
     * @return IBeaconData if valid iBeacon packet, null otherwise
     */
    public static BluetoothDevice.IBeaconData parse(ScanRecord scanRecord) {
        if (scanRecord == null) {
            return null;
        }

        byte[] manufacturerData = scanRecord.getManufacturerSpecificData(APPLE_COMPANY_ID);
        if (manufacturerData == null || manufacturerData.length < 23) {
            return null;
        }

        // Check if it's an iBeacon packet
        // First byte should be 0x02 (iBeacon type)
        // Second byte should be 0x15 (data length)
        if (manufacturerData[0] != IBEACON_TYPE || manufacturerData[1] != IBEACON_DATA_LENGTH) {
            return null;
        }

        try {
            // Extract UUID (16 bytes, starting at index 2)
            byte[] uuidBytes = new byte[16];
            System.arraycopy(manufacturerData, 2, uuidBytes, 0, 16);
            UUID uuid = bytesToUUID(uuidBytes);

            // Extract Major (2 bytes, big-endian, at index 18)
            int major = ((manufacturerData[18] & 0xFF) << 8) | (manufacturerData[19] & 0xFF);

            // Extract Minor (2 bytes, big-endian, at index 20)
            int minor = ((manufacturerData[20] & 0xFF) << 8) | (manufacturerData[21] & 0xFF);

            // Extract TX Power (1 byte, signed, at index 22)
            int txPower = (int) manufacturerData[22];

            return new BluetoothDevice.IBeaconData(uuid, major, minor, txPower);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Converts 16-byte array to UUID
     */
    private static UUID bytesToUUID(byte[] bytes) {
        if (bytes.length != 16) {
            throw new IllegalArgumentException("UUID must be 16 bytes");
        }

        long mostSignificantBits = 0;
        long leastSignificantBits = 0;

        for (int i = 0; i < 8; i++) {
            mostSignificantBits = (mostSignificantBits << 8) | (bytes[i] & 0xFF);
        }

        for (int i = 8; i < 16; i++) {
            leastSignificantBits = (leastSignificantBits << 8) | (bytes[i] & 0xFF);
        }

        return new UUID(mostSignificantBits, leastSignificantBits);
    }
}


