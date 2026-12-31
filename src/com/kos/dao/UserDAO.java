package com.kos.dao;

import java.sql.SQLException;

import com.kos.model.User;

public interface UserDAO {

    /**
     * @return user sesuai peran, atau null jika username/password salah
     */
    User login(String username, String password) throws SQLException;

    void registerPenyewa(String username, String password) throws SQLException;

    boolean cekUsernameAda(String username) throws SQLException;
}
