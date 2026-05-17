package com.fai88m.attendancemanagementsystem.ui.teacher;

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
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.fai88m.attendancemanagementsystem.R;
import com.fai88m.attendancemanagementsystem.adapter.AttendanceHistoryAdapter;
import com.fai88m.attendancemanagementsystem.model.AttendanceHistoryItem;
import com.fai88m.attendancemanagementsystem.utils.AttendanceSummaryHelper;
import com.fai88m.attendancemanagementsystem.utils.Constants;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TeacherMainContentFragment extends Fragment {

    private FirebaseFirestore db;
    private ListenerRegistration studentListener;
    private ListenerRegistration attendanceListener;
    private ListenerRegistration historyListener;
    private String assignedClassId = "";
    private String assignedClassName = "";
    private final List<AttendanceHistoryItem> historyItems = new ArrayList<>();
    private AttendanceHistoryAdapter historyAdapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_teacher_main_content, container, false);
        db = FirebaseFirestore.getInstance();

        TextView greeting = view.findViewById(R.id.tvTeacherGreeting);
        TextView date = view.findViewById(R.id.tvTodayDate);
        TextView assignedClass = view.findViewById(R.id.tvAssignedClass);
        TextView totalStudents = view.findViewById(R.id.tvTotalStudents);
        TextView attendanceStatus = view.findViewById(R.id.tvAttendanceStatus);
        TextView attendanceAlertTitle = view.findViewById(R.id.tvAttendanceAlertTitle);
        TextView quickReport = view.findViewById(R.id.tvQuickReport);
        TextView weeklySummary = view.findViewById(R.id.tvWeeklyAttendanceSummary);
        TextView markSubtitle = view.findViewById(R.id.tvMarkAttendanceSubtitle);
        TextView manageSubtitle = view.findViewById(R.id.tvManageStudentsSubtitle);
        TextView classroomsSubtitle = view.findViewById(R.id.tvMyClassroomsSubtitle);
        TextView noHistory = view.findViewById(R.id.tvNoAttendanceHistory);
        View historyCard = view.findViewById(R.id.cardAttendanceHistory);
        ProgressBar weeklyProgress = view.findViewById(R.id.progressWeeklyAttendance);
        MaterialCardView attendanceCard = view.findViewById(R.id.teacher_card_markAttendance);
        MaterialCardView studentsCard = view.findViewById(R.id.teacher_card_manageStudents);
        MaterialCardView noticeCard = view.findViewById(R.id.teacher_card_sendNotice);
        MaterialCardView classroomsCard = view.findViewById(R.id.teacher_card_myClassrooms);
        RecyclerView historyRecycler = view.findViewById(R.id.rvAttendanceHistory);

        date.setText(new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(new Date()));
        historyRecycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        historyAdapter = new AttendanceHistoryAdapter(historyItems);
        historyRecycler.setAdapter(historyAdapter);

        attendanceCard.setOnClickListener(v -> openClassAction(AttendanceActivity.class));
        studentsCard.setOnClickListener(v -> openClassAction(StudentListActivity.class));
        noticeCard.setOnClickListener(v -> openClassAction(NoticeActivity.class));
        classroomsCard.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), TeacherClassroomListActivity.class)));
        view.findViewById(R.id.tvViewAllHistory).setOnClickListener(v -> openClassAction(AttendanceActivity.class));

        loadTeacher(greeting, assignedClass, totalStudents, attendanceStatus, attendanceAlertTitle,
                quickReport, weeklySummary, weeklyProgress, markSubtitle, manageSubtitle,
                classroomsSubtitle, noHistory, historyCard);
        return view;
    }

    private void loadTeacher(TextView greeting, TextView assignedClass, TextView totalStudents,
                             TextView attendanceStatus, TextView attendanceAlertTitle,
                             TextView quickReport, TextView weeklySummary, ProgressBar weeklyProgress,
                             TextView markSubtitle, TextView manageSubtitle, TextView classroomsSubtitle,
                             TextView noHistory, View historyCard) {
        String teacherId = FirebaseAuth.getInstance().getUid();
        if (teacherId == null) {
            greeting.setText("Good Morning, Teacher");
            assignedClass.setText("Assigned: No class");
            return;
        }

        db.collection("Users").document(teacherId).get()
                .addOnSuccessListener(document -> {
                    String name = document.getString("name");
                    greeting.setText("Good Morning, " + (isBlank(name) ? "Teacher" : name.trim()));
                    assignedClassId = value(document.getString("assignedClassId"));
                    assignedClassName = value(document.getString("assignedClassName"));
                    if (assignedClassId.isEmpty()) {
                        loadFirstAssignedClass(teacherId, assignedClass, totalStudents, attendanceStatus,
                                attendanceAlertTitle, quickReport, weeklySummary, weeklyProgress,
                                markSubtitle, manageSubtitle, classroomsSubtitle, noHistory, historyCard);
                    } else {
                        bindClassContext(assignedClass, markSubtitle, manageSubtitle, classroomsSubtitle);
                        listenForStudents(totalStudents);
                        listenForTodayAttendance(attendanceStatus, attendanceAlertTitle, quickReport, weeklyProgress);
                        listenForClassAttendanceHistory(weeklySummary, weeklyProgress, noHistory, historyCard);
                    }
                })
                .addOnFailureListener(error -> showError(error.getMessage()));
    }

    private void loadFirstAssignedClass(String teacherId, TextView assignedClass, TextView totalStudents,
                                        TextView attendanceStatus, TextView attendanceAlertTitle,
                                        TextView quickReport, TextView weeklySummary, ProgressBar weeklyProgress,
                                        TextView markSubtitle, TextView manageSubtitle,
                                        TextView classroomsSubtitle, TextView noHistory, View historyCard) {
        db.collection("Classrooms").whereEqualTo("teacherId", teacherId).limit(1).get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot.isEmpty()) {
                        assignedClass.setText("Assigned: No class");
                        totalStudents.setText("0");
                        attendanceAlertTitle.setText("NO CLASS");
                        attendanceStatus.setText("N/A");
                        quickReport.setText("Assign a class to begin");
                        weeklySummary.setText("No weekly data available");
                        weeklyProgress.setProgress(0);
                        markSubtitle.setText("Select a classroom first");
                        manageSubtitle.setText("Select a classroom first");
                        classroomsSubtitle.setText("Open your assigned classrooms");
                        noHistory.setVisibility(View.VISIBLE);
                        historyCard.setVisibility(View.GONE);
                        return;
                    }
                    assignedClassId = snapshot.getDocuments().get(0).getId();
                    assignedClassName = value(snapshot.getDocuments().get(0).getString("className"));
                    bindClassContext(assignedClass, markSubtitle, manageSubtitle, classroomsSubtitle);
                    listenForStudents(totalStudents);
                    listenForTodayAttendance(attendanceStatus, attendanceAlertTitle, quickReport, weeklyProgress);
                    listenForClassAttendanceHistory(weeklySummary, weeklyProgress, noHistory, historyCard);
                })
                .addOnFailureListener(error -> showError(error.getMessage()));
    }

    private void bindClassContext(TextView assignedClass, TextView markSubtitle, TextView manageSubtitle,
                                  TextView classroomsSubtitle) {
        String classLabel = nonEmpty(assignedClassName, "Class");
        assignedClass.setText("Assigned: " + classLabel);
        markSubtitle.setText("Start class roll call for " + classLabel);
        manageSubtitle.setText("View and add students in " + classLabel);
        classroomsSubtitle.setText("Switch or open " + classLabel);
    }

    private void listenForStudents(TextView totalStudents) {
        if (studentListener != null) {
            studentListener.remove();
        }
        studentListener = db.collection("Students")
                .whereEqualTo("classId", assignedClassId)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        showError(error.getMessage());
                        return;
                    }
                    totalStudents.setText(String.valueOf(snapshot == null ? 0 : snapshot.size()));
                });
    }

    private void listenForTodayAttendance(TextView status, TextView alertTitle, TextView quickReport,
                                          ProgressBar weeklyProgress) {
        if (attendanceListener != null) {
            attendanceListener.remove();
        }
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        attendanceListener = db.collection("Attendance")
                .whereEqualTo("classId", assignedClassId)
                .whereEqualTo("date", today)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        showError(error.getMessage());
                        return;
                    }
                    int total = snapshot == null ? 0 : snapshot.size();
                    int present = 0;
                    if (snapshot != null) {
                        for (DocumentSnapshot document : snapshot) {
                            if ("present".equals(document.getString("status"))) {
                                present++;
                            }
                        }
                    }
                    if (total == 0) {
                        alertTitle.setText("NOT MARKED");
                        status.setText("Today");
                        quickReport.setText("Attendance not marked today");
                        weeklyProgress.setProgress(0);
                    } else {
                        int percent = Math.round((present * 100f) / total);
                        alertTitle.setText("MARKED");
                        status.setText(percent + "%");
                        quickReport.setText(present + "/" + total + " present today");
                        weeklyProgress.setProgress(percent);
                    }
                });
    }

    private void listenForClassAttendanceHistory(TextView weeklySummary, ProgressBar weeklyProgress,
                                                 TextView noHistory, View historyCard) {
        if (historyListener != null) {
            historyListener.remove();
        }
        historyListener = db.collection("Attendance")
                .whereEqualTo("classId", assignedClassId)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        showError(error.getMessage());
                        return;
                    }
                    List<DocumentSnapshot> documents = snapshot == null
                            ? new ArrayList<>()
                            : snapshot.getDocuments();
                    int weeklyPercent = AttendanceSummaryHelper.weeklyPercent(documents);
                    weeklySummary.setText(weeklyPercent + "% average attendance this week");
                    weeklyProgress.setProgress(weeklyPercent);

                    historyItems.clear();
                    historyItems.addAll(AttendanceSummaryHelper.buildHistory(documents, 5));
                    historyAdapter.notifyDataSetChanged();
                    boolean hasHistory = !historyItems.isEmpty();
                    noHistory.setVisibility(hasHistory ? View.GONE : View.VISIBLE);
                    historyCard.setVisibility(hasHistory ? View.VISIBLE : View.GONE);
                });
    }

    private void openClassAction(Class<?> target) {
        if (assignedClassId == null || assignedClassId.isEmpty()) {
            startActivity(new Intent(requireContext(), TeacherClassroomListActivity.class));
            return;
        }
        Intent intent = new Intent(requireContext(), target);
        intent.putExtra(Constants.KEY_CLASS_ID, assignedClassId);
        intent.putExtra("className", assignedClassName);
        startActivity(intent);
    }

    private void showError(String message) {
        if (isAdded()) {
            Toast.makeText(requireContext(), message == null ? "Unable to load teacher data" : message,
                    Toast.LENGTH_SHORT).show();
        }
    }

    private String value(String text) {
        return text == null ? "" : text.trim();
    }

    private String nonEmpty(String text, String fallback) {
        return isBlank(text) ? fallback : text.trim();
    }

    private boolean isBlank(String text) {
        return text == null || text.trim().isEmpty();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (studentListener != null) {
            studentListener.remove();
        }
        if (attendanceListener != null) {
            attendanceListener.remove();
        }
        if (historyListener != null) {
            historyListener.remove();
        }
    }
}
