package com.fooddelivery.app.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.fooddelivery.app.R;
import com.fooddelivery.app.data.api.ApiClient;
import com.fooddelivery.app.data.local.TokenManager;
import com.fooddelivery.app.data.model.AuthResponse;
import com.fooddelivery.app.data.model.LoginRequest;
import com.fooddelivery.app.ui.customer.CustomerMainActivity;
import com.fooddelivery.app.ui.driver.DriverMainActivity;
import com.fooddelivery.app.ui.restaurant.RestaurantMainActivity;
import com.fooddelivery.app.utils.Constants;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LoginActivity extends AppCompatActivity {

    private static final String DEMO_PASSWORD = "123456";

    private EditText etEmail, etPassword;
    private Button btnLogin;

    private final ActivityResultLauncher<Intent> forgotPasswordLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    String resetEmail = result.getData().getStringExtra("email");
                    if (resetEmail != null && !resetEmail.isEmpty()) {
                        etEmail.setText(resetEmail);
                        etPassword.setText("");
                        etPassword.requestFocus();
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        TextView tvGoRegister = findViewById(R.id.tvGoRegister);
        TextView tvForgotPassword = findViewById(R.id.tvForgotPassword);

        btnLogin.setOnClickListener(v -> performLogin());
        tvGoRegister.setOnClickListener(v -> startActivity(new Intent(this, RegisterActivity.class)));
        tvForgotPassword.setOnClickListener(v -> {
            Intent intent = new Intent(this, ForgotPasswordActivity.class);
            intent.putExtra("email", etEmail.getText().toString().trim());
            forgotPasswordLauncher.launch(intent);
        });

        bindDemoAccount(R.id.btnDemoCustomer, "Khách hàng", "customer@demo.com");
        bindDemoAccount(R.id.btnDemoDriver, "Tài xế", "driver@demo.com");
        bindDemoAccount(R.id.btnDemoRestaurant1, "Quán 1 (Cơm Tấm)", "quan1@demo.com");
        bindDemoAccount(R.id.btnDemoRestaurant2, "Quán 2 (Phở Bò)", "quan2@demo.com");
    }

    private void bindDemoAccount(int buttonId, String roleLabel, String email) {
        Button btn = findViewById(buttonId);
        if (btn == null) {
            return;
        }
        btn.setOnClickListener(v -> {
            etEmail.setText(email);
            etPassword.setText(DEMO_PASSWORD);
            etEmail.setError(null);
            etPassword.setError(null);
            Toast.makeText(
                    this,
                    "Đã điền tài khoản " + roleLabel + ". Bấm 'Đăng nhập' để vào.",
                    Toast.LENGTH_SHORT
            ).show();
        });
    }

    private void performLogin() {
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();
        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Vui lòng nhập email và mật khẩu", Toast.LENGTH_SHORT).show();
            return;
        }

        btnLogin.setEnabled(false);
        ApiClient.getService(this).login(new LoginRequest(email, password)).enqueue(new Callback<AuthResponse>() {
            @Override
            public void onResponse(Call<AuthResponse> call, Response<AuthResponse> response) {
                btnLogin.setEnabled(true);
                if (response.isSuccessful() && response.body() != null) {
                    AuthResponse auth = response.body();
                    new TokenManager(LoginActivity.this).saveAuth(
                            auth.getAccessToken(),
                            auth.getUserId(),
                            auth.getEmail(),
                            auth.getFullName(),
                            auth.getRole()
                    );
                    navigateByRole(auth.getRole());
                } else {
                    Toast.makeText(LoginActivity.this, "Sai email hoặc mật khẩu", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<AuthResponse> call, Throwable t) {
                btnLogin.setEnabled(true);
                Toast.makeText(LoginActivity.this, "Lỗi kết nối: " + t.getMessage(), Toast.LENGTH_SHORT).show();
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
