package com.fai88m.attendancemanagementsystem.ui.admin;

import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.fai88m.attendancemanagementsystem.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class AddTeacherActivity extends com.fai88m.attendancemanagementsystem.BaseActivity {

    private TextInputEditText nameInput;
    private TextInputEditText emailInput;
    private TextInputEditText passwordInput;
    private MaterialButton createButton;
    private FirebaseAuth secondaryAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_teacher);

        db = FirebaseFirestore.getInstance();
        secondaryAuth = getSecondaryAuth();
        ensureAdmin();

        ImageButton back = findViewById(R.id.btnBack);
        nameInput = findViewById(R.id.etTeacherName);
        emailInput = findViewById(R.id.etTeacherEmail);
        passwordInput = findViewById(R.id.etTeacherPassword);
        createButton = findViewById(R.id.btnCreateTeacher);

        back.setOnClickListener(v -> finish());
        createButton.setOnClickListener(v -> createTeacher());
    }

    private void ensureAdmin() {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) {
            finish();
            return;
        }
        db.collection("Users").document(uid).get()
                .addOnSuccessListener(document -> {
                    if (!"admin".equals(document.getString("role"))) {
                        Toast.makeText(this, "Only admin can create teachers", Toast.LENGTH_SHORT).show();
                        finish();
                    }
                })
                .addOnFailureListener(error -> finish());
    }

    private FirebaseAuth getSecondaryAuth() {
        FirebaseApp secondaryApp;
        try {
            secondaryApp = FirebaseApp.getInstance("teacherCreation");
        } catch (IllegalStateException ignored) {
            FirebaseOptions options = FirebaseOptions.fromResource(this);
            secondaryApp = FirebaseApp.initializeApp(this, options, "teacherCreation");
        }
        return FirebaseAuth.getInstance(secondaryApp);
    }

    private void createTeacher() {
        String name = valueOf(nameInput);
        String email = valueOf(emailInput);
        String password = valueOf(passwordInput);

        if (name.isEmpty()) {
            nameInput.setError("Name is required");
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

        createButton.setEnabled(false);
        secondaryAuth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    String uid = result.getUser().getUid();
                    Map<String, Object> teacher = new HashMap<>();
                    teacher.put("userId", uid);
                    teacher.put("name", name);
                    teacher.put("email", email);
                    teacher.put("role", "teacher");
                    teacher.put("assignedClassId", "");
                    teacher.put("assignedClassName", "");
                    teacher.put("createdBy", FirebaseAuth.getInstance().getUid());
                    teacher.put("secondFactorRequired", true);
                    teacher.put("secondFactorEnabled", false);

                    db.collection("Users").document(uid).set(teacher)
                            .addOnSuccessListener(unused -> {
                                secondaryAuth.signOut();
                                Toast.makeText(this, "Teacher added successfully", Toast.LENGTH_SHORT).show();
                                setResult(RESULT_OK);
                                finish();
                            })
                            .addOnFailureListener(this::showError);
                })
                .addOnFailureListener(this::showError);
    }

    private void showError(Exception error) {
        createButton.setEnabled(true);
        Toast.makeText(this, error.getMessage(), Toast.LENGTH_SHORT).show();
    }

    private String valueOf(TextInputEditText input) {
        return input.getText() == null ? "" : input.getText().toString().trim();
    }
}
