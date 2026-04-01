package com.nightcodelabs.devicewatch.util;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;

import java.net.InetAddress;
import java.nio.ByteOrder;
import java.util.Formatter;

public class NetworkUtils {

    public static String getWifiIpAddress(Context context) {
        WifiManager wifiManager = (WifiManager) context.getApplicationContext()
                .getSystemService(Context.WIFI_SERVICE);
        if (wifiManager == null) return "0.0.0.0";

        WifiInfo wifiInfo = wifiManager.getConnectionInfo();
        if (wifiInfo == null) return "0.0.0.0";

        int ip = wifiInfo.getIpAddress();
        if (ByteOrder.nativeOrder().equals(ByteOrder.LITTLE_ENDIAN)) {
            ip = Integer.reverseBytes(ip);
        }

        byte[] ipByteArray = new byte[]{
                (byte) (ip >>> 24),
                (byte) (ip >>> 16),
                (byte) (ip >>> 8),
                (byte) ip
        };

        try {
            return InetAddress.getByAddress(ipByteArray).getHostAddress();
        } catch (Exception e) {
            return "0.0.0.0";
        }
    }

    public static boolean isOnWifi(Context context) {
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return false;
        Network network = cm.getActiveNetwork();
        if (network == null) return false;
        NetworkCapabilities caps = cm.getNetworkCapabilities(network);
        return caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI);
    }

    public static String getWifiSSID(Context context) {
        WifiManager wifiManager = (WifiManager) context.getApplicationContext()
                .getSystemService(Context.WIFI_SERVICE);
        if (wifiManager == null) return "Unknown";
        WifiInfo info = wifiManager.getConnectionInfo();
        if (info == null) return "Unknown";
        String ssid = info.getSSID();
        if (ssid != null) ssid = ssid.replace("\"", "");
        return ssid != null ? ssid : "Unknown";
    }

    public static String buildDeviceUrl(String ip, int port) {
        return "http://" + ip + ":" + port;
    }

    public static String buildStatusUrl(String ip, int port) {
        return buildDeviceUrl(ip, port) + "/status";
    }
}
