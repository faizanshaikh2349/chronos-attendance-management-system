package com.fai88m.attendancemanagementsystem.ui.student;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.fragment.app.Fragment;

import com.fai88m.attendancemanagementsystem.R;
import com.fai88m.attendancemanagementsystem.ui.auth.LoginActivity;
import com.fai88m.attendancemanagementsystem.utils.AccountDeletionHelper;
import com.fai88m.attendancemanagementsystem.utils.ProfileImageManager;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

public class StudentProfileFragment extends Fragment {

    private ShapeableImageView profileImageView;
    private ListenerRegistration attendanceListener;
    private final ActivityResultLauncher<String[]> imagePickerLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), this::handleImageSelected);

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_student_profile, container, false);

        TextView name = view.findViewById(R.id.tvStudentProfileName);
        TextView email = view.findViewById(R.id.tvStudentProfileEmail);
        TextView classInfo = view.findViewById(R.id.tvStudentProfileClass);
        TextView attendancePercent = view.findViewById(R.id.tvProfileAttendancePercent);
        TextView presentDays = view.findViewById(R.id.tvProfilePresentDays);
        TextView absentDays = view.findViewById(R.id.tvProfileAbsentDays);
        profileImageView = view.findViewById(R.id.ivStudentProfile);
        MaterialButton logout = view.findViewById(R.id.btnStudentLogout);
        MaterialButton delete = view.findViewById(R.id.btnStudentDelete);

        loadProfile(name, email, classInfo);
        listenForAttendance(attendancePercent, presentDays, absentDays);
        ProfileImageManager.loadInto(profileImageView, R.drawable.ic_person);
        profileImageView.setOnClickListener(v -> imagePickerLauncher.launch(new String[]{"image/*"}));
        logout.setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            Intent intent = new Intent(requireContext(), LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });
        delete.setOnClickListener(v -> AccountDeletionHelper.startDeletionFlow(this));

        return view;
    }

    private void loadProfile(TextView name, TextView email, TextView classInfo) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            return;
        }
        email.setText(user.getEmail());
        FirebaseFirestore.getInstance().collection("Users").document(user.getUid()).get()
                .addOnSuccessListener(document -> {
                    name.setText(nonEmpty(document.getString("name"), "Student"));
                    String className = nonEmpty(document.getString("className"), "No class");
                    String rollNo = nonEmpty(document.getString("rollNo"), "N/A");
                    classInfo.setText(className + " • Roll " + rollNo);
                });
    }

    private void listenForAttendance(TextView percentView, TextView presentView, TextView absentView) {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) {
            return;
        }
        attendanceListener = FirebaseFirestore.getInstance()
                .collection("Attendance")
                .whereEqualTo("studentId", uid)
                .addSnapshotListener((snapshot, error) -> {
                    if (!isAdded() || error != null) {
                        return;
                    }
                    int total = snapshot == null ? 0 : snapshot.size();
                    int present = 0;
                    if (snapshot != null) {
                        for (com.google.firebase.firestore.DocumentSnapshot document : snapshot) {
                            if ("present".equals(document.getString("status"))) {
                                present++;
                            }
                        }
                    }
                    int absent = Math.max(total - present, 0);
                    int percent = total == 0 ? 0 : Math.round((present * 100f) / total);
                    percentView.setText(percent + "%");
                    presentView.setText(String.valueOf(present));
                    absentView.setText(String.valueOf(absent));
                });
    }

    private String nonEmpty(String value, String fallback) {
        return value == null || value.trim().isEmpty() ? fallback : value.trim();
    }

    private void handleImageSelected(Uri uri) {
        if (uri == null || !isAdded()) {
            return;
        }
        final int flags = Intent.FLAG_GRANT_READ_URI_PERMISSION;
        try {
            requireContext().getContentResolver().takePersistableUriPermission(uri, flags);
        } catch (SecurityException ignored) {
        }
        ProfileImageManager.saveProfileImage(requireContext(), uri);
        ProfileImageManager.loadInto(profileImageView, R.drawable.ic_person);
        ShapeableImageView headerImage = requireActivity().findViewById(R.id.profileImage);
        ProfileImageManager.loadInto(headerImage, R.drawable.ic_person);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (attendanceListener != null) {
            attendanceListener.remove();
        }
    }
}
