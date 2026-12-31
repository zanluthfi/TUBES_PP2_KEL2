package com.kos.model;

public abstract class User {

    private final int id;
    private final String username;
    private final String passwordHash;

    protected User(int id, String username, String passwordHash) {
        this.id = id;
        this.username = username;
        this.passwordHash = passwordHash;
    }

    public int getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    /**
     * Diimplementasikan berbeda oleh tiap peran (polimorfisme).
     */
    public abstract String getRole();
}
