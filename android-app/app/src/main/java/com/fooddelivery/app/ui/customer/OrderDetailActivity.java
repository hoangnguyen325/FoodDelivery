package com.fooddelivery.app.ui.customer;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.fooddelivery.app.R;
import com.fooddelivery.app.data.api.ApiClient;
import com.fooddelivery.app.data.model.LocationDto;
import com.fooddelivery.app.data.model.OrderDto;
import com.fooddelivery.app.data.model.OrderEventDto;
import com.fooddelivery.app.data.model.ReviewDto;
import com.fooddelivery.app.data.model.ReviewRequest;
import com.fooddelivery.app.data.realtime.WebSocketManager;
import com.fooddelivery.app.utils.CurrencyUtils;
import com.fooddelivery.app.utils.LocationPickerHelper;
import com.fooddelivery.app.utils.OrderStatusUtils;
import com.fooddelivery.app.utils.OsmMapHelper;
import com.fooddelivery.app.utils.OsrmRouteHelper;
import com.fooddelivery.app.utils.RoleNavigationHelper;
import com.google.android.material.appbar.MaterialToolbar;

import org.osmdroid.views.MapView;

import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class OrderDetailActivity extends AppCompatActivity implements WebSocketManager.RealtimeListener {

    private long orderId;
    private TextView tvHeader, tvStatus, tvDriverInfo, tvLiveTrackingStatus, tvItemsSummary, tvMoneySummary;
    private LinearLayout layoutReviewBox;
    private RatingBar ratingBar;
    private EditText etReviewComment;
    private MapView mapView;
    private OsmMapHelper mapHelper;
    private MaterialToolbar toolbar;
    private boolean hasCenteredOnDriver = false;
    private String currentOrderStatus;
    private OrderDto currentOrder;
    private Double lastRoutedDriverLat;
    private Double lastRoutedDriverLng;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        OsmMapHelper.initOsmConfig(this);
        setContentView(R.layout.activity_order_detail);

        toolbar = findViewById(R.id.toolbar);
        RoleNavigationHelper.setupBackToolbar(this, toolbar, "Chi tiết đơn hàng");
        RoleNavigationHelper.attachCustomerCartToolbarAction(this, toolbar);
        RoleNavigationHelper.attachCustomerBottomNav(this, findViewById(R.id.bottomNav), R.id.nav_orders);

        orderId = getIntent().getLongExtra("orderId", -1L);

        tvHeader = findViewById(R.id.tvOrderHeader);
        tvStatus = findViewById(R.id.tvOrderDetailStatus);
        tvDriverInfo = findViewById(R.id.tvOrderDriverInfo);
        tvLiveTrackingStatus = findViewById(R.id.tvLiveTrackingStatus);
        tvItemsSummary = findViewById(R.id.tvOrderItemsSummary);
        tvMoneySummary = findViewById(R.id.tvOrderMoneySummary);
        layoutReviewBox = findViewById(R.id.layoutReviewBox);
        ratingBar = findViewById(R.id.ratingBar);
        etReviewComment = findViewById(R.id.etReviewComment);

        mapView = findViewById(R.id.mapOrderTracking);
        mapHelper = new OsmMapHelper(this, mapView);

        Button btnRefresh = findViewById(R.id.btnRefreshOrder);
        Button btnSubmitReview = findViewById(R.id.btnSubmitReview);

        btnRefresh.setOnClickListener(v -> loadOrderDetail());
        btnSubmitReview.setOnClickListener(v -> submitReview());
    }

    @Override
    protected void onStart() {
        super.onStart();
        WebSocketManager.getInstance().addListener(this, this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mapView != null) {
            mapView.onResume();
        }
        RoleNavigationHelper.refreshCustomerCartBadge(toolbar);
        loadOrderDetail();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (mapView != null) {
            mapView.onPause();
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        WebSocketManager.getInstance().removeListener(this);
    }

    private void loadOrderDetail() {
        ApiClient.getService(this).getCustomerOrderDetail(orderId).enqueue(new Callback<OrderDto>() {
            @Override
            public void onResponse(Call<OrderDto> call, Response<OrderDto> response) {
                if (response.isSuccessful() && response.body() != null) {
                    bindOrder(response.body());
                }
            }

            @Override
            public void onFailure(Call<OrderDto> call, Throwable t) {
                Toast.makeText(OrderDetailActivity.this, "Lỗi tải chi tiết đơn", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadLatestDriverLocation() {
        ApiClient.getService(this).getDriverLocation(orderId).enqueue(new Callback<LocationDto>() {
            @Override
            public void onResponse(Call<LocationDto> call, Response<LocationDto> response) {
                if (response.isSuccessful() && response.body() != null) {
                    applyDriverLocation(response.body());
                }
            }

            @Override
            public void onFailure(Call<LocationDto> call, Throwable t) {
                // Fallback only; realtime updates arrive via WebSocket
            }
        });
    }

    private void bindOrder(OrderDto order) {
        currentOrder = order;
        String status = order.getStatus();
        currentOrderStatus = status;
        tvHeader.setText("Đơn hàng #" + order.getId() + " - " + order.getRestaurantName());
        tvStatus.setText("Trạng thái: " + OrderStatusUtils.formatStatus(status));
        tvStatus.setTextColor(OrderStatusUtils.getStatusColor(this, status));

        if (order.getDriverName() != null) {
            tvDriverInfo.setText("Tài xế: " + order.getDriverName()
                    + (order.getDriverPhone() != null ? " (" + order.getDriverPhone() + ")" : ""));
        } else {
            tvDriverInfo.setText("Tài xế: Chưa có tài xế nhận đơn");
        }

        mapHelper.updateEndpoints(
                order.getRestaurantLat(),
                order.getRestaurantLng(),
                order.getRestaurantName(),
                order.getDeliveryLat(),
                order.getDeliveryLng(),
                order.getDeliveryAddress()
        );

        tvItemsSummary.setText(OrderStatusUtils.formatItemsSummary(order));
        tvMoneySummary.setText("Tiền món: " + CurrencyUtils.formatVnd(order.getFoodTotal())
                + "\nPhí giao hàng: " + CurrencyUtils.formatVnd(order.getDeliveryFee())
                + "\nTổng thanh toán: " + CurrencyUtils.formatVnd(order.getTotalAmount()));

        layoutReviewBox.setVisibility("COMPLETED".equals(status) ? View.VISIBLE : View.GONE);

        if ("READY_FOR_PICKUP".equals(status) || "PICKED_UP".equals(status) || "DELIVERING".equals(status)) {
            loadLatestDriverLocation();
        }
    }

    private void applyDriverLocation(LocationDto location) {
        if (location == null || location.getLat() == null || location.getLng() == null) {
            return;
        }
        if (LocationPickerHelper.isEmulatorDefaultUsaLocation(location.getLat(), location.getLng())) {
            return;
        }
        boolean centerNow = !hasCenteredOnDriver;
        hasCenteredOnDriver = true;
        mapHelper.updateDriverLocation(location.getLat(), location.getLng(), centerNow);
        tvLiveTrackingStatus.setText(String.format(
                Locale.US,
                "Vị trí tài xế realtime: %.5f, %.5f",
                location.getLat(),
                location.getLng()
        ));
        if (currentOrder != null && (lastRoutedDriverLat == null
                || Math.abs(location.getLat() - lastRoutedDriverLat) >= 0.0002
                || Math.abs(location.getLng() - lastRoutedDriverLng) >= 0.0002)) {
            lastRoutedDriverLat = location.getLat();
            lastRoutedDriverLng = location.getLng();
            boolean toRestaurant = "READY_FOR_PICKUP".equals(currentOrderStatus);
            double destLat = toRestaurant ? currentOrder.getRestaurantLat() : currentOrder.getDeliveryLat();
            double destLng = toRestaurant ? currentOrder.getRestaurantLng() : currentOrder.getDeliveryLng();
            String destLabel = toRestaurant ? "tới quán" : "tới bạn";
            mapHelper.updateDriverNavigationRoute(location.getLat(), location.getLng(), destLat, destLng, result ->
                    tvLiveTrackingStatus.setText(String.format(
                            Locale.US,
                            "Tài xế còn cách %s %s (~%s) • %.5f, %.5f",
                            destLabel,
                            OsrmRouteHelper.formatDistance(result.getDistanceMeters()),
                            OsrmRouteHelper.formatDuration(result.getDurationSeconds()),
                            location.getLat(),
                            location.getLng()
                    ))
            );
        }
    }

    @Override
    public void onOrderEvent(OrderEventDto event) {
        if (event != null && event.getOrderId() != null && event.getOrderId() == orderId) {
            if (event.getMessage() != null && !event.getMessage().isEmpty()) {
                Toast.makeText(this, event.getMessage(), Toast.LENGTH_SHORT).show();
            }
            loadOrderDetail();
        }
    }

    @Override
    public void onDriverLocation(LocationDto location) {
        if (location != null && location.getOrderId() != null && location.getOrderId() == orderId) {
            applyDriverLocation(location);
        }
    }

    @Override
    public void onConnectionChanged(boolean connected) {
        if (connected && ("READY_FOR_PICKUP".equals(currentOrderStatus)
                || "PICKED_UP".equals(currentOrderStatus)
                || "DELIVERING".equals(currentOrderStatus))) {
            loadLatestDriverLocation();
        }
    }

    private void submitReview() {
        int rating = Math.max(1, (int) ratingBar.getRating());
        String comment = etReviewComment.getText().toString().trim();

        ApiClient.getService(this).createReview(orderId, new ReviewRequest(rating, comment))
                .enqueue(new Callback<ReviewDto>() {
                    @Override
                    public void onResponse(Call<ReviewDto> call, Response<ReviewDto> response) {
                        if (response.isSuccessful()) {
                            Toast.makeText(OrderDetailActivity.this, "Cảm ơn bạn đã đánh giá!", Toast.LENGTH_SHORT).show();
                            layoutReviewBox.setVisibility(View.GONE);
                        } else {
                            Toast.makeText(OrderDetailActivity.this, "Đơn hàng đã được đánh giá hoặc chưa hoàn tất", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<ReviewDto> call, Throwable t) {
                        Toast.makeText(OrderDetailActivity.this, "Lỗi gửi đánh giá", Toast.LENGTH_SHORT).show();
                    }
                });
    }
}
