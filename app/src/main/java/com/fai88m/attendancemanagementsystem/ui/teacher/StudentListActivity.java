package com.fai88m.attendancemanagementsystem.ui.teacher;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.fai88m.attendancemanagementsystem.R;
import com.fai88m.attendancemanagementsystem.adapter.StudentAdapter;
import com.fai88m.attendancemanagementsystem.model.Student;
import com.fai88m.attendancemanagementsystem.utils.Constants;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class StudentListActivity extends com.fai88m.attendancemanagementsystem.BaseActivity {

    private final List<Student> allStudents = new ArrayList<>();
    private final List<Student> visibleStudents = new ArrayList<>();
    private StudentAdapter adapter;
    private ListenerRegistration listenerRegistration;
    private String classId;
    private String className;

    private final ActivityResultLauncher<Intent> addStudentLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK) {
                    Toast.makeText(this, "Student list updated", Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_list);

        classId = getIntent().getStringExtra(Constants.KEY_CLASS_ID);
        className = getIntent().getStringExtra("className");
        if (classId == null || classId.trim().isEmpty()) {
            Toast.makeText(this, "Classroom not selected", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        ImageButton back = findViewById(R.id.btnBack);
        TextView title = findViewById(R.id.tvClassTitle);
        EditText search = findViewById(R.id.etSearchStudent);
        RecyclerView recyclerView = findViewById(R.id.recyclerViewStudents);
        MaterialButton attendance = findViewById(R.id.btnAttendance);
        MaterialButton notice = findViewById(R.id.btnNotice);
        FloatingActionButton addStudent = findViewById(R.id.fabAddStudent);

        title.setText(className == null || className.trim().isEmpty() ? "My Class" : className.trim());
        back.setOnClickListener(v -> finish());
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new StudentAdapter(visibleStudents, this);
        recyclerView.setAdapter(adapter);

        attendance.setOnClickListener(v -> openWithClass(AttendanceActivity.class));
        notice.setOnClickListener(v -> openWithClass(NoticeActivity.class));
        addStudent.setOnClickListener(v -> {
            Intent intent = new Intent(this, AddStudentActivity.class);
            intent.putExtra(Constants.KEY_CLASS_ID, classId);
            intent.putExtra("className", className);
            addStudentLauncher.launch(intent);
        });

        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterStudents(s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        listenForStudents();
    }

    private void openWithClass(Class<?> target) {
        Intent intent = new Intent(this, target);
        intent.putExtra(Constants.KEY_CLASS_ID, classId);
        intent.putExtra("className", className);
        startActivity(intent);
    }

    private void listenForStudents() {
        listenerRegistration = FirebaseFirestore.getInstance()
                .collection("Students")
                .whereEqualTo("classId", classId)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        Toast.makeText(this, error.getMessage(), Toast.LENGTH_SHORT).show();
                        return;
                    }
                    allStudents.clear();
                    if (snapshot != null) {
                        for (QueryDocumentSnapshot document : snapshot) {
                            Student student = document.toObject(Student.class);
                            student.setStudentId(document.getId());
                            allStudents.add(student);
                        }
                    }
                    filterStudents("");
                });
    }

    private void filterStudents(String query) {
        String needle = query == null ? "" : query.trim().toLowerCase(Locale.getDefault());
        visibleStudents.clear();
        for (Student student : allStudents) {
            String name = student.getName() == null ? "" : student.getName().toLowerCase(Locale.getDefault());
            String roll = student.getRollNo() == null ? "" : student.getRollNo().toLowerCase(Locale.getDefault());
            if (needle.isEmpty() || name.contains(needle) || roll.contains(needle)) {
                visibleStudents.add(student);
            }
        }
        adapter.notifyDataSetChanged();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (listenerRegistration != null) {
            listenerRegistration.remove();
        }
    }
}
