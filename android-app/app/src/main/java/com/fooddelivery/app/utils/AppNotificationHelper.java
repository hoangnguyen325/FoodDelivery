package com.fooddelivery.app.utils;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.fooddelivery.app.R;
import com.fooddelivery.app.data.local.TokenManager;
import com.fooddelivery.app.data.model.OrderEventDto;
import com.fooddelivery.app.ui.customer.CustomerMainActivity;
import com.fooddelivery.app.ui.customer.OrderDetailActivity;
import com.fooddelivery.app.ui.driver.DriverMainActivity;
import com.fooddelivery.app.ui.driver.DriverOrderDetailActivity;
import com.fooddelivery.app.ui.restaurant.RestaurantMainActivity;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Displays high-priority Android status-bar notifications for realtime role events
 * (new orders, status updates, driver availability, completed deliveries, and new reviews).
 */
public final class AppNotificationHelper {

    public static final String CHANNEL_ID = "food_delivery_events";
    private static final AtomicInteger NOTIF_ID_SEQ = new AtomicInteger(3000);

    private AppNotificationHelper() {
    }

    public static void ensureChannel(@NonNull Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager == null) {
                return;
            }
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                NotificationChannel channel = new NotificationChannel(
                        CHANNEL_ID,
                        "Thông báo đơn hàng & cập nhật",
                        NotificationManager.IMPORTANCE_HIGH
                );
                channel.setDescription("Nhận thông báo khi có đơn mới, cập nhật giao hàng và đánh giá");
                manager.createNotificationChannel(channel);
            }
        }
    }

    public static boolean hasNotificationPermission(@NonNull Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return true;
        }
        return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }

    @SuppressLint("MissingPermission")
    public static void showOrderEventNotification(@NonNull Context context, OrderEventDto event) {
        if (event == null || !hasNotificationPermission(context)) {
            return;
        }
        Context appCtx = context.getApplicationContext();
        ensureChannel(appCtx);

        String title = event.getTitle();
        if (title == null || title.trim().isEmpty()) {
            title = resolveFallbackTitle(event.getType());
        }
        String message = event.getMessage() != null ? event.getMessage() : "Bạn có cập nhật mới";

        Intent targetIntent = buildTargetIntent(appCtx, event);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                appCtx,
                NOTIF_ID_SEQ.incrementAndGet(),
                targetIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(appCtx, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notifications)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent);

        NotificationManagerCompat.from(appCtx).notify(NOTIF_ID_SEQ.incrementAndGet(), builder.build());
    }

    @SuppressLint("MissingPermission")
    public static boolean showSimulatedSmsOtpNotification(
            @NonNull Context context,
            String maskedPhone,
            String otp) {
        if (otp == null || otp.isEmpty() || !hasNotificationPermission(context)) {
            return false;
        }
        Context appCtx = context.getApplicationContext();
        ensureChannel(appCtx);

        String title = "Tin nhắn SMS • FoodDelivery (" + (maskedPhone != null ? maskedPhone : "SĐT") + ")";
        String body = "Mã OTP đặt lại mật khẩu của bạn là: " + otp + " (hiệu lực 5 phút). Không chia sẻ mã này.";

        NotificationCompat.Builder builder = new NotificationCompat.Builder(appCtx, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notifications)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true);

        NotificationManagerCompat.from(appCtx).notify(NOTIF_ID_SEQ.incrementAndGet(), builder.build());
        return true;
    }

    private static String resolveFallbackTitle(String type) {
        if ("NEW_ORDER".equals(type)) return "Đơn hàng mới";
        if ("ORDER_AVAILABLE".equals(type)) return "Có đơn mới sẵn sàng nhận";
        if ("NEW_REVIEW".equals(type)) return "Đánh giá mới từ khách hàng";
        return "Cập nhật đơn hàng";
    }

    private static Intent buildTargetIntent(Context context, OrderEventDto event) {
        String role = new TokenManager(context).getRole();
        Long orderId = event.getOrderId();

        if (Constants.ROLE_RESTAURANT.equals(role)) {
            Intent intent = new Intent(context, RestaurantMainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            return intent;
        }

        if (Constants.ROLE_DRIVER.equals(role)) {
            if ("ORDER_AVAILABLE".equals(event.getType()) || orderId == null || orderId <= 0) {
                Intent intent = new Intent(context, DriverMainActivity.class);
                intent.putExtra(RoleNavigationHelper.EXTRA_SELECTED_TAB, R.id.nav_driver_available);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                return intent;
            }
            Intent intent = new Intent(context, DriverOrderDetailActivity.class);
            intent.putExtra("orderId", orderId);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            return intent;
        }

        if (orderId != null && orderId > 0) {
            Intent intent = new Intent(context, OrderDetailActivity.class);
            intent.putExtra("orderId", orderId);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            return intent;
        }
        Intent intent = new Intent(context, CustomerMainActivity.class);
        intent.putExtra(RoleNavigationHelper.EXTRA_SELECTED_TAB, R.id.nav_orders);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return intent;
    }
}
