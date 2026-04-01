package com.nightcodelabs.devicewatch.model;

public class AlertSettings {

    private boolean alertsEnabled = true;

    private boolean lowBatteryAlertEnabled = true;
    private int lowBatteryThreshold = 20; // percent

    private boolean overheatAlertEnabled = true;
    private float overheatThreshold = 42.0f; // Celsius

    private boolean fullChargeAlertEnabled = true;

    private boolean accessoryAlertEnabled = true;
    private boolean accessoryLowBatteryAlertEnabled = true;
    private int accessoryLowBatteryThreshold = 20;

    private boolean accessoryConnectDisconnectAlertEnabled = true;

    public AlertSettings() {}

    // --- Getters ---
    public boolean isAlertsEnabled() { return alertsEnabled; }
    public boolean isLowBatteryAlertEnabled() { return lowBatteryAlertEnabled; }
    public int getLowBatteryThreshold() { return lowBatteryThreshold; }
    public boolean isOverheatAlertEnabled() { return overheatAlertEnabled; }
    public float getOverheatThreshold() { return overheatThreshold; }
    public boolean isFullChargeAlertEnabled() { return fullChargeAlertEnabled; }
    public boolean isAccessoryAlertEnabled() { return accessoryAlertEnabled; }
    public boolean isAccessoryLowBatteryAlertEnabled() { return accessoryLowBatteryAlertEnabled; }
    public int getAccessoryLowBatteryThreshold() { return accessoryLowBatteryThreshold; }
    public boolean isAccessoryConnectDisconnectAlertEnabled() { return accessoryConnectDisconnectAlertEnabled; }

    // --- Setters ---
    public void setAlertsEnabled(boolean alertsEnabled) { this.alertsEnabled = alertsEnabled; }
    public void setLowBatteryAlertEnabled(boolean lowBatteryAlertEnabled) { this.lowBatteryAlertEnabled = lowBatteryAlertEnabled; }
    public void setLowBatteryThreshold(int lowBatteryThreshold) { this.lowBatteryThreshold = lowBatteryThreshold; }
    public void setOverheatAlertEnabled(boolean overheatAlertEnabled) { this.overheatAlertEnabled = overheatAlertEnabled; }
    public void setOverheatThreshold(float overheatThreshold) { this.overheatThreshold = overheatThreshold; }
    public void setFullChargeAlertEnabled(boolean fullChargeAlertEnabled) { this.fullChargeAlertEnabled = fullChargeAlertEnabled; }
    public void setAccessoryAlertEnabled(boolean accessoryAlertEnabled) { this.accessoryAlertEnabled = accessoryAlertEnabled; }
    public void setAccessoryLowBatteryAlertEnabled(boolean v) { this.accessoryLowBatteryAlertEnabled = v; }
    public void setAccessoryLowBatteryThreshold(int v) { this.accessoryLowBatteryThreshold = v; }
    public void setAccessoryConnectDisconnectAlertEnabled(boolean v) { this.accessoryConnectDisconnectAlertEnabled = v; }
}
