package com.fai88m.attendancemanagementsystem.model;

public class Attendance {

    private String attendanceId;
    private String studentId;
    private String classId;
    private String date;
    private String status; // present / absent

    public Attendance() {}

    public Attendance(String attendanceId, String studentId, String classId, String date, String status) {
        this.attendanceId = attendanceId;
        this.studentId = studentId;
        this.classId = classId;
        this.date = date;
        this.status = status;
    }

    public String getStudentId() { return studentId; }
    public String getClassId() { return classId; }
    public String getDate() { return date; }
    public String getStatus() { return status; }
}