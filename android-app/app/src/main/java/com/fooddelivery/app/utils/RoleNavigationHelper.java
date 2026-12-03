package com.fooddelivery.app.utils;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.fooddelivery.app.R;
import com.fooddelivery.app.data.api.ApiClient;
import com.fooddelivery.app.data.local.CartManager;
import com.fooddelivery.app.data.model.UnreadCountDto;
import com.fooddelivery.app.ui.common.NotificationsActivity;
import com.fooddelivery.app.ui.customer.CartActivity;
import com.fooddelivery.app.ui.customer.CustomerMainActivity;
import com.fooddelivery.app.ui.driver.DriverMainActivity;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Shared navigation helper for child pages: top-left back toolbar, top-right customer cart action,
 * and role bottom navigation bar.
 */
public final class RoleNavigationHelper {

    public static final String EXTRA_SELECTED_TAB = "selected_tab";

    private RoleNavigationHelper() {
    }

    public static void setupBackToolbar(AppCompatActivity activity, MaterialToolbar toolbar, String title) {
        if (toolbar == null) {
            return;
        }
        if (title != null) {
            toolbar.setTitle(title);
        }
        toolbar.setNavigationIcon(R.drawable.ic_arrow_back);
        toolbar.setNavigationOnClickListener(v -> activity.finish());
    }

    /**
     * Attaches the top-right notification bell and shopping cart buttons to a Customer toolbar.
     */
    public static void attachCustomerCartToolbarAction(Activity activity, MaterialToolbar toolbar) {
        if (toolbar == null || activity == null) {
            return;
        }
        toolbar.getMenu().clear();
        toolbar.inflateMenu(R.menu.menu_customer_toolbar);
        bindNotificationMenuItem(activity, toolbar);
        MenuItem cartItem = toolbar.getMenu().findItem(R.id.action_open_cart);
        if (cartItem != null) {
            View actionView = cartItem.getActionView();
            if (actionView != null) {
                actionView.setOnClickListener(v ->
                        activity.startActivity(new Intent(activity, CartActivity.class)));
            }
            cartItem.setOnMenuItemClickListener(item -> {
                activity.startActivity(new Intent(activity, CartActivity.class));
                return true;
            });
        }
        refreshCustomerCartBadge(toolbar);
        refreshNotificationBadge(activity, toolbar);
    }

    /**
     * Attaches the top-right notification bell button with unread badge for Restaurant / Driver toolbars.
     */
    public static void attachRoleNotificationToolbarAction(Activity activity, MaterialToolbar toolbar) {
        if (toolbar == null || activity == null) {
            return;
        }
        toolbar.getMenu().clear();
        toolbar.inflateMenu(R.menu.menu_role_notifications);
        bindNotificationMenuItem(activity, toolbar);
        refreshNotificationBadge(activity, toolbar);
    }

    private static void bindNotificationMenuItem(Activity activity, MaterialToolbar toolbar) {
        MenuItem notifItem = toolbar.getMenu().findItem(R.id.action_open_notifications);
        if (notifItem != null) {
            View actionView = notifItem.getActionView();
            if (actionView != null) {
                actionView.setOnClickListener(v ->
                        activity.startActivity(new Intent(activity, NotificationsActivity.class)));
            }
            notifItem.setOnMenuItemClickListener(item -> {
                activity.startActivity(new Intent(activity, NotificationsActivity.class));
                return true;
            });
        }
    }

    public static void refreshNotificationBadge(Context context, MaterialToolbar toolbar) {
        if (context == null || toolbar == null) {
            return;
        }
        MenuItem notifItem = toolbar.getMenu().findItem(R.id.action_open_notifications);
        if (notifItem == null || notifItem.getActionView() == null) {
            return;
        }
        TextView tvBadge = notifItem.getActionView().findViewById(R.id.tvToolbarNotifBadge);
        if (tvBadge == null) {
            return;
        }
        ApiClient.getService(context).getUnreadNotificationCount().enqueue(new Callback<UnreadCountDto>() {
            @Override
            public void onResponse(Call<UnreadCountDto> call, Response<UnreadCountDto> response) {
                if (response.isSuccessful() && response.body() != null) {
                    long count = response.body().getUnreadCount();
                    if (count > 0) {
                        tvBadge.setVisibility(View.VISIBLE);
                        tvBadge.setText(count > 99 ? "99+" : String.valueOf(count));
                    } else {
                        tvBadge.setVisibility(View.GONE);
                    }
                }
            }

            @Override
            public void onFailure(Call<UnreadCountDto> call, Throwable t) {
            }
        });
    }

    public static void requestNotificationPermissionIfNeeded(Activity activity) {
        if (activity != null
                && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && !AppNotificationHelper.hasNotificationPermission(activity)) {
            ActivityCompat.requestPermissions(
                    activity,
                    new String[]{Manifest.permission.POST_NOTIFICATIONS},
                    4001
            );
        }
    }

    public static void refreshCustomerCartBadge(MaterialToolbar toolbar) {
        if (toolbar == null) {
            return;
        }
        MenuItem cartItem = toolbar.getMenu().findItem(R.id.action_open_cart);
        if (cartItem == null) {
            return;
        }
        View actionView = cartItem.getActionView();
        if (actionView == null) {
            return;
        }
        TextView tvBadge = actionView.findViewById(R.id.tvToolbarCartBadge);
        if (tvBadge == null) {
            return;
        }
        int count = CartManager.getInstance().getTotalCount();
        if (count > 0) {
            tvBadge.setVisibility(View.VISIBLE);
            tvBadge.setText(count > 99 ? "99+" : String.valueOf(count));
        } else {
            tvBadge.setVisibility(View.GONE);
        }
    }

    public static void attachCustomerBottomNav(Activity activity, BottomNavigationView bottomNav, int selectedItemId) {
        attachRoleBottomNav(activity, bottomNav, CustomerMainActivity.class, selectedItemId);
    }

    public static void attachDriverBottomNav(Activity activity, BottomNavigationView bottomNav, int selectedItemId) {
        attachRoleBottomNav(activity, bottomNav, DriverMainActivity.class, selectedItemId);
    }

    private static void attachRoleBottomNav(
            Activity activity,
            BottomNavigationView bottomNav,
            Class<?> mainActivityClass,
            int selectedItemId) {
        if (bottomNav == null) {
            return;
        }
        bottomNav.setSelectedItemId(selectedItemId);
        bottomNav.setOnItemSelectedListener(item -> navigateToMainTab(activity, mainActivityClass, item.getItemId()));
        bottomNav.setOnItemReselectedListener(item -> navigateToMainTab(activity, mainActivityClass, item.getItemId()));
    }

    private static boolean navigateToMainTab(Activity activity, Class<?> mainActivityClass, int tabId) {
        Intent intent = new Intent(activity, mainActivityClass);
        intent.putExtra(EXTRA_SELECTED_TAB, tabId);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        activity.startActivity(intent);
        activity.finish();
        return true;
    }
}
