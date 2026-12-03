package com.fooddelivery.app.ui.restaurant;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.fooddelivery.app.R;
import com.fooddelivery.app.data.model.OrderEventDto;
import com.fooddelivery.app.data.realtime.WebSocketManager;
import com.fooddelivery.app.utils.RoleNavigationHelper;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class RestaurantMainActivity extends AppCompatActivity implements WebSocketManager.RealtimeListener {

    private MaterialToolbar toolbar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_restaurant_main);

        toolbar = findViewById(R.id.toolbarRestaurantMain);
        RoleNavigationHelper.attachRoleNotificationToolbarAction(this, toolbar);
        RoleNavigationHelper.requestNotificationPermissionIfNeeded(this);

        BottomNavigationView bottomNav = findViewById(R.id.bottomNavRestaurant);
        bottomNav.setOnItemSelectedListener(item -> {
            Fragment selected;
            int id = item.getItemId();
            if (id == R.id.nav_restaurant_menu) {
                selected = new RestaurantMenuFragment();
                if (toolbar != null) toolbar.setTitle("Quản lý thực đơn");
            } else if (id == R.id.nav_restaurant_revenue) {
                selected = new RestaurantRevenueFragment();
                if (toolbar != null) toolbar.setTitle("Doanh thu nhà hàng");
            } else if (id == R.id.nav_restaurant_settings) {
                selected = new RestaurantSettingsFragment();
                if (toolbar != null) toolbar.setTitle("Cửa hàng & Banner");
            } else {
                selected = new RestaurantOrdersFragment();
                if (toolbar != null) toolbar.setTitle("Đơn hàng nhà hàng");
            }
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragmentContainer, selected)
                    .commit();
            return true;
        });

        if (savedInstanceState == null) {
            bottomNav.setSelectedItemId(R.id.nav_restaurant_orders);
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        WebSocketManager.getInstance().addListener(this, this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        RoleNavigationHelper.refreshNotificationBadge(this, toolbar);
    }

    @Override
    protected void onStop() {
        super.onStop();
        WebSocketManager.getInstance().removeListener(this);
    }

    @Override
    public void onOrderEvent(OrderEventDto event) {
        RoleNavigationHelper.refreshNotificationBadge(this, toolbar);
    }
}
