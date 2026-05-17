package com.fai88m.attendancemanagementsystem.ui.teacher;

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
import com.fai88m.attendancemanagementsystem.utils.AccountDeletionHelper;
import com.fai88m.attendancemanagementsystem.utils.ProfileImageManager;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class TeacherProfileFragment extends Fragment {

    private FirebaseFirestore db;
    private ListenerRegistration studentListener;
    private ListenerRegistration attendanceListener;
    private ShapeableImageView profileImageView;
    private String activeClassId = "";
    private final ActivityResultLauncher<String[]> imagePickerLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), this::handleImageSelected);

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_teacher_profile, container, false);
        db = FirebaseFirestore.getInstance();

        TextView name = view.findViewById(R.id.tvTeacherName);
        TextView email = view.findViewById(R.id.tvTeacherEmail);
        TextView assignedClass = view.findViewById(R.id.tvTeacherClass);
        TextView students = view.findViewById(R.id.tvTeacherStudentCount);
        TextView marked = view.findViewById(R.id.tvTeacherAttendanceCount);
        profileImageView = view.findViewById(R.id.ivTeacherProfile);
        MaterialButton logout = view.findViewById(R.id.btnTeacherLogout);
        MaterialButton delete = view.findViewById(R.id.btnTeacherDelete);

        loadProfile(name, email, assignedClass, students, marked);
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

    private void loadProfile(TextView name, TextView email, TextView assignedClass,
                             TextView students, TextView marked) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            return;
        }

        email.setText(user.getEmail());
        db.collection("Users").document(user.getUid()).get()
                .addOnSuccessListener(document -> {
                    String displayName = document.getString("name");
                    String classId = value(document.getString("assignedClassId"));
                    String className = value(document.getString("assignedClassName"));

                    name.setText(displayName == null || displayName.trim().isEmpty()
                            ? "Teacher"
                            : displayName.trim());

                    if (!classId.isEmpty()) {
                        activeClassId = classId;
                        assignedClass.setText(className.isEmpty() ? "Assigned Class" : className);
                        listenForClassStats(activeClassId, students, marked);
                    } else {
                        resolveAssignedClass(user.getUid(), assignedClass, students, marked);
                    }
                })
                .addOnFailureListener(error -> showError(error.getMessage()));
    }

    private void resolveAssignedClass(String teacherId, TextView assignedClass,
                                      TextView students, TextView marked) {
        db.collection("Classrooms").whereEqualTo("teacherId", teacherId).limit(1).get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot.isEmpty()) {
                        assignedClass.setText("Unassigned");
                        students.setText("0");
                        marked.setText("0");
                        return;
                    }
                    activeClassId = snapshot.getDocuments().get(0).getId();
                    String className = value(snapshot.getDocuments().get(0).getString("className"));
                    assignedClass.setText(className.isEmpty() ? "Assigned Class" : className);
                    listenForClassStats(activeClassId, students, marked);
                })
                .addOnFailureListener(error -> showError(error.getMessage()));
    }

    private void listenForClassStats(String classId, TextView students, TextView marked) {
        if (studentListener != null) {
            studentListener.remove();
        }
        if (attendanceListener != null) {
            attendanceListener.remove();
        }

        studentListener = db.collection("Students")
                .whereEqualTo("classId", classId)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        showError(error.getMessage());
                        return;
                    }
                    students.setText(String.valueOf(snapshot == null ? 0 : snapshot.size()));
                });

        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        attendanceListener = db.collection("Attendance")
                .whereEqualTo("classId", classId)
                .whereEqualTo("date", today)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        showError(error.getMessage());
                        return;
                    }
                    marked.setText(String.valueOf(snapshot == null ? 0 : snapshot.size()));
                });
    }

    private String value(String value) {
        return value == null ? "" : value.trim();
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
        ProfileImageManager.loadInto(profileImageView, R.drawable.ic_person);
        ShapeableImageView headerImage = requireActivity().findViewById(R.id.profileImg);
        ProfileImageManager.loadInto(headerImage, R.drawable.ic_person);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (studentListener != null) {
            studentListener.remove();
        }
        if (attendanceListener != null) {
            attendanceListener.remove();
        }
    }
}
