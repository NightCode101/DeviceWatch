package com.nightcodelabs.devicewatch;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.nightcodelabs.devicewatch.databinding.ActivityRegisterBinding;
import com.nightcodelabs.devicewatch.db.AppDatabase;
import com.nightcodelabs.devicewatch.db.RegisteredDevice;
import com.nightcodelabs.devicewatch.service.DeviceStatusService;
import com.nightcodelabs.devicewatch.util.NetworkUtils;
import com.nightcodelabs.devicewatch.util.PreferenceHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;

public class RegisterActivity extends AppCompatActivity {

    private ActivityRegisterBinding binding;
    private PreferenceHelper prefs;

    private final ActivityResultLauncher<String[]> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                boolean allGranted = !result.containsValue(false);
                if (!allGranted) {
                    Toast.makeText(this, "Some permissions denied. Features may be limited.", Toast.LENGTH_LONG).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        prefs = new PreferenceHelper(this);

        // Pre-fill with device model
        binding.etDeviceName.setText(Build.MODEL);

        // Show device ID (read-only hint)
        binding.tvDeviceId.setText("Device ID: " + prefs.getDeviceId().substring(0, 12) + "...");
        binding.tvIpAddress.setText("IP Address: " + NetworkUtils.getWifiIpAddress(this));

        binding.switchMainDevice.setOnCheckedChangeListener((btn, checked) -> {
            binding.tvMainDeviceHint.setText(checked
                    ? "✅ This device will receive all alerts"
                    : "This device will only broadcast its status");
        });

        binding.btnRegister.setOnClickListener(v -> registerDevice());

        requestRequiredPermissions();
    }

    private void registerDevice() {
        String name = binding.etDeviceName.getText().toString().trim();
        if (TextUtils.isEmpty(name)) {
            binding.etDeviceName.setError("Device name is required");
            return;
        }

        boolean isMain = binding.switchMainDevice.isChecked();

        // Save prefs
        prefs.setDeviceName(name);
        prefs.setMainDevice(isMain);
        prefs.setRegistered(true);

        // Save to Room DB (self-registration)
        Executors.newSingleThreadExecutor().execute(() -> {
            RegisteredDevice self = new RegisteredDevice(
                    prefs.getDeviceId(), name, Build.MODEL,
                    NetworkUtils.getWifiIpAddress(this));
            self.setMainDevice(isMain);
            AppDatabase.getInstance(this).deviceDao().insert(self);

            runOnUiThread(() -> {
                // Start foreground service
                startForegroundService(new Intent(this, DeviceStatusService.class));

                // If main device, start discovery service too
                if (isMain) {
                    startForegroundService(new Intent(this, com.nightcodelabs.devicewatch.service.DeviceDiscoveryService.class));
                }

                Toast.makeText(this,
                        "Registered as " + name + (isMain ? " (Main Device)" : ""),
                        Toast.LENGTH_SHORT).show();

                startActivity(new Intent(this, MainActivity.class));
                finish();
            });
        });
    }

    private void requestRequiredPermissions() {
        List<String> perms = new ArrayList<>();
        perms.add(Manifest.permission.ACCESS_WIFI_STATE);
        perms.add(Manifest.permission.ACCESS_NETWORK_STATE);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            perms.add(Manifest.permission.BLUETOOTH_CONNECT);
            perms.add(Manifest.permission.BLUETOOTH_SCAN);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.POST_NOTIFICATIONS);
        }

        List<String> toRequest = new ArrayList<>();
        for (String p : perms) {
            if (ContextCompat.checkSelfPermission(this, p) != PackageManager.PERMISSION_GRANTED) {
                toRequest.add(p);
            }
        }
        if (!toRequest.isEmpty()) {
            permissionLauncher.launch(toRequest.toArray(new String[0]));
        }
    }
}
