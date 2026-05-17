package com.fai88m.attendancemanagementsystem.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.fai88m.attendancemanagementsystem.repository.FirebaseRepository;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class AuthViewModel extends ViewModel {

    private FirebaseRepository repo = new FirebaseRepository();

    public MutableLiveData<String> registerResult = new MutableLiveData<>();
    public MutableLiveData<String> loginResult = new MutableLiveData<>();

    public void register(String name, String email, String password, String role) {
        repo.registerUser(name, email, password, role, registerResult);
    }

    public void login(String email, String password) {
        repo.loginUser(email, password, loginResult);
    }

    public FirebaseUser getCurrentUser() {
        return repo.getCurrentUser();
    }

    public void logout() {
        repo.logout();
    }


    public LiveData<String> getUserRoleFromFirestore(String uid) {

        MutableLiveData<String> roleLiveData = new MutableLiveData<>();

        FirebaseFirestore.getInstance()
                .collection("Users")
                .document(uid)
                .get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        roleLiveData.setValue(doc.getString("role"));
                    } else {
                        roleLiveData.setValue(null);
                    }
                })
                .addOnFailureListener(e -> roleLiveData.setValue(null));

        return roleLiveData;
    }
}