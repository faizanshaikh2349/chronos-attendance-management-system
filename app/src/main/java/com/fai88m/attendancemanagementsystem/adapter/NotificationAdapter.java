package com.fai88m.attendancemanagementsystem.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.fai88m.attendancemanagementsystem.R;
import com.fai88m.attendancemanagementsystem.model.NotificationModel;
import com.fai88m.attendancemanagementsystem.utils.DateTimeUtils;
import com.google.android.material.card.MaterialCardView;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.ViewHolder> {

    public interface ReadStateListener {
        boolean isRead(String notificationId);
        void onNotificationRead(String notificationId);
    }

    private final List<NotificationModel> list;
    private final Context context;
    private final ReadStateListener readStateListener;
    private final Set<Integer> expandedPositions = new HashSet<>();

    public NotificationAdapter(Context context, List<NotificationModel> list,
                               ReadStateListener readStateListener) {
        this.context = context;
        this.list = list;
        this.readStateListener = readStateListener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_notification, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        NotificationModel notification = list.get(position);
        boolean isRead = isRead(notification.getNotificationId());
        boolean expanded = expandedPositions.contains(position);

        holder.senderName.setText(displaySender(notification));
        holder.timeText.setText(formatTime(notification.getTimestamp()));
        holder.tvTitle.setText(nonEmpty(notification.getTitle(), "Announcement"));
        holder.tvMessage.setText(nonEmpty(notification.getMessage(), ""));
        holder.tvMessage.setMaxLines(expanded ? Integer.MAX_VALUE : 2);
        holder.statusDot.setVisibility(isRead ? View.GONE : View.VISIBLE);
        holder.btnReadMore.setText(expanded ? "Show Less" : "Read More");
        holder.expandIcon.setRotation(expanded ? 180f : 0f);

        if (notification.isUrgent()) {
            holder.card.setStrokeWidth(2);
            holder.card.setStrokeColor(context.getColor(R.color.error));
        } else {
            holder.card.setStrokeWidth(1);
            holder.card.setStrokeColor(context.getColor(R.color.outline_variant));
        }

        View.OnClickListener toggle = v -> {
            if (expandedPositions.contains(position)) {
                expandedPositions.remove(position);
            } else {
                expandedPositions.add(position);
                markRead(notification.getNotificationId());
            }
            notifyItemChanged(position);
        };
        holder.btnReadMore.setOnClickListener(toggle);
        holder.expandIcon.setOnClickListener(toggle);
        holder.itemView.setOnClickListener(v -> {
            markRead(notification.getNotificationId());
            notifyItemChanged(position);
        });
    }

    private String displaySender(NotificationModel notification) {
        String name = nonEmpty(notification.getSenderName(), "");
        if (!name.isEmpty()) {
            String role = formatRole(notification.getSenderRole());
            return role.isEmpty() ? name : name + " • " + role;
        }
        return "School Administration";
    }

    private String formatRole(String role) {
        if (role == null || role.trim().isEmpty()) {
            return "";
        }
        String value = role.trim();
        if ("admin".equalsIgnoreCase(value)) {
            return "Admin";
        }
        if ("teacher".equalsIgnoreCase(value)) {
            return "Teacher";
        }
        return value.substring(0, 1).toUpperCase(Locale.ROOT) + value.substring(1).toLowerCase(Locale.ROOT);
    }

    private String formatTime(long timestamp) {
        String relative = DateTimeUtils.formatNotificationRelative(timestamp);
        String absolute = DateTimeUtils.formatNotificationDateTime(timestamp);
        if (absolute.isEmpty()) {
            return relative;
        }
        if (relative.equals(absolute) || relative.isEmpty()) {
            return absolute;
        }
        return relative + "\n" + absolute;
    }

    private boolean isRead(String notificationId) {
        return readStateListener == null || readStateListener.isRead(notificationId);
    }

    private void markRead(String notificationId) {
        if (readStateListener != null) {
            readStateListener.onNotificationRead(notificationId);
        }
    }

    private String nonEmpty(String value, String fallback) {
        return value == null || value.trim().isEmpty() ? fallback : value.trim();
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        final MaterialCardView card;
        final View statusDot;
        final TextView senderName;
        final TextView timeText;
        final TextView tvTitle;
        final TextView tvMessage;
        final TextView btnReadMore;
        final ImageView expandIcon;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            card = (MaterialCardView) itemView;
            statusDot = itemView.findViewById(R.id.statusDot);
            senderName = itemView.findViewById(R.id.senderName);
            timeText = itemView.findViewById(R.id.timeText);
            tvTitle = itemView.findViewById(R.id.noticeTitle);
            tvMessage = itemView.findViewById(R.id.noticeBody);
            btnReadMore = itemView.findViewById(R.id.btnReadMore);
            expandIcon = itemView.findViewById(R.id.expandIcon);
        }
    }
}
