package com.fooddelivery.app.ui.restaurant;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.fooddelivery.app.R;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class RestaurantMainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_restaurant_main);

        BottomNavigationView bottomNav = findViewById(R.id.bottomNavRestaurant);
        bottomNav.setOnItemSelectedListener(item -> {
            Fragment selected;
            int id = item.getItemId();
            if (id == R.id.nav_restaurant_menu) {
                selected = new RestaurantMenuFragment();
            } else if (id == R.id.nav_restaurant_revenue) {
                selected = new RestaurantRevenueFragment();
            } else if (id == R.id.nav_restaurant_settings) {
                selected = new RestaurantSettingsFragment();
            } else {
                selected = new RestaurantOrdersFragment();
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
}
