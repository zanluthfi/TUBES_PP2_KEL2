package com.kos.model;

public class Pengelola extends User {

    public Pengelola(int id, String username, String passwordHash) {
        super(id, username, passwordHash);
    }

    @Override
    public String getRole() {
        return "PENGELOLA";
    }
}
