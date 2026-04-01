package com.nightcodelabs.devicewatch.util;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import androidx.core.app.NotificationCompat;

import com.nightcodelabs.devicewatch.MainActivity;
import com.nightcodelabs.devicewatch.R;

public class NotificationHelper {

    // Channels
    public static final String CHANNEL_SERVICE     = "dw_service";
    public static final String CHANNEL_LOW_BATTERY = "dw_low_battery";
    public static final String CHANNEL_OVERHEAT    = "dw_overheat";
    public static final String CHANNEL_FULL_CHARGE = "dw_full_charge";
    public static final String CHANNEL_ACCESSORY   = "dw_accessory";
    public static final String CHANNEL_STATUS      = "dw_status";

    // Notification IDs
    public static final int NOTIF_SERVICE     = 1001;
    public static final int NOTIF_LOW_BATTERY = 2000;
    public static final int NOTIF_OVERHEAT    = 3000;
    public static final int NOTIF_FULL_CHARGE = 4000;
    public static final int NOTIF_ACCESSORY   = 5000;

    public static void createChannels(Context context) {
        NotificationManager nm = context.getSystemService(NotificationManager.class);
        if (nm == null) return;

        nm.createNotificationChannel(new NotificationChannel(
                CHANNEL_SERVICE, "DeviceWatch Service",
                NotificationManager.IMPORTANCE_LOW));

        NotificationChannel lowBattery = new NotificationChannel(
                CHANNEL_LOW_BATTERY, "Low Battery Alerts",
                NotificationManager.IMPORTANCE_HIGH);
        lowBattery.setDescription("Alerts when a device battery is low");
        nm.createNotificationChannel(lowBattery);

        NotificationChannel overheat = new NotificationChannel(
                CHANNEL_OVERHEAT, "Overheat Alerts",
                NotificationManager.IMPORTANCE_HIGH);
        overheat.setDescription("Alerts when a device is overheating");
        nm.createNotificationChannel(overheat);

        NotificationChannel fullCharge = new NotificationChannel(
                CHANNEL_FULL_CHARGE, "Fully Charged Alerts",
                NotificationManager.IMPORTANCE_DEFAULT);
        fullCharge.setDescription("Alerts when a device is fully charged");
        nm.createNotificationChannel(fullCharge);

        NotificationChannel accessory = new NotificationChannel(
                CHANNEL_ACCESSORY, "Accessory Alerts",
                NotificationManager.IMPORTANCE_DEFAULT);
        accessory.setDescription("Accessory connection and battery alerts");
        nm.createNotificationChannel(accessory);

        nm.createNotificationChannel(new NotificationChannel(
                CHANNEL_STATUS, "Device Status", NotificationManager.IMPORTANCE_LOW));
    }

    /** Foreground service notification **/
    public static Notification buildServiceNotification(Context context) {
        PendingIntent pi = PendingIntent.getActivity(context, 0,
                new Intent(context, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE);

        return new NotificationCompat.Builder(context, CHANNEL_SERVICE)
                .setContentTitle("DeviceWatch Active")
                .setContentText("Monitoring your network devices")
                .setSmallIcon(R.drawable.ic_notification)
                .setContentIntent(pi)
                .setOngoing(true)
                .setSilent(true)
                .build();
    }

    /** Low Battery **/
    public static void notifyLowBattery(Context context, String deviceName, int level, int notifId) {
        notify(context, notifId, CHANNEL_LOW_BATTERY,
                "🪫 Low Battery — " + deviceName,
                deviceName + " is at " + level + "% battery.",
                NotificationCompat.PRIORITY_HIGH);
    }

    /** Overheat **/
    public static void notifyOverheat(Context context, String deviceName, float temp, int notifId) {
        notify(context, notifId, CHANNEL_OVERHEAT,
                "🔥 Overheating — " + deviceName,
                deviceName + " temperature is " + String.format("%.1f", temp) + "°C!",
                NotificationCompat.PRIORITY_HIGH);
    }

    /** Fully Charged **/
    public static void notifyFullCharge(Context context, String deviceName, int notifId) {
        notify(context, notifId, CHANNEL_FULL_CHARGE,
                "✅ Fully Charged — " + deviceName,
                deviceName + " is fully charged. You can unplug.",
                NotificationCompat.PRIORITY_DEFAULT);
    }

    /** Accessory Connected **/
    public static void notifyAccessoryConnected(Context context, String deviceName,
                                                  String accessoryName, int notifId) {
        notify(context, notifId, CHANNEL_ACCESSORY,
                "🔗 Accessory Connected",
                accessoryName + " connected to " + deviceName,
                NotificationCompat.PRIORITY_DEFAULT);
    }

    /** Accessory Disconnected **/
    public static void notifyAccessoryDisconnected(Context context, String deviceName,
                                                     String accessoryName, int notifId) {
        notify(context, notifId, CHANNEL_ACCESSORY,
                "🔌 Accessory Disconnected",
                accessoryName + " disconnected from " + deviceName,
                NotificationCompat.PRIORITY_DEFAULT);
    }

    /** Accessory Low Battery **/
    public static void notifyAccessoryLowBattery(Context context, String deviceName,
                                                   String accessoryName, int level, int notifId) {
        notify(context, notifId, CHANNEL_ACCESSORY,
                "🪫 Accessory Low Battery",
                accessoryName + " on " + deviceName + " is at " + level + "%",
                NotificationCompat.PRIORITY_DEFAULT);
    }

    /** Accessory Full Charge **/
    public static void notifyAccessoryFullCharge(Context context, String deviceName,
                                                   String accessoryName, int notifId) {
        notify(context, notifId, CHANNEL_ACCESSORY,
                "✅ Accessory Fully Charged",
                accessoryName + " on " + deviceName + " is fully charged",
                NotificationCompat.PRIORITY_DEFAULT);
    }

    private static void notify(Context context, int id, String channel,
                                String title, String text, int priority) {
        NotificationManager nm = context.getSystemService(NotificationManager.class);
        if (nm == null) return;

        PendingIntent pi = PendingIntent.getActivity(context, 0,
                new Intent(context, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        Notification n = new NotificationCompat.Builder(context, channel)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setSmallIcon(R.drawable.ic_notification)
                .setContentIntent(pi)
                .setPriority(priority)
                .setAutoCancel(true)
                .build();

        nm.notify(id, n);
    }
}
