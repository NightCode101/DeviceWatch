package com.nightcodelabs.devicewatch.db;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface DeviceDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(RegisteredDevice device);

    @Update
    void update(RegisteredDevice device);

    @Delete
    void delete(RegisteredDevice device);

    @Query("SELECT * FROM registered_devices ORDER BY registeredAt DESC")
    LiveData<List<RegisteredDevice>> getAllDevices();

    @Query("SELECT * FROM registered_devices ORDER BY registeredAt DESC")
    List<RegisteredDevice> getAllDevicesSync();

    @Query("SELECT * FROM registered_devices WHERE deviceId = :deviceId LIMIT 1")
    RegisteredDevice getDeviceById(String deviceId);

    @Query("SELECT * FROM registered_devices WHERE isMainDevice = 1 LIMIT 1")
    RegisteredDevice getMainDevice();

    @Query("UPDATE registered_devices SET isMainDevice = 0")
    void clearMainDevice();

    @Query("UPDATE registered_devices SET isMainDevice = 1 WHERE deviceId = :deviceId")
    void setMainDevice(String deviceId);

    @Query("UPDATE registered_devices SET lastKnownIp = :ip, lastSeenAt = :time WHERE deviceId = :deviceId")
    void updateLastSeen(String deviceId, String ip, long time);

    @Query("SELECT COUNT(*) FROM registered_devices")
    int getDeviceCount();

    @Query("DELETE FROM registered_devices WHERE deviceId = :deviceId")
    void deleteById(String deviceId);
}
