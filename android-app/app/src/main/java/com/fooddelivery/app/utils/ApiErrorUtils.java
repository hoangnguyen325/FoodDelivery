package com.fooddelivery.app.utils;

import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

import com.fooddelivery.app.data.local.CartManager;
import com.fooddelivery.app.data.local.TokenManager;
import com.fooddelivery.app.data.realtime.WebSocketManager;
import com.fooddelivery.app.service.LocationTrackingService;
import com.fooddelivery.app.ui.auth.LoginActivity;

import org.json.JSONObject;

import retrofit2.Response;

/**
 * Extracts user-friendly error messages from Retrofit error responses and handles expired JWT sessions.
 */
public final class ApiErrorUtils {

    private ApiErrorUtils() {
    }

    public static boolean handleSessionExpiredIfNeeded(Context context, Response<?> response) {
        if (context == null || response == null) {
            return false;
        }
        TokenManager tokenManager = new TokenManager(context);
        int code = response.code();
        if (code == 401 || (code == 403 && tokenManager.isTokenExpired())) {
            LocationTrackingService.stopTracking(context);
            WebSocketManager.getInstance().disconnect();
            tokenManager.clear();
            CartManager.getInstance().clear();
            Toast.makeText(
                    context,
                    "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại!",
                    Toast.LENGTH_LONG
            ).show();
            Intent intent = new Intent(context, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            context.startActivity(intent);
            return true;
        }
        return false;
    }

    public static String extractMessage(Response<?> response, String fallback) {
        if (response == null) {
            return fallback;
        }
        try {
            if (response.errorBody() != null) {
                String raw = response.errorBody().string();
                if (raw != null && !raw.isEmpty()) {
                    JSONObject obj = new JSONObject(raw);
                    String error = obj.optString("error", "");
                    if (!error.isEmpty()) {
                        return error;
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return fallback + " (HTTP " + response.code() + ")";
    }
}
