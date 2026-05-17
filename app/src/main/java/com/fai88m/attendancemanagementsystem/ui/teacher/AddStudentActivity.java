package com.fai88m.attendancemanagementsystem.ui.teacher;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.Toast;

import com.fai88m.attendancemanagementsystem.R;
import com.fai88m.attendancemanagementsystem.utils.Constants;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.util.HashMap;
import java.util.Map;

public class AddStudentActivity extends com.fai88m.attendancemanagementsystem.BaseActivity {

    private EditText nameInput, rollInput, emailInput, passwordInput;
    private MaterialButton saveButton;
    private String classId;
    private String className;
    private String adminOwnerId = "";
    private String adminUniqueId = "";
    private String classroomUniqueId = "";
    private String teacherId = "";
    private FirebaseAuth secondaryAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_student);

        classId = getIntent().getStringExtra(Constants.KEY_CLASS_ID);
        className = getIntent().getStringExtra("className");
        if (classId == null || classId.trim().isEmpty()) {
            Toast.makeText(this, "Classroom not selected", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        db = FirebaseFirestore.getInstance();
        secondaryAuth = getSecondaryAuth();
        teacherId = FirebaseAuth.getInstance().getUid();

        nameInput = findViewById(R.id.etName);
        rollInput = findViewById(R.id.etRoll);
        emailInput = findViewById(R.id.etStudentEmail);
        passwordInput = findViewById(R.id.etStudentPassword);
        saveButton = findViewById(R.id.btnSave);
        saveButton.setOnClickListener(v -> createStudentAccount());

        loadClassroomContext();
        ensureTeacher();
    }

    private void loadClassroomContext() {
        db.collection("Classrooms").document(classId).get()
                .addOnSuccessListener(this::applyClassroomContext)
                .addOnFailureListener(error -> {
                    Toast.makeText(this, error.getMessage(), Toast.LENGTH_SHORT).show();
                    finish();
                });
    }

    private void applyClassroomContext(DocumentSnapshot classroom) {
        if (!classroom.exists()) {
            Toast.makeText(this, "Classroom not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        className = value(classroom.getString("className"));
        adminOwnerId = value(classroom.getString("adminOwnerId"));
        adminUniqueId = value(classroom.getString("adminUniqueId"));
        classroomUniqueId = value(classroom.getString("classroomUniqueId"));
        String assignedTeacher = value(classroom.getString("teacherId"));
        if (!assignedTeacher.isEmpty()) {
            teacherId = assignedTeacher;
        }
    }

    private void ensureTeacher() {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) {
            finish();
            return;
        }
        db.collection("Users").document(uid).get()
                .addOnSuccessListener(document -> {
                    if (!"teacher".equals(document.getString("role"))) {
                        Toast.makeText(this, "Only teachers can create students", Toast.LENGTH_SHORT).show();
                        finish();
                    }
                })
                .addOnFailureListener(error -> finish());
    }

    private FirebaseAuth getSecondaryAuth() {
        FirebaseApp secondaryApp;
        try {
            secondaryApp = FirebaseApp.getInstance("studentCreation");
        } catch (IllegalStateException ignored) {
            FirebaseOptions options = FirebaseOptions.fromResource(this);
            secondaryApp = FirebaseApp.initializeApp(this, options, "studentCreation");
        }
        return FirebaseAuth.getInstance(secondaryApp);
    }

    private void createStudentAccount() {
        String name = valueOf(nameInput);
        String rollNo = valueOf(rollInput);
        String email = valueOf(emailInput);
        String password = valueOf(passwordInput);

        if (name.isEmpty()) {
            nameInput.setError("Student name is required");
            return;
        }
        if (rollNo.isEmpty()) {
            rollInput.setError("Roll number is required");
            return;
        }
        if (email.isEmpty()) {
            emailInput.setError("Email is required");
            return;
        }
        if (password.length() < 6) {
            passwordInput.setError("Use at least 6 characters");
            return;
        }

        saveButton.setEnabled(false);
        secondaryAuth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    String uid = result.getUser().getUid();
                    String creatorId = FirebaseAuth.getInstance().getUid();

                    Map<String, Object> student = new HashMap<>();
                    student.put("studentId", uid);
                    student.put("name", name);
                    student.put("rollNo", rollNo);
                    student.put("email", email);
                    student.put("classId", classId);
                    student.put("className", className);
                    student.put("classroomUniqueId", classroomUniqueId);
                    student.put("teacherId", teacherId);
                    student.put("adminOwnerId", adminOwnerId);
                    student.put("adminUniqueId", adminUniqueId);
                    student.put("createdBy", creatorId);
                    student.put("createdAt", System.currentTimeMillis());

                    Map<String, Object> user = new HashMap<>(student);
                    user.put("userId", uid);
                    user.put("role", "student");
                    user.put("secondFactorRequired", true);
                    user.put("secondFactorEnabled", false);

                    WriteBatch batch = db.batch();
                    batch.set(db.collection("Students").document(uid), student);
                    batch.set(db.collection("Users").document(uid), user);
                    batch.update(db.collection("Classrooms").document(classId),
                            "totalStudents", FieldValue.increment(1));
                    batch.commit()
                            .addOnSuccessListener(unused -> {
                                secondaryAuth.signOut();
                                Toast.makeText(this, "Student added successfully", Toast.LENGTH_SHORT).show();
                                setResult(RESULT_OK);
                                finish();
                            })
                            .addOnFailureListener(this::showError);
                })
                .addOnFailureListener(this::showError);
    }

    private void showError(Exception error) {
        saveButton.setEnabled(true);
        Toast.makeText(this, error.getMessage(), Toast.LENGTH_SHORT).show();
    }

    private String valueOf(EditText input) {
        return input.getText() == null ? "" : input.getText().toString().trim();
    }

    private String value(String text) {
        return text == null ? "" : text.trim();
    }
}
