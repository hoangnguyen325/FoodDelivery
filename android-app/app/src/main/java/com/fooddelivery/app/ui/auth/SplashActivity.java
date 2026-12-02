package com.fooddelivery.app.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.fooddelivery.app.R;
import com.fooddelivery.app.data.local.TokenManager;
import com.fooddelivery.app.ui.customer.CustomerMainActivity;
import com.fooddelivery.app.ui.driver.DriverMainActivity;
import com.fooddelivery.app.ui.restaurant.RestaurantMainActivity;
import com.fooddelivery.app.utils.Constants;

public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        new Handler(Looper.getMainLooper()).postDelayed(this::navigateNext, 800);
    }

    private void navigateNext() {
        TokenManager tokenManager = new TokenManager(this);
        if (!tokenManager.isLoggedIn()) {
            if (tokenManager.getToken() != null && !tokenManager.getToken().isEmpty()) {
                tokenManager.clear();
                Toast.makeText(this, "Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại", Toast.LENGTH_LONG).show();
            }
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        String role = tokenManager.getRole();
        Intent intent;
        if (Constants.ROLE_RESTAURANT.equals(role)) {
            intent = new Intent(this, RestaurantMainActivity.class);
        } else if (Constants.ROLE_DRIVER.equals(role)) {
            intent = new Intent(this, DriverMainActivity.class);
        } else {
            intent = new Intent(this, CustomerMainActivity.class);
        }
        startActivity(intent);
        finish();
    }
}
