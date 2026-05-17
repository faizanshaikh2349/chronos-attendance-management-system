package com.fai88m.attendancemanagementsystem.ui.teacher;

import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.fai88m.attendancemanagementsystem.R;
import com.fai88m.attendancemanagementsystem.adapter.ClassroomAdapter;
import com.fai88m.attendancemanagementsystem.model.Classroom;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class TeacherClassroomListActivity extends com.fai88m.attendancemanagementsystem.BaseActivity {

    private final List<Classroom> classrooms = new ArrayList<>();
    private ClassroomAdapter adapter;
    private ListenerRegistration listenerRegistration;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_teacher_classroom_list);

        RecyclerView recyclerView = findViewById(R.id.recyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ClassroomAdapter(classrooms, this);
        recyclerView.setAdapter(adapter);

        listenForClassrooms();
    }

    private void listenForClassrooms() {
        String teacherId = FirebaseAuth.getInstance().getUid();
        if (teacherId == null) {
            Toast.makeText(this, "Teacher session expired", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        listenerRegistration = FirebaseFirestore.getInstance()
                .collection("Classrooms")
                .whereEqualTo("teacherId", teacherId)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        Toast.makeText(this, error.getMessage(), Toast.LENGTH_SHORT).show();
                        return;
                    }
                    classrooms.clear();
                    if (snapshot != null) {
                        for (QueryDocumentSnapshot document : snapshot) {
                            Classroom classroom = document.toObject(Classroom.class);
                            classroom.setClassId(document.getId());
                            classrooms.add(classroom);
                        }
                    }
                    adapter.notifyDataSetChanged();
                });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (listenerRegistration != null) {
            listenerRegistration.remove();
        }
    }
}
