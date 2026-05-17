package com.fai88m.attendancemanagementsystem.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageButton;

import androidx.fragment.app.Fragment;

import com.fai88m.attendancemanagementsystem.R;
import com.fai88m.attendancemanagementsystem.utils.ProfileImageManager;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class AdminDashboardActivity extends com.fai88m.attendancemanagementsystem.BaseActivity {

    private ShapeableImageView profileImageView;
    private BottomNavigationView bottomNav;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_dashboard);

        profileImageView = findViewById(R.id.profileImg);
        ImageButton notificationsButton = findViewById(R.id.btnHeaderNotifications);
        bottomNav = findViewById(R.id.bottomNav);

        notificationsButton.setOnClickListener(v ->
                startActivity(new Intent(this, NotificationActivity.class)));
        profileImageView.setOnClickListener(v -> bottomNav.setSelectedItemId(R.id.nav_profile));

        bottomNav.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_home) {
                showFragment(new AdminMainContentFragment());
                return true;
            } else if (itemId == R.id.nav_profile) {
                showFragment(new AdminProfileFragment());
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

    private void showFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.admin_fragment_container, fragment)
                .commit();
    }

    @Override
    protected void onResume() {
        super.onResume();
        ProfileImageManager.loadInto(profileImageView, R.drawable.ic_principle_headshot);
    }
}
