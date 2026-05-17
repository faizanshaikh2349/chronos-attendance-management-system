package com.fai88m.attendancemanagementsystem.model;

public class Student {

    private String studentId;
    private String name;
    private String rollNo;
    private String classId;
    private String className;
    private String email;
    private String teacherId;

    public Student() {}

    public Student(String studentId, String name, String rollNo, String classId) {
        this.studentId = studentId;
        this.name = name;
        this.rollNo = rollNo;
        this.classId = classId;
    }

    public String getStudentId() { return studentId; }
    public String getName() { return name; }
    public String getRollNo() { return rollNo; }
    public String getClassId() { return classId; }
    public String getClassName() { return className; }
    public String getEmail() { return email; }
    public String getTeacherId() { return teacherId; }

    public void setStudentId(String studentId) { this.studentId = studentId; }
    public void setName(String name) { this.name = name; }
    public void setRollNo(String rollNo) { this.rollNo = rollNo; }
    public void setClassId(String classId) { this.classId = classId; }
    public void setClassName(String className) { this.className = className; }
    public void setEmail(String email) { this.email = email; }
    public void setTeacherId(String teacherId) { this.teacherId = teacherId; }
}
