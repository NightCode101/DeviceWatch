package com.nightcodelabs.devicewatch;

import android.content.ComponentName;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Bundle;
import android.os.IBinder;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.nightcodelabs.devicewatch.adapter.DeviceAdapter;
import com.nightcodelabs.devicewatch.databinding.ActivityMainBinding;
import com.nightcodelabs.devicewatch.db.AppDatabase;
import com.nightcodelabs.devicewatch.db.RegisteredDevice;
import com.nightcodelabs.devicewatch.model.DeviceInfo;
import com.nightcodelabs.devicewatch.service.DeviceDiscoveryService;
import com.nightcodelabs.devicewatch.service.DeviceStatusService;
import com.nightcodelabs.devicewatch.util.NetworkUtils;
import com.nightcodelabs.devicewatch.util.PreferenceHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private DeviceAdapter deviceAdapter;
    private PreferenceHelper prefs;

    private boolean showUnregistered = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        prefs = new PreferenceHelper(this);

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("DeviceWatch");
            getSupportActionBar().setSubtitle(prefs.isMainDevice() ? "⭐ Main Device" : "Client Device");
        }

        setupRecyclerView();
        setupSwipeRefresh();
        setupFab();
        observeDevices();
        updateNetworkInfo();
        ensureServicesRunning();
    }

    private void setupRecyclerView() {
        deviceAdapter = new DeviceAdapter(this);
        binding.rvDevices.setLayoutManager(new LinearLayoutManager(this));
        binding.rvDevices.setAdapter(deviceAdapter);

        deviceAdapter.setOnDeviceClickListener(new DeviceAdapter.OnDeviceClickListener() {
            @Override public void onDeviceClick(DeviceInfo device) {
                Intent intent = new Intent(MainActivity.this, DeviceDetailActivity.class);
                intent.putExtra("deviceId", device.getDeviceId());
                intent.putExtra("deviceIp", device.getIpAddress());
                startActivity(intent);
            }
            @Override public void onDeviceLongClick(DeviceInfo device) {
                showDeviceOptions(device);
            }
        });
    }

    private void setupSwipeRefresh() {
        binding.swipeRefresh.setColorSchemeResources(R.color.accent, R.color.accent_secondary);
        binding.swipeRefresh.setOnRefreshListener(() -> {
            updateNetworkInfo();
            binding.swipeRefresh.setRefreshing(false);
        });
    }

    private void setupFab() {
        binding.fabFilter.setOnClickListener(v -> {
            showUnregistered = !showUnregistered;
            binding.fabFilter.setImageResource(showUnregistered
                    ? R.drawable.ic_filter_off : R.drawable.ic_filter_on);
            Toast.makeText(this,
                    showUnregistered ? "Showing all devices" : "Showing registered only",
                    Toast.LENGTH_SHORT).show();
            refreshDeviceList(DeviceDiscoveryService.devicesLiveData.getValue());
        });
    }

    private void observeDevices() {
        DeviceDiscoveryService.devicesLiveData.observe(this, devices -> {
            refreshDeviceList(devices);
        });
    }

    private void refreshDeviceList(List<DeviceInfo> allDevices) {
        if (allDevices == null) {
            binding.tvEmptyState.setVisibility(View.VISIBLE);
            binding.rvDevices.setVisibility(View.GONE);
            return;
        }

        List<DeviceInfo> filtered = allDevices.stream()
                .filter(d -> showUnregistered || d.isRegistered())
                .filter(d -> !d.getDeviceId().equals(prefs.getDeviceId())) // exclude self
                .sorted((a, b) -> {
                    if (a.isMainDevice() != b.isMainDevice())
                        return a.isMainDevice() ? -1 : 1;
                    return Boolean.compare(!a.isOnline(), !b.isOnline());
                })
                .collect(Collectors.toList());

        boolean empty = filtered.isEmpty();
        binding.tvEmptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
        binding.rvDevices.setVisibility(empty ? View.GONE : View.VISIBLE);

        deviceAdapter.updateDevices(filtered);

        // Update header counts
        long online = filtered.stream().filter(DeviceInfo::isOnline).count();
        binding.tvDeviceCount.setText(online + "/" + filtered.size() + " devices online");
    }

    private void showDeviceOptions(DeviceInfo device) {
        String[] options = device.isRegistered()
                ? new String[]{"📋 View Details", "⭐ Set as Main Device", "🗑️ Unregister"}
                : new String[]{"➕ Register This Device", "📋 View Details"};

        new AlertDialog.Builder(this, R.style.AlertDialogTheme)
                .setTitle(device.getDeviceName())
                .setItems(options, (dialog, which) -> {
                    if (device.isRegistered()) {
                        switch (which) {
                            case 0: openDeviceDetail(device); break;
                            case 1: setAsMainDevice(device); break;
                            case 2: unregisterDevice(device); break;
                        }
                    } else {
                        switch (which) {
                            case 0: registerDevice(device); break;
                            case 1: openDeviceDetail(device); break;
                        }
                    }
                })
                .show();
    }

    private void openDeviceDetail(DeviceInfo device) {
        Intent intent = new Intent(this, DeviceDetailActivity.class);
        intent.putExtra("deviceId", device.getDeviceId());
        intent.putExtra("deviceIp", device.getIpAddress());
        startActivity(intent);
    }

    private void registerDevice(DeviceInfo device) {
        Executors.newSingleThreadExecutor().execute(() -> {
            RegisteredDevice rd = new RegisteredDevice(
                    device.getDeviceId(), device.getDeviceName(),
                    device.getDeviceModel(), device.getIpAddress());
            AppDatabase.getInstance(this).deviceDao().insert(rd);
            runOnUiThread(() ->
                    Toast.makeText(this, device.getDeviceName() + " registered!", Toast.LENGTH_SHORT).show());
        });
    }

    private void setAsMainDevice(DeviceInfo device) {
        new AlertDialog.Builder(this, R.style.AlertDialogTheme)
                .setTitle("Set Main Device")
                .setMessage("Set " + device.getDeviceName() + " as the main device?\nThis device will receive all alerts.")
                .setPositiveButton("Confirm", (d, w) -> {
                    Executors.newSingleThreadExecutor().execute(() -> {
                        AppDatabase db = AppDatabase.getInstance(this);
                        db.deviceDao().clearMainDevice();
                        db.deviceDao().setMainDevice(device.getDeviceId());
                        runOnUiThread(() ->
                                Toast.makeText(this, device.getDeviceName() + " is now the main device", Toast.LENGTH_SHORT).show());
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void unregisterDevice(DeviceInfo device) {
        new AlertDialog.Builder(this, R.style.AlertDialogTheme)
                .setTitle("Unregister Device")
                .setMessage("Remove " + device.getDeviceName() + " from your list?")
                .setPositiveButton("Remove", (d, w) -> {
                    Executors.newSingleThreadExecutor().execute(() -> {
                        AppDatabase.getInstance(this).deviceDao().deleteById(device.getDeviceId());
                        runOnUiThread(() ->
                                Toast.makeText(this, device.getDeviceName() + " removed", Toast.LENGTH_SHORT).show());
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void updateNetworkInfo() {
        String ssid = NetworkUtils.getWifiSSID(this);
        String ip = NetworkUtils.getWifiIpAddress(this);
        boolean onWifi = NetworkUtils.isOnWifi(this);

        binding.tvNetworkName.setText("📶 " + ssid);
        binding.tvMyIp.setText("My IP: " + ip);
        binding.tvNetworkStatus.setText(onWifi ? "● Connected" : "● No WiFi");
        binding.tvNetworkStatus.setTextColor(getColor(onWifi ? R.color.status_online : R.color.battery_low));
    }

    private void ensureServicesRunning() {
        startForegroundService(new Intent(this, DeviceStatusService.class));
        if (prefs.isMainDevice()) {
            startForegroundService(new Intent(this, DeviceDiscoveryService.class));
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_settings) {
            startActivity(new Intent(this, SettingsActivity.class));
            return true;
        } else if (id == R.id.action_my_status) {
            Intent intent = new Intent(this, DeviceDetailActivity.class);
            intent.putExtra("deviceId", prefs.getDeviceId());
            intent.putExtra("isSelf", true);
            startActivity(intent);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateNetworkInfo();
        refreshDeviceList(DeviceDiscoveryService.devicesLiveData.getValue());
    }
}
