package com.fai88m.attendancemanagementsystem.model;

public class NotificationModel {

    private String notificationId;
    private String title;
    private String message;
    private String targetType;
    private String targetId;
    private String createdBy;
    private String senderName;
    private String senderRole;
    private String className;
    private boolean urgent;
    private long timestamp;

    public NotificationModel() {}

    public String getNotificationId() { return notificationId; }
    public String getTitle() { return title; }
    public String getMessage() { return message; }
    public String getTargetType() { return targetType; }
    public String getTargetId() { return targetId; }
    public String getCreatedBy() { return createdBy; }
    public String getSenderName() { return senderName; }
    public String getSenderRole() { return senderRole; }
    public String getClassName() { return className; }
    public boolean isUrgent() { return urgent; }
    public long getTimestamp() { return timestamp; }

    public void setNotificationId(String notificationId) { this.notificationId = notificationId; }
    public void setTitle(String title) { this.title = title; }
    public void setMessage(String message) { this.message = message; }
    public void setTargetType(String targetType) { this.targetType = targetType; }
    public void setTargetId(String targetId) { this.targetId = targetId; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
    public void setSenderName(String senderName) { this.senderName = senderName; }
    public void setSenderRole(String senderRole) { this.senderRole = senderRole; }
    public void setClassName(String className) { this.className = className; }
    public void setUrgent(boolean urgent) { this.urgent = urgent; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
}
