package com.fooddelivery.app.ui.customer;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.fooddelivery.app.R;
import com.fooddelivery.app.utils.RoleNavigationHelper;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class CustomerMainActivity extends AppCompatActivity {

    private BottomNavigationView bottomNav;
    private MaterialToolbar toolbar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_main);

        toolbar = findViewById(R.id.toolbarCustomerMain);
        RoleNavigationHelper.attachCustomerCartToolbarAction(this, toolbar);

        bottomNav = findViewById(R.id.bottomNav);
        bottomNav.setOnItemSelectedListener(item -> {
            Fragment selected;
            int id = item.getItemId();
            if (id == R.id.nav_orders) {
                selected = new CustomerOrdersFragment();
                if (toolbar != null) {
                    toolbar.setTitle("Đơn hàng của tôi");
                }
            } else if (id == R.id.nav_profile) {
                selected = new ProfileFragment();
                if (toolbar != null) {
                    toolbar.setTitle("Tài khoản");
                }
            } else {
                selected = new CustomerHomeFragment();
                if (toolbar != null) {
                    toolbar.setTitle("FoodDelivery");
                }
            }
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragmentContainer, selected)
                    .commit();
            return true;
        });

        int initialTab = getIntent().getIntExtra(RoleNavigationHelper.EXTRA_SELECTED_TAB, R.id.nav_home);
        if (savedInstanceState == null || getIntent().hasExtra(RoleNavigationHelper.EXTRA_SELECTED_TAB)) {
            bottomNav.setSelectedItemId(initialTab);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        RoleNavigationHelper.refreshCustomerCartBadge(toolbar);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (bottomNav != null && intent != null && intent.hasExtra(RoleNavigationHelper.EXTRA_SELECTED_TAB)) {
            int tabId = intent.getIntExtra(RoleNavigationHelper.EXTRA_SELECTED_TAB, R.id.nav_home);
            bottomNav.setSelectedItemId(tabId);
        }
        RoleNavigationHelper.refreshCustomerCartBadge(toolbar);
    }
}
