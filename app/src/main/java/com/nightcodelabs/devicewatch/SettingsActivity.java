package com.nightcodelabs.devicewatch;

import android.os.Build;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.nightcodelabs.devicewatch.databinding.ActivitySettingsBinding;
import com.nightcodelabs.devicewatch.model.AlertSettings;
import com.nightcodelabs.devicewatch.util.PreferenceHelper;

public class SettingsActivity extends AppCompatActivity {

    private ActivitySettingsBinding binding;
    private PreferenceHelper prefs;
    private AlertSettings settings;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySettingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        prefs = new PreferenceHelper(this);
        settings = prefs.getAlertSettings();

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Settings & Alerts");
        }

        loadSettings();
        setupListeners();

        // Device info section
        binding.tvSettingsDeviceName.setText(prefs.getDeviceName());
        binding.tvSettingsDeviceId.setText("ID: " + prefs.getDeviceId().substring(0, 12) + "...");
        binding.tvSettingsModel.setText(Build.MODEL);
        binding.tvMainDeviceStatus.setText(prefs.isMainDevice()
                ? "⭐ This is the Main Device" : "Client Device");

        binding.switchMainDevice.setChecked(prefs.isMainDevice());
        binding.switchMainDevice.setOnCheckedChangeListener((btn, checked) -> {
            prefs.setMainDevice(checked);
            binding.tvMainDeviceStatus.setText(checked
                    ? "⭐ This is the Main Device" : "Client Device");
            Toast.makeText(this,
                    checked ? "Set as Main Device" : "Switched to Client mode",
                    Toast.LENGTH_SHORT).show();
        });

        binding.btnRenameDevice.setOnClickListener(v -> showRenameDialog());
        binding.btnSaveAlerts.setOnClickListener(v -> saveSettings());
    }

    private void loadSettings() {
        binding.switchAllAlerts.setChecked(settings.isAlertsEnabled());

        binding.switchLowBattery.setChecked(settings.isLowBatteryAlertEnabled());
        binding.sliderLowBattery.setValue(settings.getLowBatteryThreshold());
        binding.tvLowBatteryValue.setText(settings.getLowBatteryThreshold() + "%");

        binding.switchOverheat.setChecked(settings.isOverheatAlertEnabled());
        binding.sliderOverheat.setValue(settings.getOverheatThreshold());
        binding.tvOverheatValue.setText(String.format("%.0f°C", settings.getOverheatThreshold()));

        binding.switchFullCharge.setChecked(settings.isFullChargeAlertEnabled());

        binding.switchAccessory.setChecked(settings.isAccessoryAlertEnabled());
        binding.switchAccessoryLowBattery.setChecked(settings.isAccessoryLowBatteryAlertEnabled());
        binding.sliderAccessoryBattery.setValue(settings.getAccessoryLowBatteryThreshold());
        binding.tvAccessoryBatteryValue.setText(settings.getAccessoryLowBatteryThreshold() + "%");

        binding.switchAccessoryConnectDisconnect.setChecked(
                settings.isAccessoryConnectDisconnectAlertEnabled());

        updateControlsEnabled(settings.isAlertsEnabled());
    }

    private void setupListeners() {
        binding.switchAllAlerts.setOnCheckedChangeListener((btn, checked) -> {
            settings.setAlertsEnabled(checked);
            updateControlsEnabled(checked);
        });

        binding.sliderLowBattery.addOnChangeListener((slider, value, fromUser) -> {
            int v = (int) value;
            settings.setLowBatteryThreshold(v);
            binding.tvLowBatteryValue.setText(v + "%");
        });

        binding.sliderOverheat.addOnChangeListener((slider, value, fromUser) -> {
            settings.setOverheatThreshold(value);
            binding.tvOverheatValue.setText(String.format("%.0f°C", value));
        });

        binding.sliderAccessoryBattery.addOnChangeListener((slider, value, fromUser) -> {
            int v = (int) value;
            settings.setAccessoryLowBatteryThreshold(v);
            binding.tvAccessoryBatteryValue.setText(v + "%");
        });

        binding.switchLowBattery.setOnCheckedChangeListener((b, v) -> settings.setLowBatteryAlertEnabled(v));
        binding.switchOverheat.setOnCheckedChangeListener((b, v) -> settings.setOverheatAlertEnabled(v));
        binding.switchFullCharge.setOnCheckedChangeListener((b, v) -> settings.setFullChargeAlertEnabled(v));
        binding.switchAccessory.setOnCheckedChangeListener((b, v) -> settings.setAccessoryAlertEnabled(v));
        binding.switchAccessoryLowBattery.setOnCheckedChangeListener((b, v) -> settings.setAccessoryLowBatteryAlertEnabled(v));
        binding.switchAccessoryConnectDisconnect.setOnCheckedChangeListener((b, v) ->
                settings.setAccessoryConnectDisconnectAlertEnabled(v));
    }

    private void updateControlsEnabled(boolean enabled) {
        binding.switchLowBattery.setEnabled(enabled);
        binding.sliderLowBattery.setEnabled(enabled);
        binding.switchOverheat.setEnabled(enabled);
        binding.sliderOverheat.setEnabled(enabled);
        binding.switchFullCharge.setEnabled(enabled);
        binding.switchAccessory.setEnabled(enabled);
        binding.switchAccessoryLowBattery.setEnabled(enabled);
        binding.sliderAccessoryBattery.setEnabled(enabled);
        binding.switchAccessoryConnectDisconnect.setEnabled(enabled);
    }

    private void saveSettings() {
        prefs.saveAlertSettings(settings);
        Toast.makeText(this, "Settings saved ✓", Toast.LENGTH_SHORT).show();
    }

    private void showRenameDialog() {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);
        builder.setTitle("Rename Device");

        final android.widget.EditText input = new android.widget.EditText(this);
        input.setText(prefs.getDeviceName());
        input.setSelectAllOnFocus(true);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        input.setPadding(pad, pad, pad, pad);
        builder.setView(input);

        builder.setPositiveButton("Save", (dialog, which) -> {
            String name = input.getText().toString().trim();
            if (!name.isEmpty()) {
                prefs.setDeviceName(name);
                binding.tvSettingsDeviceName.setText(name);
                Toast.makeText(this, "Device renamed to " + name, Toast.LENGTH_SHORT).show();
            }
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    @Override
    public boolean onSupportNavigateUp() {
        saveSettings();
        onBackPressed();
        return true;
    }

    @Override
    protected void onPause() {
        super.onPause();
        prefs.saveAlertSettings(settings);
    }
}
