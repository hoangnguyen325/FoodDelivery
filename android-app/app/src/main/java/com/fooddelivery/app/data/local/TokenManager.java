package com.fooddelivery.app.data.local;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;

import androidx.annotation.Nullable;

import org.json.JSONObject;

import java.nio.charset.StandardCharsets;

public class TokenManager {

    private static final String PREFS_NAME = "food_delivery_prefs";
    private static final String PROFILE_CACHE_PREFS = "food_delivery_user_profiles";

    private static final String KEY_TOKEN = "access_token";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_FULL_NAME = "full_name";
    private static final String KEY_ROLE = "role";

    private final SharedPreferences prefs;
    private final SharedPreferences profilePrefs;

    public TokenManager(Context context) {
        Context appCtx = context.getApplicationContext();
        this.prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        this.profilePrefs = appCtx.getSharedPreferences(PROFILE_CACHE_PREFS, Context.MODE_PRIVATE);
    }

    public void saveAuth(String token, long userId, String email, String fullName, String role) {
        prefs.edit()
                .putString(KEY_TOKEN, token)
                .putLong(KEY_USER_ID, userId)
                .putString(KEY_EMAIL, email)
                .putString(KEY_FULL_NAME, fullName)
                .putString(KEY_ROLE, role)
                .apply();
    }

    public void saveProfileDetails(
            @Nullable String fullName,
            @Nullable String phone,
            @Nullable String address,
            @Nullable Double lat,
            @Nullable Double lng) {
        long uid = getUserId();
        if (fullName != null && !fullName.trim().isEmpty()) {
            prefs.edit().putString(KEY_FULL_NAME, fullName.trim()).apply();
        }
        if (uid <= 0) {
            return;
        }
        SharedPreferences.Editor editor = profilePrefs.edit();
        if (phone != null) {
            editor.putString("phone_" + uid, phone.trim());
        }
        if (address != null) {
            editor.putString("address_" + uid, address.trim());
        }
        if (lat != null && lng != null) {
            editor.putString("lat_" + uid, String.valueOf(lat));
            editor.putString("lng_" + uid, String.valueOf(lng));
        }
        editor.apply();
    }

    public String getToken() {
        return prefs.getString(KEY_TOKEN, null);
    }

    public long getUserId() {
        return prefs.getLong(KEY_USER_ID, -1L);
    }

    public String getEmail() {
        return prefs.getString(KEY_EMAIL, "");
    }

    public String getFullName() {
        return prefs.getString(KEY_FULL_NAME, "");
    }

    public String getRole() {
        return prefs.getString(KEY_ROLE, "");
    }

    public String getPhone() {
        long uid = getUserId();
        return uid > 0 ? profilePrefs.getString("phone_" + uid, "") : "";
    }

    public String getAddress() {
        long uid = getUserId();
        return uid > 0 ? profilePrefs.getString("address_" + uid, "") : "";
    }

    @Nullable
    public Double getSavedLat() {
        long uid = getUserId();
        if (uid <= 0) return null;
        String raw = profilePrefs.getString("lat_" + uid, null);
        if (raw == null) return null;
        try {
            return Double.parseDouble(raw);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @Nullable
    public Double getSavedLng() {
        long uid = getUserId();
        if (uid <= 0) return null;
        String raw = profilePrefs.getString("lng_" + uid, null);
        if (raw == null) return null;
        try {
            return Double.parseDouble(raw);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public boolean isTokenExpired() {
        String token = getToken();
        if (token == null || token.isEmpty()) {
            return true;
        }
        try {
            String[] parts = token.split("\\.");
            if (parts.length < 2) {
                return true;
            }
            byte[] decoded = Base64.decode(parts[1], Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING);
            JSONObject payload = new JSONObject(new String(decoded, StandardCharsets.UTF_8));
            if (payload.has("exp")) {
                long expSeconds = payload.getLong("exp");
                return (expSeconds * 1000L) <= System.currentTimeMillis();
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    public boolean isLoggedIn() {
        String token = getToken();
        return token != null && !token.isEmpty() && !isTokenExpired();
    }

    public void clear() {
        prefs.edit().clear().apply();
    }
}
