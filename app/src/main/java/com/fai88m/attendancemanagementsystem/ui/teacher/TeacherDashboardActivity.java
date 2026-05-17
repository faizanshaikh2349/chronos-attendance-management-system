package com.fai88m.attendancemanagementsystem.ui.teacher;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageButton;

import androidx.fragment.app.Fragment;

import com.fai88m.attendancemanagementsystem.R;
import com.fai88m.attendancemanagementsystem.ui.student.NotificationListActivity;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.imageview.ShapeableImageView;
import com.fai88m.attendancemanagementsystem.utils.ProfileImageManager;

public class TeacherDashboardActivity extends com.fai88m.attendancemanagementsystem.BaseActivity {

    private ShapeableImageView profileImageView;
    private BottomNavigationView bottomNavigation;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_teacher_dashboard);

        profileImageView = findViewById(R.id.profileImg);
        ImageButton notifications = findViewById(R.id.btnTeacherNotifications);
        bottomNavigation = findViewById(R.id.bottomNavigation);

        notifications.setOnClickListener(v ->
                startActivity(new Intent(this, NotificationListActivity.class)));
        profileImageView.setOnClickListener(v -> bottomNavigation.setSelectedItemId(R.id.nav_profile));

        bottomNavigation.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_home) {
                showFragment(new TeacherMainContentFragment());
                return true;
            } else if (id == R.id.nav_profile) {
                showFragment(new TeacherProfileFragment());
                return true;
            }
            return false;
        });

        if (savedInstanceState == null) {
            bottomNavigation.setSelectedItemId(getIntent().getBooleanExtra("openProfile", false)
                    ? R.id.nav_profile
                    : R.id.nav_home);
        }
    }

    private void showFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.teacher_fragment_container, fragment)
                .commit();
    }

    @Override
    protected void onResume() {
        super.onResume();
        ProfileImageManager.loadInto(profileImageView, R.drawable.ic_person);
    }
}
