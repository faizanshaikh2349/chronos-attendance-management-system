package com.fai88m.attendancemanagementsystem.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.fai88m.attendancemanagementsystem.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.WriteBatch;

import java.util.HashMap;
import java.util.Map;

public class RegisterActivity extends com.fai88m.attendancemanagementsystem.BaseActivity {

    private EditText nameInput;
    private EditText emailInput;
    private EditText passwordInput;
    private EditText uniqueIdInput;
    private EditText rollNoInput;
    private AutoCompleteTextView roleInput;
    private TextView uniqueIdLabel;
    private TextView rollNoLabel;
    private TextInputLayout rollNoLayout;
    private MaterialButton registerButton;
    private FirebaseAuth auth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        nameInput = findViewById(R.id.reg_name);
        emailInput = findViewById(R.id.reg_email);
        passwordInput = findViewById(R.id.reg_password);
        uniqueIdInput = findViewById(R.id.reg_unique_id);
        rollNoInput = findViewById(R.id.reg_roll_no);
        roleInput = findViewById(R.id.roleSpinner);
        uniqueIdLabel = findViewById(R.id.tvUniqueIdHint);
        rollNoLabel = findViewById(R.id.tvRollNoHint);
        rollNoLayout = findViewById(R.id.layoutRollNo);
        registerButton = findViewById(R.id.btnRegister);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                new String[]{"admin", "teacher", "student"}
        );
        roleInput.setAdapter(adapter);
        roleInput.setText("admin", false);
        updateFieldVisibility("admin");

        roleInput.setOnItemClickListener((parent, view, position, id) ->
                updateFieldVisibility(roleInput.getText().toString().trim().toLowerCase()));
        registerButton.setOnClickListener(v -> registerUser());
    }

    private void updateFieldVisibility(String role) {
        if ("student".equals(role)) {
            uniqueIdLabel.setText("Enter Classroom Unique ID");
            rollNoLabel.setVisibility(View.VISIBLE);
            rollNoLayout.setVisibility(View.VISIBLE);
        } else if ("teacher".equals(role)) {
            uniqueIdLabel.setText("Enter Admin Unique ID");
            rollNoLabel.setVisibility(View.GONE);
            rollNoLayout.setVisibility(View.GONE);
            rollNoInput.setText("");
        } else {
            uniqueIdLabel.setText("Create Admin Unique ID");
            rollNoLabel.setVisibility(View.GONE);
            rollNoLayout.setVisibility(View.GONE);
            rollNoInput.setText("");
        }
    }

    private void registerUser() {
        String role = roleInput.getText().toString().trim().toLowerCase();
        String name = valueOf(nameInput);
        String email = valueOf(emailInput);
        String password = valueOf(passwordInput);
        String uniqueId = normalizeId(valueOf(uniqueIdInput));
        String rollNo = valueOf(rollNoInput);

        if (name.isEmpty() || email.isEmpty() || password.isEmpty() || uniqueId.isEmpty()) {
            Toast.makeText(this, "Enter all required fields", Toast.LENGTH_SHORT).show();
            return;
        }
        if ("student".equals(role) && rollNo.isEmpty()) {
            rollNoInput.setError("Roll number is required");
            return;
        }

        registerButton.setEnabled(false);
        if ("admin".equals(role)) {
            registerAdmin(name, email, password, uniqueId);
        } else if ("teacher".equals(role)) {
            registerTeacher(name, email, password, uniqueId);
        } else {
            registerStudent(name, email, password, uniqueId, rollNo);
        }
    }

    private void registerAdmin(String name, String email, String password, String adminUniqueId) {
        db.collection("Users")
                .whereEqualTo("adminUniqueId", adminUniqueId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (!snapshot.isEmpty()) {
                        showError("Admin Unique ID already exists");
                        return;
                    }
                    auth.createUserWithEmailAndPassword(email, password)
                            .addOnSuccessListener(result -> {
                                String uid = result.getUser().getUid();
                                Map<String, Object> user = new HashMap<>();
                                user.put("userId", uid);
                                user.put("name", name);
                                user.put("email", email);
                                user.put("role", "admin");
                                user.put("adminUniqueId", adminUniqueId);
                                user.put("adminOwnerId", uid);
                                user.put("createdBy", uid);
                                saveUserAndGoToLogin(uid, user);
                            })
                            .addOnFailureListener(error -> showError(error.getMessage()));
                })
                .addOnFailureListener(error -> showError(error.getMessage()));
    }

    private void registerTeacher(String name, String email, String password, String adminUniqueId) {
        db.collection("Users")
                .whereEqualTo("role", "admin")
                .whereEqualTo("adminUniqueId", adminUniqueId)
                .limit(1)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot.isEmpty()) {
                        showError("Please enter valid Unique Admin ID");
                        return;
                    }
                    DocumentSnapshot admin = snapshot.getDocuments().get(0);
                    auth.createUserWithEmailAndPassword(email, password)
                            .addOnSuccessListener(result -> {
                                String uid = result.getUser().getUid();
                                Map<String, Object> user = new HashMap<>();
                                user.put("userId", uid);
                                user.put("name", name);
                                user.put("email", email);
                                user.put("role", "teacher");
                                user.put("adminUniqueId", adminUniqueId);
                                user.put("adminOwnerId", admin.getId());
                                user.put("assignedClassId", "");
                                user.put("assignedClassName", "");
                                saveUserAndGoToLogin(uid, user);
                            })
                            .addOnFailureListener(error -> showError(error.getMessage()));
                })
                .addOnFailureListener(error -> showError(error.getMessage()));
    }

    private void registerStudent(String name, String email, String password, String classroomUniqueId, String rollNo) {
        db.collection("Classrooms")
                .whereEqualTo("classroomUniqueId", classroomUniqueId)
                .limit(1)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot.isEmpty()) {
                        showError("Please enter the valid classroom ID");
                        return;
                    }
                    DocumentSnapshot classroom = snapshot.getDocuments().get(0);
                    auth.createUserWithEmailAndPassword(email, password)
                            .addOnSuccessListener(result -> {
                                String uid = result.getUser().getUid();
                                Map<String, Object> user = new HashMap<>();
                                user.put("userId", uid);
                                user.put("name", name);
                                user.put("email", email);
                                user.put("role", "student");
                                user.put("rollNo", rollNo);
                                user.put("classId", classroom.getId());
                                user.put("className", classroom.getString("className"));
                                user.put("classroomUniqueId", classroomUniqueId);
                                user.put("teacherId", classroom.getString("teacherId"));
                                user.put("adminOwnerId", classroom.getString("adminOwnerId"));
                                user.put("adminUniqueId", classroom.getString("adminUniqueId"));

                                Map<String, Object> student = new HashMap<>(user);
                                student.put("studentId", uid);

                                WriteBatch batch = db.batch();
                                batch.set(db.collection("Users").document(uid), user);
                                batch.set(db.collection("Students").document(uid), student);
                                batch.commit()
                                        .addOnSuccessListener(unused -> completeRegistration())
                                        .addOnFailureListener(error -> showError(error.getMessage()));
                            })
                            .addOnFailureListener(error -> showError(error.getMessage()));
                })
                .addOnFailureListener(error -> showError(error.getMessage()));
    }

    private void saveUserAndGoToLogin(String uid, Map<String, Object> user) {
        db.collection("Users").document(uid).set(user)
                .addOnSuccessListener(unused -> completeRegistration())
                .addOnFailureListener(error -> showError(error.getMessage()));
    }

    private void completeRegistration() {
        auth.signOut();
        Toast.makeText(this, "Registration successful. Please login.", Toast.LENGTH_SHORT).show();
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }

    private void showError(String message) {
        registerButton.setEnabled(true);
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private String valueOf(EditText input) {
        return input.getText() == null ? "" : input.getText().toString().trim();
    }

    private String normalizeId(String value) {
        return value == null ? "" : value.trim().toUpperCase();
    }
}
