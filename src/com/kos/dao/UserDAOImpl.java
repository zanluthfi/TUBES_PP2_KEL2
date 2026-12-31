package com.kos.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import com.kos.db.KoneksiDB;
import com.kos.model.Admin;
import com.kos.model.Pengelola;
import com.kos.model.Penyewa;
import com.kos.model.User;
import com.kos.util.PasswordUtil;

public class UserDAOImpl implements UserDAO {

    @Override
    public User login(String username, String password) throws SQLException {
        String sql = "SELECT id, username, password_hash, role FROM users WHERE username = ?";
        try (Connection c = KoneksiDB.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                String hash = rs.getString("password_hash");
                if (!PasswordUtil.verify(password, hash)) {
                    return null;
                }
                int id = rs.getInt("id");
                String nama = rs.getString("username");
                return switch (rs.getString("role")) {
                    case "ADMIN" ->
                        new Admin(id, nama, hash);
                    case "PENGELOLA" ->
                        new Pengelola(id, nama, hash);
                    default ->
                        new Penyewa(id, nama, hash);
                };
            }
        }
    }

    @Override
    public void registerPenyewa(String username, String password) throws SQLException {
        String sql = "INSERT INTO users (username, password_hash, role) VALUES (?, ?, 'PENYEWA')";
        try (Connection c = KoneksiDB.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, PasswordUtil.hash(password));
            ps.executeUpdate();
        }
    }

    @Override
    public boolean cekUsernameAda(String username) throws SQLException {
        try (Connection c = KoneksiDB.getConnection(); PreparedStatement ps = c.prepareStatement("SELECT 1 FROM users WHERE username = ?")) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }
}
