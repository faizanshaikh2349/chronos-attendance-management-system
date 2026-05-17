package com.fai88m.attendancemanagementsystem.ui.teacher;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.fai88m.attendancemanagementsystem.R;
import com.fai88m.attendancemanagementsystem.utils.Constants;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class NoticeActivity extends com.fai88m.attendancemanagementsystem.BaseActivity {

    private EditText titleInput;
    private EditText messageInput;
    private MaterialButton sendButton;
    private String classId;
    private String className;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notice);

        classId = getIntent().getStringExtra(Constants.KEY_CLASS_ID);
        className = getIntent().getStringExtra("className");
        if (classId == null || classId.trim().isEmpty()) {
            Toast.makeText(this, "Classroom not selected", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        ImageButton back = findViewById(R.id.btnBack);
        TextView target = findViewById(R.id.tvNoticeTarget);
        titleInput = findViewById(R.id.etTitle);
        messageInput = findViewById(R.id.etMessage);
        sendButton = findViewById(R.id.btnSend);

        target.setText("Target: " + (className == null || className.trim().isEmpty()
                ? "Selected Class"
                : className.trim()));
        back.setOnClickListener(v -> finish());
        sendButton.setOnClickListener(v -> sendNotice());
    }

    private void sendNotice() {
        String title = valueOf(titleInput);
        String message = valueOf(messageInput);

        if (title.isEmpty()) {
            titleInput.setError("Title is required");
            return;
        }
        if (message.isEmpty()) {
            messageInput.setError("Message is required");
            return;
        }

        String teacherId = FirebaseAuth.getInstance().getUid();
        if (teacherId == null) {
            Toast.makeText(this, "Session expired", Toast.LENGTH_SHORT).show();
            return;
        }

        sendButton.setEnabled(false);
        FirebaseFirestore.getInstance()
                .collection("Users")
                .document(teacherId)
                .get()
                .addOnSuccessListener(userDoc -> publishNotice(title, message, teacherId, userDoc))
                .addOnFailureListener(error -> {
                    sendButton.setEnabled(true);
                    Toast.makeText(this, error.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void publishNotice(String title, String message, String teacherId,
                               com.google.firebase.firestore.DocumentSnapshot userDoc) {
        String senderName = userDoc.getString("name");
        if (senderName == null || senderName.trim().isEmpty()) {
            senderName = "Teacher";
        }

        Map<String, Object> notice = new HashMap<>();
        notice.put("title", title);
        notice.put("message", message);
        notice.put("targetType", "classroom");
        notice.put("targetId", classId);
        notice.put("className", className == null ? "" : className);
        notice.put("teacherId", teacherId);
        notice.put("createdBy", teacherId);
        notice.put("senderName", senderName.trim());
        notice.put("senderRole", "teacher");
        notice.put("urgent", title.toLowerCase().contains("urgent")
                || title.toLowerCase().contains("warning"));
        notice.put("timestamp", System.currentTimeMillis());

        FirebaseFirestore.getInstance()
                .collection("Notifications")
                .add(notice)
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

    private String valueOf(EditText input) {
        return input.getText() == null ? "" : input.getText().toString().trim();
    }
}
