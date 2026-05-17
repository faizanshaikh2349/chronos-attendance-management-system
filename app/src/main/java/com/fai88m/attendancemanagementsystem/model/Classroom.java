package com.fai88m.attendancemanagementsystem.model;

public class Classroom {
    private String classId;
    private String className;
    private String classroomUniqueId;
    private String adminOwnerId;
    private String adminUniqueId;
    private String teacherId;
    private String teacherName;
    private int totalStudents;

    public Classroom() {}

    public Classroom(String classId, String className, String teacherId, int totalStudents) {
        this.classId = classId;
        this.className = className;
        this.teacherId = teacherId;
        this.totalStudents = totalStudents;
    }

    public String getClassId() { return classId; }
    public String getClassName() { return className; }
    public String getClassroomUniqueId() { return classroomUniqueId; }
    public String getAdminOwnerId() { return adminOwnerId; }
    public String getAdminUniqueId() { return adminUniqueId; }
    public String getTeacherId() { return teacherId; }
    public String getTeacherName() { return teacherName; }
    public int getTotalStudents() { return totalStudents; }

    public void setClassId(String classId) { this.classId = classId; }
    public void setClassName(String className) { this.className = className; }
    public void setClassroomUniqueId(String classroomUniqueId) { this.classroomUniqueId = classroomUniqueId; }
    public void setAdminOwnerId(String adminOwnerId) { this.adminOwnerId = adminOwnerId; }
    public void setAdminUniqueId(String adminUniqueId) { this.adminUniqueId = adminUniqueId; }
    public void setTeacherId(String teacherId) { this.teacherId = teacherId; }
    public void setTeacherName(String teacherName) { this.teacherName = teacherName; }
    public void setTotalStudents(int totalStudents) { this.totalStudents = totalStudents; }
}
