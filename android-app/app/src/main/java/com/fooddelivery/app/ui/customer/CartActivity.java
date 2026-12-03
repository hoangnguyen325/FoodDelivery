package com.fooddelivery.app.ui.customer;

import android.Manifest;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.fooddelivery.app.R;
import com.fooddelivery.app.data.api.ApiClient;
import com.fooddelivery.app.data.local.CartManager;
import com.fooddelivery.app.data.local.TokenManager;
import com.fooddelivery.app.data.model.CreateOrderRequest;
import com.fooddelivery.app.data.model.OrderDto;
import com.fooddelivery.app.data.model.UserProfileDto;
import com.fooddelivery.app.data.realtime.WebSocketManager;
import com.fooddelivery.app.utils.ApiErrorUtils;
import com.fooddelivery.app.utils.CurrencyUtils;
import com.fooddelivery.app.utils.LocationPickerHelper;
import com.fooddelivery.app.utils.RoleNavigationHelper;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CartActivity extends AppCompatActivity {

    private CartAdapter adapter;
    private LinearLayout layoutEmptyCart, layoutCartContent;
    private TextView tvCartRestaurant, tvCartTotal, tvDeliveryCoords;
    private EditText etDeliveryAddress;
    private RadioGroup rgPayment;
    private Button btnPlaceOrder, btnGetGps;

    private double deliveryLat = 21.028511;
    private double deliveryLng = 105.854164;

    private final ActivityResultLauncher<String[]> locationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                boolean fine = Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_FINE_LOCATION));
                boolean coarse = Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_COARSE_LOCATION));
                if (fine || coarse) {
                    fetchCurrentCustomerGps();
                } else {
                    Toast.makeText(this, "Cần cấp quyền vị trí để lấy GPS giao hàng", Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cart);

        RoleNavigationHelper.setupBackToolbar(this, findViewById(R.id.toolbar), "Giỏ hàng");
        RoleNavigationHelper.attachCustomerBottomNav(this, findViewById(R.id.bottomNav), R.id.nav_home);
        WebSocketManager.getInstance().ensureConnected(this);

        layoutEmptyCart = findViewById(R.id.layoutEmptyCart);
        layoutCartContent = findViewById(R.id.layoutCartContent);
        tvCartRestaurant = findViewById(R.id.tvCartRestaurant);
        tvCartTotal = findViewById(R.id.tvCartTotal);
        tvDeliveryCoords = findViewById(R.id.tvDeliveryCoords);
        etDeliveryAddress = findViewById(R.id.etDeliveryAddress);
        rgPayment = findViewById(R.id.rgPayment);
        btnPlaceOrder = findViewById(R.id.btnPlaceOrder);
        btnGetGps = findViewById(R.id.btnCustomerGetGps);
        Button btnPickMap = findViewById(R.id.btnCustomerPickMap);
        Button btnClearCart = findViewById(R.id.btnClearCart);
        Button btnExplore = findViewById(R.id.btnExploreRestaurants);
        RecyclerView rvCart = findViewById(R.id.rvCartItems);

        adapter = new CartAdapter((menuItemId, delta) -> {
            CartManager.getInstance().updateQuantity(menuItemId, delta);
            refreshCart();
        });

        rvCart.setLayoutManager(new LinearLayoutManager(this));
        rvCart.setAdapter(adapter);

        btnClearCart.setOnClickListener(v -> {
            CartManager.getInstance().clear();
            refreshCart();
        });

        btnExplore.setOnClickListener(v -> {
            Intent intent = new Intent(this, CustomerMainActivity.class);
            intent.putExtra(RoleNavigationHelper.EXTRA_SELECTED_TAB, R.id.nav_home);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
        });

        btnGetGps.setOnClickListener(v -> {
            if (LocationPickerHelper.hasLocationPermission(this)) {
                fetchCurrentCustomerGps();
            } else {
                locationPermissionLauncher.launch(LocationPickerHelper.locationPermissions());
            }
        });
        btnPickMap.setOnClickListener(v -> LocationPickerHelper.showMapPickerDialog(
                this,
                "Chọn vị trí giao hàng",
                deliveryLat,
                deliveryLng,
                false,
                this::applyCustomerLocation
        ));

        btnPlaceOrder.setOnClickListener(v -> placeOrdersForAllRestaurants());
        refreshCart();

        prefillSavedDeliveryProfile();
    }

    private void prefillSavedDeliveryProfile() {
        TokenManager tokenManager = new TokenManager(this);
        String savedAddr = tokenManager.getAddress();
        Double savedLat = tokenManager.getSavedLat();
        Double savedLng = tokenManager.getSavedLng();

        if (!savedAddr.isEmpty()) {
            etDeliveryAddress.setText(savedAddr);
        }
        if (savedLat != null && savedLng != null) {
            deliveryLat = savedLat;
            deliveryLng = savedLng;
            tvDeliveryCoords.setText("GPS giao hàng (từ Tài khoản): " + LocationPickerHelper.formatCoords(savedLat, savedLng));
            return;
        }

        // Sync profile from server in case default delivery address was saved on another session
        ApiClient.getService(this).getMyProfile().enqueue(new Callback<UserProfileDto>() {
            @Override
            public void onResponse(Call<UserProfileDto> call, Response<UserProfileDto> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    if (LocationPickerHelper.hasLocationPermission(CartActivity.this)) {
                        LocationPickerHelper.fetchCurrentGps(CartActivity.this, CartActivity.this::applyCustomerLocation, null);
                    }
                    return;
                }
                UserProfileDto dto = response.body();
                tokenManager.saveProfileDetails(dto.getFullName(), dto.getPhone(), dto.getAddress(), dto.getLatitude(), dto.getLongitude());
                if (dto.getAddress() != null && !dto.getAddress().isEmpty()
                        && etDeliveryAddress.getText().toString().trim().isEmpty()) {
                    etDeliveryAddress.setText(dto.getAddress());
                }
                if (dto.getLatitude() != null && dto.getLongitude() != null) {
                    deliveryLat = dto.getLatitude();
                    deliveryLng = dto.getLongitude();
                    tvDeliveryCoords.setText("GPS giao hàng (từ Tài khoản): "
                            + LocationPickerHelper.formatCoords(deliveryLat, deliveryLng));
                } else if (LocationPickerHelper.hasLocationPermission(CartActivity.this)) {
                    LocationPickerHelper.fetchCurrentGps(CartActivity.this, CartActivity.this::applyCustomerLocation, null);
                }
            }

            @Override
            public void onFailure(Call<UserProfileDto> call, Throwable t) {
                if (LocationPickerHelper.hasLocationPermission(CartActivity.this)) {
                    LocationPickerHelper.fetchCurrentGps(CartActivity.this, CartActivity.this::applyCustomerLocation, null);
                }
            }
        });
    }

    private void refreshCart() {
        CartManager cart = CartManager.getInstance();
        if (cart.isEmpty()) {
            layoutEmptyCart.setVisibility(View.VISIBLE);
            layoutCartContent.setVisibility(View.GONE);
            return;
        }

        layoutEmptyCart.setVisibility(View.GONE);
        layoutCartContent.setVisibility(View.VISIBLE);

        int restCount = cart.getRestaurantCount();
        int itemCount = cart.getTotalCount();
        adapter.setItems(cart.getItems());

        tvCartRestaurant.setText("Giỏ hàng (" + restCount + " quán • " + itemCount + " món)");
        if (restCount > 1) {
            tvCartTotal.setText("Tạm tính món: " + CurrencyUtils.formatVnd(cart.getFoodTotal())
                    + " (tách " + restCount + " đơn theo từng quán)");
            btnPlaceOrder.setText("Đặt hàng tất cả (" + restCount + " quán)");
        } else {
            tvCartTotal.setText("Tạm tính món: " + CurrencyUtils.formatVnd(cart.getFoodTotal()));
            btnPlaceOrder.setText("Đặt hàng ngay");
        }
    }

    private void fetchCurrentCustomerGps() {
        btnGetGps.setEnabled(false);
        btnGetGps.setText("Đang lấy GPS...");
        LocationPickerHelper.fetchCurrentGps(
                this,
                (lat, lng, address) -> {
                    btnGetGps.setEnabled(true);
                    btnGetGps.setText("Lấy GPS hiện tại");
                    applyCustomerLocation(lat, lng, address);
                    Toast.makeText(this, "Đã cập nhật vị trí GPS giao hàng", Toast.LENGTH_SHORT).show();
                },
                error -> {
                    btnGetGps.setEnabled(true);
                    btnGetGps.setText("Lấy GPS hiện tại");
                    Toast.makeText(this, error, Toast.LENGTH_LONG).show();
                }
        );
    }

    private void applyCustomerLocation(double lat, double lng, String address) {
        deliveryLat = lat;
        deliveryLng = lng;
        tvDeliveryCoords.setText("GPS giao hàng: " + LocationPickerHelper.formatCoords(lat, lng));
        if (address != null && !address.isEmpty() && etDeliveryAddress.getText().toString().trim().isEmpty()) {
            etDeliveryAddress.setText(address);
        }
    }

    private void placeOrdersForAllRestaurants() {
        CartManager cart = CartManager.getInstance();
        if (cart.isEmpty()) {
            return;
        }
        String address = etDeliveryAddress.getText().toString().trim();
        if (address.isEmpty()) {
            Toast.makeText(this, "Vui lòng nhập địa chỉ giao hàng", Toast.LENGTH_SHORT).show();
            return;
        }

        String paymentMethod = rgPayment.getCheckedRadioButtonId() == R.id.rbMockOnline ? "MOCK_ONLINE" : "CASH";
        Map<Long, List<CartManager.CartItem>> grouped = cart.getItemsGroupedByRestaurant();
        Deque<Map.Entry<Long, List<CartManager.CartItem>>> queue = new ArrayDeque<>(grouped.entrySet());

        btnPlaceOrder.setEnabled(false);
        submitNextRestaurantOrder(queue, address, paymentMethod, new ArrayList<>(), new ArrayList<>());
    }

    private void submitNextRestaurantOrder(
            Deque<Map.Entry<Long, List<CartManager.CartItem>>> queue,
            String address,
            String paymentMethod,
            List<Long> createdOrderIds,
            List<String> failedRestaurants) {
        if (queue.isEmpty()) {
            btnPlaceOrder.setEnabled(true);
            onAllOrdersProcessed(createdOrderIds, failedRestaurants);
            return;
        }

        Map.Entry<Long, List<CartManager.CartItem>> entry = queue.pollFirst();
        long restaurantId = entry.getKey();
        List<CartManager.CartItem> groupItems = entry.getValue();
        String restaurantName = groupItems.isEmpty() ? ("#" + restaurantId) : groupItems.get(0).getRestaurantName();

        List<CreateOrderRequest.OrderItemInput> itemInputs = new ArrayList<>();
        for (CartManager.CartItem item : groupItems) {
            itemInputs.add(new CreateOrderRequest.OrderItemInput(item.getMenuItem().getId(), item.getQuantity()));
        }

        CreateOrderRequest request = new CreateOrderRequest(
                restaurantId,
                itemInputs,
                address,
                deliveryLat,
                deliveryLng,
                paymentMethod
        );

        ApiClient.getService(this).createOrder(request).enqueue(new Callback<OrderDto>() {
            @Override
            public void onResponse(Call<OrderDto> call, Response<OrderDto> response) {
                if (response.isSuccessful() && response.body() != null) {
                    CartManager.getInstance().removeRestaurantItems(restaurantId);
                    createdOrderIds.add(response.body().getId());
                } else {
                    String msg = ApiErrorUtils.extractMessage(response, "Không thể đặt");
                    failedRestaurants.add(restaurantName + " (" + msg + ")");
                }
                submitNextRestaurantOrder(queue, address, paymentMethod, createdOrderIds, failedRestaurants);
            }

            @Override
            public void onFailure(Call<OrderDto> call, Throwable t) {
                failedRestaurants.add(restaurantName + " (lỗi kết nối)");
                submitNextRestaurantOrder(queue, address, paymentMethod, createdOrderIds, failedRestaurants);
            }
        });
    }

    private void onAllOrdersProcessed(List<Long> createdOrderIds, List<String> failedRestaurants) {
        if (failedRestaurants.isEmpty() && !createdOrderIds.isEmpty()) {
            if (createdOrderIds.size() == 1) {
                Toast.makeText(this, "Đặt hàng thành công!", Toast.LENGTH_SHORT).show();
                Intent intent = new Intent(this, OrderDetailActivity.class);
                intent.putExtra("orderId", createdOrderIds.get(0));
                startActivity(intent);
                finish();
            } else {
                Toast.makeText(
                        this,
                        "Đặt thành công " + createdOrderIds.size() + " đơn hàng từ " + createdOrderIds.size() + " quán!",
                        Toast.LENGTH_LONG
                ).show();
                Intent intent = new Intent(this, CustomerMainActivity.class);
                intent.putExtra(RoleNavigationHelper.EXTRA_SELECTED_TAB, R.id.nav_orders);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(intent);
                finish();
            }
            return;
        }

        refreshCart();
        if (!createdOrderIds.isEmpty()) {
            Toast.makeText(
                    this,
                    "Đã đặt " + createdOrderIds.size() + " quán, lỗi ở: " + String.join(", ", failedRestaurants),
                    Toast.LENGTH_LONG
            ).show();
        } else {
            Toast.makeText(
                    this,
                    "Đặt hàng thất bại: " + String.join(", ", failedRestaurants),
                    Toast.LENGTH_LONG
            ).show();
        }
    }
}
