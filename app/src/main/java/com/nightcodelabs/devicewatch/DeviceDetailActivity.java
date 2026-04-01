package com.nightcodelabs.devicewatch;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.nightcodelabs.devicewatch.adapter.AccessoryAdapter;
import com.nightcodelabs.devicewatch.databinding.ActivityDeviceDetailBinding;
import com.nightcodelabs.devicewatch.model.DeviceInfo;
import com.nightcodelabs.devicewatch.service.DeviceDiscoveryService;
import com.nightcodelabs.devicewatch.service.DeviceStatusService;
import com.nightcodelabs.devicewatch.util.BatteryHelper;
import com.nightcodelabs.devicewatch.util.PreferenceHelper;

import java.util.List;

public class DeviceDetailActivity extends AppCompatActivity {

    private ActivityDeviceDetailBinding binding;
    private AccessoryAdapter accessoryAdapter;
    private PreferenceHelper prefs;

    private String targetDeviceId;
    private boolean isSelf;

    private Handler refreshHandler;
    private Runnable refreshRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityDeviceDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        prefs = new PreferenceHelper(this);
        targetDeviceId = getIntent().getStringExtra("deviceId");
        isSelf = getIntent().getBooleanExtra("isSelf", false);

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        setupRecyclerView();
        startAutoRefresh();
    }

    private void setupRecyclerView() {
        accessoryAdapter = new AccessoryAdapter(this);
        binding.rvAccessories.setLayoutManager(new LinearLayoutManager(this));
        binding.rvAccessories.setAdapter(accessoryAdapter);
    }

    private void startAutoRefresh() {
        refreshHandler = new Handler(Looper.getMainLooper());
        refreshRunnable = new Runnable() {
            @Override public void run() {
                loadData();
                refreshHandler.postDelayed(this, 5000);
            }
        };
        refreshHandler.post(refreshRunnable);
    }

    private void loadData() {
        if (isSelf || (targetDeviceId != null && targetDeviceId.equals(prefs.getDeviceId()))) {
            // Load self data from service
            DeviceStatusService.LocalBinder binder = null;
            // Use LiveData from discovery service which also includes self
            List<DeviceInfo> allDevices = DeviceDiscoveryService.devicesLiveData.getValue();
            if (allDevices != null) {
                for (DeviceInfo d : allDevices) {
                    if (d.getDeviceId().equals(targetDeviceId)) {
                        bindDevice(d);
                        return;
                    }
                }
            }
            // Fallback: read battery directly
            BatteryHelper.BatteryStatus battery = BatteryHelper.getBatteryStatus(this);
            DeviceInfo self = new DeviceInfo(
                    prefs.getDeviceId(), prefs.getDeviceName(),
                    android.os.Build.MODEL, "127.0.0.1");
            self.setBatteryLevel(battery.level);
            self.setCharging(battery.isCharging);
            self.setTemperature(battery.temperature);
            self.setOnline(true);
            self.setRegistered(true);
            self.setMainDevice(prefs.isMainDevice());
            bindDevice(self);
        } else {
            // Find from live data
            List<DeviceInfo> allDevices = DeviceDiscoveryService.devicesLiveData.getValue();
            if (allDevices != null) {
                for (DeviceInfo d : allDevices) {
                    if (d.getDeviceId().equals(targetDeviceId)) {
                        bindDevice(d);
                        return;
                    }
                }
            }
            // Not found
            binding.tvDetailStatus.setText("Device not found or offline");
        }
    }

    private void bindDevice(DeviceInfo d) {
        if (getSupportActionBar() != null)
            getSupportActionBar().setTitle(d.getDeviceName());

        binding.tvDetailDeviceName.setText(d.getDeviceName());
        binding.tvDetailModel.setText(d.getDeviceModel() != null ? d.getDeviceModel() : "Unknown");
        binding.tvDetailIp.setText(d.getIpAddress());

        // Battery
        binding.tvDetailBattery.setText(d.getBatteryLevel() + "%");
        binding.batteryProgressLarge.setProgress(d.getBatteryLevel());

        int batColor = d.getBatteryLevel() >= 50 ? R.color.battery_high
                : d.getBatteryLevel() >= 20 ? R.color.battery_medium : R.color.battery_low;
        binding.batteryProgressLarge.setProgressTintList(
                ContextCompat.getColorStateList(this, batColor));
        binding.tvDetailBattery.setTextColor(ContextCompat.getColor(this, batColor));

        // Charging
        if (d.isCharging()) {
            binding.tvChargingStatus.setText("⚡ Charging");
            binding.tvChargingStatus.setTextColor(ContextCompat.getColor(this, R.color.accent));
        } else {
            binding.tvChargingStatus.setText("Discharging");
            binding.tvChargingStatus.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
        }

        // Temperature
        float temp = d.getTemperature();
        binding.tvDetailTemp.setText(String.format("%.1f°C", temp));
        binding.tvTempStatus.setText(BatteryHelper.getTempStatusText(temp));
        int tempColor = temp >= 42 ? R.color.temp_high : temp >= 38 ? R.color.temp_medium : R.color.temp_normal;
        binding.tvDetailTemp.setTextColor(ContextCompat.getColor(this, tempColor));
        binding.tvTempStatus.setTextColor(ContextCompat.getColor(this, tempColor));

        // Online/Main badges
        binding.tvDetailStatus.setText(d.isOnline() ? "● Online" : "● Offline");
        binding.tvDetailStatus.setTextColor(ContextCompat.getColor(this,
                d.isOnline() ? R.color.status_online : R.color.status_offline));
        binding.tvMainBadge.setVisibility(d.isMainDevice() ? View.VISIBLE : View.GONE);

        // Timestamp
        long ago = (System.currentTimeMillis() - d.getTimestamp()) / 1000;
        binding.tvLastUpdated.setText("Updated " + ago + "s ago");

        // Accessories
        if (d.getAccessories() != null && !d.getAccessories().isEmpty()) {
            binding.tvAccessoriesHeader.setVisibility(View.VISIBLE);
            binding.rvAccessories.setVisibility(View.VISIBLE);
            binding.tvNoAccessories.setVisibility(View.GONE);
            accessoryAdapter.updateAccessories(d.getAccessories());
        } else {
            binding.tvAccessoriesHeader.setVisibility(View.VISIBLE);
            binding.rvAccessories.setVisibility(View.GONE);
            binding.tvNoAccessories.setVisibility(View.VISIBLE);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (refreshHandler != null) refreshHandler.removeCallbacks(refreshRunnable);
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}
