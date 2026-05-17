package com.fai88m.attendancemanagementsystem.utils;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public final class DateTimeUtils {

    private DateTimeUtils() {
    }

    public static String formatNotificationDateTime(long timestamp) {
        if (timestamp <= 0L) {
            return "";
        }
        return new SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.getDefault())
                .format(new Date(timestamp));
    }

    public static String formatNotificationRelative(long timestamp) {
        if (timestamp <= 0L) {
            return "";
        }
        long diffMs = System.currentTimeMillis() - timestamp;
        if (diffMs < TimeUnit.MINUTES.toMillis(1)) {
            return "Just now";
        }
        if (diffMs < TimeUnit.HOURS.toMillis(1)) {
            long minutes = TimeUnit.MILLISECONDS.toMinutes(diffMs);
            return minutes + (minutes == 1 ? " minute ago" : " minutes ago");
        }
        if (diffMs < TimeUnit.DAYS.toMillis(1)) {
            long hours = TimeUnit.MILLISECONDS.toHours(diffMs);
            return hours + (hours == 1 ? " hour ago" : " hours ago");
        }
        if (diffMs < TimeUnit.DAYS.toMillis(7)) {
            long days = TimeUnit.MILLISECONDS.toDays(diffMs);
            return days + (days == 1 ? " day ago" : " days ago");
        }
        return formatNotificationDateTime(timestamp);
    }
}
