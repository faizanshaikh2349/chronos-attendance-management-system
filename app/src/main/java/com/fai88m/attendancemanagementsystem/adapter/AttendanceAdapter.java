package com.fai88m.attendancemanagementsystem.adapter;

import android.view.*;
import android.widget.*;

import androidx.recyclerview.widget.RecyclerView;

import com.fai88m.attendancemanagementsystem.R;
import com.fai88m.attendancemanagementsystem.model.Student;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AttendanceAdapter extends RecyclerView.Adapter<AttendanceAdapter.ViewHolder> {

    List<Student> list;

    // store attendance temporarily
    public static Map<String, Boolean> attendanceMap = new HashMap<>();

    public AttendanceAdapter(List<Student> list) {
        this.list = list;
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_attendance, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {

        Student s = list.get(position);

        holder.tvName.setText(s.getName());

        holder.presentButton.setSelected(attendanceMap.getOrDefault(s.getStudentId(), false));
        holder.presentButton.setOnClickListener(v -> {
            boolean nextValue = !attendanceMap.getOrDefault(s.getStudentId(), false);
            attendanceMap.put(s.getStudentId(), nextValue);
            holder.presentButton.setSelected(nextValue);
        });
    }

    @Override
    public int getItemCount() { return list.size(); }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvName;
        Button presentButton;

        public ViewHolder(View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvStudentName);
            presentButton = itemView.findViewById(R.id.btnPresent);
        }
    }
}
