package com.kos.dao;

import com.kos.db.KoneksiDB;
import com.kos.model.RekapKeluhan;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Implementasi JDBC untuk RekapKeluhanDAO.
 * Disesuaikan langsung dengan db/schema.sql dan model/RekapKeluhan.java.
 */
public class RekapKeluhanDAOImpl implements RekapKeluhanDAO {

    @Override
    public int buatRekapMingguan(RekapKeluhan rekap, List<Integer> keluhanIds)
            throws SQLException {
        if (rekap == null) {
            throw new IllegalArgumentException("Data rekap tidak boleh null.");
        }
        if (rekap.getKodeRekap() == null || rekap.getKodeRekap().isBlank()) {
            throw new IllegalArgumentException("Kode rekap wajib diisi (dan harus unik).");
        }
        if (rekap.getKodeRekap().trim().length() > 30) {
            throw new IllegalArgumentException("Kode rekap maksimal 30 karakter.");
        }
        if (rekap.getPeriodeAwal() == null || rekap.getPeriodeAkhir() == null) {
            throw new IllegalArgumentException("Periode awal dan akhir rekap wajib diisi.");
        }
        if (rekap.getPeriodeAkhir().isBefore(rekap.getPeriodeAwal())) {
            throw new IllegalArgumentException(
                    "Periode akhir tidak boleh lebih awal dari periode awal.");
        }
        if (keluhanIds == null || keluhanIds.isEmpty()) {
            throw new IllegalArgumentException(
                    "Pilih minimal 1 keluhan untuk dimasukkan ke rekap.");
        }

        // Hapus ID duplikat jika ada supaya validasi jumlah baris update akurat
        Set<Integer> unikKeluhanIds = new HashSet<>(keluhanIds);

        // Default langsung DIKIRIM agar terlihat Pengelola; boleh juga DRAFT bila Admin mau simpan dulu
        String statusAwal = (rekap.getStatus() == null || rekap.getStatus().isBlank())
                ? "DIKIRIM"
                : rekap.getStatus().trim();
        if (!"DRAFT".equals(statusAwal) && !"DIKIRIM".equals(statusAwal)) {
            throw new IllegalArgumentException(
                    "Status awal rekap baru hanya boleh DRAFT atau DIKIRIM.");
        }

        String sqlInsertRekap =
                "INSERT INTO rekap_keluhan (kode_rekap, periode_awal, periode_akhir, "
                + "status, dibuat_oleh, catatan_admin) VALUES (?, ?, ?, ?, ?, ?)";
        String sqlTautkanKeluhan =
                "UPDATE keluhan SET rekap_id = ? "
                + "WHERE id = ? AND status = 'MENUNGGU_REKAP' AND rekap_id IS NULL";

        try (Connection conn = KoneksiDB.getConnection()) {
            conn.setAutoCommit(false); // Mulai transaksi buat rekap + tautkan keluhan
            try {
                // 1. Insert header rekap_keluhan
                int rekapId;
                try (PreparedStatement ps = conn.prepareStatement(
                        sqlInsertRekap, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, rekap.getKodeRekap().trim());
                    ps.setDate(2, Date.valueOf(rekap.getPeriodeAwal()));
                    ps.setDate(3, Date.valueOf(rekap.getPeriodeAkhir()));
                    ps.setString(4, statusAwal);
                    ps.setInt(5, rekap.getDibuatOleh());
                    if (rekap.getCatatanAdmin() == null || rekap.getCatatanAdmin().isBlank()) {
                        ps.setNull(6, Types.VARCHAR);
                    } else {
                        ps.setString(6, rekap.getCatatanAdmin().trim());
                    }
                    ps.executeUpdate();

                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Gagal mendapatkan ID rekap baru.");
                        }
                        rekapId = keys.getInt(1);
                    }
                }

                // 2. Tautkan setiap keluhan terpilih (wajib masih MENUNGGU_REKAP & belum masuk rekap lain)
                try (PreparedStatement psUpdate = conn.prepareStatement(sqlTautkanKeluhan)) {
                    for (Integer keluhanId : unikKeluhanIds) {
                        if (keluhanId == null) {
                            throw new IllegalArgumentException("ID keluhan tidak boleh null.");
                        }
                        psUpdate.setInt(1, rekapId);
                        psUpdate.setInt(2, keluhanId);
                        if (psUpdate.executeUpdate() == 0) {
                            throw new SQLException("Keluhan ID " + keluhanId
                                    + " tidak berstatus MENUNGGU_REKAP atau sudah masuk rekap lain.");
                        }
                    }
                }

                conn.commit();
                rekap.setId(rekapId);
                rekap.setStatus(statusAwal);
                return rekapId;

            } catch (SQLIntegrityConstraintViolationException icvEx) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    icvEx.addSuppressed(rollbackEx);
                }
                // Kode error MySQL 1062 = Duplicate entry (bentrok UNIQUE kode_rekap)
                if (icvEx.getErrorCode() == 1062) {
                    throw new SQLException(
                            "Kode rekap '" + rekap.getKodeRekap().trim()
                            + "' sudah digunakan. Gunakan kode rekap lain.", icvEx);
                }
                throw new SQLException(
                        "Gagal membuat rekap karena data user pembuat tidak valid.", icvEx);
            } catch (SQLException | RuntimeException e) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    e.addSuppressed(rollbackEx);
                }
                throw e;
            } finally {
                try {
                    conn.setAutoCommit(true);
                } catch (SQLException ignored) {
                }
            }
        }
    }

    @Override
    public List<RekapKeluhan> getDaftarRekap(String filterStatus) throws SQLException {
        boolean semua = (filterStatus == null || filterStatus.isBlank()
                || "SEMUA".equalsIgnoreCase(filterStatus));
        String sql = "SELECT id, kode_rekap, periode_awal, periode_akhir, "
                + "status, dibuat_oleh, catatan_admin FROM rekap_keluhan"
                + (semua ? "" : " WHERE status = ?")
                + " ORDER BY id DESC";

        List<RekapKeluhan> hasil = new ArrayList<>();
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (!semua) {
                ps.setString(1, filterStatus.trim());
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    hasil.add(mapRow(rs));
                }
            }
        }
        return hasil;
    }

    @Override
    public void updateStatusRekap(int rekapId, String statusBaru) throws SQLException {
        if (!"DRAFT".equals(statusBaru)
                && !"DIKIRIM".equals(statusBaru)
                && !"SELESAI".equals(statusBaru)) {
            throw new IllegalArgumentException(
                    "Status rekap hanya boleh DRAFT, DIKIRIM, atau SELESAI.");
        }

        String sql = "UPDATE rekap_keluhan SET status = ? WHERE id = ?";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, statusBaru);
            ps.setInt(2, rekapId);
            if (ps.executeUpdate() == 0) {
                throw new SQLException(
                        "Data rekap dengan ID " + rekapId + " tidak ditemukan.");
            }
        }
    }

    /**
     * Memetakan 1 baris ResultSet menjadi objek model RekapKeluhan.
     */
    private RekapKeluhan mapRow(ResultSet rs) throws SQLException {
        RekapKeluhan r = new RekapKeluhan();
        r.setId(rs.getInt("id"));
        r.setKodeRekap(rs.getString("kode_rekap"));

        Date tglAwal = rs.getDate("periode_awal");
        r.setPeriodeAwal(tglAwal != null ? tglAwal.toLocalDate() : null);

        Date tglAkhir = rs.getDate("periode_akhir");
        r.setPeriodeAkhir(tglAkhir != null ? tglAkhir.toLocalDate() : null);

        r.setStatus(rs.getString("status"));
        r.setDibuatOleh(rs.getInt("dibuat_oleh"));
        r.setCatatanAdmin(rs.getString("catatan_admin"));
        return r;
    }
}