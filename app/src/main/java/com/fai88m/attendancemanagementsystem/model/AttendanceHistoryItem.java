package com.fai88m.attendancemanagementsystem.model;

public class AttendanceHistoryItem {
    private final String date;
    private final String dayLabel;
    private final int present;
    private final int total;

    public AttendanceHistoryItem(String date, String dayLabel, int present, int total) {
        this.date = date;
        this.dayLabel = dayLabel;
        this.present = present;
        this.total = total;
    }

    public String getDate() {
        return date;
    }

    public String getDayLabel() {
        return dayLabel;
    }

    public int getPresent() {
        return present;
    }

    public int getTotal() {
        return total;
    }

    public int getPercent() {
        return total == 0 ? 0 : Math.round((present * 100f) / total);
    }
}
