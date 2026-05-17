package com.fai88m.attendancemanagementsystem.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.fai88m.attendancemanagementsystem.R;
import com.fai88m.attendancemanagementsystem.model.AttendanceHistoryItem;
import com.google.android.material.card.MaterialCardView;

import java.util.List;

public class AttendanceHistoryAdapter extends RecyclerView.Adapter<AttendanceHistoryAdapter.ViewHolder> {

    private final List<AttendanceHistoryItem> items;

    public AttendanceHistoryAdapter(List<AttendanceHistoryItem> items) {
        this.items = items;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_attendance_history, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        AttendanceHistoryItem item = items.get(position);
        int percent = item.getPercent();
        holder.day.setText(item.getDayLabel());
        holder.detail.setText(item.getDate() + " • " + item.getPresent() + "/" + item.getTotal() + " Present");
        holder.badge.setText(percent + "%");

        boolean complete = item.getTotal() > 0 && item.getPresent() == item.getTotal();
        holder.badge.setBackgroundResource(complete
                ? R.drawable.bg_green_badge
                : R.drawable.bg_secondary_container);
        holder.icon.setImageResource(complete
                ? R.drawable.ic_check_circle
                : R.drawable.ic_pending_actions);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView day;
        final TextView detail;
        final TextView badge;
        final ImageView icon;
        final MaterialCardView iconCard;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            day = itemView.findViewById(R.id.tvHistoryDay);
            detail = itemView.findViewById(R.id.tvHistoryDetail);
            badge = itemView.findViewById(R.id.tvHistoryBadge);
            icon = itemView.findViewById(R.id.ivHistoryStatus);
            iconCard = itemView.findViewById(R.id.historyIconCard);
        }
    }
}
