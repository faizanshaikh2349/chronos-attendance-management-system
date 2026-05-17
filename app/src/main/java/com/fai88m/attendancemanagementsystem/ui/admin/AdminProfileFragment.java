package com.fai88m.attendancemanagementsystem.ui.admin;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.fragment.app.Fragment;

import com.fai88m.attendancemanagementsystem.R;
import com.fai88m.attendancemanagementsystem.ui.auth.LoginActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.fai88m.attendancemanagementsystem.utils.AccountDeletionHelper;
import com.fai88m.attendancemanagementsystem.utils.ProfileImageManager;

public class AdminProfileFragment extends Fragment {

    private FirebaseFirestore db;
    private ListenerRegistration teacherListener;
    private ListenerRegistration classListener;
    private String adminOwnerId = "";
    private ShapeableImageView profileImageView;
    private final ActivityResultLauncher<String[]> imagePickerLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), this::handleImageSelected);

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_admin_profile, container, false);

        db = FirebaseFirestore.getInstance();

        TextView name = view.findViewById(R.id.tvAdminName);
        TextView email = view.findViewById(R.id.tvAdminEmail);
        TextView role = view.findViewById(R.id.tvAdminRole);
        TextView teachers = view.findViewById(R.id.tvProfileTeacherCount);
        TextView classes = view.findViewById(R.id.tvProfileClassCount);
        profileImageView = view.findViewById(R.id.ivAdminProfile);
        MaterialButton logout = view.findViewById(R.id.btnAdminLogout);
        MaterialButton delete = view.findViewById(R.id.btnAdminDelete);

        loadProfile(name, email, role);
        listenForCounts(teachers, classes);
        ProfileImageManager.loadInto(profileImageView, R.drawable.ic_principle_headshot);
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

    private void loadProfile(TextView name, TextView email, TextView role) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            name.setText("Admin");
            email.setText("");
            role.setText("Role: Admin");
            return;
        }

        email.setText(user.getEmail());
        adminOwnerId = user.getUid();
        db.collection("Users").document(user.getUid()).get()
                .addOnSuccessListener(document -> {
                    String displayName = document.getString("name");
                    String displayRole = document.getString("role");
                    name.setText(displayName == null || displayName.trim().isEmpty()
                            ? "Admin"
                            : displayName.trim());
                    role.setText("Role: " + (displayRole == null ? "admin" : displayRole));
                })
                .addOnFailureListener(error -> showError(error.getMessage()));
    }

    private void listenForCounts(TextView teachers, TextView classes) {
        teacherListener = db.collection("Users")
                .whereEqualTo("role", "teacher")
                .whereEqualTo("adminOwnerId", adminOwnerId)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        showError(error.getMessage());
                        return;
                    }
                    teachers.setText(String.valueOf(snapshot == null ? 0 : snapshot.size()));
                });

        classListener = db.collection("Classrooms")
                .whereEqualTo("adminOwnerId", adminOwnerId)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        showError(error.getMessage());
                        return;
                    }
                    classes.setText(String.valueOf(snapshot == null ? 0 : snapshot.size()));
                });
    }

    private void showError(String message) {
        if (isAdded()) {
            Toast.makeText(requireContext(), message == null ? "Unable to load profile" : message,
                    Toast.LENGTH_SHORT).show();
        }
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
        ProfileImageManager.loadInto(profileImageView, R.drawable.ic_principle_headshot);
        ShapeableImageView headerImage = requireActivity().findViewById(R.id.profileImg);
        ProfileImageManager.loadInto(headerImage, R.drawable.ic_principle_headshot);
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
