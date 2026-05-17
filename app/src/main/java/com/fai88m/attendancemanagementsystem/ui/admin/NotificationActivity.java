package com.fai88m.attendancemanagementsystem.ui.admin;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.fai88m.attendancemanagementsystem.R;
import com.fai88m.attendancemanagementsystem.model.Classroom;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class NotificationActivity extends com.fai88m.attendancemanagementsystem.BaseActivity {

    private EditText titleInput;
    private EditText messageInput;
    private Spinner targetSpinner;
    private Spinner classroomSpinner;
    private TextView messageCount;
    private MaterialButton sendButton;
    private final List<Classroom> classrooms = new ArrayList<>();
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notification);

        db = FirebaseFirestore.getInstance();

        ImageButton back = findViewById(R.id.btnBack);
        titleInput = findViewById(R.id.etTitle);
        messageInput = findViewById(R.id.etMessage);
        targetSpinner = findViewById(R.id.spinnerTarget);
        classroomSpinner = findViewById(R.id.spinnerClassroom);
        messageCount = findViewById(R.id.tvMessageCount);
        sendButton = findViewById(R.id.btnSend);

        back.setOnClickListener(v -> finish());
        sendButton.setOnClickListener(v -> sendNotification());

        ArrayAdapter<String> targets = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item,
                new String[]{"All", "Teachers", "Students", "Specific Classroom"});
        targets.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        targetSpinner.setAdapter(targets);

        messageInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                messageCount.setText(s.length() + " / 500");
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        targetSpinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                classroomSpinner.setEnabled(position == 3);
            }

            @Override public void onNothingSelected(android.widget.AdapterView<?> parent) {}
        });

        loadClassrooms();
    }

    private void loadClassrooms() {
        db.collection("Classrooms").orderBy("className").get()
                .addOnSuccessListener(snapshot -> {
                    classrooms.clear();
                    List<String> classroomNames = new ArrayList<>();
                    for (QueryDocumentSnapshot document : snapshot) {
                        Classroom classroom = document.toObject(Classroom.class);
                        classroom.setClassId(document.getId());
                        classrooms.add(classroom);
                        classroomNames.add(classroom.getClassName());
                    }
                    if (classroomNames.isEmpty()) {
                        classroomNames.add("No classrooms available");
                    }
                    ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                            android.R.layout.simple_spinner_item, classroomNames);
                    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                    classroomSpinner.setAdapter(adapter);
                })
                .addOnFailureListener(error ->
                        Toast.makeText(this, error.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void sendNotification() {
        String title = valueOf(titleInput);
        String message = valueOf(messageInput);
        int targetPosition = targetSpinner.getSelectedItemPosition();

        if (title.isEmpty()) {
            titleInput.setError("Title is required");
            return;
        }
        if (message.isEmpty()) {
            messageInput.setError("Message is required");
            return;
        }
        if (message.length() > 500) {
            messageInput.setError("Keep the message under 500 characters");
            return;
        }
        if (targetPosition == 3 && classrooms.isEmpty()) {
            Toast.makeText(this, "No classroom selected", Toast.LENGTH_SHORT).show();
            return;
        }

        String currentUid = FirebaseAuth.getInstance().getUid();
        if (currentUid == null) {
            Toast.makeText(this, "Session expired", Toast.LENGTH_SHORT).show();
            return;
        }

        sendButton.setEnabled(false);
        db.collection("Users").document(currentUid).get()
                .addOnSuccessListener(userDoc -> publishNotification(title, message, targetPosition, userDoc))
                .addOnFailureListener(error -> {
                    sendButton.setEnabled(true);
                    Toast.makeText(this, error.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void publishNotification(String title, String message, int targetPosition,
                                     com.google.firebase.firestore.DocumentSnapshot userDoc) {
        String currentUid = FirebaseAuth.getInstance().getUid();
        String senderName = userDoc.getString("name");
        if (senderName == null || senderName.trim().isEmpty()) {
            senderName = "School Admin";
        }

        Map<String, Object> notification = new HashMap<>();
        notification.put("title", title);
        notification.put("message", message);
        notification.put("targetType", targetType(targetPosition));
        notification.put("targetId", targetPosition == 3
                ? classrooms.get(classroomSpinner.getSelectedItemPosition()).getClassId()
                : "");
        notification.put("createdBy", currentUid == null ? "" : currentUid);
        notification.put("senderName", senderName.trim());
        notification.put("senderRole", "admin");
        notification.put("urgent", title.toLowerCase().contains("urgent")
                || title.toLowerCase().contains("warning"));
        notification.put("timestamp", System.currentTimeMillis());
        if (targetPosition == 3) {
            notification.put("className",
                    classrooms.get(classroomSpinner.getSelectedItemPosition()).getClassName());
        }

        db.collection("Notifications").add(notification)
                .addOnSuccessListener(documentReference -> {
                    Toast.makeText(this, "Notification sent successfully", Toast.LENGTH_SHORT).show();
                    setResult(RESULT_OK);
                    finish();
                })
                .addOnFailureListener(error -> {
                    sendButton.setEnabled(true);
                    Toast.makeText(this, error.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private String targetType(int position) {
        if (position == 1) {
            return "teacher";
        }
        if (position == 2) {
            return "student";
        }
        if (position == 3) {
            return "classroom";
        }
        return "all";
    }

    private String valueOf(EditText input) {
        return input.getText() == null ? "" : input.getText().toString().trim();
    }
}
