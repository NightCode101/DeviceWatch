package com.nightcodelabs.devicewatch.util;

import android.Manifest;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothProfile;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.util.Log;

import androidx.annotation.RequiresPermission;

import com.nightcodelabs.devicewatch.model.AccessoryInfo;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class BluetoothHelper {

    private static final String TAG = "BluetoothHelper";

    // Raw int constants — avoids compile-time dependency on SDK symbols
    // that may not be present in all AGP/SDK build environments.
    // BluetoothDevice.METADATA_MAIN_BATTERY_LEVEL = 11 (API 30)
    // BluetoothDevice.METADATA_DEVICE_TYPE        = 17 (API 30)
    private static final int METADATA_MAIN_BATTERY_LEVEL = 11;
    private static final int METADATA_DEVICE_TYPE        = 17;

    // BluetoothClass.Device raw values (avoids missing symbol AUDIO_VIDEO_HEADSET)
    private static final int BT_CLASS_AUDIO_VIDEO_HEADSET     = 0x0408;
    private static final int BT_CLASS_AUDIO_VIDEO_HEADPHONES  = 0x0418;
    private static final int BT_CLASS_AUDIO_VIDEO_LOUDSPEAKER = 0x0414;
    private static final int BT_CLASS_WEARABLE_WRIST_WATCH    = 0x0d00;

    public interface AccessoryCallback {
        void onAccessoriesLoaded(List<AccessoryInfo> accessories);
    }

    public static boolean isBluetoothAvailable(Context context) {
        BluetoothManager btManager = (BluetoothManager) context.getSystemService(Context.BLUETOOTH_SERVICE);
        return btManager != null && btManager.getAdapter() != null;
    }

    public static void getConnectedAccessories(Context context, AccessoryCallback callback) {
        List<AccessoryInfo> accessories = new ArrayList<>();

        if (!isBluetoothAvailable(context)) {
            callback.onAccessoriesLoaded(accessories);
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (context.checkSelfPermission(android.Manifest.permission.BLUETOOTH_CONNECT)
                    != PackageManager.PERMISSION_GRANTED) {
                callback.onAccessoriesLoaded(accessories);
                return;
            }
        }

        BluetoothManager btManager = (BluetoothManager) context.getSystemService(Context.BLUETOOTH_SERVICE);
        if (btManager == null) { callback.onAccessoriesLoaded(accessories); return; }

        BluetoothAdapter adapter = btManager.getAdapter();
        if (adapter == null || !adapter.isEnabled()) { callback.onAccessoriesLoaded(accessories); return; }

        try {
            Set<BluetoothDevice> bondedDevices = adapter.getBondedDevices();
            if (bondedDevices == null) { callback.onAccessoriesLoaded(accessories); return; }

            for (BluetoothDevice device : bondedDevices) {
                int[] profiles = {BluetoothProfile.A2DP, BluetoothProfile.HEADSET, BluetoothProfile.HID_DEVICE};
                boolean isConnected = false;
                for (int profile : profiles) {
                    List<BluetoothDevice> connected = btManager.getConnectedDevices(profile);
                    if (connected != null && connected.contains(device)) {
                        isConnected = true;
                        break;
                    }
                }

                // Battery: try getMetadata() via reflection (API 30+), fallback to OEM method
                int batteryLevel = -1;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    batteryLevel = getMetadataInt(device, METADATA_MAIN_BATTERY_LEVEL);
                }
                if (batteryLevel < 0) {
                    batteryLevel = getBatteryLevelFallback(device);
                }

                accessories.add(new AccessoryInfo(
                        device.getName() != null ? device.getName() : "Unknown Device",
                        device.getAddress(),
                        getDeviceType(device),
                        batteryLevel,
                        isConnected
                ));
            }
        } catch (SecurityException e) {
            Log.e(TAG, "Bluetooth permission denied: " + e.getMessage());
        }

        callback.onAccessoriesLoaded(accessories);
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    private static int getMetadataInt(BluetoothDevice device, int key) {
        try {
            Method m = BluetoothDevice.class.getMethod("getMetadata", int.class);
            byte[] result = (byte[]) m.invoke(device, key);
            if (result != null) return Integer.parseInt(new String(result).trim());
        } catch (Exception e) {
            Log.d(TAG, "getMetadata(" + key + ") n/a: " + e.getMessage());
        }
        return -1;
    }

    private static int getBatteryLevelFallback(BluetoothDevice device) {
        try {
            Method m = device.getClass().getMethod("getBatteryLevel");
            Object result = m.invoke(device);
            if (result instanceof Integer) {
                int lvl = (Integer) result;
                if (lvl >= 0 && lvl <= 100) return lvl;
            }
        } catch (Exception ignored) {}
        return -1;
    }

    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    private static String getDeviceType(BluetoothDevice device) {
        // 1. Metadata string (API 30+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                Method m = BluetoothDevice.class.getMethod("getMetadata", int.class);
                byte[] result = (byte[]) m.invoke(device, METADATA_DEVICE_TYPE);
                if (result != null) {
                    String t = new String(result).toUpperCase();
                    if (t.contains("WATCH") || t.contains("WEARABLE")) return "WATCH";
                    if (t.contains("HEADPHONE"))                        return "HEADPHONE";
                    if (t.contains("EARPHONE") || t.contains("TWS"))   return "EARPHONE";
                    if (t.contains("SPEAKER"))                         return "SPEAKER";
                }
            } catch (Exception ignored) {}
        }

        // 2. Bluetooth device class (raw ints)
        if (device.getBluetoothClass() != null) {
            int cls = device.getBluetoothClass().getDeviceClass();
            if (cls == BT_CLASS_AUDIO_VIDEO_HEADPHONES)  return "HEADPHONE";
            if (cls == BT_CLASS_AUDIO_VIDEO_HEADSET)     return "EARPHONE";
            if (cls == BT_CLASS_AUDIO_VIDEO_LOUDSPEAKER) return "SPEAKER";
            if (cls == BT_CLASS_WEARABLE_WRIST_WATCH)    return "WATCH";
        }

        // 3. Name heuristics
        String name = device.getName() != null ? device.getName().toLowerCase() : "";
        if (name.contains("watch") || name.contains("band") || name.contains("gear"))    return "WATCH";
        if (name.contains("buds") || name.contains("airpod") || name.contains("earbud")
                || name.contains("tws") || name.contains("earphone")
                || name.contains("freebuds"))                                             return "EARPHONE";
        if (name.contains("headphone") || name.contains("headset")
                || name.contains("wh-") || name.contains("wf-"))                         return "HEADPHONE";
        if (name.contains("speaker") || name.contains("jbl")
                || name.contains("bose") || name.contains("soundlink"))                  return "SPEAKER";

        return "OTHER";
    }
}
