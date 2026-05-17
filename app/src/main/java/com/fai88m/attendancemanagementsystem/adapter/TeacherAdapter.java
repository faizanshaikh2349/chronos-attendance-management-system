package com.fai88m.attendancemanagementsystem.adapter;

import android.app.AlertDialog;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.fai88m.attendancemanagementsystem.R;
import com.fai88m.attendancemanagementsystem.model.Classroom;
import com.fai88m.attendancemanagementsystem.model.User;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TeacherAdapter extends RecyclerView.Adapter<TeacherAdapter.ViewHolder> {

    private final List<User> list;
    private final Context context;
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    public TeacherAdapter(List<User> list, Context context) {
        this.list = list;
        this.context = context;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_teacher, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        User teacher = list.get(position);
        holder.name.setText(nonEmpty(teacher.getName(), "Unnamed Teacher"));
        holder.email.setText(nonEmpty(teacher.getEmail(), ""));
        holder.assignedClass.setText(nonEmpty(teacher.getAssignedClassName(), "Unassigned"));

        holder.delete.setOnClickListener(v -> confirmDelete(teacher));
        holder.changeClass.setOnClickListener(v -> showClassPicker(teacher));
        holder.unassign.setOnClickListener(v -> unassignTeacher(teacher));
    }

    private void showClassPicker(User teacher) {
        db.collection("Classrooms").get()
                .addOnSuccessListener(snapshot -> {
                    List<Classroom> classrooms = new ArrayList<>();
                    List<String> labels = new ArrayList<>();
                    for (QueryDocumentSnapshot document : snapshot) {
                        Classroom classroom = document.toObject(Classroom.class);
                        classroom.setClassId(document.getId());
                        classrooms.add(classroom);
                        labels.add(nonEmpty(classroom.getClassName(), "Unnamed Class"));
                    }

                    if (classrooms.isEmpty()) {
                        Toast.makeText(context, "Create a classroom first", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    new AlertDialog.Builder(context)
                            .setTitle("Assign Class")
                            .setItems(labels.toArray(new String[0]), (dialog, which) ->
                                    assignTeacher(teacher, classrooms.get(which)))
                            .show();
                })
                .addOnFailureListener(error ->
                        Toast.makeText(context, error.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void assignTeacher(User teacher, Classroom classroom) {
        if (teacher.getUserId() == null || classroom.getClassId() == null) {
            Toast.makeText(context, "Missing assignment data", Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, Object> userUpdate = new HashMap<>();
        userUpdate.put("assignedClassId", classroom.getClassId());
        userUpdate.put("assignedClassName", classroom.getClassName());

        WriteBatch batch = db.batch();
        batch.update(db.collection("Users").document(teacher.getUserId()), userUpdate);
        batch.update(db.collection("Classrooms").document(classroom.getClassId()),
                "teacherId", teacher.getUserId(),
                "teacherName", teacher.getName());

        if (teacher.getAssignedClassId() != null
                && !teacher.getAssignedClassId().isEmpty()
                && !teacher.getAssignedClassId().equals(classroom.getClassId())) {
            batch.update(db.collection("Classrooms").document(teacher.getAssignedClassId()),
                    "teacherId", "",
                    "teacherName", "");
        }

        if (classroom.getTeacherId() != null
                && !classroom.getTeacherId().isEmpty()
                && !classroom.getTeacherId().equals(teacher.getUserId())) {
            batch.update(db.collection("Users").document(classroom.getTeacherId()),
                    "assignedClassId", "",
                    "assignedClassName", "");
        }

        batch.commit()
                .addOnFailureListener(error ->
                        Toast.makeText(context, error.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void unassignTeacher(User teacher) {
        if (teacher.getUserId() == null) {
            return;
        }
        Map<String, Object> userUpdate = new HashMap<>();
        userUpdate.put("assignedClassId", "");
        userUpdate.put("assignedClassName", "");

        WriteBatch batch = db.batch();
        batch.update(db.collection("Users").document(teacher.getUserId()), userUpdate);
        if (teacher.getAssignedClassId() != null && !teacher.getAssignedClassId().isEmpty()) {
            batch.update(db.collection("Classrooms").document(teacher.getAssignedClassId()),
                    "teacherId", "",
                    "teacherName", "");
        }

        batch.commit()
                .addOnFailureListener(error ->
                        Toast.makeText(context, error.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void confirmDelete(User teacher) {
        new AlertDialog.Builder(context)
                .setTitle("Delete Teacher")
                .setMessage("Remove " + nonEmpty(teacher.getName(), "this teacher") + " from Firestore?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    if (teacher.getUserId() == null || teacher.getUserId().isEmpty()) {
                        Toast.makeText(context, "Teacher ID is missing", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    WriteBatch batch = db.batch();
                    batch.delete(db.collection("Users").document(teacher.getUserId()));
                    if (teacher.getAssignedClassId() != null && !teacher.getAssignedClassId().isEmpty()) {
                        batch.update(db.collection("Classrooms").document(teacher.getAssignedClassId()),
                                "teacherId", "",
                                "teacherName", "");
                    }
                    batch.commit()
                            .addOnFailureListener(error ->
                                    Toast.makeText(context, error.getMessage(), Toast.LENGTH_SHORT).show());
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private String nonEmpty(String value, String fallback) {
        return value == null || value.trim().isEmpty() ? fallback : value.trim();
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView name, email, assignedClass;
        ImageButton delete;
        MaterialButton changeClass, unassign;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.tvTeacherName);
            email = itemView.findViewById(R.id.tvTeacherEmail);
            assignedClass = itemView.findViewById(R.id.tvAssignedClass);
            delete = itemView.findViewById(R.id.btnDeleteTeacher);
            changeClass = itemView.findViewById(R.id.btnChangeClass);
            unassign = itemView.findViewById(R.id.btnUnassign);
        }
    }
}
