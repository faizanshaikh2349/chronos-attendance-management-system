package com.fai88m.attendancemanagementsystem.repository;

import androidx.lifecycle.MutableLiveData;

import com.fai88m.attendancemanagementsystem.model.User;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class FirebaseRepository {

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    public FirebaseRepository() {
        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
    }

    public void registerUser(String name, String email, String password, String role,
                             MutableLiveData<String> result) {

        auth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {

                        String userId = auth.getCurrentUser().getUid();

                        User user = new User(userId, name, email, role);

                        db.collection("Users")
                                .document(userId)
                                .set(user)
                                .addOnSuccessListener(unused -> result.setValue("success"))
                                .addOnFailureListener(e -> result.setValue(e.getMessage()));

                    } else {
                        result.setValue(task.getException().getMessage());
                    }
                });
    }

    public void loginUser(String email, String password,
                          MutableLiveData<String> roleLiveData) {

        auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {

                        String uid = auth.getCurrentUser().getUid();

                        db.collection("Users")
                                .document(uid)
                                .get()
                                .addOnSuccessListener(doc -> {
                                    if (doc.exists()) {
                                        String role = doc.getString("role");
                                        roleLiveData.setValue(role);
                                    }
                                });

                    } else {
                        roleLiveData.setValue("error");
                    }
                });
    }

    public FirebaseUser getCurrentUser() {
        return auth.getCurrentUser();
    }

    public void logout() {
        auth.signOut();
    }
}
