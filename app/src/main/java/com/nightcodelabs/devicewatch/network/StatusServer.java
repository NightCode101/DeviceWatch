package com.nightcodelabs.devicewatch.network;

import android.content.Context;
import android.util.Log;

import com.nightcodelabs.devicewatch.model.DeviceInfo;
import com.google.gson.Gson;

import java.util.Map;

import fi.iki.elonen.NanoHTTPD;

/**
 * Local HTTP server running on each device.
 * Serves device status JSON at GET /status
 * Accepts alert POSTs at POST /alert
 */
public class StatusServer extends NanoHTTPD {

    private static final String TAG = "StatusServer";
    private static final String MIME_JSON = "application/json";

    private final Context context;
    private final Gson gson = new Gson();

    // Callback for receiving alerts from other devices
    public interface AlertListener {
        void onAlertReceived(String alertJson);
    }

    private StatusServerProvider statusProvider;
    private AlertListener alertListener;

    public interface StatusServerProvider {
        DeviceInfo getCurrentStatus();
    }

    public StatusServer(Context context, int port) {
        super(port);
        this.context = context;
    }

    public void setStatusProvider(StatusServerProvider provider) {
        this.statusProvider = provider;
    }

    public void setAlertListener(AlertListener listener) {
        this.alertListener = listener;
    }

    @Override
    public Response serve(IHTTPSession session) {
        String uri = session.getUri();
        Method method = session.getMethod();

        Log.d(TAG, method + " " + uri + " from " + session.getRemoteIpAddress());

        try {
            if (method == Method.GET && "/status".equals(uri)) {
                return handleGetStatus();
            } else if (method == Method.POST && "/alert".equals(uri)) {
                return handlePostAlert(session);
            } else if (method == Method.GET && "/ping".equals(uri)) {
                return newFixedLengthResponse(Response.Status.OK, MIME_JSON, "{\"status\":\"ok\"}");
            } else {
                return newFixedLengthResponse(Response.Status.NOT_FOUND, MIME_JSON,
                        "{\"error\":\"Not found\"}");
            }
        } catch (Exception e) {
            Log.e(TAG, "Server error: " + e.getMessage());
            return newFixedLengthResponse(Response.Status.INTERNAL_ERROR, MIME_JSON,
                    "{\"error\":\"" + e.getMessage() + "\"}");
        }
    }

    private Response handleGetStatus() {
        if (statusProvider == null) {
            return newFixedLengthResponse(Response.Status.SERVICE_UNAVAILABLE,
                    MIME_JSON, "{\"error\":\"Service unavailable\"}");
        }

        DeviceInfo info = statusProvider.getCurrentStatus();
        String json = gson.toJson(info);

        Response response = newFixedLengthResponse(Response.Status.OK, MIME_JSON, json);
        response.addHeader("Access-Control-Allow-Origin", "*");
        return response;
    }

    private Response handlePostAlert(IHTTPSession session) {
        try {
            Map<String, String> body = new java.util.HashMap<>();
            session.parseBody(body);
            String alertJson = body.get("postData");

            if (alertListener != null && alertJson != null) {
                alertListener.onAlertReceived(alertJson);
            }

            return newFixedLengthResponse(Response.Status.OK, MIME_JSON, "{\"status\":\"received\"}");
        } catch (Exception e) {
            return newFixedLengthResponse(Response.Status.INTERNAL_ERROR, MIME_JSON,
                    "{\"error\":\"" + e.getMessage() + "\"}");
        }
    }
}
