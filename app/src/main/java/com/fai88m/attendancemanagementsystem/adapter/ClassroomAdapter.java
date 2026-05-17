package com.fai88m.attendancemanagementsystem.adapter;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.fai88m.attendancemanagementsystem.R;
import com.fai88m.attendancemanagementsystem.model.Classroom;
import com.fai88m.attendancemanagementsystem.ui.admin.AddEditClassroomActivity;
import com.fai88m.attendancemanagementsystem.ui.admin.ClassroomListActivity;
import com.fai88m.attendancemanagementsystem.ui.teacher.StudentListActivity;
import com.fai88m.attendancemanagementsystem.utils.Constants;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.util.List;

public class ClassroomAdapter extends RecyclerView.Adapter<ClassroomAdapter.ViewHolder> {

    private final List<Classroom> list;
    private final Context context;

    public ClassroomAdapter(List<Classroom> list, Context context) {
        this.list = list;
        this.context = context;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_classroom, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Classroom classroom = list.get(position);
        String className = classroom.getClassName() == null ? "Unnamed Class" : classroom.getClassName();
        int totalStudents = Math.max(classroom.getTotalStudents(), 0);

        holder.name.setText(className);
        holder.students.setText(totalStudents + " Students");
        holder.instructor.setText(classroom.getTeacherId() == null || classroom.getTeacherId().isEmpty()
                ? "Instructor: Unassigned"
                : "Instructor: " + (classroom.getTeacherName() == null || classroom.getTeacherName().isEmpty()
                        ? "Assigned"
                        : classroom.getTeacherName()));
        holder.classroomUniqueId.setText("Class ID: " +
                (classroom.getClassroomUniqueId() == null || classroom.getClassroomUniqueId().isEmpty()
                        ? "N/A"
                        : classroom.getClassroomUniqueId()));
        holder.capacity.setText("Capacity: " + Math.min(totalStudents, 100) + "%");
        holder.progress.setProgress(Math.min(totalStudents, 100));

        holder.delete.setOnClickListener(v -> confirmDelete(classroom));
        holder.delete.setVisibility(context instanceof ClassroomListActivity ? View.VISIBLE : View.GONE);
        holder.itemView.setOnClickListener(v -> openClassroom(classroom));
    }

    private void openClassroom(Classroom classroom) {
        Intent intent;
        if (context instanceof ClassroomListActivity) {
            intent = new Intent(context, AddEditClassroomActivity.class);
        } else {
            intent = new Intent(context, StudentListActivity.class);
        }
        intent.putExtra(Constants.KEY_CLASS_ID, classroom.getClassId());
        intent.putExtra("className", classroom.getClassName());
        context.startActivity(intent);
    }

    private void confirmDelete(Classroom classroom) {
        if (classroom.getClassId() == null || classroom.getClassId().isEmpty()) {
            Toast.makeText(context, "Classroom ID is missing", Toast.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(context)
                .setTitle("Delete Classroom")
                .setMessage("Delete " + classroom.getClassName() + "?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    FirebaseFirestore db = FirebaseFirestore.getInstance();
                    WriteBatch batch = db.batch();
                    batch.delete(db.collection("Classrooms").document(classroom.getClassId()));
                    if (classroom.getTeacherId() != null && !classroom.getTeacherId().isEmpty()) {
                        batch.update(db.collection("Users").document(classroom.getTeacherId()),
                                "assignedClassId", "",
                                "assignedClassName", "");
                    }
                    batch.commit()
                            .addOnFailureListener(error ->
                                    Toast.makeText(context, error.getMessage(), Toast.LENGTH_SHORT).show());
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView name, students, instructor, classroomUniqueId, capacity;
        ProgressBar progress;
        ImageButton delete;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.tvClassName);
            students = itemView.findViewById(R.id.tvStudentCount);
            instructor = itemView.findViewById(R.id.tvInstructorName);
            classroomUniqueId = itemView.findViewById(R.id.tvClassroomUniqueId);
            capacity = itemView.findViewById(R.id.tvCapacityPercent);
            progress = itemView.findViewById(R.id.pbCapacity);
            delete = itemView.findViewById(R.id.btnDelete);
        }
    }
}
