package com.fai88m.attendancemanagementsystem.ui.admin;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.fai88m.attendancemanagementsystem.R;
import com.fai88m.attendancemanagementsystem.model.User;
import com.fai88m.attendancemanagementsystem.utils.Constants;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AddEditClassroomActivity extends com.fai88m.attendancemanagementsystem.BaseActivity {

    private TextInputEditText classNameInput;
    private TextInputEditText classroomUniqueIdInput;
    private EditText capacityInput;
    private TextView selectedTeacherView;
    private TextView previewTitle;
    private TextView previewStudents;
    private TextView previewClassroomId;
    private TextView previewTeacher;
    private FirebaseFirestore db;
    private String classId;
    private String selectedTeacherId = "";
    private String selectedTeacherName = "";
    private String originalTeacherId = "";
    private String originalClassroomUniqueId = "";
    private String adminOwnerId = "";
    private String adminUniqueId = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit_classroom);

        db = FirebaseFirestore.getInstance();
        classId = getIntent().getStringExtra(Constants.KEY_CLASS_ID);

        ImageButton back = findViewById(R.id.btnBack);
        classNameInput = findViewById(R.id.etClassName);
        classroomUniqueIdInput = findViewById(R.id.etClassroomUniqueId);
        capacityInput = findViewById(R.id.etStudentCapacity);
        ImageButton decrease = findViewById(R.id.btnDecreaseCapacity);
        ImageButton increase = findViewById(R.id.btnIncreaseCapacity);
        FrameLayout teacherSelector = findViewById(R.id.teacherSelector);
        MaterialButton save = findViewById(R.id.btnSaveClassroom);
        selectedTeacherView = findViewById(R.id.tvSelectedTeacher);
        previewTitle = findViewById(R.id.previewTitle);
        previewStudents = findViewById(R.id.previewStudents);
        previewClassroomId = findViewById(R.id.previewClassroomId);
        previewTeacher = findViewById(R.id.previewTeacher);

        back.setOnClickListener(v -> finish());
        teacherSelector.setOnClickListener(v -> showTeacherPicker());
        decrease.setOnClickListener(v -> changeCapacity(-1));
        increase.setOnClickListener(v -> changeCapacity(1));
        save.setOnClickListener(v -> saveClassroom());

        TextWatcher previewWatcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                updatePreview();
            }
            @Override public void afterTextChanged(Editable s) {}
        };
        classNameInput.addTextChangedListener(previewWatcher);
        classroomUniqueIdInput.addTextChangedListener(previewWatcher);
        capacityInput.addTextChangedListener(previewWatcher);

        loadAdminContext();
        if (classId == null) {
            capacityInput.setText("30");
            updatePreview();
        } else {
            loadClassroom();
        }
    }

    private void loadAdminContext() {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) {
            finish();
            return;
        }
        db.collection("Users").document(uid).get()
                .addOnSuccessListener(document -> {
                    adminOwnerId = uid;
                    adminUniqueId = valueOrEmpty(document.getString("adminUniqueId"));
                })
                .addOnFailureListener(error -> finish());
    }

    private void loadClassroom() {
        db.collection("Classrooms").document(classId).get()
                .addOnSuccessListener(document -> {
                    if (!document.exists()) {
                        Toast.makeText(this, "Classroom not found", Toast.LENGTH_SHORT).show();
                        finish();
                        return;
                    }
                    classNameInput.setText(document.getString("className"));
                    classroomUniqueIdInput.setText(document.getString("classroomUniqueId"));
                    originalClassroomUniqueId = valueOrEmpty(document.getString("classroomUniqueId"));
                    Long capacity = document.getLong("totalStudents");
                    capacityInput.setText(String.valueOf(capacity == null ? 0 : capacity));
                    selectedTeacherId = valueOrEmpty(document.getString("teacherId"));
                    originalTeacherId = selectedTeacherId;
                    selectedTeacherName = valueOrEmpty(document.getString("teacherName"));
                    selectedTeacherView.setText(selectedTeacherName.isEmpty()
                            ? "Select a teacher..."
                            : selectedTeacherName);
                    adminOwnerId = valueOrEmpty(document.getString("adminOwnerId"));
                    adminUniqueId = valueOrEmpty(document.getString("adminUniqueId"));
                    updatePreview();
                })
                .addOnFailureListener(error ->
                        Toast.makeText(this, error.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void showTeacherPicker() {
        db.collection("Users")
                .whereEqualTo("role", "teacher")
                .whereEqualTo("adminOwnerId", adminOwnerId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    List<User> teachers = new ArrayList<>();
                    List<String> labels = new ArrayList<>();
                    labels.add("Unassigned");
                    for (QueryDocumentSnapshot document : snapshot) {
                        User teacher = document.toObject(User.class);
                        teacher.setUserId(document.getId());
                        teachers.add(teacher);
                        labels.add(teacher.getName() + " (" + teacher.getEmail() + ")");
                    }

                    new AlertDialog.Builder(this)
                            .setTitle("Assign Teacher")
                            .setItems(labels.toArray(new String[0]), (dialog, which) -> {
                                if (which == 0) {
                                    selectedTeacherId = "";
                                    selectedTeacherName = "";
                                    selectedTeacherView.setText("Select a teacher...");
                                } else {
                                    User teacher = teachers.get(which - 1);
                                    selectedTeacherId = teacher.getUserId();
                                    selectedTeacherName = teacher.getName();
                                    selectedTeacherView.setText(selectedTeacherName);
                                }
                                updatePreview();
                            })
                            .show();
                })
                .addOnFailureListener(error ->
                        Toast.makeText(this, error.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void changeCapacity(int delta) {
        int current = parseCapacity();
        capacityInput.setText(String.valueOf(Math.max(0, current + delta)));
    }

    private void saveClassroom() {
        String name = valueOrEmpty(classNameInput.getText() == null ? null : classNameInput.getText().toString());
        String classroomUniqueId = valueOrEmpty(classroomUniqueIdInput.getText() == null ? null : classroomUniqueIdInput.getText().toString()).toUpperCase();
        int capacity = parseCapacity();

        if (name.isEmpty()) {
            classNameInput.setError("Class name is required");
            return;
        }
        if (classroomUniqueId.isEmpty()) {
            classroomUniqueIdInput.setError("Unique classroom ID is required");
            return;
        }
        if (capacity <= 0) {
            capacityInput.setError("Capacity must be greater than 0");
            return;
        }

        db.collection("Classrooms")
                .whereEqualTo("classroomUniqueId", classroomUniqueId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    for (QueryDocumentSnapshot document : snapshot) {
                        if (classId == null || !document.getId().equals(classId)) {
                            classroomUniqueIdInput.setError("Classroom Unique ID already exists");
                            return;
                        }
                    }
                    writeClassroom(name, classroomUniqueId, capacity);
                })
                .addOnFailureListener(error ->
                        Toast.makeText(this, error.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void writeClassroom(String name, String classroomUniqueId, int capacity) {
        DocumentReference reference = classId == null
                ? db.collection("Classrooms").document()
                : db.collection("Classrooms").document(classId);

        Map<String, Object> classroom = new HashMap<>();
        classroom.put("classId", reference.getId());
        classroom.put("className", name);
        classroom.put("classroomUniqueId", classroomUniqueId);
        classroom.put("totalStudents", capacity);
        classroom.put("teacherId", selectedTeacherId);
        classroom.put("teacherName", selectedTeacherName);
        classroom.put("adminOwnerId", adminOwnerId);
        classroom.put("adminUniqueId", adminUniqueId);

        reference.set(classroom)
                .addOnSuccessListener(unused -> syncTeacherAssignment(reference.getId(), name, classroomUniqueId))
                .addOnFailureListener(error ->
                        Toast.makeText(this, error.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void syncTeacherAssignment(String savedClassId, String savedClassName, String classroomUniqueId) {
        WriteBatch batch = db.batch();
        String teacherIdForStudents = selectedTeacherId;

        if (!originalTeacherId.isEmpty() && !originalTeacherId.equals(selectedTeacherId)) {
            batch.update(db.collection("Users").document(originalTeacherId),
                    "assignedClassId", "",
                    "assignedClassName", "");
        }

        if (!selectedTeacherId.isEmpty()) {
            batch.update(db.collection("Users").document(selectedTeacherId),
                    "assignedClassId", savedClassId,
                    "assignedClassName", savedClassName);
        }

        db.collection("Users")
                .whereEqualTo("classId", savedClassId)
                .get()
                .addOnSuccessListener(userSnapshot ->
                        db.collection("Students")
                                .whereEqualTo("classId", savedClassId)
                                .get()
                                .addOnSuccessListener(studentSnapshot -> {
                                    for (QueryDocumentSnapshot document : userSnapshot) {
                                        batch.update(document.getReference(),
                                                "className", savedClassName,
                                                "classroomUniqueId", classroomUniqueId,
                                                "teacherId", teacherIdForStudents);
                                    }
                                    for (QueryDocumentSnapshot document : studentSnapshot) {
                                        batch.update(document.getReference(),
                                                "className", savedClassName,
                                                "classroomUniqueId", classroomUniqueId,
                                                "teacherId", teacherIdForStudents);
                                    }
                                    commitBatch(batch);
                                })
                                .addOnFailureListener(error ->
                                        Toast.makeText(this, error.getMessage(), Toast.LENGTH_SHORT).show()))
                .addOnFailureListener(error ->
                        Toast.makeText(this, error.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void commitBatch(WriteBatch batch) {
        batch.commit()
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this,
                            classId == null
                                    ? "Classroom created successfully"
                                    : "Classroom updated successfully",
                            Toast.LENGTH_SHORT).show();
                    setResult(RESULT_OK);
                    finish();
                })
                .addOnFailureListener(error ->
                        Toast.makeText(this, error.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void updatePreview() {
        String name = valueOrEmpty(classNameInput.getText() == null ? null : classNameInput.getText().toString());
        String classroomId = valueOrEmpty(classroomUniqueIdInput.getText() == null ? null : classroomUniqueIdInput.getText().toString()).toUpperCase();
        previewTitle.setText(name.isEmpty() ? "New Classroom" : name);
        previewStudents.setText(parseCapacity() + " Students");
        previewClassroomId.setText("ID: " + (classroomId.isEmpty() ? "CLASS101" : classroomId));
        previewTeacher.setText(selectedTeacherName.isEmpty() ? "Unassigned" : selectedTeacherName);
    }

    private int parseCapacity() {
        try {
            return Integer.parseInt(capacityInput.getText().toString().trim());
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    private String valueOrEmpty(String value) {
        return value == null ? "" : value.trim();
    }
}
