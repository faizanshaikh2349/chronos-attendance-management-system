package com.fai88m.attendancemanagementsystem.ui.student;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.fai88m.attendancemanagementsystem.R;
import com.fai88m.attendancemanagementsystem.adapter.NotificationAdapter;
import com.fai88m.attendancemanagementsystem.model.NotificationModel;
import com.google.android.material.chip.Chip;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class NotificationListActivity extends com.fai88m.attendancemanagementsystem.BaseActivity
        implements NotificationAdapter.ReadStateListener {

    private static final String FILTER_ALL = "all";
    private static final String FILTER_UNREAD = "unread";
    private static final String FILTER_URGENT = "urgent";

    private final List<NotificationModel> allNotifications = new ArrayList<>();
    private final List<NotificationModel> visibleNotifications = new ArrayList<>();
    private final Map<String, String> senderNameCache = new HashMap<>();
    private NotificationAdapter adapter;
    private FirebaseFirestore db;
    private ListenerRegistration notificationListener;
    private SharedPreferences readPrefs;
    private Set<String> readIds = new HashSet<>();
    private String uid = "";
    private String role = "";
    private String classId = "";
    private String assignedClassId = "";
    private String activeFilter = FILTER_ALL;
    private String searchQuery = "";
    private EditText searchInput;
    private View searchPanel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notification_list);

        ImageButton back = findViewById(R.id.btnBack);
        ImageButton searchToggle = findViewById(R.id.btnSearch);
        searchPanel = findViewById(R.id.searchPanel);
        searchInput = findViewById(R.id.etSearchNotification);
        Chip chipAll = findViewById(R.id.chipAll);
        Chip chipUnread = findViewById(R.id.chipUnread);
        Chip chipUrgent = findViewById(R.id.chipUrgent);
        RecyclerView recyclerView = findViewById(R.id.notificationRecyclerView);

        back.setOnClickListener(v -> finish());
        searchToggle.setOnClickListener(v ->
                searchPanel.setVisibility(searchPanel.getVisibility() == View.VISIBLE
                        ? View.GONE
                        : View.VISIBLE));

        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        chipAll.setOnClickListener(v -> applyFilter(FILTER_ALL));
        chipUnread.setOnClickListener(v -> applyFilter(FILTER_UNREAD));
        chipUrgent.setOnClickListener(v -> applyFilter(FILTER_URGENT));

        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s == null ? "" : s.toString().trim().toLowerCase(Locale.getDefault());
                applyFilter(activeFilter);
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        db = FirebaseFirestore.getInstance();
        uid = FirebaseAuth.getInstance().getUid();
        if (uid != null) {
            readPrefs = getSharedPreferences("notification_reads_" + uid, MODE_PRIVATE);
            Set<String> stored = readPrefs.getStringSet("ids", null);
            if (stored != null) {
                readIds = new HashSet<>(stored);
            }
        }
        adapter = new NotificationAdapter(this, visibleNotifications, this);
        recyclerView.setAdapter(adapter);
        loadUserContext();
    }

    @Override
    public boolean isRead(String notificationId) {
        return notificationId != null && !notificationId.isEmpty() && readIds.contains(notificationId);
    }

    @Override
    public void onNotificationRead(String notificationId) {
        if (notificationId == null || notificationId.isEmpty() || readIds.contains(notificationId)) {
            return;
        }
        readIds.add(notificationId);
        if (readPrefs != null) {
            readPrefs.edit().putStringSet("ids", new HashSet<>(readIds)).apply();
        }
        if (FILTER_UNREAD.equals(activeFilter)) {
            applyFilter(activeFilter);
        }
    }

    private void loadUserContext() {
        if (uid == null) {
            finish();
            return;
        }
        db.collection("Users").document(uid).get()
                .addOnSuccessListener(document -> {
                    role = value(document.getString("role"));
                    classId = value(document.getString("classId"));
                    assignedClassId = value(document.getString("assignedClassId"));
                    if ("teacher".equals(role) && assignedClassId.isEmpty()) {
                        resolveTeacherClass();
                    } else {
                        listenForNotifications();
                    }
                })
                .addOnFailureListener(error ->
                        Toast.makeText(this, error.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void resolveTeacherClass() {
        db.collection("Classrooms")
                .whereEqualTo("teacherId", uid)
                .limit(1)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (!snapshot.isEmpty()) {
                        assignedClassId = snapshot.getDocuments().get(0).getId();
                    }
                    listenForNotifications();
                })
                .addOnFailureListener(error -> listenForNotifications());
    }

    private void listenForNotifications() {
        if (notificationListener != null) {
            notificationListener.remove();
        }
        notificationListener = db.collection("Notifications")
                .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .addSnapshotListener((query, error) -> {
                    if (error != null) {
                        Toast.makeText(this, error.getMessage(), Toast.LENGTH_SHORT).show();
                        return;
                    }
                    allNotifications.clear();
                    if (query != null) {
                        for (DocumentSnapshot doc : query) {
                            NotificationModel notification = doc.toObject(NotificationModel.class);
                            if (notification == null || !isVisible(notification)) {
                                continue;
                            }
                            notification.setNotificationId(doc.getId());
                            allNotifications.add(notification);
                        }
                    }
                    enrichSenderNames();
                });
    }

    private void enrichSenderNames() {
        Set<String> missingSenderIds = new HashSet<>();
        for (NotificationModel notification : allNotifications) {
            if (isBlank(notification.getSenderName()) && !isBlank(notification.getCreatedBy())) {
                String cached = senderNameCache.get(notification.getCreatedBy());
                if (cached != null) {
                    notification.setSenderName(cached);
                } else {
                    missingSenderIds.add(notification.getCreatedBy());
                }
            }
        }
        if (missingSenderIds.isEmpty()) {
            applyFilter(activeFilter);
            return;
        }

        final int[] pending = {missingSenderIds.size()};
        for (String userId : missingSenderIds) {
            db.collection("Users").document(userId).get()
                    .addOnSuccessListener(document -> {
                        String name = value(document.getString("name"));
                        if (name.isEmpty()) {
                            name = formatRoleLabel(document.getString("role"));
                        }
                        senderNameCache.put(userId, name);
                        for (NotificationModel notification : allNotifications) {
                            if (userId.equals(notification.getCreatedBy()) && isBlank(notification.getSenderName())) {
                                notification.setSenderName(name);
                                if (isBlank(notification.getSenderRole())) {
                                    notification.setSenderRole(value(document.getString("role")));
                                }
                            }
                        }
                        pending[0]--;
                        if (pending[0] <= 0) {
                            applyFilter(activeFilter);
                        }
                    })
                    .addOnFailureListener(error -> {
                        pending[0]--;
                        if (pending[0] <= 0) {
                            applyFilter(activeFilter);
                        }
                    });
        }
    }

    private void applyFilter(String filter) {
        activeFilter = filter;
        visibleNotifications.clear();
        for (NotificationModel notification : allNotifications) {
            if (!matchesFilter(notification, filter)) {
                continue;
            }
            if (!matchesSearch(notification)) {
                continue;
            }
            visibleNotifications.add(notification);
        }
        adapter.notifyDataSetChanged();
    }

    private boolean matchesFilter(NotificationModel notification, String filter) {
        if (FILTER_UNREAD.equals(filter)) {
            return !readIds.contains(notification.getNotificationId());
        }
        if (FILTER_URGENT.equals(filter)) {
            return notification.isUrgent();
        }
        return true;
    }

    private boolean matchesSearch(NotificationModel notification) {
        if (searchQuery.isEmpty()) {
            return true;
        }
        return contains(notification.getTitle())
                || contains(notification.getMessage())
                || contains(notification.getSenderName())
                || contains(notification.getClassName());
    }

    private boolean contains(String value) {
        return value != null && value.toLowerCase(Locale.getDefault()).contains(searchQuery);
    }

    private boolean isVisible(NotificationModel n) {
        String targetType = value(n.getTargetType());
        String targetId = value(n.getTargetId());

        if ("all".equalsIgnoreCase(targetType)) {
            return true;
        }
        if ("teacher".equals(role)) {
            return "teacher".equalsIgnoreCase(targetType)
                    || (("classroom".equalsIgnoreCase(targetType) || "class".equalsIgnoreCase(targetType))
                    && assignedClassId.equals(targetId));
        }
        if ("student".equals(role)) {
            return "student".equalsIgnoreCase(targetType)
                    || (("classroom".equalsIgnoreCase(targetType) || "class".equalsIgnoreCase(targetType))
                    && classId.equals(targetId));
        }
        return false;
    }

    private String formatRoleLabel(String role) {
        if (role == null || role.trim().isEmpty()) {
            return "School Administration";
        }
        if ("admin".equalsIgnoreCase(role)) {
            return "School Admin";
        }
        if ("teacher".equalsIgnoreCase(role)) {
            return "Teacher";
        }
        return role.trim();
    }

    private String value(String text) {
        return text == null ? "" : text.trim();
    }

    private boolean isBlank(String text) {
        return text == null || text.trim().isEmpty();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (notificationListener != null) {
            notificationListener.remove();
        }
    }
}
