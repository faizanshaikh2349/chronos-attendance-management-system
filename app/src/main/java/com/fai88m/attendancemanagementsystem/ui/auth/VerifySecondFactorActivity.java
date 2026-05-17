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

public class VerifySecondFactorActivity extends com.fai88m.attendancemanagementsystem.BaseActivity {

    private EditText passwordInput;
    private String role;
    private String salt;
    private String expectedHash;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        role = getIntent().getStringExtra("role");
        salt = getIntent().getStringExtra("salt");
        expectedHash = getIntent().getStringExtra("hash");

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(48, 64, 48, 48);

        TextView title = new TextView(this);
        title.setText("Enter Private Password");
        title.setTextSize(24);
        title.setTextColor(0xFF191C1E);
        root.addView(title);

        passwordInput = new EditText(this);
        passwordInput.setHint("Private password");
        passwordInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        passwordInput.setPadding(0, 24, 0, 16);
        root.addView(passwordInput);

        MaterialButton verify = new MaterialButton(this);
        verify.setText("Continue");
        verify.setOnClickListener(v -> verify());
        root.addView(verify);

        setContentView(root);
    }

    private void verify() {
        String entered = passwordInput.getText().toString().trim();
        String enteredHash = SecurityUtils.hashSecondFactor(entered, salt == null ? "" : salt);
        if (!enteredHash.equals(expectedHash)) {
            Toast.makeText(this, "Private password is incorrect", Toast.LENGTH_SHORT).show();
            return;
        }
        redirect();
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

    @Override
    public void onBackPressed() {
        FirebaseAuth.getInstance().signOut();
        super.onBackPressed();
    }
}
