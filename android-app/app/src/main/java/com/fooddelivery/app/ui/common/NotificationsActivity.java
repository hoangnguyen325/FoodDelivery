package com.fooddelivery.app.ui.common;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.fooddelivery.app.R;
import com.fooddelivery.app.data.api.ApiClient;
import com.fooddelivery.app.data.local.TokenManager;
import com.fooddelivery.app.data.model.NotificationDto;
import com.fooddelivery.app.data.model.OrderEventDto;
import com.fooddelivery.app.data.realtime.WebSocketManager;
import com.fooddelivery.app.ui.customer.OrderDetailActivity;
import com.fooddelivery.app.ui.driver.DriverMainActivity;
import com.fooddelivery.app.ui.driver.DriverOrderDetailActivity;
import com.fooddelivery.app.ui.restaurant.RestaurantMainActivity;
import com.fooddelivery.app.utils.ApiErrorUtils;
import com.fooddelivery.app.utils.Constants;
import com.fooddelivery.app.utils.RoleNavigationHelper;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class NotificationsActivity extends AppCompatActivity implements WebSocketManager.RealtimeListener {

    private NotificationAdapter adapter;
    private TextView tvSummary, tvEmpty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notifications);

        RoleNavigationHelper.setupBackToolbar(this, findViewById(R.id.toolbar), "Thông báo");

        tvSummary = findViewById(R.id.tvNotificationSummary);
        tvEmpty = findViewById(R.id.tvEmptyNotifications);
        Button btnMarkAllRead = findViewById(R.id.btnMarkAllRead);
        RecyclerView rvNotifications = findViewById(R.id.rvNotifications);

        adapter = new NotificationAdapter(this::handleNotificationClick);
        rvNotifications.setLayoutManager(new LinearLayoutManager(this));
        rvNotifications.setAdapter(adapter);

        btnMarkAllRead.setOnClickListener(v -> markAllRead());
    }

    @Override
    protected void onStart() {
        super.onStart();
        WebSocketManager.getInstance().addListener(this, this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadNotifications();
    }

    @Override
    protected void onStop() {
        super.onStop();
        WebSocketManager.getInstance().removeListener(this);
    }

    @Override
    public void onOrderEvent(OrderEventDto event) {
        loadNotifications();
    }

    private void loadNotifications() {
        ApiClient.getService(this).getMyNotifications().enqueue(new Callback<List<NotificationDto>>() {
            @Override
            public void onResponse(Call<List<NotificationDto>> call, Response<List<NotificationDto>> response) {
                if (ApiErrorUtils.handleSessionExpiredIfNeeded(NotificationsActivity.this, response)) {
                    return;
                }
                if (response.isSuccessful() && response.body() != null) {
                    List<NotificationDto> list = response.body();
                    adapter.setItems(list);
                    tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
                    long unread = 0;
                    for (NotificationDto n : list) {
                        if (!n.isRead()) unread++;
                    }
                    tvSummary.setText(unread > 0
                            ? ("Bạn có " + unread + " thông báo chưa đọc")
                            : "Tất cả thông báo đã đọc");
                }
            }

            @Override
            public void onFailure(Call<List<NotificationDto>> call, Throwable t) {
                Toast.makeText(NotificationsActivity.this, "Không tải được thông báo", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void markAllRead() {
        ApiClient.getService(this).markAllNotificationsAsRead().enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) {
                    loadNotifications();
                    Toast.makeText(NotificationsActivity.this, "Đã đánh dấu tất cả là đã đọc", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
            }
        });
    }

    private void handleNotificationClick(NotificationDto item) {
        if (!item.isRead()) {
            item.setRead(true);
            adapter.notifyDataSetChanged();
            ApiClient.getService(this).markNotificationAsRead(item.getId()).enqueue(new Callback<NotificationDto>() {
                @Override
                public void onResponse(Call<NotificationDto> call, Response<NotificationDto> response) {
                }

                @Override
                public void onFailure(Call<NotificationDto> call, Throwable t) {
                }
            });
        }

        String role = new TokenManager(this).getRole();
        Long orderId = item.getOrderId();

        if (Constants.ROLE_CUSTOMER.equals(role) && orderId != null && orderId > 0) {
            Intent intent = new Intent(this, OrderDetailActivity.class);
            intent.putExtra("orderId", orderId);
            startActivity(intent);
            return;
        }

        if (Constants.ROLE_DRIVER.equals(role)) {
            if ("ORDER_AVAILABLE".equals(item.getType())) {
                Intent intent = new Intent(this, DriverMainActivity.class);
                intent.putExtra(RoleNavigationHelper.EXTRA_SELECTED_TAB, R.id.nav_driver_available);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(intent);
                finish();
                return;
            }
            if (orderId != null && orderId > 0) {
                Intent intent = new Intent(this, DriverOrderDetailActivity.class);
                intent.putExtra("orderId", orderId);
                startActivity(intent);
                return;
            }
        }

        if (Constants.ROLE_RESTAURANT.equals(role)) {
            Intent intent = new Intent(this, RestaurantMainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
        }
    }
}
