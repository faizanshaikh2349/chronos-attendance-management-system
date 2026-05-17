package com.fai88m.attendancemanagementsystem.ui.student;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.fai88m.attendancemanagementsystem.R;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

public class StudentMainContentFragment extends Fragment {

    private FirebaseFirestore db;
    private ListenerRegistration attendanceListener;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_student_main_content, container, false);
        db = FirebaseFirestore.getInstance();

        MaterialCardView attendanceCard = view.findViewById(R.id.student_card_attendance);
        MaterialCardView notificationCard = view.findViewById(R.id.student_card_notification);
        attendanceCard.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AttendanceViewActivity.class)));
        notificationCard.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), NotificationListActivity.class)));

        loadStudentData(view);
        return view;
    }

    private void loadStudentData(View view) {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) {
            return;
        }

        TextView percentText = view.findViewById(R.id.tvAttendancePercent);
        TextView label = view.findViewById(R.id.tvAttendanceLabel);
        TextView presentText = view.findViewById(R.id.tvDaysPresent);
        TextView absentText = view.findViewById(R.id.tvDaysAbsent);
        TextView className = view.findViewById(R.id.className);
        TextView professor = view.findViewById(R.id.professor);
        TextView classroomId = view.findViewById(R.id.tvClassroomId);
        TextView teacherLabel = view.findViewById(R.id.tvTeacherLabel);
        ProgressBar progress = view.findViewById(R.id.attendanceProgress);

        db.collection("Users").document(uid).get()
                .addOnSuccessListener(document -> {
                    className.setText(nonEmpty(document.getString("className"), "Assigned Class"));
                    String uniqueId = document.getString("classroomUniqueId");
                    classroomId.setText(nonEmpty(uniqueId, "Class"));
                    String classId = document.getString("classId");
                    if (classId != null && !classId.isEmpty()) {
                        db.collection("Classrooms").document(classId).get()
                                .addOnSuccessListener(classDoc -> {
                                    String teacherId = classDoc.getString("teacherId");
                                    String teacherName = classDoc.getString("teacherName");
                                    if (teacherName != null && !teacherName.trim().isEmpty()) {
                                        professor.setText(teacherName.trim());
                                        teacherLabel.setText("Teacher: " + teacherName.trim());
                                    } else if (teacherId != null && !teacherId.isEmpty()) {
                                        db.collection("Users").document(teacherId).get()
                                                .addOnSuccessListener(teacherDoc -> {
                                                    String name = nonEmpty(teacherDoc.getString("name"), "Teacher");
                                                    professor.setText(name);
                                                    teacherLabel.setText("Teacher: " + name);
                                                });
                                    }
                                });
                    }
                });

        if (attendanceListener != null) {
            attendanceListener.remove();
        }
        attendanceListener = db.collection("Attendance")
                .whereEqualTo("studentId", uid)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        if (isAdded()) {
                            Toast.makeText(requireContext(), error.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                        return;
                    }
                    int total = snapshot == null ? 0 : snapshot.size();
                    int present = 0;
                    if (snapshot != null) {
                        for (com.google.firebase.firestore.DocumentSnapshot document : snapshot) {
                            if ("present".equals(document.getString("status"))) {
                                present++;
                            }
                        }
                    }
                    int absent = Math.max(total - present, 0);
                    int percent = total == 0 ? 0 : Math.round((present * 100f) / total);
                    progress.setProgress(percent);
                    percentText.setText(percent + "%");
                    label.setText(attendanceLabel(percent, total));
                    presentText.setText(String.valueOf(present));
                    absentText.setText(String.valueOf(absent));
                });
    }

    private String attendanceLabel(int percent, int total) {
        if (total == 0) {
            return "NO DATA";
        }
        if (percent >= 90) {
            return "EXCELLENCE";
        }
        if (percent >= 75) {
            return "GOOD";
        }
        if (percent >= 60) {
            return "AVERAGE";
        }
        return "LOW";
    }

    private String nonEmpty(String value, String fallback) {
        return value == null || value.trim().isEmpty() ? fallback : value.trim();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (attendanceListener != null) {
            attendanceListener.remove();
        }
    }
}
