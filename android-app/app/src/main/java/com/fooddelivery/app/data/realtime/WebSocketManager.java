package com.fooddelivery.app.data.realtime;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.fooddelivery.app.data.local.TokenManager;
import com.fooddelivery.app.data.model.LocationDto;
import com.fooddelivery.app.data.model.OrderEventDto;
import com.fooddelivery.app.utils.AppNotificationHelper;
import com.fooddelivery.app.utils.Constants;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;

/**
 * Manages a shared OkHttp WebSocket connection authenticated by JWT (?token=...)
 * and dispatches realtime order events and driver GPS locations to UI listeners on the main thread.
 */
public final class WebSocketManager {

    private static final String TAG = "WebSocketManager";
    private static final long RECONNECT_DELAY_MS = 3000L;

    public interface RealtimeListener {
        default void onOrderEvent(OrderEventDto event) {
        }

        default void onDriverLocation(LocationDto location) {
        }

        default void onConnectionChanged(boolean connected) {
        }
    }

    private static WebSocketManager instance;

    private final OkHttpClient client;
    private final Gson gson = new Gson();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final CopyOnWriteArraySet<RealtimeListener> listeners = new CopyOnWriteArraySet<>();

    private Context appContext;
    private WebSocket webSocket;
    private boolean connecting = false;
    private boolean connected = false;
    private boolean keepAliveForTracking = false;
    private boolean manualDisconnect = false;
    private Long pendingOrderId = null;
    private Double pendingLat = null;
    private Double pendingLng = null;

    private final Runnable reconnectRunnable = () -> {
        if (!manualDisconnect && (keepAliveForTracking || !listeners.isEmpty())) {
            connectInternal();
        }
    };

    private WebSocketManager() {
        this.client = new OkHttpClient.Builder()
                .pingInterval(30, TimeUnit.SECONDS)
                .readTimeout(0, TimeUnit.MILLISECONDS)
                .build();
    }

    public static synchronized WebSocketManager getInstance() {
        if (instance == null) {
            instance = new WebSocketManager();
        }
        return instance;
    }

    public void addListener(Context context, RealtimeListener listener) {
        if (context != null) {
            this.appContext = context.getApplicationContext();
        }
        if (listener != null) {
            listeners.add(listener);
            listener.onConnectionChanged(connected);
        }
        ensureConnected(context);
    }

    public void removeListener(RealtimeListener listener) {
        if (listener != null) {
            listeners.remove(listener);
        }
    }

    public void setKeepAliveForTracking(Context context, boolean keepAlive) {
        if (context != null) {
            this.appContext = context.getApplicationContext();
        }
        this.keepAliveForTracking = keepAlive;
        if (keepAlive) {
            ensureConnected(context);
        }
    }

    public synchronized void ensureConnected(Context context) {
        if (context != null) {
            this.appContext = context.getApplicationContext();
        }
        manualDisconnect = false;
        if (connected || connecting || appContext == null) {
            return;
        }
        connectInternal();
    }

    private synchronized void connectInternal() {
        if (connected || connecting || appContext == null) {
            return;
        }
        TokenManager tokenManager = new TokenManager(appContext);
        String token = tokenManager.getToken();
        if (token == null || token.isEmpty()) {
            return;
        }

        connecting = true;
        mainHandler.removeCallbacks(reconnectRunnable);

        String encodedToken;
        try {
            encodedToken = URLEncoder.encode(token, StandardCharsets.UTF_8.name());
        } catch (Exception e) {
            encodedToken = token;
        }

        String url = Constants.WS_BASE_URL + "?token=" + encodedToken;
        Request request = new Request.Builder().url(url).build();

        webSocket = client.newWebSocket(request, new WebSocketListener() {
            @Override
            public void onOpen(WebSocket ws, Response response) {
                Long flushOrderId;
                Double flushLat;
                Double flushLng;
                synchronized (WebSocketManager.this) {
                    connecting = false;
                    connected = true;
                    flushOrderId = pendingOrderId;
                    flushLat = pendingLat;
                    flushLng = pendingLng;
                    pendingOrderId = null;
                    pendingLat = null;
                    pendingLng = null;
                }
                if (flushOrderId != null && flushLat != null && flushLng != null) {
                    ws.send(buildLocationPayload(flushOrderId, flushLat, flushLng));
                }
                notifyConnectionChanged(true);
            }

            @Override
            public void onMessage(WebSocket ws, String text) {
                handleIncomingMessage(text);
            }

            @Override
            public void onClosing(WebSocket ws, int code, String reason) {
                ws.close(1000, null);
                handleDisconnected();
            }

            @Override
            public void onClosed(WebSocket ws, int code, String reason) {
                handleDisconnected();
            }

            @Override
            public void onFailure(WebSocket ws, Throwable t, Response response) {
                Log.w(TAG, "WebSocket failure: " + (t != null ? t.getMessage() : "unknown"));
                handleDisconnected();
            }
        });
    }

    private void handleIncomingMessage(String text) {
        try {
            JsonObject json = JsonParser.parseString(text).getAsJsonObject();
            String type = json.has("type") && !json.get("type").isJsonNull()
                    ? json.get("type").getAsString()
                    : "";

            if ("DRIVER_LOCATION".equals(type)) {
                LocationDto location = gson.fromJson(json, LocationDto.class);
                mainHandler.post(() -> {
                    for (RealtimeListener listener : listeners) {
                        listener.onDriverLocation(location);
                    }
                });
            } else if ("NEW_ORDER".equals(type)
                    || "ORDER_STATUS_CHANGED".equals(type)
                    || "ORDER_AVAILABLE".equals(type)
                    || "NEW_REVIEW".equals(type)) {
                OrderEventDto event = gson.fromJson(json, OrderEventDto.class);
                if (appContext != null) {
                    AppNotificationHelper.showOrderEventNotification(appContext, event);
                }
                mainHandler.post(() -> {
                    for (RealtimeListener listener : listeners) {
                        listener.onOrderEvent(event);
                    }
                });
            }
        } catch (Exception e) {
            Log.w(TAG, "Failed to parse WebSocket payload: " + e.getMessage());
        }
    }

    private void handleDisconnected() {
        boolean shouldScheduleReconnect;
        synchronized (this) {
            connecting = false;
            connected = false;
            webSocket = null;
            shouldScheduleReconnect = !manualDisconnect && (keepAliveForTracking || !listeners.isEmpty());
        }
        notifyConnectionChanged(false);
        if (shouldScheduleReconnect) {
            mainHandler.removeCallbacks(reconnectRunnable);
            mainHandler.postDelayed(reconnectRunnable, RECONNECT_DELAY_MS);
        }
    }

    private void notifyConnectionChanged(boolean isConnected) {
        mainHandler.post(() -> {
            for (RealtimeListener listener : listeners) {
                listener.onConnectionChanged(isConnected);
            }
        });
    }

    public boolean sendLocationUpdate(long orderId, double lat, double lng) {
        WebSocket ws;
        synchronized (this) {
            ws = this.webSocket;
            if (!connected || ws == null) {
                pendingOrderId = orderId;
                pendingLat = lat;
                pendingLng = lng;
                manualDisconnect = false;
                connectInternal();
                return false;
            }
            pendingOrderId = null;
            pendingLat = null;
            pendingLng = null;
        }
        return ws.send(buildLocationPayload(orderId, lat, lng));
    }

    private String buildLocationPayload(long orderId, double lat, double lng) {
        JsonObject payload = new JsonObject();
        payload.addProperty("type", "LOCATION_UPDATE");
        payload.addProperty("orderId", orderId);
        payload.addProperty("lat", lat);
        payload.addProperty("lng", lng);
        return payload.toString();
    }

    public synchronized void disconnect() {
        manualDisconnect = true;
        keepAliveForTracking = false;
        connecting = false;
        connected = false;
        pendingOrderId = null;
        pendingLat = null;
        pendingLng = null;
        mainHandler.removeCallbacks(reconnectRunnable);
        if (webSocket != null) {
            webSocket.close(1000, "User logged out");
            webSocket = null;
        }
        notifyConnectionChanged(false);
    }
}
