package com.fooddelivery.app.utils;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Color;
import android.view.ViewTreeObserver;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.fooddelivery.app.R;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Shared OpenStreetMap (osmdroid) helper for displaying restaurant, customer, and live driver markers.
 */
public class OsmMapHelper {

    public static final double HANOI_CENTER_LAT = 21.028511;
    public static final double HANOI_CENTER_LNG = 105.854164;

    private final Context context;
    private final MapView mapView;
    private Marker restaurantMarker;
    private Marker customerMarker;
    private Marker driverMarker;
    private Polyline routeLine;
    private Polyline navLine;
    private boolean hasZoomedInitial = false;
    private int endpointRouteSeq = 0;
    private int navRouteSeq = 0;

    public static void initOsmConfig(Context context) {
        Context appCtx = context.getApplicationContext();
        Configuration.getInstance().load(appCtx, appCtx.getSharedPreferences("osmdroid", Context.MODE_PRIVATE));
        Configuration.getInstance().setUserAgentValue(appCtx.getPackageName());
    }

    @SuppressLint("ClickableViewAccessibility")
    public OsmMapHelper(Context context, MapView mapView) {
        this.context = context;
        this.mapView = mapView;

        mapView.setTileSource(TileSourceFactory.MAPNIK);
        mapView.setMultiTouchControls(true);
        mapView.getController().setZoom(14.0);
        mapView.getController().setCenter(new GeoPoint(HANOI_CENTER_LAT, HANOI_CENTER_LNG));
        // Prevent parent ScrollView from stealing map pan gestures
        mapView.setOnTouchListener((v, event) -> {
            if (v.getParent() != null) {
                v.getParent().requestDisallowInterceptTouchEvent(true);
            }
            return false;
        });
    }

    public void updateEndpoints(
            double restaurantLat,
            double restaurantLng,
            String restaurantTitle,
            double customerLat,
            double customerLng,
            String customerTitle) {

        GeoPoint restPoint = new GeoPoint(restaurantLat, restaurantLng);
        GeoPoint custPoint = new GeoPoint(customerLat, customerLng);

        if (restaurantMarker == null) {
            restaurantMarker = new Marker(mapView);
            restaurantMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            restaurantMarker.setIcon(ContextCompat.getDrawable(context, R.drawable.ic_marker_restaurant));
            mapView.getOverlays().add(restaurantMarker);
        }
        restaurantMarker.setPosition(restPoint);
        restaurantMarker.setTitle("Nhà hàng: " + (restaurantTitle != null ? restaurantTitle : ""));

        if (customerMarker == null) {
            customerMarker = new Marker(mapView);
            customerMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            customerMarker.setIcon(ContextCompat.getDrawable(context, R.drawable.ic_marker_customer));
            mapView.getOverlays().add(customerMarker);
        }
        customerMarker.setPosition(custPoint);
        customerMarker.setTitle("Điểm giao: " + (customerTitle != null ? customerTitle : ""));

        if (routeLine == null) {
            routeLine = new Polyline();
            routeLine.getOutlinePaint().setColor(Color.parseColor("#EE4D2D"));
            routeLine.getOutlinePaint().setStrokeWidth(6f);
            mapView.getOverlays().add(0, routeLine);
        }
        routeLine.setPoints(Arrays.asList(restPoint, custPoint));

        final int seq = ++endpointRouteSeq;
        OsrmRouteHelper.fetchRoute(restaurantLat, restaurantLng, customerLat, customerLng, result -> {
            if (seq != endpointRouteSeq || routeLine == null) {
                return;
            }
            routeLine.setPoints(result.getPoints());
            mapView.invalidate();
        });

        if (!hasZoomedInitial) {
            hasZoomedInitial = true;
            fitBounds(restPoint, custPoint, null);
        }
        mapView.invalidate();
    }

    public void updateDriverNavigationRoute(
            double driverLat,
            double driverLng,
            double destLat,
            double destLng,
            @Nullable OsrmRouteHelper.RouteCallback callback) {
        if (LocationPickerHelper.isEmulatorDefaultUsaLocation(driverLat, driverLng)) {
            return;
        }
        if (navLine == null) {
            navLine = new Polyline();
            navLine.getOutlinePaint().setColor(Color.parseColor("#1976D2"));
            navLine.getOutlinePaint().setStrokeWidth(8f);
            mapView.getOverlays().add(Math.min(1, mapView.getOverlays().size()), navLine);
        }
        final int seq = ++navRouteSeq;
        OsrmRouteHelper.fetchRoute(driverLat, driverLng, destLat, destLng, result -> {
            if (seq != navRouteSeq || navLine == null) {
                return;
            }
            navLine.setPoints(result.getPoints());
            mapView.invalidate();
            if (callback != null) {
                callback.onRouteReady(result);
            }
        });
    }

    public void updateDriverLocation(@Nullable Double driverLat, @Nullable Double driverLng, boolean centerOnDriver) {
        if (driverLat == null || driverLng == null) {
            return;
        }
        if (LocationPickerHelper.isEmulatorDefaultUsaLocation(driverLat, driverLng)) {
            return;
        }
        GeoPoint driverPoint = new GeoPoint(driverLat, driverLng);
        if (driverMarker == null) {
            driverMarker = new Marker(mapView);
            driverMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            driverMarker.setIcon(ContextCompat.getDrawable(context, R.drawable.ic_marker_driver));
            driverMarker.setTitle("Tài xế");
            mapView.getOverlays().add(driverMarker);
        }
        driverMarker.setPosition(driverPoint);
        if (centerOnDriver) {
            if (restaurantMarker != null && customerMarker != null) {
                fitBounds(restaurantMarker.getPosition(), customerMarker.getPosition(), driverPoint);
            } else {
                mapView.getController().animateTo(driverPoint);
            }
        }
        mapView.invalidate();
    }

    private void fitBounds(GeoPoint p1, GeoPoint p2, @Nullable GeoPoint p3) {
        List<GeoPoint> points = new ArrayList<>();
        points.add(p1);
        points.add(p2);
        if (p3 != null) {
            points.add(p3);
        }
        double minLat = Double.MAX_VALUE;
        double maxLat = -Double.MAX_VALUE;
        double minLng = Double.MAX_VALUE;
        double maxLng = -Double.MAX_VALUE;
        for (GeoPoint p : points) {
            minLat = Math.min(minLat, p.getLatitude());
            maxLat = Math.max(maxLat, p.getLatitude());
            minLng = Math.min(minLng, p.getLongitude());
            maxLng = Math.max(maxLng, p.getLongitude());
        }
        if (Math.abs(maxLat - minLat) < 0.0005 && Math.abs(maxLng - minLng) < 0.0005) {
            mapView.getController().setCenter(p1);
            mapView.getController().setZoom(16.0);
        } else {
            BoundingBox box = new BoundingBox(maxLat + 0.003, maxLng + 0.003, minLat - 0.003, minLng - 0.003);
            if (mapView.getWidth() > 0 && mapView.getHeight() > 0) {
                mapView.post(() -> mapView.zoomToBoundingBox(box, true, 60));
            } else {
                mapView.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
                    @Override
                    public void onGlobalLayout() {
                        if (mapView.getWidth() > 0 && mapView.getHeight() > 0) {
                            mapView.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                            mapView.zoomToBoundingBox(box, true, 60);
                        }
                    }
                });
            }
        }
    }
}
