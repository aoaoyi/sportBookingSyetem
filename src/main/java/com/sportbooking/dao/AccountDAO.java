package com.sportbooking.dao;

import com.sportbooking.entity.Account;
import com.sportbooking.entity.User;
import com.sportbooking.util.PasswordUtil;

public class AccountDAO extends BaseDAO{
	public Account findByEmail(String email) {
        return read(session ->
        	session.createQuery("from Account a where a.email = :email", Account.class)
                .setParameter("email", email)
                .uniqueResult());
        }
	
	public boolean emailExists(String email) {
        return read(session -> session.createQuery(
                "select count(a) from Account a where a.email = :e", Long.class)
            .setParameter("e", email)
            .uniqueResult() > 0);
    }
	
	public boolean phoneExists(String phone) {
        return read(session -> session.createQuery(
                "select count(a) from Account a where a.phone = :p", Long.class)
            .setParameter("p", phone)
            .uniqueResult() > 0);
    }
	
	public boolean studentIdExists(String studentId) {
        return read(session -> session.createQuery(
                "select count(u) from User u where u.studentId = :sid", Long.class)
            .setParameter("sid", studentId)
            .uniqueResult() > 0);
    }
	
	public Account authenticate(String email, String password) {
	    if (email == null || password == null) {
	        return null;
	    }
	    Account account = findByEmail(email);
	    if (account != null && PasswordUtil.matches(password, account.getPassword())) {
	        return account;
	    }
	    return null;
	}
    
    public void save(Account account) {
        writeVoid(session -> session.persist(account));
    }
    
    public User registerUser(String fullName, String email, String phone, String studentId, String rawPassword) {
    	String cleanedPhone = phone.trim().replaceAll("[ \\-]", "");
    	
        if (emailExists(email.trim().toLowerCase())) {
        	throw new IllegalArgumentException("That email is already registered.");
        }
        if (phoneExists(cleanedPhone)) {
        	throw new IllegalArgumentException("That phone number is already registered.");
        }
        if (studentIdExists(studentId.trim().toUpperCase())) {
            throw new IllegalArgumentException("That student ID is already registered.");
        }

        User u = new User();
        u.setFullName(fullName.trim());
        u.setEmail(email.trim().toLowerCase());
        u.setPhone(cleanedPhone);
        u.setStudentId(studentId.trim().toUpperCase());
        u.setPassword(PasswordUtil.sha256(rawPassword));

        try {
            save(u);
        } catch (org.hibernate.exception.ConstraintViolationException e) {
            // Two people registered the same email at the same moment
            throw new IllegalArgumentException("That email is already registered.");
        }
        return u;
    }
}
