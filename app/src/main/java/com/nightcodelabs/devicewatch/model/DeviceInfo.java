package com.nightcodelabs.devicewatch.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;
import java.util.ArrayList;

public class DeviceInfo {

    @SerializedName("deviceId")
    private String deviceId;

    @SerializedName("deviceName")
    private String deviceName;

    @SerializedName("deviceModel")
    private String deviceModel;

    @SerializedName("batteryLevel")
    private int batteryLevel;

    @SerializedName("isCharging")
    private boolean isCharging;

    @SerializedName("temperature")
    private float temperature; // in Celsius

    @SerializedName("ipAddress")
    private String ipAddress;

    @SerializedName("accessories")
    private List<AccessoryInfo> accessories;

    @SerializedName("timestamp")
    private long timestamp;

    @SerializedName("isMainDevice")
    private boolean isMainDevice;

    // Runtime fields (not serialized from remote)
    private boolean isOnline = true;
    private boolean isRegistered = false;

    public DeviceInfo() {
        this.accessories = new ArrayList<>();
        this.timestamp = System.currentTimeMillis();
    }

    public DeviceInfo(String deviceId, String deviceName, String deviceModel, String ipAddress) {
        this.deviceId = deviceId;
        this.deviceName = deviceName;
        this.deviceModel = deviceModel;
        this.ipAddress = ipAddress;
        this.accessories = new ArrayList<>();
        this.timestamp = System.currentTimeMillis();
    }

    // --- Getters ---
    public String getDeviceId() { return deviceId; }
    public String getDeviceName() { return deviceName; }
    public String getDeviceModel() { return deviceModel; }
    public int getBatteryLevel() { return batteryLevel; }
    public boolean isCharging() { return isCharging; }
    public float getTemperature() { return temperature; }
    public String getIpAddress() { return ipAddress; }
    public List<AccessoryInfo> getAccessories() { return accessories; }
    public long getTimestamp() { return timestamp; }
    public boolean isMainDevice() { return isMainDevice; }
    public boolean isOnline() { return isOnline; }
    public boolean isRegistered() { return isRegistered; }

    // --- Setters ---
    public void setDeviceId(String deviceId) { this.deviceId = deviceId; }
    public void setDeviceName(String deviceName) { this.deviceName = deviceName; }
    public void setDeviceModel(String deviceModel) { this.deviceModel = deviceModel; }
    public void setBatteryLevel(int batteryLevel) { this.batteryLevel = batteryLevel; }
    public void setCharging(boolean charging) { isCharging = charging; }
    public void setTemperature(float temperature) { this.temperature = temperature; }
    public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }
    public void setAccessories(List<AccessoryInfo> accessories) { this.accessories = accessories; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
    public void setMainDevice(boolean mainDevice) { isMainDevice = mainDevice; }
    public void setOnline(boolean online) { isOnline = online; }
    public void setRegistered(boolean registered) { isRegistered = registered; }

    /** Status helpers **/
    public boolean isLowBattery(int threshold) {
        return batteryLevel <= threshold && !isCharging;
    }

    public boolean isOverheating(float threshold) {
        return temperature >= threshold;
    }

    public boolean isFullyCharged() {
        return batteryLevel >= 100 && isCharging;
    }

    public String getBatteryStatusIcon() {
        if (isCharging) return "⚡";
        if (batteryLevel <= 20) return "🪫";
        if (batteryLevel <= 50) return "🔋";
        return "🔋";
    }

    public String getTemperatureStatusText() {
        if (temperature >= 50) return "Critical";
        if (temperature >= 40) return "Hot";
        if (temperature >= 35) return "Warm";
        return "Normal";
    }
}
