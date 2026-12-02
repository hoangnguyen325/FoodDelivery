package com.fooddelivery.app.ui.driver;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.fooddelivery.app.R;
import com.fooddelivery.app.ui.customer.ProfileFragment;
import com.fooddelivery.app.utils.RoleNavigationHelper;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class DriverMainActivity extends AppCompatActivity {

    private BottomNavigationView bottomNav;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_driver_main);

        bottomNav = findViewById(R.id.bottomNavDriver);
        bottomNav.setOnItemSelectedListener(item -> {
            Fragment selected;
            int id = item.getItemId();
            if (id == R.id.nav_driver_active) {
                selected = new DriverActiveOrdersFragment();
            } else if (id == R.id.nav_driver_history) {
                selected = new DriverHistoryFragment();
            } else if (id == R.id.nav_driver_revenue) {
                selected = new DriverRevenueFragment();
            } else if (id == R.id.nav_driver_profile) {
                selected = new ProfileFragment();
            } else {
                selected = new DriverAvailableOrdersFragment();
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
