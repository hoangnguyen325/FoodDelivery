package com.fooddelivery.app.utils;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.json.JSONArray;
import org.json.JSONObject;
import org.osmdroid.util.GeoPoint;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

/**
 * Fetches real road routes and turn-by-turn navigation steps from the free OSRM public API
 * (with automatic Haversine straight-line fallback when offline) and launches turn-by-turn apps.
 */
public final class OsrmRouteHelper {

    public static class RouteStep {
        private final String instruction;
        private final double distanceMeters;
        private final double durationSeconds;

        public RouteStep(String instruction, double distanceMeters, double durationSeconds) {
            this.instruction = instruction;
            this.distanceMeters = distanceMeters;
            this.durationSeconds = durationSeconds;
        }

        public String getInstruction() {
            return instruction;
        }

        public double getDistanceMeters() {
            return distanceMeters;
        }

        public double getDurationSeconds() {
            return durationSeconds;
        }
    }

    public static class RouteResult {
        private final List<GeoPoint> points;
        private final double distanceMeters;
        private final double durationSeconds;
        private final List<RouteStep> steps;
        private final boolean realRoadRoute;

        public RouteResult(
                List<GeoPoint> points,
                double distanceMeters,
                double durationSeconds,
                List<RouteStep> steps,
                boolean realRoadRoute) {
            this.points = points;
            this.distanceMeters = distanceMeters;
            this.durationSeconds = durationSeconds;
            this.steps = steps;
            this.realRoadRoute = realRoadRoute;
        }

        public List<GeoPoint> getPoints() {
            return points;
        }

        public double getDistanceMeters() {
            return distanceMeters;
        }

        public double getDurationSeconds() {
            return durationSeconds;
        }

        public List<RouteStep> getSteps() {
            return steps;
        }

        public boolean isRealRoadRoute() {
            return realRoadRoute;
        }
    }

    public interface RouteCallback {
        void onRouteReady(@NonNull RouteResult result);
    }

    private static final ExecutorService ROUTE_EXECUTOR = Executors.newCachedThreadPool();
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());
    private static final OkHttpClient HTTP_CLIENT = new OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .build();

    private OsrmRouteHelper() {
    }

    public static void fetchRoute(
            double startLat,
            double startLng,
            double endLat,
            double endLng,
            @NonNull RouteCallback callback) {
        ROUTE_EXECUTOR.execute(() -> {
            RouteResult result = requestOsrmRoute(startLat, startLng, endLat, endLng);
            if (result == null) {
                result = buildFallbackRoute(startLat, startLng, endLat, endLng);
            }
            RouteResult finalResult = result;
            MAIN_HANDLER.post(() -> callback.onRouteReady(finalResult));
        });
    }

    @Nullable
    private static RouteResult requestOsrmRoute(double startLat, double startLng, double endLat, double endLng) {
        String url = String.format(
                Locale.US,
                "https://router.project-osrm.org/route/v1/driving/%.6f,%.6f;%.6f,%.6f?overview=full&geometries=geojson&steps=true",
                startLng, startLat, endLng, endLat
        );
        Request req = new Request.Builder()
                .url(url)
                .header("User-Agent", "FoodDeliveryApp/1.0")
                .build();

        try (Response resp = HTTP_CLIENT.newCall(req).execute()) {
            if (!resp.isSuccessful() || resp.body() == null) {
                return null;
            }
            JSONObject root = new JSONObject(resp.body().string());
            if (!"Ok".equalsIgnoreCase(root.optString("code"))) {
                return null;
            }
            JSONArray routes = root.optJSONArray("routes");
            if (routes == null || routes.length() == 0) {
                return null;
            }
            JSONObject route = routes.getJSONObject(0);
            double distance = route.optDouble("distance", 0);
            double duration = route.optDouble("duration", 0);

            List<GeoPoint> points = new ArrayList<>();
            JSONObject geometry = route.optJSONObject("geometry");
            if (geometry != null) {
                JSONArray coords = geometry.optJSONArray("coordinates");
                if (coords != null) {
                    for (int i = 0; i < coords.length(); i++) {
                        JSONArray pair = coords.getJSONArray(i);
                        double lng = pair.getDouble(0);
                        double lat = pair.getDouble(1);
                        points.add(new GeoPoint(lat, lng));
                    }
                }
            }
            if (points.size() < 2) {
                points = Arrays.asList(new GeoPoint(startLat, startLng), new GeoPoint(endLat, endLng));
            }

            List<RouteStep> steps = new ArrayList<>();
            JSONArray legs = route.optJSONArray("legs");
            if (legs != null && legs.length() > 0) {
                JSONArray rawSteps = legs.getJSONObject(0).optJSONArray("steps");
                if (rawSteps != null) {
                    for (int i = 0; i < rawSteps.length(); i++) {
                        JSONObject stepObj = rawSteps.getJSONObject(i);
                        double stepDist = stepObj.optDouble("distance", 0);
                        double stepDur = stepObj.optDouble("duration", 0);
                        String streetName = stepObj.optString("name", "").trim();
                        JSONObject maneuver = stepObj.optJSONObject("maneuver");
                        String type = maneuver != null ? maneuver.optString("type", "") : "";
                        String modifier = maneuver != null ? maneuver.optString("modifier", "") : "";
                        String text = formatVietnameseInstruction(type, modifier, streetName);
                        steps.add(new RouteStep(text, stepDist, stepDur));
                    }
                }
            }
            return new RouteResult(points, distance, duration, steps, true);
        } catch (Exception ignored) {
            return null;
        }
    }

    private static RouteResult buildFallbackRoute(double startLat, double startLng, double endLat, double endLng) {
        double distanceMeters = haversineMeters(startLat, startLng, endLat, endLng);
        double estDurationSeconds = Math.max(60.0, distanceMeters / 7.5); // ~27 km/h city traffic
        List<GeoPoint> points = Arrays.asList(new GeoPoint(startLat, startLng), new GeoPoint(endLat, endLng));
        List<RouteStep> steps = Arrays.asList(
                new RouteStep("Đi thẳng theo tuyến dự kiến tới điểm đích", distanceMeters, estDurationSeconds),
                new RouteStep("Đến điểm đích", 0, 0)
        );
        return new RouteResult(points, distanceMeters, estDurationSeconds, steps, false);
    }

    private static String formatVietnameseInstruction(String type, String modifier, String streetName) {
        String action;
        switch (type) {
            case "depart":
                action = "Xuất phát";
                break;
            case "arrive":
                return streetName.isEmpty() ? "Đến điểm đích" : "Đến điểm đích tại " + streetName;
            case "roundabout":
            case "rotary":
                action = "Đi qua vòng xuyến";
                break;
            case "fork":
                action = "Đi theo nhánh " + translateModifier(modifier);
                break;
            case "merge":
                action = "Nhập làn " + translateModifier(modifier);
                break;
            case "new name":
            case "continue":
                action = "Tiếp tục đi thẳng";
                break;
            case "turn":
            case "end of road":
            case "on ramp":
            case "off ramp":
                action = translateTurn(modifier);
                break;
            default:
                action = translateTurn(modifier);
                break;
        }
        if (!streetName.isEmpty()) {
            return action + " vào " + streetName;
        }
        return action;
    }

    private static String translateTurn(String modifier) {
        switch (modifier) {
            case "left":
                return "Rẽ trái";
            case "slight left":
                return "Chếch sang trái";
            case "sharp left":
                return "Quặt trái";
            case "right":
                return "Rẽ phải";
            case "slight right":
                return "Chếch sang phải";
            case "sharp right":
                return "Quặt phải";
            case "uturn":
                return "Quay đầu";
            default:
                return "Đi thẳng";
        }
    }

    private static String translateModifier(String modifier) {
        switch (modifier) {
            case "left":
            case "slight left":
            case "sharp left":
                return "bên trái";
            case "right":
            case "slight right":
            case "sharp right":
                return "bên phải";
            default:
                return "phía trước";
        }
    }

    public static String formatDistance(double meters) {
        if (meters < 1000) {
            return Math.round(meters) + " m";
        }
        return String.format(Locale.US, "%.1f km", meters / 1000.0);
    }

    public static String formatDuration(double seconds) {
        long minutes = Math.max(1L, Math.round(seconds / 60.0));
        if (minutes < 60) {
            return minutes + " phút";
        }
        long hours = minutes / 60;
        long rem = minutes % 60;
        return hours + " giờ " + rem + " phút";
    }

    public static void openExternalNavigation(
            @NonNull Context context,
            @Nullable Double startLat,
            @Nullable Double startLng,
            double destLat,
            double destLng) {
        Uri googleNavUri = Uri.parse(String.format(Locale.US, "google.navigation:q=%.6f,%.6f&mode=d", destLat, destLng));
        Intent mapsIntent = new Intent(Intent.ACTION_VIEW, googleNavUri);
        mapsIntent.setPackage("com.google.android.apps.maps");
        try {
            context.startActivity(mapsIntent);
            return;
        } catch (ActivityNotFoundException ignored) {
        }

        Intent genericNavIntent = new Intent(Intent.ACTION_VIEW, googleNavUri);
        try {
            context.startActivity(genericNavIntent);
            return;
        } catch (ActivityNotFoundException ignored) {
        }

        double originLat = startLat != null ? startLat : OsmMapHelper.HANOI_CENTER_LAT;
        double originLng = startLng != null ? startLng : OsmMapHelper.HANOI_CENTER_LNG;
        String osmUrl = String.format(
                Locale.US,
                "https://www.openstreetmap.org/directions?engine=fossgis_osrm_car&route=%.6f%%2C%.6f%%3B%.6f%%2C%.6f",
                originLat, originLng, destLat, destLng
        );
        Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(osmUrl));
        context.startActivity(browserIntent);
    }

    private static double haversineMeters(double lat1, double lng1, double lat2, double lng2) {
        double r = 6371000.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return r * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
