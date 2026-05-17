package com.fai88m.attendancemanagementsystem.ui.student;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.fragment.app.Fragment;

import com.fai88m.attendancemanagementsystem.R;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.fai88m.attendancemanagementsystem.utils.ProfileImageManager;

public class StudentDashboardActivity extends com.fai88m.attendancemanagementsystem.BaseActivity {

    private ShapeableImageView profileImageView;
    private BottomNavigationView bottomNav;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_dashboard);

        profileImageView = findViewById(R.id.profileImage);
        TextView headerName = findViewById(R.id.tvStudentHeaderName);
        ImageButton notifications = findViewById(R.id.btnStudentNotifications);
        bottomNav = findViewById(R.id.bottomNav);

        loadHeaderName(headerName);
        notifications.setOnClickListener(v ->
                startActivity(new Intent(this, NotificationListActivity.class)));
        profileImageView.setOnClickListener(v -> bottomNav.setSelectedItemId(R.id.nav_profile));

        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_home) {
                showFragment(new StudentMainContentFragment());
                return true;
            } else if (id == R.id.nav_profile) {
                showFragment(new StudentProfileFragment());
                return true;
            }
            return false;
        });

        if (savedInstanceState == null) {
            bottomNav.setSelectedItemId(getIntent().getBooleanExtra("openProfile", false)
                    ? R.id.nav_profile
                    : R.id.nav_home);
        }
    }

    private void loadHeaderName(TextView headerName) {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) {
            headerName.setText("Hey, Student!");
            return;
        }
        FirebaseFirestore.getInstance().collection("Users").document(uid).get()
                .addOnSuccessListener(document -> {
                    String name = document.getString("name");
                    headerName.setText("Hey, " + (name == null || name.trim().isEmpty()
                            ? "Student"
                            : name.trim()) + "!");
                });
    }

    private void showFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.student_fragment_container, fragment)
                .commit();
    }

    @Override
    protected void onResume() {
        super.onResume();
        ProfileImageManager.loadInto(profileImageView, R.drawable.ic_person);
    }
}
