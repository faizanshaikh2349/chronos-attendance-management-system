package com.fai88m.attendancemanagementsystem.ui.auth;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.view.animation.AccelerateDecelerateInterpolator;

import androidx.appcompat.app.AppCompatActivity;
import com.fai88m.attendancemanagementsystem.R;
import com.fai88m.attendancemanagementsystem.ui.admin.AdminDashboardActivity;
import com.fai88m.attendancemanagementsystem.ui.student.StudentDashboardActivity;
import com.fai88m.attendancemanagementsystem.ui.teacher.TeacherDashboardActivity;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class SplashActivity extends AppCompatActivity {

    private static final long MIN_SPLASH_DURATION_MS = 2400L;
    private static final long PROGRESS_DURATION_MS = 2200L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private long splashStartMs;
    private boolean progressFinished;
    private boolean navigationResolved;
    private Intent pendingIntent;
    private ValueAnimator progressAnimator;
    private ObjectAnimator footerPulseAnimator;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        splashStartMs = System.currentTimeMillis();

        View brandContainer = findViewById(R.id.brand_container);
        View loaderContainer = findViewById(R.id.loader_container);
        View secureLabel = findViewById(R.id.tv_secure_logging);
        LinearProgressIndicator progress = findViewById(R.id.splash_progress);

        progress.setIndeterminate(false);
        progress.setMax(100);
        progress.setProgress(0);

        startEnterAnimations(brandContainer, loaderContainer, secureLabel);
        startProgressAnimation(progress);
        resolveNavigation();
    }

    private void startEnterAnimations(View brandContainer, View loaderContainer, View secureLabel) {
        Animation brandEnter = AnimationUtils.loadAnimation(this, R.anim.splash_brand_enter);
        brandContainer.startAnimation(brandEnter);

        Animation loaderEnter = AnimationUtils.loadAnimation(this, R.anim.splash_loader_enter);
        loaderContainer.startAnimation(loaderEnter);

        secureLabel.setAlpha(0.6f);
        footerPulseAnimator = ObjectAnimator.ofFloat(secureLabel, View.ALPHA, 0.55f, 1f);
        footerPulseAnimator.setDuration(900);
        footerPulseAnimator.setRepeatCount(ValueAnimator.INFINITE);
        footerPulseAnimator.setRepeatMode(ValueAnimator.REVERSE);
        footerPulseAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
        footerPulseAnimator.setStartDelay(700);
        footerPulseAnimator.start();
    }

    private void startProgressAnimation(LinearProgressIndicator progress) {
        progressAnimator = ValueAnimator.ofInt(0, 100);
        progressAnimator.setDuration(PROGRESS_DURATION_MS);
        progressAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
        progressAnimator.addUpdateListener(animation ->
                progress.setProgress((int) animation.getAnimatedValue()));
        progressAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                progressFinished = true;
                tryNavigate();
            }
        });
        progressAnimator.start();
    }

    private void resolveNavigation() {
        FirebaseAuth auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() == null) {
            onNavigationReady(new Intent(this, LoginActivity.class));
            return;
        }

        FirebaseFirestore.getInstance()
                .collection("Users")
                .document(auth.getCurrentUser().getUid())
                .get()
                .addOnSuccessListener(document -> {
                    String role = document.getString("role");
                    Intent intent;
                    if ("admin".equals(role)) {
                        intent = new Intent(this, AdminDashboardActivity.class);
                    } else if ("teacher".equals(role)) {
                        intent = new Intent(this, TeacherDashboardActivity.class);
                    } else {
                        intent = new Intent(this, StudentDashboardActivity.class);
                    }
                    onNavigationReady(intent);
                })
                .addOnFailureListener(error -> {
                    auth.signOut();
                    onNavigationReady(new Intent(this, LoginActivity.class));
                });
    }

    private void onNavigationReady(Intent intent) {
        navigationResolved = true;
        pendingIntent = intent;
        tryNavigate();
    }

    private void tryNavigate() {
        if (!navigationResolved || !progressFinished || pendingIntent == null) {
            return;
        }

        long elapsed = System.currentTimeMillis() - splashStartMs;
        long remaining = MIN_SPLASH_DURATION_MS - elapsed;
        if (remaining > 0) {
            handler.postDelayed(this::tryNavigate, remaining);
            return;
        }

        View root = findViewById(android.R.id.content);
        root.animate()
                .alpha(0f)
                .setDuration(280)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .withEndAction(() -> {
                    startActivity(pendingIntent);
                    overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
                    finish();
                })
                .start();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (progressAnimator != null) {
            progressAnimator.cancel();
        }
        if (footerPulseAnimator != null) {
            footerPulseAnimator.cancel();
        }
        super.onDestroy();
    }
}
