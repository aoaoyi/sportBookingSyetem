package com.sportbooking.entity;

import com.sportbooking.model.Role;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

/** Table admins - an administrator. Inherits all Account fields. */
@Entity
@Table(name = "admins")
@PrimaryKeyJoinColumn(name = "account_id")
public class Admin extends Account {

    @Column(name = "staff_id", nullable = false, unique = true, length = 20)
    private String staffId;

    public Admin() {}

    public String getStaffId() { return staffId; }
    public void setStaffId(String staffId) { this.staffId = staffId; }
    
    @Override
    public Role getRole() { return Role.ADMIN; }
}
