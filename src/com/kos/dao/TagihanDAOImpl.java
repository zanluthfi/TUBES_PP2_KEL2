package com.kos.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

import com.kos.db.KoneksiDB;
import com.kos.model.Tagihan;

public class TagihanDAOImpl implements TagihanDAO {

    private static final String BASE_SELECT
            = "SELECT t.*, p.nama AS nama_penyewa, k.nomor AS nomor_kamar "
            + "FROM tagihan t "
            + "JOIN sewa s ON s.id = t.sewa_id "
            + "JOIN penyewa p ON p.id = s.penyewa_id "
            + "JOIN kamar k ON k.id = s.kamar_id ";

    @Override
    public void buatTagihanAwal(int sewaId, String periode) throws SQLException {
        validasiPeriode(periode);
        String sql = "INSERT INTO tagihan "
                + "(sewa_id, periode, jenis, jumlah_sewa, jumlah_deposit, total, jatuh_tempo, status) "
                + "SELECT s.id, ?, 'AWAL', k.harga_per_bulan, k.deposit, (k.harga_per_bulan + k.deposit), "
                + "COALESCE(s.booking_expired_at, NOW() + INTERVAL 2 HOUR), 'BELUM_BAYAR' "
                + "FROM sewa s JOIN kamar k ON k.id = s.kamar_id "
                + "WHERE s.id = ? AND s.status = 'DIPESAN'";
        try (Connection c = KoneksiDB.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, periode.trim());
            ps.setInt(2, sewaId);
            if (ps.executeUpdate() == 0) {
                throw new SQLException("Sewa tidak ditemukan atau bukan berstatus DIPESAN.");
            }
        }
    }

    @Override
    public void generateBulanan(int sewaId, String periode) throws SQLException {
        validasiPeriode(periode);
        String sql = "INSERT INTO tagihan "
                + "(sewa_id, periode, jenis, jumlah_sewa, jumlah_deposit, total, jatuh_tempo, status) "
                + "SELECT s.id, ?, 'BULANAN', k.harga_per_bulan, 0, k.harga_per_bulan, "
                + "NOW() + INTERVAL 2 DAY, 'BELUM_BAYAR' "
                + "FROM sewa s JOIN kamar k ON k.id = s.kamar_id "
                + "WHERE s.id = ? AND s.status = 'AKTIF'";
        try (Connection c = KoneksiDB.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, periode.trim());
            ps.setInt(2, sewaId);
            if (ps.executeUpdate() == 0) {
                throw new SQLException("Sewa tidak ditemukan atau bukan berstatus AKTIF.");
            }
        }
    }

    @Override
    public List<Tagihan> cariTagihanPenyewa(int penyewaId) throws SQLException {
        String sql = BASE_SELECT + "WHERE s.penyewa_id = ? ORDER BY t.periode DESC, t.id DESC";
        List<Tagihan> list = new ArrayList<>();
        try (Connection c = KoneksiDB.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, penyewaId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    @Override
    public List<Tagihan> laporanTagihan(String periode, String status) throws SQLException {
        StringBuilder sql = new StringBuilder(BASE_SELECT + "WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (periode != null && !periode.trim().isEmpty()) {
            sql.append(" AND t.periode = ?");
            params.add(periode.trim());
        }
        if (status != null && !status.equals("SEMUA")) {
            sql.append(" AND t.status = ?");
            params.add(status);
        }
        sql.append(" ORDER BY t.periode DESC, k.nomor ASC");

        List<Tagihan> list = new ArrayList<>();
        try (Connection c = KoneksiDB.getConnection(); PreparedStatement ps = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    private void validasiPeriode(String periode) {
        if (periode == null || !periode.trim().matches("\\d{4}-(0[1-9]|1[0-2])")) {
            throw new IllegalArgumentException("Format periode harus YYYY-MM dengan bulan 01-12 (contoh: 2026-12).");
        }
    }

    private Tagihan mapRow(ResultSet rs) throws SQLException {
        Tagihan t = new Tagihan();
        t.setId(rs.getInt("id"));
        t.setSewaId(rs.getInt("sewa_id"));
        t.setNomorKamar(rs.getString("nomor_kamar"));
        t.setNamaPenyewa(rs.getString("nama_penyewa"));
        t.setPeriode(rs.getString("periode"));
        t.setJenis(rs.getString("jenis"));
        t.setJumlahSewa(rs.getBigDecimal("jumlah_sewa"));
        t.setJumlahDeposit(rs.getBigDecimal("jumlah_deposit"));
        t.setTotal(rs.getBigDecimal("total"));
        Timestamp jt = rs.getTimestamp("jatuh_tempo");
        if (jt != null) {
            t.setJatuhTempo(jt.toLocalDateTime());
        }
        t.setStatus(rs.getString("status"));
        Timestamp dp = rs.getTimestamp("dibayar_pada");
        if (dp != null) {
            t.setDibayarPada(dp.toLocalDateTime());
        }
        return t;
    }

    public static void main(String[] args) throws SQLException {
        TagihanDAO dao = new TagihanDAOImpl();
        List<Tagihan> semua = dao.laporanTagihan("", "SEMUA");
        BigDecimal total = semua.stream().map(Tagihan::getTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        System.out.println("Semua tagihan: " + semua.size() + " | Total=" + total);
        System.out.println("BELUM_BAYAR: " + dao.laporanTagihan("", "BELUM_BAYAR").size());
        System.out.println("TERLAMBAT: " + dao.laporanTagihan("", "TERLAMBAT").size());
    }
}
