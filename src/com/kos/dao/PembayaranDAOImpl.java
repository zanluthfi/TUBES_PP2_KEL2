package com.kos.dao;

import com.kos.db.KoneksiDB;
import com.kos.model.Pembayaran;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * Implementasi JDBC untuk PembayaranDAO.
 * Disesuaikan langsung dengan db/schema.sql dan model/Pembayaran.java.
 */
public class PembayaranDAOImpl implements PembayaranDAO {

    /**
     * Pastikan yang masuk ke kolom bukti_transfer hanya nama file unik
     * (contoh: bukti_budi_123.jpg), bukan path laptop seperti C:\Users\...
     */
    private void validasiNamaFile(String namaFile) {
        if (namaFile == null || namaFile.isBlank()) {
            throw new IllegalArgumentException("Nama file bukti transfer wajib diisi.");
        }
        String trimmed = namaFile.trim();
        if (trimmed.length() > 255) {
            throw new IllegalArgumentException("Nama file bukti transfer maksimal 255 karakter.");
        }
        if (trimmed.contains("/") || trimmed.contains("\\") || trimmed.contains(":")) {
            throw new IllegalArgumentException(
                    "Simpan nama file saja (tanpa path folder) ke database.");
        }
    }

    @Override
    public int uploadBukti(int tagihanId, String namaFileBukti) throws SQLException {
        // GUI (BayarFrame) menyalin file ke uploads/ lewat FileUploadUtil dulu,
        // lalu mengirim nama file unik hasil salinannya ke method ini.
        validasiNamaFile(namaFileBukti);

        // Kunci baris tagihan & cek apakah batas waktu (timer) sudah lewat pakai jam MySQL
        String sqlCekTagihan =
                "SELECT status, jenis, (NOW() > jatuh_tempo) AS sudah_lewat "
                + "FROM tagihan WHERE id = ? FOR UPDATE";
        String sqlInsertPembayaran =
                "INSERT INTO pembayaran (tagihan_id, tgl_bayar, bukti_transfer, status_verifikasi) "
                + "VALUES (?, NOW(), ?, 'MENUNGGU')";
        String sqlUpdateTagihan =
                "UPDATE tagihan SET status = 'MENUNGGU_VERIFIKASI' WHERE id = ?";

        try (Connection conn = KoneksiDB.getConnection()) {
            conn.setAutoCommit(false); // Mulai transaksi multi-tabel
            try {
                String statusTagihan;
                String jenisTagihan;
                boolean sudahLewat;

                // 1. Cek status tagihan saat ini
                try (PreparedStatement psCek = conn.prepareStatement(sqlCekTagihan)) {
                    psCek.setInt(1, tagihanId);
                    try (ResultSet rs = psCek.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException(
                                    "Tagihan dengan ID " + tagihanId + " tidak ditemukan.");
                        }
                        statusTagihan = rs.getString("status");
                        jenisTagihan = rs.getString("jenis");
                        sudahLewat = rs.getInt("sudah_lewat") == 1;
                    }
                }

                // Tolak jika status tagihan tidak memungkinkan pembayaran baru
                if ("LUNAS".equals(statusTagihan) || "DIBATALKAN".equals(statusTagihan)) {
                    throw new SQLException(
                            "Tagihan berstatus " + statusTagihan + " tidak dapat dibayar lagi.");
                }
                if ("MENUNGGU_VERIFIKASI".equals(statusTagihan)) {
                    throw new SQLException(
                            "Bukti pembayaran sebelumnya masih menunggu verifikasi Admin.");
                }
                // Khusus tagihan AWAL, dilarang upload/upload ulang jika timer booking 2 jam sudah habis
                if ("AWAL".equals(jenisTagihan) && sudahLewat) {
                    throw new SQLException(
                            "Batas waktu pembayaran booking awal sudah habis.");
                }

                // 2. Masukkan baris pembayaran baru (status default MENUNGGU)
                int pembayaranId;
                try (PreparedStatement psInsert = conn.prepareStatement(
                        sqlInsertPembayaran, Statement.RETURN_GENERATED_KEYS)) {
                    psInsert.setInt(1, tagihanId);
                    psInsert.setString(2, namaFileBukti.trim());
                    psInsert.executeUpdate();

                    try (ResultSet keys = psInsert.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Gagal mendapatkan ID pembayaran baru.");
                        }
                        pembayaranId = keys.getInt(1);
                    }
                }

                // 3. Ubah status tagihan menjadi MENUNGGU_VERIFIKASI
                try (PreparedStatement psUpdate = conn.prepareStatement(sqlUpdateTagihan)) {
                    psUpdate.setInt(1, tagihanId);
                    psUpdate.executeUpdate();
                }

                conn.commit(); // Kedua query sukses -> simpan permanen
                return pembayaranId;

            } catch (SQLException | RuntimeException e) {
                try {
                    conn.rollback(); // Ada error -> batalkan semua perubahan
                } catch (SQLException rollbackEx) {
                    e.addSuppressed(rollbackEx);
                }
                throw e;
            } finally {
                try {
                    conn.setAutoCommit(true);
                } catch (SQLException ignored) {
                    // Koneksi akan langsung ditutup oleh try-with-resources
                }
            }
        }
    }

    @Override
    public List<Pembayaran> getByTagihan(int tagihanId) throws SQLException {
        String sql = "SELECT id, tagihan_id, tgl_bayar, bukti_transfer, "
                + "status_verifikasi, alasan_tolak, verified_by "
                + "FROM pembayaran WHERE tagihan_id = ? "
                + "ORDER BY tgl_bayar DESC, id DESC";

        List<Pembayaran> hasil = new ArrayList<>();
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, tagihanId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    hasil.add(mapRow(rs));
                }
            }
        }
        return hasil;
    }

    @Override
    public List<Pembayaran> getMenungguVerifikasi() throws SQLException {
        String sql = "SELECT id, tagihan_id, tgl_bayar, bukti_transfer, "
                + "status_verifikasi, alasan_tolak, verified_by "
                + "FROM pembayaran WHERE status_verifikasi = 'MENUNGGU' "
                + "ORDER BY tgl_bayar ASC, id ASC";

        List<Pembayaran> hasil = new ArrayList<>();
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                hasil.add(mapRow(rs));
            }
        }
        return hasil;
    }

    @Override
    public void verifikasiTx(int pembayaranId, boolean valid, String alasanTolak, int adminUserId)
            throws SQLException {
        // Jika Admin menolak bukti, alasan penolakan wajib diisi
        if (!valid && (alasanTolak == null || alasanTolak.isBlank())) {
            throw new IllegalArgumentException(
                    "Alasan penolakan wajib diisi jika bukti tidak valid.");
        }

        // Ambil info tagihan + sewa sekaligus bandingkan NOW() > jatuh_tempo di server MySQL
        String sqlCek = "SELECT p.tagihan_id, p.status_verifikasi, t.jenis, t.status AS status_tagihan, "
                + "s.status AS status_sewa, (NOW() > t.jatuh_tempo) AS sudah_lewat "
                + "FROM pembayaran p "
                + "JOIN tagihan t ON p.tagihan_id = t.id "
                + "JOIN sewa s ON s.id = t.sewa_id "
                + "WHERE p.id = ? FOR UPDATE";

        String sqlUpdateBayarValid =
                "UPDATE pembayaran SET status_verifikasi = 'VALID', alasan_tolak = NULL, "
                + "verified_by = ? WHERE id = ?";
        String sqlUpdateTagihanLunas =
                "UPDATE tagihan SET status = 'LUNAS', dibayar_pada = NOW() WHERE id = ?";

        String sqlUpdateBayarTolak =
                "UPDATE pembayaran SET status_verifikasi = 'TIDAK_VALID', alasan_tolak = ?, "
                + "verified_by = ? WHERE id = ?";
        String sqlUpdateTagihanKembali =
                "UPDATE tagihan SET status = ? WHERE id = ?";

        try (Connection conn = KoneksiDB.getConnection()) {
            conn.setAutoCommit(false); // Mulai transaksi verifikasi Admin
            try {
                int tagihanId;
                String statusVerifikasi;
                String jenisTagihan;
                String statusTagihan;
                String statusSewa;
                boolean sudahLewatJatuhTempo;

                try (PreparedStatement psCek = conn.prepareStatement(sqlCek)) {
                    psCek.setInt(1, pembayaranId);
                    try (ResultSet rs = psCek.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Data pembayaran tidak ditemukan.");
                        }
                        tagihanId = rs.getInt("tagihan_id");
                        statusVerifikasi = rs.getString("status_verifikasi");
                        jenisTagihan = rs.getString("jenis");
                        statusTagihan = rs.getString("status_tagihan");
                        statusSewa = rs.getString("status_sewa");
                        sudahLewatJatuhTempo = rs.getInt("sudah_lewat") == 1;
                    }
                }

                // Cegah verifikasi ulang pada pembayaran yang sudah selesai diproses
                if (!"MENUNGGU".equals(statusVerifikasi)) {
                    throw new SQLException(
                            "Pembayaran ini sudah diverifikasi sebelumnya ("
                            + statusVerifikasi + ").");
                }

                if (valid) {
                    // B-01: cegah menyetujui bukti bayar untuk tagihan DIBATALKAN / booking yang sudah BATAL
                    if ("DIBATALKAN".equals(statusTagihan)
                            || ("AWAL".equals(jenisTagihan) && !"DIPESAN".equals(statusSewa))) {
                        throw new SQLException(
                                "Pembayaran tidak dapat disetujui karena tagihan berstatus "
                                + statusTagihan + " atau sewa berstatus " + statusSewa + ".");
                    }
                    // Bukti VALID -> tandai pembayaran VALID & tagihan LUNAS
                    try (PreparedStatement psBayar = conn.prepareStatement(sqlUpdateBayarValid)) {
                        psBayar.setInt(1, adminUserId);
                        psBayar.setInt(2, pembayaranId);
                        psBayar.executeUpdate();
                    }
                    try (PreparedStatement psTagihan = conn.prepareStatement(sqlUpdateTagihanLunas)) {
                        psTagihan.setInt(1, tagihanId);
                        psTagihan.executeUpdate();
                    }
                } else {
                    // Bukti TIDAK_VALID -> wajib simpan alasan tolak
                    try (PreparedStatement psBayar = conn.prepareStatement(sqlUpdateBayarTolak)) {
                        psBayar.setString(1, alasanTolak.trim());
                        psBayar.setInt(2, adminUserId);
                        psBayar.setInt(3, pembayaranId);
                        psBayar.executeUpdate();
                    }

                    // Aturan bisnis wajib: tagihan BULANAN lewat jatuh tempo kembali ke TERLAMBAT
                    String statusTagihanBaru = ("BULANAN".equals(jenisTagihan) && sudahLewatJatuhTempo)
                            ? "TERLAMBAT"
                            : "BELUM_BAYAR";

                    try (PreparedStatement psTagihan = conn.prepareStatement(sqlUpdateTagihanKembali)) {
                        psTagihan.setString(1, statusTagihanBaru);
                        psTagihan.setInt(2, tagihanId);
                        psTagihan.executeUpdate();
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
     * Memetakan 1 baris ResultSet menjadi objek model Pembayaran.
     */
    private Pembayaran mapRow(ResultSet rs) throws SQLException {
        Pembayaran p = new Pembayaran();
        p.setId(rs.getInt("id"));
        p.setTagihanId(rs.getInt("tagihan_id"));

        Timestamp tglBayar = rs.getTimestamp("tgl_bayar");
        p.setTglBayar(tglBayar != null ? tglBayar.toLocalDateTime() : null);

        p.setBuktiTransfer(rs.getString("bukti_transfer"));
        p.setStatusVerifikasi(rs.getString("status_verifikasi"));
        p.setAlasanTolak(rs.getString("alasan_tolak"));

        // rs.wasNull() wajib dicek karena verified_by boleh bernilai NULL di schema.sql
        int verifiedBy = rs.getInt("verified_by");
        p.setVerifiedBy(rs.wasNull() ? null : verifiedBy);
        return p;
    }
}