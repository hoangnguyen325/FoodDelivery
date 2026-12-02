package com.fooddelivery.app.utils;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Color;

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
    private boolean hasZoomedInitial = false;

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

        if (!hasZoomedInitial) {
            hasZoomedInitial = true;
            fitBounds(restPoint, custPoint, null);
        }
        mapView.invalidate();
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
            mapView.post(() -> mapView.zoomToBoundingBox(box, true, 60));
        }
    }
}
