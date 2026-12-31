package com.kos.model;

public class Admin extends User {

    public Admin(int id, String username, String passwordHash) {
        super(id, username, passwordHash);
    }

    @Override
    public String getRole() {
        return "ADMIN";
    }
}
