package com.sportbooking.entity;

import com.sportbooking.model.Role;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

/** Table users - a normal user (student / staff). Inherits all Account fields. */
@Entity
@Table(name = "users")
@PrimaryKeyJoinColumn(name = "account_id")
public class User extends Account {

    /** Student / staff ID, must be unique. */
    @Column(name = "student_id", nullable = false, unique = true, length = 20)
    private String studentId;

    public User() {}

    public String getStudentId() { return studentId; }
    public void setStudentId(String studentId) { this.studentId = studentId; }
    
    @Override
    public Role getRole() { return Role.USER; }
}
