package com.kos.dao;

import com.kos.db.KoneksiDB;
import com.kos.model.Kamar;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class KamarDAOImpl implements KamarDAO {
    private static final Set<String> STATUS_VALID = Set.of("KOSONG", "DIPESAN", "TERISI");

    @Override
    public List<Kamar> ambilSemua(String keyword, String status) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT id, nomor, harga_per_bulan, deposit, status FROM kamar WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (keyword != null && !keyword.trim().isEmpty()) {
            sql.append(" AND nomor LIKE ?");
            params.add("%" + keyword.trim() + "%");
        }
        if (status != null && !status.equals("SEMUA")) {
            sql.append(" AND status = ?");
            params.add(status);
        }
        sql.append(" ORDER BY nomor ASC");

        return jalankanQueryList(sql.toString(), params);
    }

    @Override
    public List<Kamar> cariKosong(String keyword, BigDecimal hargaMaks) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT id, nomor, harga_per_bulan, deposit, status FROM kamar WHERE status = 'KOSONG'");
        List<Object> params = new ArrayList<>();

        if (keyword != null && !keyword.trim().isEmpty()) {
            sql.append(" AND nomor LIKE ?");
            params.add("%" + keyword.trim() + "%");
        }
        if (hargaMaks != null) {
            sql.append(" AND harga_per_bulan <= ?");
            params.add(hargaMaks);
        }
        sql.append(" ORDER BY harga_per_bulan ASC, nomor ASC");

        return jalankanQueryList(sql.toString(), params);
    }

    @Override
    public boolean cekNomorAda(String nomor, int excludeId) throws SQLException {
        String sql = "SELECT 1 FROM kamar WHERE nomor = ? AND id <> ? LIMIT 1";
        try (Connection c = KoneksiDB.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, nomor.trim());
            ps.setInt(2, excludeId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    @Override
    public void tambah(Kamar k) throws SQLException {
        String sql = "INSERT INTO kamar (nomor, harga_per_bulan, deposit, status) VALUES (?, ?, ?, ?)";
        try (Connection c = KoneksiDB.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, k.getNomor());
            ps.setBigDecimal(2, k.getHargaPerBulan());
            ps.setBigDecimal(3, k.getDeposit());
            ps.setString(4, k.getStatus());
            ps.executeUpdate();
        }
    }

    @Override
    public void ubah(Kamar k) throws SQLException {
        String sql = "UPDATE kamar SET nomor = ?, harga_per_bulan = ?, deposit = ?, status = ? WHERE id = ?";
        try (Connection c = KoneksiDB.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, k.getNomor());
            ps.setBigDecimal(2, k.getHargaPerBulan());
            ps.setBigDecimal(3, k.getDeposit());
            ps.setString(4, k.getStatus());
            ps.setInt(5, k.getId());
            ps.executeUpdate();
        }
    }

    @Override
    public void hapus(int id) throws SQLException {
        String sql = "DELETE FROM kamar WHERE id = ?";
        try (Connection c = KoneksiDB.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    @Override
    public void ubahStatus(int id, String status) throws SQLException {
        if (status == null || !STATUS_VALID.contains(status)) {
            throw new IllegalArgumentException("Status kamar tidak valid: " + status);
        }
        String sql = "UPDATE kamar SET status = ? WHERE id = ?";
        try (Connection c = KoneksiDB.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    private List<Kamar> jalankanQueryList(String sql, List<Object> params) throws SQLException {
        List<Kamar> list = new ArrayList<>();
        try (Connection c = KoneksiDB.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Kamar(
                            rs.getInt("id"),
                            rs.getString("nomor"),
                            rs.getBigDecimal("harga_per_bulan"),
                            rs.getBigDecimal("deposit"),
                            rs.getString("status")));
                }
            }
        }
        return list;
    }

    public static void main(String[] args) throws SQLException {
        KamarDAO dao = new KamarDAOImpl();
        System.out.println("Semua kamar: " + dao.ambilSemua("", "SEMUA").size());
        System.out.println("Kosong <= 1.5jt: " + dao.cariKosong("", new BigDecimal("1500000")).size());
        System.out.println("A-01 ada? " + dao.cekNomorAda("A-01", 0));
    }
}