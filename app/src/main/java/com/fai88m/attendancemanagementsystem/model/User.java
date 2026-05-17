package com.fai88m.attendancemanagementsystem.model;

public class User {
    private String userId;
    private String name;
    private String email;
    private String role;
    private String adminUniqueId;
    private String adminOwnerId;
    private String assignedClassId;
    private String assignedClassName;
    private String classId;
    private String className;
    private String classroomUniqueId;
    private String rollNo;
    private String createdBy;
    private String teacherId;

    public User() {}

    public User(String userId, String name, String email, String role) {
        this.userId = userId;
        this.name = name;
        this.email = email;
        this.role = role;
    }

    public String getUserId() { return userId; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getRole() { return role; }
    public String getAdminUniqueId() { return adminUniqueId; }
    public String getAdminOwnerId() { return adminOwnerId; }
    public String getAssignedClassId() { return assignedClassId; }
    public String getAssignedClassName() { return assignedClassName; }
    public String getClassId() { return classId; }
    public String getClassName() { return className; }
    public String getClassroomUniqueId() { return classroomUniqueId; }
    public String getRollNo() { return rollNo; }
    public String getCreatedBy() { return createdBy; }
    public String getTeacherId() { return teacherId; }

    public void setUserId(String userId) { this.userId = userId; }
    public void setName(String name) { this.name = name; }
    public void setEmail(String email) { this.email = email; }
    public void setRole(String role) { this.role = role; }
    public void setAdminUniqueId(String adminUniqueId) { this.adminUniqueId = adminUniqueId; }
    public void setAdminOwnerId(String adminOwnerId) { this.adminOwnerId = adminOwnerId; }
    public void setAssignedClassId(String assignedClassId) { this.assignedClassId = assignedClassId; }
    public void setAssignedClassName(String assignedClassName) { this.assignedClassName = assignedClassName; }
    public void setClassId(String classId) { this.classId = classId; }
    public void setClassName(String className) { this.className = className; }
    public void setClassroomUniqueId(String classroomUniqueId) { this.classroomUniqueId = classroomUniqueId; }
    public void setRollNo(String rollNo) { this.rollNo = rollNo; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
    public void setTeacherId(String teacherId) { this.teacherId = teacherId; }
}
