package com.fai88m.attendancemanagementsystem.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.fai88m.attendancemanagementsystem.R;
import com.fai88m.attendancemanagementsystem.adapter.TeacherAdapter;
import com.fai88m.attendancemanagementsystem.model.User;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class TeacherListActivity extends com.fai88m.attendancemanagementsystem.BaseActivity {

    private TeacherAdapter adapter;
    private final List<User> allTeachers = new ArrayList<>();
    private final List<User> visibleTeachers = new ArrayList<>();
    private ListenerRegistration listenerRegistration;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_teacher_list);

        RecyclerView recyclerView = findViewById(R.id.rvTeachers);
        EditText search = findViewById(R.id.etSearchTeacher);
        ImageButton back = findViewById(R.id.btnBack);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new TeacherAdapter(visibleTeachers, this);
        recyclerView.setAdapter(adapter);

        back.setOnClickListener(v -> finish());

        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterTeachers(s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        listenForTeachers();
    }

    private void listenForTeachers() {
        listenerRegistration = FirebaseFirestore.getInstance()
                .collection("Users")
                .whereEqualTo("role", "teacher")
                .whereEqualTo("adminOwnerId", FirebaseAuth.getInstance().getUid())
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        Toast.makeText(this, error.getMessage(), Toast.LENGTH_SHORT).show();
                        return;
                    }

                    allTeachers.clear();
                    if (snapshot != null) {
                        for (QueryDocumentSnapshot document : snapshot) {
                            User teacher = document.toObject(User.class);
                            teacher.setUserId(document.getId());
                            allTeachers.add(teacher);
                        }
                    }
                    filterTeachers(searchCurrentText());
                });
    }

    private String searchCurrentText() {
        EditText search = findViewById(R.id.etSearchTeacher);
        return search.getText() == null ? "" : search.getText().toString();
    }

    private void filterTeachers(String query) {
        String normalized = query == null ? "" : query.toLowerCase(Locale.getDefault()).trim();
        visibleTeachers.clear();
        for (User teacher : allTeachers) {
            String name = teacher.getName() == null ? "" : teacher.getName();
            String email = teacher.getEmail() == null ? "" : teacher.getEmail();
            if (normalized.isEmpty()
                    || name.toLowerCase(Locale.getDefault()).contains(normalized)
                    || email.toLowerCase(Locale.getDefault()).contains(normalized)) {
                visibleTeachers.add(teacher);
            }
        }
        adapter.notifyDataSetChanged();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (listenerRegistration != null) {
            listenerRegistration.remove();
        }
    }
}
