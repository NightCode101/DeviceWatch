package com.nightcodelabs.devicewatch.util;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.nightcodelabs.devicewatch.service.DeviceStatusService;

public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            PreferenceHelper prefs = new PreferenceHelper(context);
            if (prefs.isRegistered()) {
                Intent serviceIntent = new Intent(context, DeviceStatusService.class);
                context.startForegroundService(serviceIntent);
            }
        }
    }
}
