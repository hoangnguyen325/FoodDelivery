package com.fooddelivery.app.utils;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;

import androidx.annotation.DrawableRes;
import androidx.annotation.Nullable;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

/**
 * Lightweight remote image loader with in-memory LruCache for server-hosted restaurant banners.
 */
public final class ImageLoaderHelper {

    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(4);
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());
    private static final OkHttpClient CLIENT = new OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .build();

    private static final LruCache<String, Bitmap> CACHE = new LruCache<String, Bitmap>(16 * 1024) {
        @Override
        protected int sizeOf(String key, Bitmap value) {
            return Math.max(1, value.getByteCount() / 1024);
        }
    };

    private ImageLoaderHelper() {
    }

    @Nullable
    public static String resolveFullUrl(@Nullable String rawUrl) {
        if (rawUrl == null || rawUrl.trim().isEmpty()) {
            return null;
        }
        String trimmed = rawUrl.trim();
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            return trimmed;
        }
        String base = Constants.BASE_URL.endsWith("/")
                ? Constants.BASE_URL.substring(0, Constants.BASE_URL.length() - 1)
                : Constants.BASE_URL;
        if (!trimmed.startsWith("/")) {
            trimmed = "/" + trimmed;
        }
        return base + trimmed;
    }

    public static void loadInto(
            @Nullable ImageView target,
            @Nullable String rawUrl,
            @DrawableRes int fallbackRes) {
        loadInto(target, rawUrl, fallbackRes, 720);
    }

    public static void loadInto(
            @Nullable ImageView target,
            @Nullable String rawUrl,
            @DrawableRes int fallbackRes,
            int maxDimPx) {
        if (target == null) {
            return;
        }
        String fullUrl = resolveFullUrl(rawUrl);
        target.setTag(fullUrl);
        if (fullUrl == null) {
            target.setImageResource(fallbackRes);
            return;
        }

        Bitmap cached = CACHE.get(fullUrl);
        if (cached != null) {
            target.setImageBitmap(cached);
            return;
        }

        target.setImageResource(fallbackRes);
        EXECUTOR.execute(() -> {
            Bitmap bitmap = downloadScaledBitmap(fullUrl, maxDimPx);
            if (bitmap == null) {
                return;
            }
            CACHE.put(fullUrl, bitmap);
            MAIN_HANDLER.post(() -> {
                Object currentTag = target.getTag();
                if (fullUrl.equals(currentTag)) {
                    target.setImageBitmap(bitmap);
                }
            });
        });
    }

    @Nullable
    private static Bitmap downloadScaledBitmap(String url, int maxDimPx) {
        Request req = new Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) FoodDeliveryApp/1.0")
                .build();
        try (Response resp = CLIENT.newCall(req).execute()) {
            if (!resp.isSuccessful() || resp.body() == null) {
                return null;
            }
            byte[] bytes = resp.body().bytes();
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(bytes, 0, bytes.length, bounds);

            int sampleSize = 1;
            int maxSrc = Math.max(bounds.outWidth, bounds.outHeight);
            while (maxSrc / sampleSize > maxDimPx) {
                sampleSize *= 2;
            }

            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sampleSize;
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.length, opts);
        } catch (Exception ignored) {
            return null;
        }
    }
}
