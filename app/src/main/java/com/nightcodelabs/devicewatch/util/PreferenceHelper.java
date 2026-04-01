package com.nightcodelabs.devicewatch.util;

import android.content.Context;
import android.content.SharedPreferences;

import com.nightcodelabs.devicewatch.model.AlertSettings;
import com.google.gson.Gson;

import java.util.UUID;

public class PreferenceHelper {

    private static final String PREF_NAME = "devicewatch_prefs";

    private static final String KEY_DEVICE_ID     = "device_id";
    private static final String KEY_DEVICE_NAME   = "device_name";
    private static final String KEY_IS_MAIN       = "is_main_device";
    private static final String KEY_IS_REGISTERED = "is_registered";
    private static final String KEY_ALERT_SETTINGS = "alert_settings";
    private static final String KEY_SERVER_PORT   = "server_port";

    private static final int DEFAULT_PORT = 8765;

    private final SharedPreferences prefs;
    private final Gson gson = new Gson();

    public PreferenceHelper(Context context) {
        prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    /** Device Identity **/
    public String getDeviceId() {
        String id = prefs.getString(KEY_DEVICE_ID, null);
        if (id == null) {
            id = UUID.randomUUID().toString();
            prefs.edit().putString(KEY_DEVICE_ID, id).apply();
        }
        return id;
    }

    public String getDeviceName() {
        return prefs.getString(KEY_DEVICE_NAME, android.os.Build.MODEL);
    }

    public void setDeviceName(String name) {
        prefs.edit().putString(KEY_DEVICE_NAME, name).apply();
    }

    /** Main Device Role **/
    public boolean isMainDevice() {
        return prefs.getBoolean(KEY_IS_MAIN, false);
    }

    public void setMainDevice(boolean isMain) {
        prefs.edit().putBoolean(KEY_IS_MAIN, isMain).apply();
    }

    /** Registration State **/
    public boolean isRegistered() {
        return prefs.getBoolean(KEY_IS_REGISTERED, false);
    }

    public void setRegistered(boolean registered) {
        prefs.edit().putBoolean(KEY_IS_REGISTERED, registered).apply();
    }

    /** Server Port **/
    public int getServerPort() {
        return prefs.getInt(KEY_SERVER_PORT, DEFAULT_PORT);
    }

    /** Alert Settings **/
    public AlertSettings getAlertSettings() {
        String json = prefs.getString(KEY_ALERT_SETTINGS, null);
        if (json == null) return new AlertSettings();
        try {
            return gson.fromJson(json, AlertSettings.class);
        } catch (Exception e) {
            return new AlertSettings();
        }
    }

    public void saveAlertSettings(AlertSettings settings) {
        prefs.edit().putString(KEY_ALERT_SETTINGS, gson.toJson(settings)).apply();
    }

    /** Clear all prefs (for reset) **/
    public void clearAll() {
        prefs.edit().clear().apply();
    }
}
