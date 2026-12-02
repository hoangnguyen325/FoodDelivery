package com.fooddelivery.app.ui.auth;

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

import com.fooddelivery.app.R;
import com.fooddelivery.app.data.api.ApiClient;
import com.fooddelivery.app.data.local.TokenManager;
import com.fooddelivery.app.data.model.AuthResponse;
import com.fooddelivery.app.data.model.RegisterRequest;
import com.fooddelivery.app.ui.customer.CustomerMainActivity;
import com.fooddelivery.app.ui.driver.DriverMainActivity;
import com.fooddelivery.app.ui.restaurant.RestaurantMainActivity;
import com.fooddelivery.app.utils.Constants;
import com.fooddelivery.app.utils.LocationPickerHelper;
import com.fooddelivery.app.utils.OsmMapHelper;
import com.fooddelivery.app.utils.RoleNavigationHelper;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RegisterActivity extends AppCompatActivity {

    private EditText etFullName, etEmail, etPhone, etPassword, etRestaurantName, etRestaurantAddress;
    private RadioGroup rgRole;
    private LinearLayout layoutRestaurantInfo;
    private TextView tvRegRestaurantCoords;
    private Button btnRegister, btnRegGetGps;

    private Double restaurantLat;
    private Double restaurantLng;

    private final ActivityResultLauncher<String[]> locationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                boolean fine = Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_FINE_LOCATION));
                boolean coarse = Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_COARSE_LOCATION));
                if (fine || coarse) {
                    fetchRestaurantGps();
                } else {
                    Toast.makeText(this, "Cần cấp quyền vị trí để lấy GPS quán", Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        RoleNavigationHelper.setupBackToolbar(this, findViewById(R.id.toolbar), "Đăng ký tài khoản");

        etFullName = findViewById(R.id.etFullName);
        etEmail = findViewById(R.id.etEmail);
        etPhone = findViewById(R.id.etPhone);
        etPassword = findViewById(R.id.etPassword);
        etRestaurantName = findViewById(R.id.etRestaurantName);
        etRestaurantAddress = findViewById(R.id.etRestaurantAddress);
        rgRole = findViewById(R.id.rgRole);
        layoutRestaurantInfo = findViewById(R.id.layoutRestaurantInfo);
        tvRegRestaurantCoords = findViewById(R.id.tvRegRestaurantCoords);
        btnRegGetGps = findViewById(R.id.btnRegGetGps);
        Button btnRegPickMap = findViewById(R.id.btnRegPickMap);
        btnRegister = findViewById(R.id.btnRegister);
        TextView tvGoLogin = findViewById(R.id.tvGoLogin);

        rgRole.setOnCheckedChangeListener((group, checkedId) -> {
            layoutRestaurantInfo.setVisibility(checkedId == R.id.rbRestaurant ? View.VISIBLE : View.GONE);
        });

        btnRegGetGps.setOnClickListener(v -> {
            if (LocationPickerHelper.hasLocationPermission(this)) {
                fetchRestaurantGps();
            } else {
                locationPermissionLauncher.launch(LocationPickerHelper.locationPermissions());
            }
        });
        btnRegPickMap.setOnClickListener(v -> {
            double initLat = restaurantLat != null ? restaurantLat : OsmMapHelper.HANOI_CENTER_LAT;
            double initLng = restaurantLng != null ? restaurantLng : OsmMapHelper.HANOI_CENTER_LNG;
            LocationPickerHelper.showMapPickerDialog(
                    this,
                    "Chọn vị trí nhà hàng",
                    initLat,
                    initLng,
                    true,
                    this::applyRestaurantLocation
            );
        });

        btnRegister.setOnClickListener(v -> performRegister());
        tvGoLogin.setOnClickListener(v -> finish());
    }

    private void fetchRestaurantGps() {
        btnRegGetGps.setEnabled(false);
        btnRegGetGps.setText("Đang lấy GPS...");
        LocationPickerHelper.fetchCurrentGps(
                this,
                (lat, lng, address) -> {
                    btnRegGetGps.setEnabled(true);
                    btnRegGetGps.setText("Lấy GPS quán");
                    applyRestaurantLocation(lat, lng, address);
                    Toast.makeText(this, "Đã lấy vị trí GPS quán", Toast.LENGTH_SHORT).show();
                },
                error -> {
                    btnRegGetGps.setEnabled(true);
                    btnRegGetGps.setText("Lấy GPS quán");
                    Toast.makeText(this, error, Toast.LENGTH_LONG).show();
                }
        );
    }

    private void applyRestaurantLocation(double lat, double lng, String address) {
        restaurantLat = lat;
        restaurantLng = lng;
        tvRegRestaurantCoords.setText("GPS quán: " + LocationPickerHelper.formatCoords(lat, lng));
        if (address != null && !address.isEmpty() && etRestaurantAddress.getText().toString().trim().isEmpty()) {
            etRestaurantAddress.setText(address);
        }
    }

    private void performRegister() {
        String fullName = etFullName.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        String password = etPassword.getText().toString();

        if (fullName.isEmpty() || email.isEmpty() || password.length() < 6) {
            Toast.makeText(this, "Vui lòng nhập đầy đủ thông tin (mật khẩu >= 6 ký tự)", Toast.LENGTH_SHORT).show();
            return;
        }

        String role = Constants.ROLE_CUSTOMER;
        int checkedId = rgRole.getCheckedRadioButtonId();
        if (checkedId == R.id.rbRestaurant) {
            role = Constants.ROLE_RESTAURANT;
        } else if (checkedId == R.id.rbDriver) {
            role = Constants.ROLE_DRIVER;
        }

        RegisterRequest request = new RegisterRequest(email, password, fullName, phone, role);
        if (Constants.ROLE_RESTAURANT.equals(role)) {
            request.setRestaurantName(etRestaurantName.getText().toString().trim());
            request.setRestaurantAddress(etRestaurantAddress.getText().toString().trim());
            request.setRestaurantLat(restaurantLat);
            request.setRestaurantLng(restaurantLng);
        }

        btnRegister.setEnabled(false);
        ApiClient.getService(this).register(request).enqueue(new Callback<AuthResponse>() {
            @Override
            public void onResponse(Call<AuthResponse> call, Response<AuthResponse> response) {
                btnRegister.setEnabled(true);
                if (response.isSuccessful() && response.body() != null) {
                    AuthResponse auth = response.body();
                    TokenManager tm = new TokenManager(RegisterActivity.this);
                    tm.saveAuth(
                            auth.getAccessToken(),
                            auth.getUserId(),
                            auth.getEmail(),
                            auth.getFullName(),
                            auth.getRole()
                    );
                    tm.saveProfileDetails(auth.getFullName(), phone, null, null, null);
                    navigateByRole(auth.getRole());
                } else {
                    Toast.makeText(RegisterActivity.this, "Đăng ký thất bại (email có thể đã tồn tại)", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<AuthResponse> call, Throwable t) {
                btnRegister.setEnabled(true);
                Toast.makeText(RegisterActivity.this, "Lỗi kết nối: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void navigateByRole(String role) {
        Intent intent;
        if (Constants.ROLE_RESTAURANT.equals(role)) {
            intent = new Intent(this, RestaurantMainActivity.class);
        } else if (Constants.ROLE_DRIVER.equals(role)) {
            intent = new Intent(this, DriverMainActivity.class);
        } else {
            intent = new Intent(this, CustomerMainActivity.class);
        }
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }
}
