package com.fooddelivery.app.ui.driver;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.fooddelivery.app.R;
import com.fooddelivery.app.data.model.OrderEventDto;
import com.fooddelivery.app.data.realtime.WebSocketManager;
import com.fooddelivery.app.ui.customer.ProfileFragment;
import com.fooddelivery.app.utils.RoleNavigationHelper;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class DriverMainActivity extends AppCompatActivity implements WebSocketManager.RealtimeListener {

    private BottomNavigationView bottomNav;
    private MaterialToolbar toolbar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_driver_main);

        toolbar = findViewById(R.id.toolbarDriverMain);
        RoleNavigationHelper.attachRoleNotificationToolbarAction(this, toolbar);
        RoleNavigationHelper.requestNotificationPermissionIfNeeded(this);

        bottomNav = findViewById(R.id.bottomNavDriver);
        bottomNav.setOnItemSelectedListener(item -> {
            Fragment selected;
            int id = item.getItemId();
            if (id == R.id.nav_driver_active) {
                selected = new DriverActiveOrdersFragment();
                if (toolbar != null) toolbar.setTitle("Đơn đang giao");
            } else if (id == R.id.nav_driver_history) {
                selected = new DriverHistoryFragment();
                if (toolbar != null) toolbar.setTitle("Lịch sử giao hàng");
            } else if (id == R.id.nav_driver_revenue) {
                selected = new DriverRevenueFragment();
                if (toolbar != null) toolbar.setTitle("Thu nhập tài xế");
            } else if (id == R.id.nav_driver_profile) {
                selected = new ProfileFragment();
                if (toolbar != null) toolbar.setTitle("Tài khoản");
            } else {
                selected = new DriverAvailableOrdersFragment();
                if (toolbar != null) toolbar.setTitle("Đơn mới sẵn sàng");
            }
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragmentContainer, selected)
                    .commit();
            return true;
        });

        int initialTab = getIntent().getIntExtra(RoleNavigationHelper.EXTRA_SELECTED_TAB, R.id.nav_driver_available);
        if (savedInstanceState == null || getIntent().hasExtra(RoleNavigationHelper.EXTRA_SELECTED_TAB)) {
            bottomNav.setSelectedItemId(initialTab);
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

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (bottomNav != null && intent != null && intent.hasExtra(RoleNavigationHelper.EXTRA_SELECTED_TAB)) {
            int tabId = intent.getIntExtra(RoleNavigationHelper.EXTRA_SELECTED_TAB, R.id.nav_driver_available);
            bottomNav.setSelectedItemId(tabId);
        }
    }

    public void switchToActiveTab() {
        if (bottomNav != null) {
            bottomNav.setSelectedItemId(R.id.nav_driver_active);
        }
    }
}
