package com.fai88m.attendancemanagementsystem.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.fai88m.attendancemanagementsystem.R;
import com.fai88m.attendancemanagementsystem.adapter.ClassroomAdapter;
import com.fai88m.attendancemanagementsystem.model.Classroom;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ClassroomListActivity extends com.fai88m.attendancemanagementsystem.BaseActivity {

    private ClassroomAdapter adapter;
    private final List<Classroom> allClassrooms = new ArrayList<>();
    private final List<Classroom> visibleClassrooms = new ArrayList<>();
    private TextView totalCount;
    private ListenerRegistration listenerRegistration;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_classroom_list);

        RecyclerView recyclerView = findViewById(R.id.rvClassrooms);
        MaterialButton addButton = findViewById(R.id.btnAddClass);
        EditText search = findViewById(R.id.etSearch);
        ImageButton back = findViewById(R.id.btnBack);
        totalCount = findViewById(R.id.tvTotalCount);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ClassroomAdapter(visibleClassrooms, this);
        recyclerView.setAdapter(adapter);

        back.setOnClickListener(v -> finish());
        addButton.setOnClickListener(v ->
                startActivity(new Intent(this, AddEditClassroomActivity.class)));

        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterClassrooms(s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        listenForClassrooms();
    }

    private void listenForClassrooms() {
        listenerRegistration = FirebaseFirestore.getInstance()
                .collection("Classrooms")
                .whereEqualTo("adminOwnerId", FirebaseAuth.getInstance().getUid())
                .orderBy("className")
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        Toast.makeText(this, error.getMessage(), Toast.LENGTH_SHORT).show();
                        return;
                    }
                    allClassrooms.clear();
                    if (snapshot != null) {
                        for (QueryDocumentSnapshot document : snapshot) {
                            Classroom classroom = document.toObject(Classroom.class);
                            classroom.setClassId(document.getId());
                            allClassrooms.add(classroom);
                        }
                    }
                    filterClassrooms("");
                });
    }

    private void filterClassrooms(String query) {
        String normalized = query == null ? "" : query.toLowerCase(Locale.getDefault()).trim();
        visibleClassrooms.clear();
        for (Classroom classroom : allClassrooms) {
            String name = classroom.getClassName() == null ? "" : classroom.getClassName();
            if (normalized.isEmpty() || name.toLowerCase(Locale.getDefault()).contains(normalized)) {
                visibleClassrooms.add(classroom);
            }
        }
        totalCount.setText(visibleClassrooms.size() + " Total");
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
