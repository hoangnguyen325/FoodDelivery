package com.fooddelivery.app.ui.driver;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.fooddelivery.app.R;
import com.fooddelivery.app.data.api.ApiClient;
import com.fooddelivery.app.data.model.OrderDto;
import com.fooddelivery.app.data.model.OrderEventDto;
import com.fooddelivery.app.data.model.UpdateOrderStatusRequest;
import com.fooddelivery.app.data.realtime.WebSocketManager;
import com.fooddelivery.app.service.LocationTrackingService;
import com.fooddelivery.app.utils.ApiErrorUtils;
import com.fooddelivery.app.utils.CurrencyUtils;
import com.fooddelivery.app.utils.LocationPickerHelper;
import com.fooddelivery.app.utils.OrderStatusUtils;
import com.fooddelivery.app.utils.OsmMapHelper;
import com.fooddelivery.app.utils.RoleNavigationHelper;

import org.osmdroid.views.MapView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class DriverOrderDetailActivity extends AppCompatActivity
        implements WebSocketManager.RealtimeListener, LocationTrackingService.LocalLocationObserver {

    private long orderId;
    private OrderDto currentOrder;

    private TextView tvHeader, tvStatus, tvTrackingStatus, tvRestaurant, tvCustomer, tvItems, tvMoney;
    private Button btnStepAction, btnToggleGps, btnPickDriverLocation;
    private MapView mapView;
    private OsmMapHelper mapHelper;
    private Double lastDisplayedDriverLat;
    private Double lastDisplayedDriverLng;

    private final ActivityResultLauncher<String[]> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                boolean fineGranted = Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_FINE_LOCATION));
                boolean coarseGranted = Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_COARSE_LOCATION));
                if (fineGranted || coarseGranted) {
                    startTrackingService();
                } else {
                    Toast.makeText(this, "Cần quyền vị trí để chia sẻ GPS cho khách hàng", Toast.LENGTH_LONG).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        OsmMapHelper.initOsmConfig(this);
        setContentView(R.layout.activity_driver_order_detail);

        RoleNavigationHelper.setupBackToolbar(this, findViewById(R.id.toolbar), "Chi tiết giao hàng");
        RoleNavigationHelper.attachDriverBottomNav(this, findViewById(R.id.bottomNavDriver), R.id.nav_driver_active);

        orderId = getIntent().getLongExtra("orderId", -1L);
        if (orderId <= 0) {
            Toast.makeText(this, "Không tìm thấy mã đơn hàng", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        tvHeader = findViewById(R.id.tvDriverDetailHeader);
        tvStatus = findViewById(R.id.tvDriverDetailStatus);
        tvTrackingStatus = findViewById(R.id.tvDriverTrackingStatus);
        tvRestaurant = findViewById(R.id.tvDriverDetailRestaurant);
        tvCustomer = findViewById(R.id.tvDriverDetailCustomer);
        tvItems = findViewById(R.id.tvDriverDetailItems);
        tvMoney = findViewById(R.id.tvDriverDetailMoney);
        btnStepAction = findViewById(R.id.btnDriverStepAction);
        btnToggleGps = findViewById(R.id.btnToggleGpsTracking);
        btnPickDriverLocation = findViewById(R.id.btnPickDriverLocation);
        Button btnRefresh = findViewById(R.id.btnRefreshDriverDetail);

        mapView = findViewById(R.id.mapDriverTracking);
        mapHelper = new OsmMapHelper(this, mapView);

        btnRefresh.setOnClickListener(v -> loadOrderDetail());
        btnToggleGps.setOnClickListener(v -> {
            if (LocationTrackingService.isTrackingOrder(orderId)) {
                LocationTrackingService.stopTracking(this);
                updateGpsUiState(false);
            } else {
                LocationTrackingService.clearManualOverride();
                ensurePermissionsAndStartTracking();
            }
        });
        btnPickDriverLocation.setOnClickListener(v -> openDriverMapPicker());

        btnStepAction.setOnClickListener(v -> {
            if (currentOrder == null) return;
            String nextStatus = DriverOrderAdapter.getNextDriverStatus(currentOrder.getStatus());
            if (nextStatus != null) {
                updateStatus(nextStatus);
            }
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        WebSocketManager.getInstance().addListener(this, this);
        LocationTrackingService.setLocationObserver(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mapView != null) {
            mapView.onResume();
        }
        loadOrderDetail();
        updateGpsUiState(LocationTrackingService.isTrackingOrder(orderId));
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
        LocationTrackingService.setLocationObserver(null);
    }

    private void loadOrderDetail() {
        ApiClient.getService(this).getDriverOrderDetail(orderId).enqueue(new Callback<OrderDto>() {
            @Override
            public void onResponse(Call<OrderDto> call, Response<OrderDto> response) {
                if (response.isSuccessful() && response.body() != null) {
                    bindOrder(response.body());
                } else {
                    Toast.makeText(DriverOrderDetailActivity.this,
                            ApiErrorUtils.extractMessage(response, "Không tải được chi tiết đơn"),
                            Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<OrderDto> call, Throwable t) {
                Toast.makeText(DriverOrderDetailActivity.this, "Lỗi kết nối máy chủ", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void bindOrder(OrderDto order) {
        currentOrder = order;
        String status = order.getStatus();

        tvHeader.setText("Đơn giao #" + order.getId());
        tvStatus.setText("Trạng thái: " + OrderStatusUtils.formatStatus(status));
        tvStatus.setTextColor(OrderStatusUtils.getStatusColor(this, status));

        mapHelper.updateEndpoints(
                order.getRestaurantLat(),
                order.getRestaurantLng(),
                order.getRestaurantName(),
                order.getDeliveryLat(),
                order.getDeliveryLng(),
                order.getDeliveryAddress()
        );

        tvRestaurant.setText(order.getRestaurantName()
                + "\nĐịa chỉ: " + order.getRestaurantAddress()
                + "\nTọa độ: " + order.getRestaurantLat() + ", " + order.getRestaurantLng());

        String customerPhone = order.getCustomerPhone() != null ? order.getCustomerPhone() : "Chưa có SĐT";
        tvCustomer.setText(order.getCustomerName() + " (" + customerPhone + ")"
                + "\nĐịa chỉ: " + order.getDeliveryAddress()
                + "\nTọa độ: " + order.getDeliveryLat() + ", " + order.getDeliveryLng());

        tvItems.setText(OrderStatusUtils.formatItemsSummary(order));

        tvMoney.setText("Tiền món: " + CurrencyUtils.formatVnd(order.getFoodTotal())
                + "\nPhí giao hàng: " + CurrencyUtils.formatVnd(order.getDeliveryFee())
                + "\nTổng thu khách: " + CurrencyUtils.formatVnd(order.getTotalAmount())
                + "\nPhương thức: " + OrderStatusUtils.formatPaymentMethod(order.getPaymentMethod()));

        String actionLabel = DriverOrderAdapter.getNextDriverActionLabel(status);
        if (actionLabel != null) {
            btnStepAction.setVisibility(View.VISIBLE);
            btnStepAction.setText(actionLabel);
            btnToggleGps.setVisibility(View.VISIBLE);
            btnPickDriverLocation.setVisibility(View.VISIBLE);
        } else {
            btnStepAction.setVisibility(View.GONE);
            btnToggleGps.setVisibility(View.GONE);
            btnPickDriverLocation.setVisibility(View.GONE);
            if (LocationTrackingService.isTrackingOrder(orderId)) {
                LocationTrackingService.stopTracking(this);
            }
        }
        double[] manualCoords = LocationTrackingService.getManualCoords(orderId);
        if (manualCoords != null) {
            lastDisplayedDriverLat = manualCoords[0];
            lastDisplayedDriverLng = manualCoords[1];
            mapHelper.updateDriverLocation(manualCoords[0], manualCoords[1], false);
        }
        updateGpsUiState(LocationTrackingService.isTrackingOrder(orderId));
    }

    private void openDriverMapPicker() {
        double initLat = lastDisplayedDriverLat != null
                ? lastDisplayedDriverLat
                : (currentOrder != null ? currentOrder.getRestaurantLat() : OsmMapHelper.HANOI_CENTER_LAT);
        double initLng = lastDisplayedDriverLng != null
                ? lastDisplayedDriverLng
                : (currentOrder != null ? currentOrder.getRestaurantLng() : OsmMapHelper.HANOI_CENTER_LNG);

        LocationPickerHelper.showMapPickerDialog(
                this,
                "Chọn vị trí tài xế trên bản đồ",
                initLat,
                initLng,
                R.drawable.ic_marker_driver,
                "Tài xế",
                (lat, lng, address) -> {
                    lastDisplayedDriverLat = lat;
                    lastDisplayedDriverLng = lng;
                    LocationTrackingService.setManualDriverLocation(this, orderId, lat, lng);
                    mapHelper.updateDriverLocation(lat, lng, true);
                    tvTrackingStatus.setText(String.format(
                            Locale.US,
                            "Vị trí tài xế (đã ghim): %.5f, %.5f",
                            lat,
                            lng
                    ));
                    Toast.makeText(this, "Đã cập nhật & gửi vị trí tài xế cho khách hàng", Toast.LENGTH_SHORT).show();
                }
        );
    }

    private void updateStatus(String nextStatus) {
        ApiClient.getService(this)
                .updateDriverOrderStatus(orderId, new UpdateOrderStatusRequest(nextStatus))
                .enqueue(new Callback<OrderDto>() {
                    @Override
                    public void onResponse(Call<OrderDto> call, Response<OrderDto> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            Toast.makeText(DriverOrderDetailActivity.this,
                                    "Đã cập nhật: " + OrderStatusUtils.formatStatus(nextStatus),
                                    Toast.LENGTH_SHORT).show();
                            bindOrder(response.body());
                            if ("PICKED_UP".equals(nextStatus) || "DELIVERING".equals(nextStatus)) {
                                ensurePermissionsAndStartTracking();
                            } else if ("COMPLETED".equals(nextStatus)) {
                                LocationTrackingService.stopTracking(DriverOrderDetailActivity.this);
                                updateGpsUiState(false);
                            }
                        } else {
                            Toast.makeText(DriverOrderDetailActivity.this,
                                    ApiErrorUtils.extractMessage(response, "Cập nhật thất bại"),
                                    Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<OrderDto> call, Throwable t) {
                        Toast.makeText(DriverOrderDetailActivity.this, "Lỗi kết nối máy chủ", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void ensurePermissionsAndStartTracking() {
        List<String> missing = new ArrayList<>();
        boolean hasFine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        if (!hasFine) {
            missing.add(Manifest.permission.ACCESS_FINE_LOCATION);
            missing.add(Manifest.permission.ACCESS_COARSE_LOCATION);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            boolean hasNotif = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    == PackageManager.PERMISSION_GRANTED;
            if (!hasNotif) {
                missing.add(Manifest.permission.POST_NOTIFICATIONS);
            }
        }
        if (missing.isEmpty()) {
            startTrackingService();
        } else {
            permissionLauncher.launch(missing.toArray(new String[0]));
        }
    }

    private void startTrackingService() {
        LocationTrackingService.startTracking(this, orderId);
        updateGpsUiState(true);
    }

    private void updateGpsUiState(boolean tracking) {
        if (tracking) {
            btnToggleGps.setText("Dừng chia sẻ vị trí GPS");
            tvTrackingStatus.setText("GPS: Đang gửi vị trí realtime mỗi 3 giây...");
        } else {
            btnToggleGps.setText("Bật chia sẻ vị trí GPS");
            if (currentOrder != null && ("COMPLETED".equals(currentOrder.getStatus())
                    || "CANCELLED".equals(currentOrder.getStatus()))) {
                tvTrackingStatus.setText("Đơn hàng đã kết thúc");
            } else {
                tvTrackingStatus.setText("GPS: Chưa bật chia sẻ vị trí");
            }
        }
    }

    @Override
    public void onDriverGpsUpdated(long updatedOrderId, double lat, double lng) {
        if (updatedOrderId == orderId) {
            runOnUiThread(() -> {
                boolean isFirstFix = (lastDisplayedDriverLat == null);
                lastDisplayedDriverLat = lat;
                lastDisplayedDriverLng = lng;
                mapHelper.updateDriverLocation(lat, lng, isFirstFix);
                String prefix = LocationTrackingService.hasManualOverride(orderId)
                        ? "Vị trí tài xế (đã ghim): "
                        : "GPS đang phát: ";
                tvTrackingStatus.setText(String.format(
                        Locale.US,
                        "%s%.5f, %.5f",
                        prefix,
                        lat,
                        lng
                ));
            });
        }
    }

    @Override
    public void onOrderEvent(OrderEventDto event) {
        if (event != null && event.getOrderId() != null && event.getOrderId() == orderId) {
            loadOrderDetail();
        }
    }
}
