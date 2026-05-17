package com.fai88m.attendancemanagementsystem.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.fai88m.attendancemanagementsystem.R;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

public class AdminMainContentFragment extends Fragment {

    private FirebaseFirestore db;
    private ListenerRegistration teacherListener;
    private ListenerRegistration classListener;
    private String adminOwnerId = "";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_admin_main_content, container, false);

        db = FirebaseFirestore.getInstance();

        MaterialCardView classroomCard = view.findViewById(R.id.admin_card_classroom);
        MaterialCardView teacherCard = view.findViewById(R.id.admin_card_teacher);
        MaterialCardView notificationCard = view.findViewById(R.id.admin_card_notification);
        TextView greeting = view.findViewById(R.id.tvAdminGreeting);
        TextView teacherCount = view.findViewById(R.id.tvQuickTeacherCount);
        TextView classCount = view.findViewById(R.id.tvQuickClassCount);

        classroomCard.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), ClassroomListActivity.class)));
        teacherCard.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), TeacherListActivity.class)));
        notificationCard.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), NotificationActivity.class)));

        loadGreeting(greeting, teacherCount, classCount);
        return view;
    }

    private void loadGreeting(TextView greeting, TextView teacherCount, TextView classCount) {
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            greeting.setText("Hello, Admin");
            teacherCount.setText("0");
            classCount.setText("0");
            return;
        }

        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        db.collection("Users").document(uid).get()
                .addOnSuccessListener(document -> {
                    adminOwnerId = uid;
                    String name = document.getString("name");
                    greeting.setText(name == null || name.trim().isEmpty()
                            ? "Hello, Admin"
                            : "Hello, " + name.trim());
                    listenForCounts(teacherCount, classCount);
                })
                .addOnFailureListener(error -> {
                    greeting.setText("Hello, Admin");
                    teacherCount.setText("0");
                    classCount.setText("0");
                });
    }

    private void listenForCounts(TextView teacherCount, TextView classCount) {
        teacherListener = db.collection("Users")
                .whereEqualTo("role", "teacher")
                .whereEqualTo("adminOwnerId", adminOwnerId)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        showError(error.getMessage());
                        return;
                    }
                    teacherCount.setText(String.valueOf(snapshot == null ? 0 : snapshot.size()));
                });

        classListener = db.collection("Classrooms")
                .whereEqualTo("adminOwnerId", adminOwnerId)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        showError(error.getMessage());
                        return;
                    }
                    classCount.setText(String.valueOf(snapshot == null ? 0 : snapshot.size()));
                });
    }

    private void showError(String message) {
        if (isAdded()) {
            Toast.makeText(requireContext(), message == null ? "Unable to load admin data" : message,
                    Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (teacherListener != null) {
            teacherListener.remove();
        }
        if (classListener != null) {
            classListener.remove();
        }
    }
}
