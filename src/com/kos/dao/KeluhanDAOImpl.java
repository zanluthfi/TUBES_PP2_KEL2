package com.kos.dao;

import com.kos.db.KoneksiDB;
import com.kos.model.Keluhan;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * Implementasi JDBC untuk KeluhanDAO.
 * Disesuaikan langsung dengan db/schema.sql dan model/Keluhan.java.
 */
public class KeluhanDAOImpl implements KeluhanDAO {

    private static final String KOLOM_KELUHAN =
            "k.id, k.sewa_id, k.rekap_id, k.kategori, k.deskripsi, k.foto, "
            + "k.status, k.alasan_tolak, k.catatan_perbaikan, k.ditangani_oleh, k.tanggal_selesai";

    @Override
    public int ajukan(Keluhan keluhan) throws SQLException {
        if (keluhan == null) {
            throw new IllegalArgumentException("Data keluhan tidak boleh null.");
        }
        if (keluhan.getKategori() == null || keluhan.getKategori().isBlank()) {
            throw new IllegalArgumentException("Kategori keluhan wajib dipilih.");
        }
        if (keluhan.getKategori().trim().length() > 50) {
            throw new IllegalArgumentException("Kategori keluhan maksimal 50 karakter.");
        }
        if (keluhan.getDeskripsi() == null || keluhan.getDeskripsi().isBlank()) {
            throw new IllegalArgumentException("Deskripsi keluhan wajib diisi.");
        }

        // Validasi lampiran foto opsional: simpan nama file saja, bukan path absolut
        String foto = keluhan.getFoto();
        if (foto != null && !foto.isBlank()) {
            String trimmedFoto = foto.trim();
            if (trimmedFoto.length() > 255) {
                throw new IllegalArgumentException("Nama file foto maksimal 255 karakter.");
            }
            if (trimmedFoto.contains("/") || trimmedFoto.contains("\\") || trimmedFoto.contains(":")) {
                throw new IllegalArgumentException(
                        "Simpan nama file foto saja (tanpa path folder) ke database.");
            }
        }

        String sqlCekSewa = "SELECT status FROM sewa WHERE id = ?";
        String sqlInsert =
                "INSERT INTO keluhan (sewa_id, kategori, deskripsi, foto, status) "
                + "VALUES (?, ?, ?, ?, 'DIAJUKAN')";

        try (Connection conn = KoneksiDB.getConnection()) {
            // Pastikan keluhan hanya boleh diajukan jika sewa berstatus AKTIF
            try (PreparedStatement psCek = conn.prepareStatement(sqlCekSewa)) {
                psCek.setInt(1, keluhan.getSewaId());
                try (ResultSet rs = psCek.executeQuery()) {
                    if (!rs.next()) {
                        throw new SQLException("Data sewa tidak ditemukan.");
                    }
                    String statusSewa = rs.getString("status");
                    if (!"AKTIF".equals(statusSewa)) {
                        throw new SQLException(
                                "Keluhan hanya dapat diajukan saat status sewa AKTIF (saat ini: "
                                + statusSewa + ").");
                    }
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(
                    sqlInsert, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, keluhan.getSewaId());
                ps.setString(2, keluhan.getKategori().trim());
                ps.setString(3, keluhan.getDeskripsi().trim());
                if (foto == null || foto.isBlank()) {
                    ps.setNull(4, Types.VARCHAR);
                } else {
                    ps.setString(4, foto.trim());
                }
                ps.executeUpdate();

                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new SQLException("Gagal mendapatkan ID keluhan baru.");
                    }
                    int idBaru = keys.getInt(1);
                    keluhan.setId(idBaru);
                    keluhan.setStatus("DIAJUKAN");
                    return idBaru;
                }
            }
        }
    }

    @Override
    public List<Keluhan> getByPenyewa(int penyewaId) throws SQLException {
        String sql = "SELECT " + KOLOM_KELUHAN
                + " FROM keluhan k JOIN sewa s ON k.sewa_id = s.id"
                + " WHERE s.penyewa_id = ? ORDER BY k.id DESC";

        List<Keluhan> hasil = new ArrayList<>();
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, penyewaId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    hasil.add(mapRow(rs));
                }
            }
        }
        return hasil;
    }

    @Override
    public List<Keluhan> getByStatus(String status) throws SQLException {
        boolean semua = (status == null || status.isBlank() || "SEMUA".equalsIgnoreCase(status));
        String sql = "SELECT " + KOLOM_KELUHAN + " FROM keluhan k"
                + (semua ? "" : " WHERE k.status = ?")
                + " ORDER BY k.id DESC";

        List<Keluhan> hasil = new ArrayList<>();
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (!semua) {
                ps.setString(1, status.trim());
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
    public List<Keluhan> getByRekap(int rekapId) throws SQLException {
        String sql = "SELECT " + KOLOM_KELUHAN
                + " FROM keluhan k WHERE k.rekap_id = ? ORDER BY k.id ASC";

        List<Keluhan> hasil = new ArrayList<>();
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, rekapId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    hasil.add(mapRow(rs));
                }
            }
        }
        return hasil;
    }

    @Override
    public void verifikasiAdmin(int keluhanId, boolean disetujui, String alasanTolak)
            throws SQLException {
        if (!disetujui && (alasanTolak == null || alasanTolak.isBlank())) {
            throw new IllegalArgumentException("Alasan penolakan keluhan wajib diisi.");
        }

        // WHERE status = 'DIAJUKAN' mencegah perubahan status yang tidak sesuai alur
        String sql = disetujui
                ? "UPDATE keluhan SET status = 'MENUNGGU_REKAP', alasan_tolak = NULL "
                  + "WHERE id = ? AND status = 'DIAJUKAN'"
                : "UPDATE keluhan SET status = 'DITOLAK', alasan_tolak = ? "
                  + "WHERE id = ? AND status = 'DIAJUKAN'";

        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (disetujui) {
                ps.setInt(1, keluhanId);
            } else {
                ps.setString(1, alasanTolak.trim());
                ps.setInt(2, keluhanId);
            }

            if (ps.executeUpdate() == 0) {
                throw new SQLException(
                        "Keluhan tidak ditemukan atau statusnya bukan lagi DIAJUKAN.");
            }
        }
    }

    @Override
    public List<Keluhan> filterUntukPengelola(String status, String keywordKamar)
            throws SQLException {
        // Susun query filter SQL dinamis dengan placeholder '?' (F5, anti SQL injection)
        StringBuilder sql = new StringBuilder("SELECT ").append(KOLOM_KELUHAN)
                .append(" FROM keluhan k")
                .append(" JOIN sewa s ON k.sewa_id = s.id")
                .append(" JOIN kamar km ON s.kamar_id = km.id")
                .append(" JOIN rekap_keluhan r ON k.rekap_id = r.id")
                .append(" WHERE r.status IN ('DIKIRIM', 'SELESAI')");
        // Rekap berstatus DRAFT sengaja belum ditampilkan ke Pengelola

        List<String> params = new ArrayList<>();
        if (status != null && !status.isBlank() && !"SEMUA".equalsIgnoreCase(status)) {
            sql.append(" AND k.status = ?");
            params.add(status.trim());
        }
        if (keywordKamar != null && !keywordKamar.isBlank()) {
            sql.append(" AND km.nomor LIKE ?");
            params.add("%" + keywordKamar.trim() + "%");
        }
        sql.append(" ORDER BY k.id DESC");

        List<Keluhan> hasil = new ArrayList<>();
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setString(i + 1, params.get(i));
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
    public void tanganiPengelola(int keluhanId, String statusBaru,
                                 String catatanPerbaikan, int pengelolaUserId)
            throws SQLException {
        if (!"DIPROSES".equals(statusBaru) && !"SELESAI".equals(statusBaru)) {
            throw new IllegalArgumentException(
                    "Status perbaikan hanya boleh DIPROSES atau SELESAI.");
        }
        if ("SELESAI".equals(statusBaru)
                && (catatanPerbaikan == null || catatanPerbaikan.isBlank())) {
            throw new IllegalArgumentException(
                    "Catatan perbaikan wajib diisi saat menandai keluhan SELESAI.");
        }

        // LEFT JOIN ke rekap_keluhan agar bisa bedakan: belum masuk rekap vs rekap masih DRAFT
        String sqlCek = "SELECT k.rekap_id, k.status, r.status AS status_rekap "
                + "FROM keluhan k "
                + "LEFT JOIN rekap_keluhan r ON k.rekap_id = r.id "
                + "WHERE k.id = ? FOR UPDATE";
        String sqlUpdateProses =
                "UPDATE keluhan SET status = 'DIPROSES', catatan_perbaikan = ?, "
                + "ditangani_oleh = ? WHERE id = ?";
        // Kolom tanggal_selesai di schema.sql bertipe DATETIME, jadi cocok memakai NOW()
        String sqlUpdateSelesai =
                "UPDATE keluhan SET status = 'SELESAI', catatan_perbaikan = ?, "
                + "ditangani_oleh = ?, tanggal_selesai = NOW() WHERE id = ?";
        String sqlCekSisa =
                "SELECT COUNT(*) FROM keluhan WHERE rekap_id = ? AND status <> 'SELESAI'";
        String sqlSelesaiRekap =
                "UPDATE rekap_keluhan SET status = 'SELESAI' WHERE id = ?";

        try (Connection conn = KoneksiDB.getConnection()) {
            conn.setAutoCommit(false); // Mulai transaksi penanganan + cek penutupan rekap
            try {
                Integer rekapId;
                String statusLama;
                String statusRekap;

                try (PreparedStatement psCek = conn.prepareStatement(sqlCek)) {
                    psCek.setInt(1, keluhanId);
                    try (ResultSet rs = psCek.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Data keluhan tidak ditemukan.");
                        }
                        int rawRekapId = rs.getInt("rekap_id");
                        rekapId = rs.wasNull() ? null : rawRekapId;
                        statusLama = rs.getString("status");
                        statusRekap = rs.getString("status_rekap");
                    }
                }

                if (!"MENUNGGU_REKAP".equals(statusLama) && !"DIPROSES".equals(statusLama)) {
                    throw new SQLException(
                            "Keluhan berstatus " + statusLama + " tidak dapat ditangani Pengelola.");
                }
                if (rekapId == null) {
                    throw new SQLException(
                            "Keluhan ini belum dimasukkan Admin ke batch rekap mana pun.");
                }
                if (!"DIKIRIM".equals(statusRekap)) {
                    throw new SQLException(
                            "Keluhan hanya dapat ditangani saat status rekap DIKIRIM (saat ini: "
                            + statusRekap + ").");
                }

                if ("DIPROSES".equals(statusBaru)) {
                    try (PreparedStatement ps = conn.prepareStatement(sqlUpdateProses)) {
                        if (catatanPerbaikan == null || catatanPerbaikan.isBlank()) {
                            ps.setNull(1, Types.VARCHAR);
                        } else {
                            ps.setString(1, catatanPerbaikan.trim());
                        }
                        ps.setInt(2, pengelolaUserId);
                        ps.setInt(3, keluhanId);
                        ps.executeUpdate();
                    }
                } else {
                    try (PreparedStatement ps = conn.prepareStatement(sqlUpdateSelesai)) {
                        ps.setString(1, catatanPerbaikan.trim());
                        ps.setInt(2, pengelolaUserId);
                        ps.setInt(3, keluhanId);
                        ps.executeUpdate();
                    }

                    // Jika seluruh keluhan dalam batch rekap ini sudah SELESAI -> tutup rekap otomatis
                    int sisaBelumSelesai;
                    try (PreparedStatement psSisa = conn.prepareStatement(sqlCekSisa)) {
                        psSisa.setInt(1, rekapId);
                        try (ResultSet rs = psSisa.executeQuery()) {
                            rs.next();
                            sisaBelumSelesai = rs.getInt(1);
                        }
                    }
                    if (sisaBelumSelesai == 0) {
                        try (PreparedStatement psRekap = conn.prepareStatement(sqlSelesaiRekap)) {
                            psRekap.setInt(1, rekapId);
                            psRekap.executeUpdate();
                        }
                    }
                }

                conn.commit();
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

    /**
     * Memetakan 1 baris ResultSet menjadi objek model Keluhan.
     */
    private Keluhan mapRow(ResultSet rs) throws SQLException {
        Keluhan k = new Keluhan();
        k.setId(rs.getInt("id"));
        k.setSewaId(rs.getInt("sewa_id"));

        // rs.wasNull() wajib dicek karena rekap_id dan ditangani_oleh boleh NULL
        int rekapId = rs.getInt("rekap_id");
        k.setRekapId(rs.wasNull() ? null : rekapId);

        k.setKategori(rs.getString("kategori"));
        k.setDeskripsi(rs.getString("deskripsi"));
        k.setFoto(rs.getString("foto"));
        k.setStatus(rs.getString("status"));
        k.setAlasanTolak(rs.getString("alasan_tolak"));
        k.setCatatanPerbaikan(rs.getString("catatan_perbaikan"));

        int ditanganiOleh = rs.getInt("ditangani_oleh");
        k.setDitanganiOleh(rs.wasNull() ? null : ditanganiOleh);

        Timestamp tglSelesai = rs.getTimestamp("tanggal_selesai");
        k.setTanggalSelesai(tglSelesai != null ? tglSelesai.toLocalDateTime() : null);
        return k;
    }
}