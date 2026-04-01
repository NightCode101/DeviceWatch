package com.nightcodelabs.devicewatch.service;

import android.app.Service;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import android.os.Binder;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

import com.nightcodelabs.devicewatch.model.AccessoryInfo;
import com.nightcodelabs.devicewatch.model.DeviceInfo;
import com.nightcodelabs.devicewatch.network.StatusServer;
import com.nightcodelabs.devicewatch.util.BatteryHelper;
import com.nightcodelabs.devicewatch.util.BluetoothHelper;
import com.nightcodelabs.devicewatch.util.NetworkUtils;
import com.nightcodelabs.devicewatch.util.NotificationHelper;
import com.nightcodelabs.devicewatch.util.PreferenceHelper;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Foreground service that:
 * 1. Runs NanoHTTPD server (responds to /status requests)
 * 2. Registers itself via NSD so other devices can discover it
 * 3. Periodically updates its own status data
 */
public class DeviceStatusService extends Service implements StatusServer.StatusServerProvider {

    private static final String TAG = "DeviceStatusService";
    public static final String NSD_SERVICE_TYPE = "_devicewatch._tcp.";
    public static final String NSD_SERVICE_NAME_PREFIX = "DeviceWatch_";

    private final IBinder binder = new LocalBinder();
    private StatusServer server;
    private NsdManager nsdManager;
    private NsdManager.RegistrationListener nsdRegistrationListener;
    private ScheduledExecutorService executor;

    private PreferenceHelper prefs;
    private DeviceInfo currentStatus;
    private boolean nsdRegistered = false;

    public class LocalBinder extends Binder {
        public DeviceStatusService getService() {
            return DeviceStatusService.this;
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        prefs = new PreferenceHelper(this);
        NotificationHelper.createChannels(this);

        currentStatus = new DeviceInfo(
                prefs.getDeviceId(),
                prefs.getDeviceName(),
                Build.MODEL,
                NetworkUtils.getWifiIpAddress(this)
        );
        currentStatus.setMainDevice(prefs.isMainDevice());
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        startForeground(NotificationHelper.NOTIF_SERVICE,
                NotificationHelper.buildServiceNotification(this));

        startHttpServer();
        startStatusUpdater();
        registerWithNsd();

        return START_STICKY;
    }

    private void startHttpServer() {
        server = new StatusServer(this, prefs.getServerPort());
        server.setStatusProvider(this);
        server.setAlertListener(alertJson -> {
            // This device received an alert from another device
            Log.d(TAG, "Alert received: " + alertJson);
        });

        try {
            server.start();
            Log.d(TAG, "HTTP server started on port " + prefs.getServerPort());
        } catch (IOException e) {
            Log.e(TAG, "Failed to start HTTP server: " + e.getMessage());
        }
    }

    private void startStatusUpdater() {
        executor = Executors.newSingleThreadScheduledExecutor();
        executor.scheduleAtFixedRate(this::updateStatus, 0, 5, TimeUnit.SECONDS);
    }

    private void updateStatus() {
        try {
            // Battery
            BatteryHelper.BatteryStatus battery = BatteryHelper.getBatteryStatus(this);
            currentStatus.setBatteryLevel(battery.level);
            currentStatus.setCharging(battery.isCharging);
            currentStatus.setTemperature(battery.temperature);

            // IP (may change)
            currentStatus.setIpAddress(NetworkUtils.getWifiIpAddress(this));
            currentStatus.setTimestamp(System.currentTimeMillis());

            // Bluetooth accessories
            BluetoothHelper.getConnectedAccessories(this, accessories -> {
                currentStatus.setAccessories(accessories);
                Log.d(TAG, "Status updated: battery=" + battery.level + "% temp=" + battery.temperature);
            });
        } catch (Exception e) {
            Log.e(TAG, "Error updating status: " + e.getMessage());
        }
    }

    private void registerWithNsd() {
        nsdManager = (NsdManager) getSystemService(NSD_SERVICE);
        if (nsdManager == null) return;

        String serviceName = NSD_SERVICE_NAME_PREFIX + prefs.getDeviceId().substring(0, 8);

        NsdServiceInfo serviceInfo = new NsdServiceInfo();
        serviceInfo.setServiceName(serviceName);
        serviceInfo.setServiceType(NSD_SERVICE_TYPE);
        serviceInfo.setPort(prefs.getServerPort());

        // Embed device ID in TXT record so we can identify without polling
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            serviceInfo.setAttribute("deviceId", prefs.getDeviceId());
            serviceInfo.setAttribute("deviceName", prefs.getDeviceName());
        }

        nsdRegistrationListener = new NsdManager.RegistrationListener() {
            @Override public void onRegistrationFailed(NsdServiceInfo si, int errorCode) {
                Log.e(TAG, "NSD registration failed: " + errorCode);
            }
            @Override public void onUnregistrationFailed(NsdServiceInfo si, int errorCode) {
                Log.e(TAG, "NSD unregistration failed: " + errorCode);
            }
            @Override public void onServiceRegistered(NsdServiceInfo si) {
                Log.d(TAG, "NSD registered: " + si.getServiceName());
                nsdRegistered = true;
            }
            @Override public void onServiceUnregistered(NsdServiceInfo si) {
                Log.d(TAG, "NSD unregistered");
                nsdRegistered = false;
            }
        };

        nsdManager.registerService(serviceInfo, NsdManager.PROTOCOL_DNS_SD, nsdRegistrationListener);
    }

    @Override
    public DeviceInfo getCurrentStatus() {
        return currentStatus;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (executor != null) executor.shutdownNow();
        if (server != null) server.stop();
        if (nsdManager != null && nsdRegistered && nsdRegistrationListener != null) {
            try {
                nsdManager.unregisterService(nsdRegistrationListener);
            } catch (Exception e) {
                Log.e(TAG, "Error unregistering NSD: " + e.getMessage());
            }
        }
    }
}
