package com.nightcodelabs.devicewatch.db;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.annotation.NonNull;

@Entity(tableName = "registered_devices")
public class RegisteredDevice {

    @PrimaryKey
    @NonNull
    private String deviceId;

    private String deviceName;
    private String deviceModel;
    private String lastKnownIp;
    private long registeredAt;
    private long lastSeenAt;
    private boolean isMainDevice;

    public RegisteredDevice(@NonNull String deviceId, String deviceName, String deviceModel, String lastKnownIp) {
        this.deviceId = deviceId;
        this.deviceName = deviceName;
        this.deviceModel = deviceModel;
        this.lastKnownIp = lastKnownIp;
        this.registeredAt = System.currentTimeMillis();
        this.lastSeenAt = System.currentTimeMillis();
    }

    @NonNull public String getDeviceId() { return deviceId; }
    public String getDeviceName() { return deviceName; }
    public String getDeviceModel() { return deviceModel; }
    public String getLastKnownIp() { return lastKnownIp; }
    public long getRegisteredAt() { return registeredAt; }
    public long getLastSeenAt() { return lastSeenAt; }
    public boolean isMainDevice() { return isMainDevice; }

    public void setDeviceId(@NonNull String deviceId) { this.deviceId = deviceId; }
    public void setDeviceName(String deviceName) { this.deviceName = deviceName; }
    public void setDeviceModel(String deviceModel) { this.deviceModel = deviceModel; }
    public void setLastKnownIp(String lastKnownIp) { this.lastKnownIp = lastKnownIp; }
    public void setRegisteredAt(long registeredAt) { this.registeredAt = registeredAt; }
    public void setLastSeenAt(long lastSeenAt) { this.lastSeenAt = lastSeenAt; }
    public void setMainDevice(boolean mainDevice) { isMainDevice = mainDevice; }
}
