package com.fai88m.attendancemanagementsystem.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.fai88m.attendancemanagementsystem.ui.admin.AdminDashboardActivity;
import com.fai88m.attendancemanagementsystem.ui.student.StudentDashboardActivity;
import com.fai88m.attendancemanagementsystem.ui.teacher.TeacherDashboardActivity;
import com.fai88m.attendancemanagementsystem.utils.SecurityUtils;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class SetupSecondFactorActivity extends com.fai88m.attendancemanagementsystem.BaseActivity {

    private EditText passwordInput;
    private EditText confirmInput;
    private String role;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        role = getIntent().getStringExtra("role");

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(48, 64, 48, 48);

        TextView title = new TextView(this);
        title.setText("Create Private Password");
        title.setTextSize(24);
        title.setTextColor(0xFF191C1E);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("This password is known only to you and is required after your main login.");
        subtitle.setPadding(0, 12, 0, 24);
        root.addView(subtitle);

        passwordInput = new EditText(this);
        passwordInput.setHint("Private password");
        passwordInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        root.addView(passwordInput);

        confirmInput = new EditText(this);
        confirmInput.setHint("Confirm private password");
        confirmInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        root.addView(confirmInput);

        MaterialButton save = new MaterialButton(this);
        save.setText("Save and Continue");
        save.setOnClickListener(v -> saveSecondFactor());
        root.addView(save);

        setContentView(root);
    }

    private void saveSecondFactor() {
        String password = passwordInput.getText().toString().trim();
        String confirm = confirmInput.getText().toString().trim();
        if (password.length() < 6) {
            passwordInput.setError("Use at least 6 characters");
            return;
        }
        if (!password.equals(confirm)) {
            confirmInput.setError("Passwords do not match");
            return;
        }
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) {
            finish();
            return;
        }

        String salt = SecurityUtils.newSalt();
        Map<String, Object> update = new HashMap<>();
        update.put("secondFactorSalt", salt);
        update.put("secondFactorHash", SecurityUtils.hashSecondFactor(password, salt));
        update.put("secondFactorEnabled", true);
        update.put("secondFactorRequired", true);

        FirebaseFirestore.getInstance().collection("Users").document(uid).update(update)
                .addOnSuccessListener(unused -> redirect())
                .addOnFailureListener(error ->
                        Toast.makeText(this, error.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void redirect() {
        Intent intent;
        if ("teacher".equals(role)) {
            intent = new Intent(this, TeacherDashboardActivity.class);
        } else if ("student".equals(role)) {
            intent = new Intent(this, StudentDashboardActivity.class);
        } else {
            intent = new Intent(this, AdminDashboardActivity.class);
        }
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
