package com.fai88m.attendancemanagementsystem.utils;

import android.app.AlertDialog;
import android.content.Intent;
import android.text.InputType;
import android.widget.EditText;
import android.widget.Toast;

import androidx.fragment.app.Fragment;

import com.fai88m.attendancemanagementsystem.ui.auth.LoginActivity;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.WriteBatch;

public class AccountDeletionHelper {

    private AccountDeletionHelper() {}

    public static void startDeletionFlow(Fragment fragment) {
        if (fragment.getContext() == null) {
            return;
        }

        EditText passwordInput = new EditText(fragment.requireContext());
        passwordInput.setHint("Enter password");
        passwordInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);

        new AlertDialog.Builder(fragment.requireContext())
                .setTitle("Delete Account")
                .setMessage("Enter your password to continue.")
                .setView(passwordInput)
                .setPositiveButton("Verify", (dialog, which) ->
                        verifyPassword(fragment, passwordInput.getText().toString().trim()))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private static void verifyPassword(Fragment fragment, String password) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null || user.getEmail() == null) {
            return;
        }
        if (password.isEmpty()) {
            Toast.makeText(fragment.requireContext(), "Password is required", Toast.LENGTH_SHORT).show();
            return;
        }

        user.reauthenticate(EmailAuthProvider.getCredential(user.getEmail(), password))
                .addOnSuccessListener(unused -> confirmDeletion(fragment, user))
                .addOnFailureListener(error ->
                        Toast.makeText(fragment.requireContext(), "Incorrect password", Toast.LENGTH_SHORT).show());
    }

    private static void confirmDeletion(Fragment fragment, FirebaseUser user) {
        new AlertDialog.Builder(fragment.requireContext())
                .setTitle("Confirm Deletion")
                .setMessage("Do you really want to permanently delete this account?")
                .setPositiveButton("Yes, Delete", (dialog, which) -> deleteAccount(fragment, user))
                .setNegativeButton("No", null)
                .show();
    }

    private static void deleteAccount(Fragment fragment, FirebaseUser user) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("Users").document(user.getUid()).get()
                .addOnSuccessListener(document -> cascadeDelete(fragment, user, document))
                .addOnFailureListener(error ->
                        Toast.makeText(fragment.requireContext(), error.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private static void cascadeDelete(Fragment fragment, FirebaseUser user, DocumentSnapshot document) {
        String role = document.getString("role");
        if ("admin".equals(role)) {
            deleteAdmin(fragment, user);
        } else if ("teacher".equals(role)) {
            deleteTeacher(fragment, user);
        } else {
            deleteStudent(fragment, user);
        }
    }

    private static void deleteAdmin(Fragment fragment, FirebaseUser user) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("Users").whereEqualTo("adminOwnerId", user.getUid()).get()
                .addOnSuccessListener(users ->
                        db.collection("Classrooms").whereEqualTo("adminOwnerId", user.getUid()).get()
                                .addOnSuccessListener(classrooms ->
                                        db.collection("Students").whereEqualTo("adminOwnerId", user.getUid()).get()
                                                .addOnSuccessListener(students -> {
                                                    WriteBatch batch = db.batch();
                                                    deleteQueryDocs(batch, users);
                                                    deleteQueryDocs(batch, classrooms);
                                                    deleteQueryDocs(batch, students);
                                                    batch.delete(db.collection("Users").document(user.getUid()));
                                                    commitAndDeleteAuth(fragment, user, batch);
                                                })));
    }

    private static void deleteTeacher(Fragment fragment, FirebaseUser user) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("Classrooms").whereEqualTo("teacherId", user.getUid()).get()
                .addOnSuccessListener(classrooms ->
                        db.collection("Students").whereEqualTo("teacherId", user.getUid()).get()
                                .addOnSuccessListener(students -> {
                                    WriteBatch batch = db.batch();
                                    for (QueryDocumentSnapshot classroom : classrooms) {
                                        batch.update(classroom.getReference(),
                                                "teacherId", "",
                                                "teacherName", "");
                                    }
                                    for (QueryDocumentSnapshot student : students) {
                                        batch.update(student.getReference(), "teacherId", "");
                                    }
                                    batch.delete(db.collection("Users").document(user.getUid()));
                                    commitAndDeleteAuth(fragment, user, batch);
                                }));
    }

    private static void deleteStudent(Fragment fragment, FirebaseUser user) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("Attendance").whereEqualTo("studentId", user.getUid()).get()
                .addOnSuccessListener(attendance -> {
                    WriteBatch batch = db.batch();
                    deleteQueryDocs(batch, attendance);
                    batch.delete(db.collection("Users").document(user.getUid()));
                    batch.delete(db.collection("Students").document(user.getUid()));
                    commitAndDeleteAuth(fragment, user, batch);
                });
    }

    private static void deleteQueryDocs(WriteBatch batch, QuerySnapshot snapshot) {
        for (QueryDocumentSnapshot document : snapshot) {
            batch.delete(document.getReference());
        }
    }

    private static void commitAndDeleteAuth(Fragment fragment, FirebaseUser user, WriteBatch batch) {
        batch.commit()
                .addOnSuccessListener(unused ->
                        user.delete()
                                .addOnSuccessListener(deleteUnused -> {
                                    ProfileImageManager.clearProfileImage(fragment.requireContext());
                                    FirebaseAuth.getInstance().signOut();
                                    Toast.makeText(fragment.requireContext(), "Account deleted successfully", Toast.LENGTH_SHORT).show();
                                    Intent intent = new Intent(fragment.requireContext(), LoginActivity.class);
                                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                    fragment.startActivity(intent);
                                })
                                .addOnFailureListener(error ->
                                        Toast.makeText(fragment.requireContext(), error.getMessage(), Toast.LENGTH_SHORT).show()))
                .addOnFailureListener(error ->
                        Toast.makeText(fragment.requireContext(), error.getMessage(), Toast.LENGTH_SHORT).show());
    }
}
