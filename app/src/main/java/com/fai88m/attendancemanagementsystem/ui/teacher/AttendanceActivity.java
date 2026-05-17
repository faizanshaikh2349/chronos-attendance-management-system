package com.fai88m.attendancemanagementsystem.ui.teacher;

import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.fai88m.attendancemanagementsystem.R;
import com.fai88m.attendancemanagementsystem.adapter.AttendanceAdapter;
import com.fai88m.attendancemanagementsystem.model.Student;
import com.fai88m.attendancemanagementsystem.utils.Constants;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.firestore.WriteBatch;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AttendanceActivity extends com.fai88m.attendancemanagementsystem.BaseActivity {

    private final List<Student> students = new ArrayList<>();
    private AttendanceAdapter adapter;
    private FirebaseFirestore db;
    private String classId;
    private String date;
    private MaterialButton submitButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_attendance);

        classId = getIntent().getStringExtra(Constants.KEY_CLASS_ID);
        if (classId == null || classId.trim().isEmpty()) {
            Toast.makeText(this, "Classroom not selected", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        db = FirebaseFirestore.getInstance();
        date = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());

        ImageButton back = findViewById(R.id.btnBack);
        TextView dateText = findViewById(R.id.tvDate);
        RecyclerView recyclerView = findViewById(R.id.attendanceRecyclerView);
        submitButton = findViewById(R.id.btnSubmit);

        back.setOnClickListener(v -> finish());
        dateText.setText("Date: " + date);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new AttendanceAdapter(students);
        recyclerView.setAdapter(adapter);
        submitButton.setOnClickListener(v -> saveAttendance());

        loadStudents();
    }

    private void loadStudents() {
        AttendanceAdapter.attendanceMap.clear();
        db.collection("Students")
                .whereEqualTo("classId", classId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    students.clear();
                    for (QueryDocumentSnapshot document : snapshot) {
                        Student student = document.toObject(Student.class);
                        student.setStudentId(document.getId());
                        students.add(student);
                    }
                    adapter.notifyDataSetChanged();
                    loadExistingAttendance();
                })
                .addOnFailureListener(error ->
                        Toast.makeText(this, error.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void loadExistingAttendance() {
        db.collection("Attendance")
                .whereEqualTo("classId", classId)
                .whereEqualTo("date", date)
                .get()
                .addOnSuccessListener(snapshot -> {
                    for (QueryDocumentSnapshot document : snapshot) {
                        String studentId = document.getString("studentId");
                        String status = document.getString("status");
                        if (studentId != null) {
                            AttendanceAdapter.attendanceMap.put(studentId, "present".equals(status));
                        }
                    }
                    adapter.notifyDataSetChanged();
                });
    }

    private void saveAttendance() {
        if (students.isEmpty()) {
            Toast.makeText(this, "No students to mark", Toast.LENGTH_SHORT).show();
            return;
        }

        WriteBatch batch = db.batch();
        String teacherId = FirebaseAuth.getInstance().getUid();

        for (Student student : students) {
            boolean isPresent = AttendanceAdapter.attendanceMap.getOrDefault(student.getStudentId(), false);
            Map<String, Object> attendance = new HashMap<>();
            attendance.put("attendanceId", classId + "_" + date + "_" + student.getStudentId());
            attendance.put("studentId", student.getStudentId());
            attendance.put("studentName", student.getName());
            attendance.put("classId", classId);
            attendance.put("date", date);
            attendance.put("status", isPresent ? "present" : "absent");
            attendance.put("teacherId", teacherId == null ? "" : teacherId);
            attendance.put("updatedAt", System.currentTimeMillis());

            batch.set(db.collection("Attendance")
                            .document(classId + "_" + date + "_" + student.getStudentId()),
                    attendance,
                    SetOptions.merge());
        }

        submitButton.setEnabled(false);
        batch.commit()
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this, "Attendance saved", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(error -> {
                    submitButton.setEnabled(true);
                    Toast.makeText(this, error.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }
}
