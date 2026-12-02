package com.fooddelivery.app.utils;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.fooddelivery.app.R;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;

import org.json.JSONObject;
import org.osmdroid.events.MapEventsReceiver;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.MapEventsOverlay;
import org.osmdroid.views.overlay.Marker;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

/**
 * Shared helper for fetching device GPS coordinates, filtering out the Android Emulator's
 * hardcoded Googleplex (Mountain View, USA) default location, falling back to host IP geolocation
 * in Vietnam when running on an unconfigured emulator, and picking locations on OpenStreetMap.
 */
public final class LocationPickerHelper {

    public interface OnLocationPickedListener {
        void onLocationPicked(double lat, double lng, @Nullable String address);
    }

    public interface OnLocationErrorListener {
        void onLocationError(String message);
    }

    // Android Emulator default GPS & AndroidWifi BSSID location: Googleplex, Mountain View, CA
    private static final double GOOGLEPLEX_LAT = 37.4219983;
    private static final double GOOGLEPLEX_LNG = -122.084;

    private static final ExecutorService IO_EXECUTOR = Executors.newCachedThreadPool();
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());
    private static final OkHttpClient GEO_HTTP_CLIENT = new OkHttpClient.Builder()
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(4, TimeUnit.SECONDS)
            .build();

    private LocationPickerHelper() {
    }

    public static String[] locationPermissions() {
        return new String[]{
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
        };
    }

    public static boolean hasLocationPermission(@NonNull Context context) {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    public static String formatCoords(double lat, double lng) {
        return String.format(Locale.US, "%.6f, %.6f", lat, lng);
    }

    public static boolean isEmulator() {
        return Build.FINGERPRINT.startsWith("generic")
                || Build.FINGERPRINT.startsWith("unknown")
                || Build.MODEL.contains("google_sdk")
                || Build.MODEL.contains("Emulator")
                || Build.MODEL.contains("Android SDK built for")
                || Build.MODEL.contains("sdk_gphone")
                || Build.MANUFACTURER.contains("Genymotion")
                || (Build.BRAND.startsWith("generic") && Build.DEVICE.startsWith("generic"))
                || "google_sdk".equals(Build.PRODUCT)
                || Build.PRODUCT.contains("sdk")
                || Build.HARDWARE.contains("goldfish")
                || Build.HARDWARE.contains("ranchu");
    }

    /**
     * Returns true if the coordinates match the Android Emulator's default Mountain View, CA
     * virtual GPS / AndroidWifi location (~37.422, -122.084).
     */
    public static boolean isEmulatorDefaultUsaLocation(double lat, double lng) {
        return Math.abs(lat - GOOGLEPLEX_LAT) < 0.06 && Math.abs(lng - GOOGLEPLEX_LNG) < 0.06;
    }

    public static boolean isUsableDeviceLocation(@Nullable Location location) {
        if (location == null) {
            return false;
        }
        return !isEmulatorDefaultUsaLocation(location.getLatitude(), location.getLongitude());
    }

    /**
     * Fetches the user's current location:
     * 1. Queries raw GPS_PROVIDER first so Emulator Extended Controls coordinates are not
     *    overridden by Google Play Services' AndroidWifi (Mountain View, USA) network location.
     * 2. On physical devices, queries FusedLocationProviderClient high-accuracy GPS.
     * 3. If running on an emulator (or virtual GPS returns Mountain View, USA), automatically
     *    resolves the host machine's real location via IP Geolocation (falling back to Hanoi center).
     */
    @SuppressLint("MissingPermission")
    public static void fetchCurrentGps(
            @NonNull Context context,
            @NonNull OnLocationPickedListener onSuccess,
            @Nullable OnLocationErrorListener onError) {
        if (!hasLocationPermission(context)) {
            if (onError != null) {
                onError.onLocationError("Chưa có quyền truy cập vị trí GPS");
            }
            return;
        }

        Context appCtx = context.getApplicationContext();
        tryGpsProviderFix(appCtx, 2500L, gpsLoc -> {
            if (isUsableDeviceLocation(gpsLoc)) {
                resolveAddressAndNotify(appCtx, gpsLoc.getLatitude(), gpsLoc.getLongitude(), onSuccess);
                return;
            }

            // On Emulator, FusedLocationProviderClient mixes in AndroidWifi (Mountain View, USA),
            // so skip straight to real host IP geolocation if GPS_PROVIDER had no non-USA fix.
            if (isEmulator()) {
                fetchRealHostIpOrHanoiFallback(appCtx, onSuccess);
                return;
            }

            FusedLocationProviderClient client = LocationServices.getFusedLocationProviderClient(appCtx);
            CancellationTokenSource cts = new CancellationTokenSource();
            client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.getToken())
                    .addOnSuccessListener(fusedLoc -> {
                        if (isUsableDeviceLocation(fusedLoc)) {
                            resolveAddressAndNotify(appCtx, fusedLoc.getLatitude(), fusedLoc.getLongitude(), onSuccess);
                        } else {
                            client.getLastLocation()
                                    .addOnSuccessListener(lastLoc -> {
                                        if (isUsableDeviceLocation(lastLoc)) {
                                            resolveAddressAndNotify(appCtx, lastLoc.getLatitude(), lastLoc.getLongitude(), onSuccess);
                                        } else {
                                            fetchRealHostIpOrHanoiFallback(appCtx, onSuccess);
                                        }
                                    })
                                    .addOnFailureListener(e -> fetchRealHostIpOrHanoiFallback(appCtx, onSuccess));
                        }
                    })
                    .addOnFailureListener(e -> fetchRealHostIpOrHanoiFallback(appCtx, onSuccess));
        });
    }

    @SuppressLint("MissingPermission")
    private static void tryGpsProviderFix(
            @NonNull Context context,
            long timeoutMs,
            @NonNull java.util.function.Consumer<Location> callback) {
        LocationManager lm = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) {
            callback.accept(null);
            return;
        }

        boolean gpsEnabled = false;
        try {
            gpsEnabled = lm.isProviderEnabled(LocationManager.GPS_PROVIDER);
        } catch (Exception ignored) {
        }
        if (!gpsEnabled) {
            callback.accept(null);
            return;
        }

        AtomicBoolean completed = new AtomicBoolean(false);
        Location lastGps = null;
        try {
            lastGps = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER);
        } catch (Exception ignored) {
        }
        final Location fallbackLastGps = lastGps;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            CancellationSignal cancelSignal = new CancellationSignal();
            MAIN_HANDLER.postDelayed(() -> {
                if (completed.compareAndSet(false, true)) {
                    cancelSignal.cancel();
                    callback.accept(fallbackLastGps);
                }
            }, timeoutMs);

            try {
                lm.getCurrentLocation(
                        LocationManager.GPS_PROVIDER,
                        cancelSignal,
                        ContextCompat.getMainExecutor(context),
                        loc -> {
                            if (completed.compareAndSet(false, true)) {
                                callback.accept(loc != null ? loc : fallbackLastGps);
                            }
                        }
                );
            } catch (Exception e) {
                if (completed.compareAndSet(false, true)) {
                    callback.accept(fallbackLastGps);
                }
            }
        } else {
            LocationListener listener = new LocationListener() {
                @Override
                public void onLocationChanged(@NonNull Location loc) {
                    if (completed.compareAndSet(false, true)) {
                        lm.removeUpdates(this);
                        callback.accept(loc);
                    }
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

            MAIN_HANDLER.postDelayed(() -> {
                if (completed.compareAndSet(false, true)) {
                    try {
                        lm.removeUpdates(listener);
                    } catch (Exception ignored) {
                    }
                    callback.accept(fallbackLastGps);
                }
            }, timeoutMs);

            try {
                //noinspection deprecation
                lm.requestSingleUpdate(LocationManager.GPS_PROVIDER, listener, Looper.getMainLooper());
            } catch (Exception e) {
                if (completed.compareAndSet(false, true)) {
                    callback.accept(fallbackLastGps);
                }
            }
        }
    }

    /**
     * Resolves approximate coordinates of the host machine via public IP geolocation when
     * running on an Android Emulator whose virtual GPS is still stuck in Mountain View, USA.
     * Falls back to Hanoi center if offline.
     */
    public static void fetchRealHostIpOrHanoiFallback(
            @NonNull Context context,
            @NonNull OnLocationPickedListener onSuccess) {
        Context appCtx = context.getApplicationContext();
        IO_EXECUTOR.execute(() -> {
            double[] coords = queryGeoJsIpLocation();
            if (coords == null) {
                coords = queryIpWhoIsLocation();
            }
            final double lat = coords != null ? coords[0] : OsmMapHelper.HANOI_CENTER_LAT;
            final double lng = coords != null ? coords[1] : OsmMapHelper.HANOI_CENTER_LNG;
            MAIN_HANDLER.post(() -> resolveAddressAndNotify(appCtx, lat, lng, onSuccess));
        });
    }

    @Nullable
    private static double[] queryGeoJsIpLocation() {
        Request req = new Request.Builder()
                .url("https://get.geojs.io/v1/ip/geo.json")
                .header("Accept", "application/json")
                .build();
        try (Response resp = GEO_HTTP_CLIENT.newCall(req).execute()) {
            if (resp.isSuccessful() && resp.body() != null) {
                JSONObject json = new JSONObject(resp.body().string());
                double lat = Double.parseDouble(json.getString("latitude"));
                double lng = Double.parseDouble(json.getString("longitude"));
                if (!isEmulatorDefaultUsaLocation(lat, lng)) {
                    return new double[]{lat, lng};
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    @Nullable
    private static double[] queryIpWhoIsLocation() {
        Request req = new Request.Builder()
                .url("https://ipwho.is/")
                .header("Accept", "application/json")
                .build();
        try (Response resp = GEO_HTTP_CLIENT.newCall(req).execute()) {
            if (resp.isSuccessful() && resp.body() != null) {
                JSONObject json = new JSONObject(resp.body().string());
                if (json.optBoolean("success", true) && json.has("latitude") && json.has("longitude")) {
                    double lat = json.getDouble("latitude");
                    double lng = json.getDouble("longitude");
                    if (!isEmulatorDefaultUsaLocation(lat, lng)) {
                        return new double[]{lat, lng};
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private static void resolveAddressAndNotify(
            @NonNull Context context,
            double lat,
            double lng,
            @NonNull OnLocationPickedListener onSuccess) {
        reverseGeocodeAsync(context, lat, lng, address -> onSuccess.onLocationPicked(lat, lng, address));
    }

    public static void showMapPickerDialog(
            @NonNull Context context,
            String title,
            double initialLat,
            double initialLng,
            boolean isRestaurant,
            @NonNull OnLocationPickedListener onPicked) {
        showMapPickerDialog(
                context,
                title,
                initialLat,
                initialLng,
                isRestaurant ? R.drawable.ic_marker_restaurant : R.drawable.ic_marker_customer,
                isRestaurant ? "Vị trí quán" : "Vị trí giao hàng",
                onPicked
        );
    }

    public static void showMapPickerDialog(
            @NonNull Context context,
            String title,
            double initialLat,
            double initialLng,
            @DrawableRes int markerIconRes,
            String markerTitle,
            @NonNull OnLocationPickedListener onPicked) {
        OsmMapHelper.initOsmConfig(context);

        double safeInitLat = isEmulatorDefaultUsaLocation(initialLat, initialLng)
                ? OsmMapHelper.HANOI_CENTER_LAT : initialLat;
        double safeInitLng = isEmulatorDefaultUsaLocation(initialLat, initialLng)
                ? OsmMapHelper.HANOI_CENTER_LNG : initialLng;

        View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_map_picker, null);
        MapView mapView = dialogView.findViewById(R.id.mapPickerView);
        TextView tvCoords = dialogView.findViewById(R.id.tvMapPickerCoords);
        Button btnMyLocation = dialogView.findViewById(R.id.btnMapPickerMyLocation);

        mapView.setTileSource(TileSourceFactory.MAPNIK);
        mapView.setMultiTouchControls(true);

        final GeoPoint[] selectedPoint = {new GeoPoint(safeInitLat, safeInitLng)};
        mapView.getController().setZoom(16.0);
        mapView.getController().setCenter(selectedPoint[0]);

        Marker marker = new Marker(mapView);
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        marker.setIcon(ContextCompat.getDrawable(context, markerIconRes));
        marker.setTitle(markerTitle);
        marker.setPosition(selectedPoint[0]);
        mapView.getOverlays().add(marker);

        tvCoords.setText("Tọa độ đã chọn: " + formatCoords(safeInitLat, safeInitLng));

        MapEventsOverlay tapOverlay = new MapEventsOverlay(new MapEventsReceiver() {
            @Override
            public boolean singleTapConfirmedHelper(GeoPoint p) {
                selectedPoint[0] = p;
                marker.setPosition(p);
                tvCoords.setText("Tọa độ đã chọn: " + formatCoords(p.getLatitude(), p.getLongitude()));
                mapView.invalidate();
                return true;
            }

            @Override
            public boolean longPressHelper(GeoPoint p) {
                return false;
            }
        });
        mapView.getOverlays().add(0, tapOverlay);

        btnMyLocation.setOnClickListener(v -> {
            if (!hasLocationPermission(context)) {
                Toast.makeText(context, "Vui lòng cấp quyền vị trí GPS trước", Toast.LENGTH_SHORT).show();
                return;
            }
            btnMyLocation.setEnabled(false);
            btnMyLocation.setText("Đang định vị...");
            fetchCurrentGps(context, (lat, lng, addr) -> {
                btnMyLocation.setEnabled(true);
                btnMyLocation.setText("Đưa về vị trí GPS của tôi");
                GeoPoint gpsPoint = new GeoPoint(lat, lng);
                selectedPoint[0] = gpsPoint;
                marker.setPosition(gpsPoint);
                mapView.getController().animateTo(gpsPoint);
                tvCoords.setText("Tọa độ đã chọn: " + formatCoords(lat, lng));
                mapView.invalidate();
            }, err -> {
                btnMyLocation.setEnabled(true);
                btnMyLocation.setText("Đưa về vị trí GPS của tôi");
                Toast.makeText(context, err, Toast.LENGTH_SHORT).show();
            });
        });

        AlertDialog dialog = new AlertDialog.Builder(context)
                .setTitle(title)
                .setView(dialogView)
                .setPositiveButton("Xác nhận vị trí", (d, which) -> {
                    double lat = selectedPoint[0].getLatitude();
                    double lng = selectedPoint[0].getLongitude();
                    reverseGeocodeAsync(context, lat, lng, address -> onPicked.onLocationPicked(lat, lng, address));
                })
                .setNegativeButton("Hủy", null)
                .create();

        dialog.setOnShowListener(d -> mapView.onResume());
        dialog.setOnDismissListener(d -> {
            mapView.onPause();
            mapView.onDetach();
        });
        dialog.show();
    }

    public static void reverseGeocodeAsync(
            @NonNull Context context,
            double lat,
            double lng,
            @NonNull java.util.function.Consumer<String> callback) {
        if (!Geocoder.isPresent()) {
            MAIN_HANDLER.post(() -> callback.accept(null));
            return;
        }
        Context appCtx = context.getApplicationContext();
        Geocoder geocoder = new Geocoder(appCtx, new Locale("vi", "VN"));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            try {
                geocoder.getFromLocation(lat, lng, 1, new Geocoder.GeocodeListener() {
                    @Override
                    public void onGeocode(@NonNull List<Address> addresses) {
                        String line = extractFirstAddressLine(addresses);
                        MAIN_HANDLER.post(() -> callback.accept(line));
                    }

                    @Override
                    public void onError(@Nullable String errorMessage) {
                        MAIN_HANDLER.post(() -> callback.accept(null));
                    }
                });
            } catch (Exception e) {
                MAIN_HANDLER.post(() -> callback.accept(null));
            }
            return;
        }

        IO_EXECUTOR.execute(() -> {
            String line = null;
            try {
                @SuppressWarnings("deprecation")
                List<Address> addresses = geocoder.getFromLocation(lat, lng, 1);
                line = extractFirstAddressLine(addresses);
            } catch (IOException | IllegalArgumentException ignored) {
            }
            String finalLine = line;
            MAIN_HANDLER.post(() -> callback.accept(finalLine));
        });
    }

    @Nullable
    private static String extractFirstAddressLine(@Nullable List<Address> addresses) {
        if (addresses == null || addresses.isEmpty()) {
            return null;
        }
        Address addr = addresses.get(0);
        String line = addr.getAddressLine(0);
        return (line != null && !line.trim().isEmpty()) ? line.trim() : null;
    }
}
