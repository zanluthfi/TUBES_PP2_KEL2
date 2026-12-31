package com.kos.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import com.kos.db.KoneksiDB;
import com.kos.model.Penyewa;

public class PenyewaDAOImpl implements PenyewaDAO {

    private static final String SELECT
            = "SELECT p.*, u.username, u.password_hash FROM penyewa p JOIN users u ON u.id = p.user_id ";

    @Override
    public void insert(Penyewa p) throws SQLException {
        String sql = "INSERT INTO penyewa (nama, no_hp, email, alamat_asal, kontak_darurat, pekerjaan, user_id) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = KoneksiDB.getConnection(); PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            isi(ps, p);
            ps.executeUpdate();
            try (ResultSet key = ps.getGeneratedKeys()) {
                if (key.next()) {
                    p.setPenyewaId(key.getInt(1));
                }
            }
        }
    }

    @Override
    public void update(Penyewa p) throws SQLException {
        String sql = "UPDATE penyewa SET nama = ?, no_hp = ?, email = ?, alamat_asal = ?, "
                + "kontak_darurat = ?, pekerjaan = ? WHERE user_id = ?";
        try (Connection c = KoneksiDB.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            isi(ps, p);
            ps.executeUpdate();
        }
    }

    @Override
    public Penyewa cariByUserId(int userId) throws SQLException {
        try (Connection c = KoneksiDB.getConnection(); PreparedStatement ps = c.prepareStatement(SELECT + "WHERE p.user_id = ?")) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? baca(rs) : null;
            }
        }
    }

    @Override
    public List<Penyewa> cari(String keyword) throws SQLException {
        String sql = SELECT + "WHERE p.nama LIKE ? OR p.no_hp LIKE ? OR p.email LIKE ? ORDER BY p.nama";
        String pola = "%" + (keyword == null ? "" : keyword.trim()) + "%";
        List<Penyewa> hasil = new ArrayList<>();
        try (Connection c = KoneksiDB.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 1; i <= 3; i++) {
                ps.setString(i, pola);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    hasil.add(baca(rs));
                }
            }
        }
        return hasil;
    }

    private void isi(PreparedStatement ps, Penyewa p) throws SQLException {
        ps.setString(1, p.getNama());
        ps.setString(2, p.getNoHp());
        ps.setString(3, p.getEmail());
        ps.setString(4, p.getAlamatAsal());
        ps.setString(5, p.getKontakDarurat());
        ps.setString(6, p.getPekerjaan());
        ps.setInt(7, p.getId());
    }

    private Penyewa baca(ResultSet rs) throws SQLException {
        Penyewa p = new Penyewa(rs.getInt("user_id"), rs.getString("username"), rs.getString("password_hash"));
        p.setPenyewaId(rs.getInt("id"));
        p.setNama(rs.getString("nama"));
        p.setNoHp(rs.getString("no_hp"));
        p.setEmail(rs.getString("email"));
        p.setAlamatAsal(rs.getString("alamat_asal"));
        p.setKontakDarurat(rs.getString("kontak_darurat"));
        p.setPekerjaan(rs.getString("pekerjaan"));
        return p;
    }
}
