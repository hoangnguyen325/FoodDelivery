package com.fooddelivery.app.utils;

import androidx.annotation.DrawableRes;

import com.fooddelivery.app.R;

import java.util.Locale;

/**
 * Provides local demo drawable fallbacks for restaurants and dishes when no remote image URL is used.
 */
public final class DemoImageUtils {

    private DemoImageUtils() {
    }

    @DrawableRes
    public static int getRestaurantImage(String name) {
        String lower = normalize(name);
        if (lower.contains("phở") || lower.contains("pho") || lower.contains("bún") || lower.contains("mì")) {
            return R.drawable.img_food_pho;
        }
        if (lower.contains("trà") || lower.contains("cafe") || lower.contains("cà phê") || lower.contains("nước")) {
            return R.drawable.img_food_drink;
        }
        return R.drawable.img_food_com_tam;
    }

    @DrawableRes
    public static int getMenuItemImage(String name) {
        String lower = normalize(name);
        if (lower.contains("trà") || lower.contains("chanh") || lower.contains("nước")
                || lower.contains("cà phê") || lower.contains("sinh tố") || lower.contains("sữa")) {
            return R.drawable.img_food_drink;
        }
        if (lower.contains("phở") || lower.contains("pho") || lower.contains("bún")
                || lower.contains("hủ tiếu") || lower.contains("mì") || lower.contains("quẩy")) {
            return R.drawable.img_food_pho;
        }
        return R.drawable.img_food_com_tam;
    }

    private static String normalize(String text) {
        return text == null ? "" : text.toLowerCase(Locale.ROOT);
    }
}
