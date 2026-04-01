package com.nightcodelabs.devicewatch.service;

import android.app.Service;
import android.content.Intent;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import android.os.Binder;
import android.os.IBinder;
import android.util.Log;

import androidx.lifecycle.MutableLiveData;

import com.nightcodelabs.devicewatch.db.AppDatabase;
import com.nightcodelabs.devicewatch.db.DeviceDao;
import com.nightcodelabs.devicewatch.db.RegisteredDevice;
import com.nightcodelabs.devicewatch.model.AccessoryInfo;
import com.nightcodelabs.devicewatch.model.AlertSettings;
import com.nightcodelabs.devicewatch.model.DeviceInfo;
import com.nightcodelabs.devicewatch.util.NotificationHelper;
import com.nightcodelabs.devicewatch.util.PreferenceHelper;
import com.google.gson.Gson;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class DeviceDiscoveryService extends Service {

    private static final String TAG = "DeviceDiscoveryService";
    private static final int POLL_INTERVAL_SECONDS = 5;
    private static final int HTTP_TIMEOUT_SECONDS = 3;

    // Shared LiveData so Activities can observe
    public static final MutableLiveData<List<DeviceInfo>> devicesLiveData = new MutableLiveData<>(new ArrayList<>());

    private final IBinder binder = new LocalBinder();
    private NsdManager nsdManager;
    private NsdManager.DiscoveryListener discoveryListener;

    private ScheduledExecutorService executor;
    private OkHttpClient httpClient;
    private Gson gson;
    private PreferenceHelper prefs;
    private DeviceDao deviceDao;

    // IP -> DeviceInfo cache of discovered (but possibly unregistered) devices
    private final ConcurrentHashMap<String, DeviceInfo> discoveredDevices = new ConcurrentHashMap<>();

    // Previous state maps for alert diffing
    private final ConcurrentHashMap<String, Integer> prevBatteryLevels = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Boolean> prevChargingStates = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Float> prevTemperatures = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Map<String, Boolean>> prevAccessoryStates = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Boolean> lowBatteryAlertSent = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Boolean> fullChargeAlertSent = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Boolean> overheatAlertSent = new ConcurrentHashMap<>();

    public class LocalBinder extends Binder {
        public DeviceDiscoveryService getService() { return DeviceDiscoveryService.this; }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        prefs = new PreferenceHelper(this);
        gson = new Gson();
        deviceDao = AppDatabase.getInstance(this).deviceDao();

        httpClient = new OkHttpClient.Builder()
                .connectTimeout(HTTP_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .readTimeout(HTTP_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .build();

        executor = Executors.newScheduledThreadPool(3);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        startNsdDiscovery();
        startPolling();
        return START_STICKY;
    }

    // ── NSD Discovery ──────────────────────────────────────────────────────────

    private void startNsdDiscovery() {
        nsdManager = (NsdManager) getSystemService(NSD_SERVICE);
        if (nsdManager == null) return;

        discoveryListener = new NsdManager.DiscoveryListener() {
            @Override public void onStartDiscoveryFailed(String type, int errorCode) {
                Log.e(TAG, "NSD discovery start failed: " + errorCode);
            }
            @Override public void onStopDiscoveryFailed(String type, int errorCode) {
                Log.e(TAG, "NSD discovery stop failed: " + errorCode);
            }
            @Override public void onDiscoveryStarted(String type) {
                Log.d(TAG, "NSD discovery started");
            }
            @Override public void onDiscoveryStopped(String type) {
                Log.d(TAG, "NSD discovery stopped");
            }

            @Override
            public void onServiceFound(NsdServiceInfo serviceInfo) {
                if (serviceInfo.getServiceType().contains(DeviceStatusService.NSD_SERVICE_TYPE)) {
                    nsdManager.resolveService(serviceInfo, new NsdManager.ResolveListener() {
                        @Override public void onResolveFailed(NsdServiceInfo si, int errorCode) {
                            Log.w(TAG, "Resolve failed: " + errorCode);
                        }
                        @Override public void onServiceResolved(NsdServiceInfo si) {
                            String ip = si.getHost().getHostAddress();
                            int port = si.getPort();
                            Log.d(TAG, "Resolved device at: " + ip + ":" + port);
                            // Immediately poll this device
                            executor.submit(() -> pollDevice(ip, port));
                        }
                    });
                }
            }

            @Override public void onServiceLost(NsdServiceInfo serviceInfo) {
                Log.d(TAG, "NSD service lost: " + serviceInfo.getServiceName());
                // Mark offline on next poll cycle
            }
        };

        nsdManager.discoverServices(DeviceStatusService.NSD_SERVICE_TYPE,
                NsdManager.PROTOCOL_DNS_SD, discoveryListener);
    }

    // ── Polling ────────────────────────────────────────────────────────────────

    private void startPolling() {
        executor.scheduleAtFixedRate(() -> {
            // Poll all known registered devices
            List<RegisteredDevice> registered = deviceDao.getAllDevicesSync();
            for (RegisteredDevice rd : registered) {
                if (rd.getLastKnownIp() != null && !rd.getLastKnownIp().isEmpty()) {
                    pollDevice(rd.getLastKnownIp(), prefs.getServerPort());
                }
            }
            // Also poll previously discovered devices
            for (Map.Entry<String, DeviceInfo> entry : discoveredDevices.entrySet()) {
                pollDevice(entry.getKey(), prefs.getServerPort());
            }
            emitDeviceList();
        }, POLL_INTERVAL_SECONDS, POLL_INTERVAL_SECONDS, TimeUnit.SECONDS);
    }

    private void pollDevice(String ip, int port) {
        // Skip self
        String myIp = prefs.getDeviceId();
        String url = "http://" + ip + ":" + port + "/status";

        try {
            Request request = new Request.Builder().url(url).get().build();
            try (Response response = httpClient.newCall(request).execute()) {
                if (response.isSuccessful() && response.body() != null) {
                    String json = response.body().string();
                    DeviceInfo info = gson.fromJson(json, DeviceInfo.class);
                    if (info != null && info.getDeviceId() != null) {
                        info.setIpAddress(ip);
                        info.setOnline(true);

                        // Check if registered
                        RegisteredDevice rd = deviceDao.getDeviceById(info.getDeviceId());
                        info.setRegistered(rd != null);
                        if (rd != null) {
                            info.setMainDevice(rd.isMainDevice());
                            deviceDao.updateLastSeen(info.getDeviceId(), ip, System.currentTimeMillis());
                        }

                        discoveredDevices.put(ip, info);

                        // Alert evaluation (only for registered devices when we are main)
                        if (rd != null && prefs.isMainDevice()) {
                            evaluateAlerts(info);
                        }
                    }
                }
            }
        } catch (IOException e) {
            // Device unreachable — mark offline
            DeviceInfo cached = discoveredDevices.get(ip);
            if (cached != null) {
                cached.setOnline(false);
            }
        }
    }

    // ── Alert Evaluation ───────────────────────────────────────────────────────

    private void evaluateAlerts(DeviceInfo info) {
        AlertSettings settings = prefs.getAlertSettings();
        if (!settings.isAlertsEnabled()) return;

        String id = info.getDeviceId();
        String name = info.getDeviceName();
        int battery = info.getBatteryLevel();
        float temp = info.getTemperature();
        boolean charging = info.isCharging();

        // ── Low Battery ──
        if (settings.isLowBatteryAlertEnabled()) {
            boolean wasLow = lowBatteryAlertSent.getOrDefault(id, false);
            boolean isLow = info.isLowBattery(settings.getLowBatteryThreshold());
            if (isLow && !wasLow) {
                NotificationHelper.notifyLowBattery(this, name, battery,
                        NotificationHelper.NOTIF_LOW_BATTERY + id.hashCode());
                lowBatteryAlertSent.put(id, true);
            } else if (!isLow) {
                lowBatteryAlertSent.put(id, false);
            }
        }

        // ── Fully Charged ──
        if (settings.isFullChargeAlertEnabled()) {
            boolean wasFull = fullChargeAlertSent.getOrDefault(id, false);
            boolean isFull = info.isFullyCharged();
            if (isFull && !wasFull) {
                NotificationHelper.notifyFullCharge(this, name,
                        NotificationHelper.NOTIF_FULL_CHARGE + id.hashCode());
                fullChargeAlertSent.put(id, true);
            } else if (!isFull) {
                fullChargeAlertSent.put(id, false);
            }
        }

        // ── Overheat ──
        if (settings.isOverheatAlertEnabled()) {
            boolean wasHot = overheatAlertSent.getOrDefault(id, false);
            boolean isHot = info.isOverheating(settings.getOverheatThreshold());
            if (isHot && !wasHot) {
                NotificationHelper.notifyOverheat(this, name, temp,
                        NotificationHelper.NOTIF_OVERHEAT + id.hashCode());
                overheatAlertSent.put(id, true);
            } else if (!isHot) {
                overheatAlertSent.put(id, false);
            }
        }

        // ── Accessories ──
        if (settings.isAccessoryAlertEnabled() && info.getAccessories() != null) {
            Map<String, Boolean> prevStates = prevAccessoryStates.getOrDefault(id, new HashMap<>());
            Map<String, Boolean> currentStates = new HashMap<>();

            for (AccessoryInfo acc : info.getAccessories()) {
                String accAddr = acc.getAddress();
                currentStates.put(accAddr, acc.isConnected());

                boolean prevConnected = prevStates.containsKey(accAddr) ? prevStates.get(accAddr) : acc.isConnected();
                boolean nowConnected = acc.isConnected();

                // Connect / Disconnect
                if (settings.isAccessoryConnectDisconnectAlertEnabled()) {
                    if (!prevStates.containsKey(accAddr)) {
                        // First time seeing it — skip alert
                    } else if (nowConnected && !prevConnected) {
                        NotificationHelper.notifyAccessoryConnected(this, name, acc.getName(),
                                NotificationHelper.NOTIF_ACCESSORY + accAddr.hashCode());
                    } else if (!nowConnected && prevConnected) {
                        NotificationHelper.notifyAccessoryDisconnected(this, name, acc.getName(),
                                NotificationHelper.NOTIF_ACCESSORY + accAddr.hashCode());
                    }
                }

                // Accessory Low Battery
                if (settings.isAccessoryLowBatteryAlertEnabled() && nowConnected && acc.hasBattery()) {
                    if (acc.isLowBattery(settings.getAccessoryLowBatteryThreshold())) {
                        String key = id + "_" + accAddr + "_low";
                        if (!lowBatteryAlertSent.getOrDefault(key, false)) {
                            NotificationHelper.notifyAccessoryLowBattery(this, name,
                                    acc.getName(), acc.getBatteryLevel(),
                                    NotificationHelper.NOTIF_ACCESSORY + key.hashCode());
                            lowBatteryAlertSent.put(key, true);
                        }
                    } else {
                        lowBatteryAlertSent.put(id + "_" + accAddr + "_low", false);
                    }
                }

                // Accessory Full Charge
                if (settings.isFullChargeAlertEnabled() && nowConnected && acc.hasBattery()) {
                    if (acc.isFullyCharged()) {
                        String key = id + "_" + accAddr + "_full";
                        if (!fullChargeAlertSent.getOrDefault(key, false)) {
                            NotificationHelper.notifyAccessoryFullCharge(this, name, acc.getName(),
                                    NotificationHelper.NOTIF_ACCESSORY + key.hashCode());
                            fullChargeAlertSent.put(key, true);
                        }
                    } else {
                        fullChargeAlertSent.put(id + "_" + accAddr + "_full", false);
                    }
                }
            }
            prevAccessoryStates.put(id, currentStates);
        }
    }

    private void emitDeviceList() {
        List<DeviceInfo> allDevices = new ArrayList<>(discoveredDevices.values());
        devicesLiveData.postValue(allDevices);
    }

    public List<DeviceInfo> getDiscoveredDevices() {
        return new ArrayList<>(discoveredDevices.values());
    }

    @Override
    public IBinder onBind(Intent intent) { return binder; }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (executor != null) executor.shutdownNow();
        if (nsdManager != null && discoveryListener != null) {
            try { nsdManager.stopServiceDiscovery(discoveryListener); }
            catch (Exception ignored) {}
        }
    }
}
