package com.fai88m.attendancemanagementsystem.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.fai88m.attendancemanagementsystem.R;
import com.fai88m.attendancemanagementsystem.ui.admin.AdminDashboardActivity;
import com.fai88m.attendancemanagementsystem.ui.student.StudentDashboardActivity;
import com.fai88m.attendancemanagementsystem.ui.teacher.TeacherDashboardActivity;
import com.fai88m.attendancemanagementsystem.viewmodel.AuthViewModel;

public class LoginActivity extends com.fai88m.attendancemanagementsystem.BaseActivity {

    private EditText email;
    private EditText password;
    private ProgressBar progressBar;
    private AuthViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        if (viewModel.getCurrentUser() != null) {
            loadRoleAndRedirect(viewModel.getCurrentUser().getUid());
            return;
        }

        email = findViewById(R.id.etEmail);
        password = findViewById(R.id.etPassword);
        Button loginBtn = findViewById(R.id.loginBtn);
        progressBar = findViewById(R.id.progressBar);
        TextView goRegister = findViewById(R.id.goRegister);

        loginBtn.setOnClickListener(v -> attemptLogin());
        goRegister.setText("Need an account? Register");
        goRegister.setOnClickListener(v -> startActivity(new Intent(this, RegisterActivity.class)));

        viewModel.loginResult.observe(this, role -> {
            progressBar.setVisibility(View.GONE);
            if (role == null || viewModel.getCurrentUser() == null) {
                Toast.makeText(this, "Login failed", Toast.LENGTH_SHORT).show();
                return;
            }
            loadRoleAndRedirect(viewModel.getCurrentUser().getUid());
        });
    }

    private void attemptLogin() {
        String emailStr = email.getText().toString().trim();
        String passStr = password.getText().toString().trim();

        if (emailStr.isEmpty() || passStr.isEmpty()) {
            Toast.makeText(this, "Enter all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        viewModel.login(emailStr, passStr);
    }

    private void loadRoleAndRedirect(String uid) {
        com.google.firebase.firestore.FirebaseFirestore.getInstance()
                .collection("Users")
                .document(uid)
                .get()
                .addOnSuccessListener(document -> {
                    if (!document.exists()) {
                        Toast.makeText(this, "Account profile is missing", Toast.LENGTH_SHORT).show();
                        viewModel.logout();
                        return;
                    }
                    redirectUser(document.getString("role"));
                })
                .addOnFailureListener(error -> {
                    Toast.makeText(this, error.getMessage(), Toast.LENGTH_SHORT).show();
                    viewModel.logout();
                });
    }

    private void redirectUser(String role) {
        Intent intent;
        if ("admin".equals(role)) {
            intent = new Intent(this, AdminDashboardActivity.class);
        } else if ("teacher".equals(role)) {
            intent = new Intent(this, TeacherDashboardActivity.class);
        } else {
            intent = new Intent(this, StudentDashboardActivity.class);
        }
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
