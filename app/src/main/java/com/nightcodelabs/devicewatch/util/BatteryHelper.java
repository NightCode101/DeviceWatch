package com.nightcodelabs.devicewatch.util;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;

public class BatteryHelper {

    public static class BatteryStatus {
        public int level;
        public boolean isCharging;
        public float temperature; // Celsius
        public String chargeType; // USB, AC, Wireless
        public boolean isFullyCharged;

        @Override
        public String toString() {
            return level + "% | " + (isCharging ? "Charging via " + chargeType : "Discharging")
                    + " | Temp: " + String.format("%.1f", temperature) + "°C";
        }
    }

    public static BatteryStatus getBatteryStatus(Context context) {
        IntentFilter filter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        Intent batteryStatus = context.registerReceiver(null, filter);

        BatteryStatus status = new BatteryStatus();

        if (batteryStatus == null) return status;

        // Level
        int level = batteryStatus.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = batteryStatus.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
        status.level = (scale > 0) ? (int) ((level / (float) scale) * 100) : 0;

        // Charging state
        int plugged = batteryStatus.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0);
        int chargingStatus = batteryStatus.getIntExtra(BatteryManager.EXTRA_STATUS, -1);

        status.isCharging = (chargingStatus == BatteryManager.BATTERY_STATUS_CHARGING
                || chargingStatus == BatteryManager.BATTERY_STATUS_FULL);

        status.isFullyCharged = (status.level >= 100 && status.isCharging)
                || chargingStatus == BatteryManager.BATTERY_STATUS_FULL;

        // Charge type
        if (plugged == BatteryManager.BATTERY_PLUGGED_AC) {
            status.chargeType = "AC";
        } else if (plugged == BatteryManager.BATTERY_PLUGGED_USB) {
            status.chargeType = "USB";
        } else if (plugged == BatteryManager.BATTERY_PLUGGED_WIRELESS) {
            status.chargeType = "Wireless";
        } else {
            status.chargeType = "None";
        }

        // Temperature (in tenths of a degree Celsius)
        int temp = batteryStatus.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0);
        status.temperature = temp / 10.0f;

        return status;
    }

    public static String getBatteryIcon(int level, boolean charging) {
        if (charging) return "⚡";
        if (level >= 80) return "🔋";
        if (level >= 50) return "🔋";
        if (level >= 20) return "🪫";
        return "🪫";
    }

    public static int getBatteryColorRes(int level) {
        if (level >= 50) return com.nightcodelabs.devicewatch.R.color.battery_high;
        if (level >= 20) return com.nightcodelabs.devicewatch.R.color.battery_medium;
        return com.nightcodelabs.devicewatch.R.color.battery_low;
    }

    public static String getTempStatusText(float temp) {
        if (temp >= 50) return "Critical ⚠️";
        if (temp >= 42) return "Overheating 🔥";
        if (temp >= 38) return "Warm 🌡️";
        return "Normal ✓";
    }

    public static int getTempColorRes(float temp) {
        if (temp >= 42) return com.nightcodelabs.devicewatch.R.color.temp_high;
        if (temp >= 38) return com.nightcodelabs.devicewatch.R.color.temp_medium;
        return com.nightcodelabs.devicewatch.R.color.temp_normal;
    }
}
