package com.fooddelivery.app.service;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.ServiceCompat;
import androidx.core.content.ContextCompat;

import com.fooddelivery.app.R;
import com.fooddelivery.app.data.realtime.WebSocketManager;
import com.fooddelivery.app.ui.driver.DriverOrderDetailActivity;
import com.fooddelivery.app.utils.LocationPickerHelper;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

/**
 * Foreground service that reads GPS coordinates (filtering out Android Emulator's Mountain View, USA
 * default / AndroidWifi location) and streams driver location updates over WebSocket.
 */
public class LocationTrackingService extends Service {

    public static final String ACTION_START = "com.fooddelivery.app.action.START_TRACKING";
    public static final String ACTION_STOP = "com.fooddelivery.app.action.STOP_TRACKING";
    public static final String EXTRA_ORDER_ID = "orderId";

    private static final String CHANNEL_ID = "driver_location_tracking";
    private static final int NOTIFICATION_ID = 2001;
    private static final long HEARTBEAT_MS = 4000L;

    public interface LocalLocationObserver {
        void onDriverGpsUpdated(long orderId, double lat, double lng);
    }

    private static volatile long activeOrderId = -1L;
    private static volatile LocalLocationObserver locationObserver;

    // Optional manual pin set by driver on the map (useful on Emulator or indoor demo)
    private static volatile long manualOverrideOrderId = -1L;
    private static volatile Double manualLat = null;
    private static volatile Double manualLng = null;

    private FusedLocationProviderClient fusedLocationClient;
    private LocationManager locationManager;
    private LocationCallback fusedCallback;
    private LocationListener gpsListener;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private Double lastValidLat = null;
    private Double lastValidLng = null;
    private boolean resolvingIpFallback = false;

    private final Runnable heartbeatRunnable = new Runnable() {
        @Override
        public void run() {
            if (activeOrderId <= 0) {
                return;
            }
            if (manualOverrideOrderId == activeOrderId && manualLat != null && manualLng != null) {
                dispatchLocation(activeOrderId, manualLat, manualLng);
            } else if (lastValidLat != null && lastValidLng != null) {
                dispatchLocation(activeOrderId, lastValidLat, lastValidLng);
            }
            mainHandler.postDelayed(this, HEARTBEAT_MS);
        }
    };

    public static void startTracking(Context context, long orderId) {
        Intent intent = new Intent(context, LocationTrackingService.class);
        intent.setAction(ACTION_START);
        intent.putExtra(EXTRA_ORDER_ID, orderId);
        ContextCompat.startForegroundService(context, intent);
    }

    public static void stopTracking(Context context) {
        manualOverrideOrderId = -1L;
        manualLat = null;
        manualLng = null;
        Intent intent = new Intent(context, LocationTrackingService.class);
        intent.setAction(ACTION_STOP);
        context.startService(intent);
    }

    public static boolean isTrackingOrder(long orderId) {
        return activeOrderId > 0 && activeOrderId == orderId;
    }

    public static boolean hasManualOverride(long orderId) {
        return manualOverrideOrderId == orderId && manualLat != null && manualLng != null;
    }

    public static void setManualDriverLocation(Context context, long orderId, double lat, double lng) {
        manualOverrideOrderId = orderId;
        manualLat = lat;
        manualLng = lng;
        WebSocketManager.getInstance().ensureConnected(context.getApplicationContext());
        dispatchLocation(orderId, lat, lng);
    }

    public static void clearManualOverride() {
        manualOverrideOrderId = -1L;
        manualLat = null;
        manualLng = null;
    }

    @Nullable
    public static double[] getManualCoords(long orderId) {
        if (manualOverrideOrderId == orderId && manualLat != null && manualLng != null) {
            return new double[]{manualLat, manualLng};
        }
        return null;
    }

    public static void setLocationObserver(@Nullable LocalLocationObserver observer) {
        locationObserver = observer;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        createNotificationChannel();

        fusedCallback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult locationResult) {
                onCandidateLocation(locationResult.getLastLocation());
            }
        };

        gpsListener = new LocationListener() {
            @Override
            public void onLocationChanged(@NonNull Location location) {
                onCandidateLocation(location);
            }

            @Override
            public void onStatusChanged(String provider, int status, Bundle extras) {
            }

            @Override
            public void onProviderEnabled(@NonNull String provider) {
            }

            @Override
            public void onProviderDisabled(@NonNull String provider) {
            }
        };
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) {
            return START_NOT_STICKY;
        }

        String action = intent.getAction();
        if (ACTION_STOP.equals(action)) {
            stopTrackingInternal();
            return START_NOT_STICKY;
        }

        if (ACTION_START.equals(action)) {
            long orderId = intent.getLongExtra(EXTRA_ORDER_ID, -1L);
            if (orderId <= 0) {
                stopTrackingInternal();
                return START_NOT_STICKY;
            }
            if (activeOrderId != orderId) {
                lastValidLat = null;
                lastValidLng = null;
                resolvingIpFallback = false;
            }
            activeOrderId = orderId;
            startForegroundNotification(orderId);
            WebSocketManager.getInstance().setKeepAliveForTracking(this, true);
            startLocationUpdates();
        }
        return START_STICKY;
    }

    private void startForegroundNotification(long orderId) {
        Intent detailIntent = new Intent(this, DriverOrderDetailActivity.class);
        detailIntent.putExtra("orderId", orderId);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this,
                0,
                detailIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Đang giao đơn hàng #" + orderId)
                .setContentText("Đang chia sẻ vị trí GPS theo thời gian thực")
                .setSmallIcon(R.drawable.ic_marker_driver)
                .setOngoing(true)
                .setContentIntent(pendingIntent)
                .build();

        int serviceType = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                ? ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
                : 0;
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, serviceType);
    }

    @SuppressLint("MissingPermission")
    private void startLocationUpdates() {
        boolean hasFine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        boolean hasCoarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        if (!hasFine && !hasCoarse) {
            stopTrackingInternal();
            return;
        }

        removeAllLocationCallbacks();

        // 1. Always listen to raw GPS_PROVIDER when available so Emulator Extended Controls
        //    updates arrive directly without AndroidWifi (Mountain View, USA) interference.
        if (locationManager != null && hasFine) {
            try {
                if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                    locationManager.requestLocationUpdates(
                            LocationManager.GPS_PROVIDER,
                            3000L,
                            0f,
                            gpsListener,
                            Looper.getMainLooper()
                    );
                    Location lastGps = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
                    if (LocationPickerHelper.isUsableDeviceLocation(lastGps)) {
                        onCandidateLocation(lastGps);
                    }
                }
            } catch (Exception ignored) {
            }
        }

        // 2. Only attach FusedLocationProviderClient on real physical devices; on Emulators,
        //    Google Play Services' AndroidWifi BSSID continuously snaps back to Mountain View, USA.
        if (!LocationPickerHelper.isEmulator()) {
            LocationRequest request = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 3000L)
                    .setMinUpdateIntervalMillis(2000L)
                    .build();
            fusedLocationClient.requestLocationUpdates(request, fusedCallback, Looper.getMainLooper());
        }

        // 3. Immediately resolve initial position (handles unconfigured Emulator -> host IP in Hanoi)
        if (manualOverrideOrderId == activeOrderId && manualLat != null && manualLng != null) {
            dispatchLocation(activeOrderId, manualLat, manualLng);
        } else {
            resolveInitialNonUsaLocation();
        }

        mainHandler.removeCallbacks(heartbeatRunnable);
        mainHandler.postDelayed(heartbeatRunnable, HEARTBEAT_MS);
    }

    private void onCandidateLocation(@Nullable Location location) {
        long orderId = activeOrderId;
        if (orderId <= 0 || location == null) {
            return;
        }
        // Do not overwrite manual map pin set by driver
        if (manualOverrideOrderId == orderId && manualLat != null && manualLng != null) {
            return;
        }

        // Block Android Emulator's hardcoded Mountain View, USA default (~37.422, -122.084)
        if (!LocationPickerHelper.isUsableDeviceLocation(location)) {
            if (lastValidLat == null || lastValidLng == null) {
                resolveInitialNonUsaLocation();
            }
            return;
        }

        lastValidLat = location.getLatitude();
        lastValidLng = location.getLongitude();
        dispatchLocation(orderId, lastValidLat, lastValidLng);
    }

    private void resolveInitialNonUsaLocation() {
        if (resolvingIpFallback || activeOrderId <= 0) {
            return;
        }
        resolvingIpFallback = true;
        final long targetOrderId = activeOrderId;
        LocationPickerHelper.fetchCurrentGps(
                this,
                (lat, lng, address) -> {
                    resolvingIpFallback = false;
                    if (activeOrderId != targetOrderId) {
                        return;
                    }
                    if (manualOverrideOrderId == targetOrderId && manualLat != null && manualLng != null) {
                        return;
                    }
                    // Only apply fallback if hardware GPS hasn't already delivered a real non-USA fix
                    if (lastValidLat == null || lastValidLng == null) {
                        lastValidLat = lat;
                        lastValidLng = lng;
                        dispatchLocation(targetOrderId, lat, lng);
                    }
                },
                err -> resolvingIpFallback = false
        );
    }

    private static void dispatchLocation(long orderId, double lat, double lng) {
        WebSocketManager.getInstance().sendLocationUpdate(orderId, lat, lng);
        LocalLocationObserver observer = locationObserver;
        if (observer != null) {
            observer.onDriverGpsUpdated(orderId, lat, lng);
        }
    }

    private void removeAllLocationCallbacks() {
        mainHandler.removeCallbacks(heartbeatRunnable);
        if (fusedLocationClient != null && fusedCallback != null) {
            fusedLocationClient.removeLocationUpdates(fusedCallback);
        }
        if (locationManager != null && gpsListener != null) {
            try {
                locationManager.removeUpdates(gpsListener);
            } catch (Exception ignored) {
            }
        }
    }

    private void stopTrackingInternal() {
        activeOrderId = -1L;
        lastValidLat = null;
        lastValidLng = null;
        resolvingIpFallback = false;
        WebSocketManager.getInstance().setKeepAliveForTracking(this, false);
        removeAllLocationCallbacks();
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE);
        stopSelf();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Theo dõi vị trí giao hàng",
                    NotificationManager.IMPORTANCE_LOW
            );
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    @Override
    public void onDestroy() {
        activeOrderId = -1L;
        removeAllLocationCallbacks();
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
