package com.fooddelivery.app.utils;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Parses backend ISO-8601 UTC timestamps and formats them in Vietnam local time (Asia/Ho_Chi_Minh).
 */
public final class DateTimeUtils {

    private static final TimeZone VN_TZ = TimeZone.getTimeZone("Asia/Ho_Chi_Minh");

    private DateTimeUtils() {
    }

    public static Date parseIso(String isoString) {
        if (isoString == null || isoString.trim().isEmpty()) {
            return null;
        }
        String normalized = isoString.trim();
        // Strip fractional seconds beyond milliseconds if present (e.g., .123456Z -> .123Z)
        normalized = normalized.replaceAll("(\\.\\d{3})\\d+(Z|[+-]\\d{2}:?\\d{2})$", "$1$2");

        String[] patterns = {
                "yyyy-MM-dd'T'HH:mm:ss.SSSX",
                "yyyy-MM-dd'T'HH:mm:ssX",
                "yyyy-MM-dd'T'HH:mm:ss.SSS",
                "yyyy-MM-dd'T'HH:mm:ss"
        };
        for (String pattern : patterns) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat(pattern, Locale.US);
                sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
                return sdf.parse(normalized);
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    public static String formatDisplay(String isoString) {
        Date date = parseIso(isoString);
        if (date == null) {
            return isoString != null ? isoString : "";
        }
        SimpleDateFormat out = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());
        out.setTimeZone(VN_TZ);
        return out.format(date);
    }

    public static boolean isToday(String isoString) {
        Date date = parseIso(isoString);
        if (date == null) {
            return false;
        }
        Calendar target = Calendar.getInstance(VN_TZ);
        target.setTime(date);
        Calendar now = Calendar.getInstance(VN_TZ);
        return target.get(Calendar.YEAR) == now.get(Calendar.YEAR)
                && target.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR);
    }

    public static boolean isThisMonth(String isoString) {
        Date date = parseIso(isoString);
        if (date == null) {
            return false;
        }
        Calendar target = Calendar.getInstance(VN_TZ);
        target.setTime(date);
        Calendar now = Calendar.getInstance(VN_TZ);
        return target.get(Calendar.YEAR) == now.get(Calendar.YEAR)
                && target.get(Calendar.MONTH) == now.get(Calendar.MONTH);
    }
}
