package com.nightcodelabs.devicewatch.model;

import com.google.gson.annotations.SerializedName;

public class AccessoryInfo {

    public enum AccessoryType {
        EARPHONE, HEADPHONE, WATCH, SPEAKER, KEYBOARD, MOUSE, OTHER
    }

    @SerializedName("name")
    private String name;

    @SerializedName("address")
    private String address; // Bluetooth MAC

    @SerializedName("type")
    private String type;

    @SerializedName("batteryLevel")
    private int batteryLevel; // -1 if unknown

    @SerializedName("isConnected")
    private boolean isConnected;

    public AccessoryInfo() {
        this.batteryLevel = -1;
    }

    public AccessoryInfo(String name, String address, String type, int batteryLevel, boolean isConnected) {
        this.name = name;
        this.address = address;
        this.type = type;
        this.batteryLevel = batteryLevel;
        this.isConnected = isConnected;
    }

    public String getName() { return name; }
    public String getAddress() { return address; }
    public String getType() { return type; }
    public int getBatteryLevel() { return batteryLevel; }
    public boolean isConnected() { return isConnected; }

    public void setName(String name) { this.name = name; }
    public void setAddress(String address) { this.address = address; }
    public void setType(String type) { this.type = type; }
    public void setBatteryLevel(int batteryLevel) { this.batteryLevel = batteryLevel; }
    public void setConnected(boolean connected) { isConnected = connected; }

    public String getTypeIcon() {
        if (type == null) return "🎧";
        switch (type.toUpperCase()) {
            case "EARPHONE": return "🎧";
            case "HEADPHONE": return "🎧";
            case "WATCH": return "⌚";
            case "SPEAKER": return "🔊";
            case "KEYBOARD": return "⌨️";
            case "MOUSE": return "🖱️";
            default: return "📱";
        }
    }

    public boolean hasBattery() {
        return batteryLevel >= 0;
    }

    public boolean isFullyCharged() {
        return batteryLevel >= 100;
    }

    public boolean isLowBattery(int threshold) {
        return hasBattery() && batteryLevel <= threshold;
    }
}
