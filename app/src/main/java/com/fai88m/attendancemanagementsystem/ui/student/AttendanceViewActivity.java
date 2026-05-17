package com.fai88m.attendancemanagementsystem.ui.student;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.fai88m.attendancemanagementsystem.R;
import com.fai88m.attendancemanagementsystem.adapter.AttendanceHistoryAdapter;
import com.fai88m.attendancemanagementsystem.model.AttendanceHistoryItem;
import com.fai88m.attendancemanagementsystem.utils.AttendanceSummaryHelper;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;

public class AttendanceViewActivity extends com.fai88m.attendancemanagementsystem.BaseActivity {

    private TextView tvPercentage;
    private TextView tvDetails;
    private TextView tvNoRecords;
    private View historyCard;
    private ListenerRegistration attendanceListener;
    private final List<AttendanceHistoryItem> historyItems = new ArrayList<>();
    private AttendanceHistoryAdapter historyAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_attendance_view);

        tvPercentage = findViewById(R.id.tvPercentage);
        tvDetails = findViewById(R.id.tvDetails);
        tvNoRecords = findViewById(R.id.tvNoRecords);
        historyCard = findViewById(R.id.cardHistory);
        ImageButton back = findViewById(R.id.btnBack);
        RecyclerView recyclerView = findViewById(R.id.rvAttendanceRecords);

        back.setOnClickListener(v -> finish());
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        historyAdapter = new AttendanceHistoryAdapter(historyItems);
        recyclerView.setAdapter(historyAdapter);

        loadAttendance();
    }

    private void loadAttendance() {
        String studentId = FirebaseAuth.getInstance().getUid();
        if (studentId == null) {
            finish();
            return;
        }

        attendanceListener = FirebaseFirestore.getInstance()
                .collection("Attendance")
                .whereEqualTo("studentId", studentId)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        Toast.makeText(this, error.getMessage(), Toast.LENGTH_SHORT).show();
                        return;
                    }
                    List<DocumentSnapshot> documents = snapshot == null
                            ? new ArrayList<>()
                            : snapshot.getDocuments();

                    int present = 0;
                    for (DocumentSnapshot document : documents) {
                        if ("present".equals(document.getString("status"))) {
                            present++;
                        }
                    }
                    int total = documents.size();
                    int percentage = total == 0 ? 0 : Math.round((present * 100f) / total);
                    tvPercentage.setText(percentage + "%");
                    tvDetails.setText("Present: " + present + " / " + total);

                    historyItems.clear();
                    historyItems.addAll(AttendanceSummaryHelper.buildHistory(documents, Integer.MAX_VALUE));
                    historyAdapter.notifyDataSetChanged();
                    boolean hasHistory = !historyItems.isEmpty();
                    tvNoRecords.setVisibility(hasHistory ? View.GONE : View.VISIBLE);
                    historyCard.setVisibility(hasHistory ? View.VISIBLE : View.GONE);
                });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (attendanceListener != null) {
            attendanceListener.remove();
        }
    }
}
