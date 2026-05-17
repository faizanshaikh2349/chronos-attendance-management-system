package com.fai88m.attendancemanagementsystem.utils;

import com.fai88m.attendancemanagementsystem.model.AttendanceHistoryItem;
import com.google.firebase.firestore.DocumentSnapshot;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class AttendanceSummaryHelper {

    private AttendanceSummaryHelper() {
    }

    public static List<AttendanceHistoryItem> buildHistory(List<DocumentSnapshot> documents, int limit) {
        Map<String, int[]> countsByDate = new HashMap<>();
        SimpleDateFormat storageFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        SimpleDateFormat displayFormat = new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());
        SimpleDateFormat dayFormat = new SimpleDateFormat("EEEE", Locale.getDefault());

        for (DocumentSnapshot document : documents) {
            String date = value(document.getString("date"));
            if (date.isEmpty()) {
                continue;
            }
            int[] counts = countsByDate.computeIfAbsent(date, key -> new int[]{0, 0});
            counts[1]++;
            if ("present".equals(value(document.getString("status")))) {
                counts[0]++;
            }
        }

        List<String> dates = new ArrayList<>(countsByDate.keySet());
        Collections.sort(dates, Collections.reverseOrder());

        List<AttendanceHistoryItem> history = new ArrayList<>();
        for (String date : dates) {
            if (history.size() >= limit) {
                break;
            }
            int[] counts = countsByDate.get(date);
            String dayLabel = date;
            try {
                Date parsed = storageFormat.parse(date);
                if (parsed != null) {
                    dayLabel = dayFormat.format(parsed);
                    date = displayFormat.format(parsed);
                }
            } catch (ParseException ignored) {
            }
            history.add(new AttendanceHistoryItem(date, dayLabel, counts[0], counts[1]));
        }
        return history;
    }

    public static int weeklyPercent(List<DocumentSnapshot> documents) {
        if (documents.isEmpty()) {
            return 0;
        }
        Calendar weekAgo = Calendar.getInstance();
        weekAgo.add(Calendar.DAY_OF_YEAR, -7);
        SimpleDateFormat storageFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

        int present = 0;
        int total = 0;
        for (DocumentSnapshot document : documents) {
            String date = value(document.getString("date"));
            if (date.isEmpty()) {
                continue;
            }
            try {
                Date parsed = storageFormat.parse(date);
                if (parsed == null || parsed.before(weekAgo.getTime())) {
                    continue;
                }
            } catch (ParseException ignored) {
                continue;
            }
            total++;
            if ("present".equals(value(document.getString("status")))) {
                present++;
            }
        }
        return total == 0 ? 0 : Math.round((present * 100f) / total);
    }

    private static String value(String text) {
        return text == null ? "" : text.trim();
    }
}
