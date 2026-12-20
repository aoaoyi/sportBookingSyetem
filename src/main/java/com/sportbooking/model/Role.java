package com.sportbooking.model;

public enum Role {
	GUEST, USER, ADMIN;

    public boolean atLeast(Role required) {
        return this.ordinal() >= required.ordinal(); //role is in order: guest < user < admin
    }
}
