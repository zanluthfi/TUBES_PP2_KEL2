package com.kos.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.kos.db.KoneksiDB;
import com.kos.model.Sewa;

public class SewaDAOImpl implements SewaDAO {

    @Override
    public List<Sewa> ambilByStatus(String status) throws SQLException {
        boolean filter = status != null && !status.trim().isEmpty() && !status.equals("SEMUA");
        String sql = "SELECT s.*, p.nama AS nama_penyewa, k.nomor AS nomor_kamar "
                + "FROM sewa s "
                + "JOIN penyewa p ON p.id = s.penyewa_id "
                + "JOIN kamar k ON k.id = s.kamar_id "
                + (filter ? "WHERE s.status = ? " : "")
                + "ORDER BY s.created_at DESC";

        List<Sewa> list = new ArrayList<>();
        try (Connection c = KoneksiDB.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            if (filter) {
                ps.setString(1, status);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    @Override
    public void ajukanSewa(Sewa s) throws SQLException {
        String sql = "INSERT INTO sewa (penyewa_id, kamar_id, tgl_masuk, durasi_bulan, status) "
                + "VALUES (?, ?, ?, ?, 'MENGAJUKAN')";
        try (Connection c = KoneksiDB.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, s.getPenyewaId());
            ps.setInt(2, s.getKamarId());
            ps.setDate(3, Date.valueOf(s.getTglMasuk()));
            ps.setInt(4, s.getDurasiBulan());
            ps.executeUpdate();
        }
    }

    @Override
    public void updatePengajuanDitolak(int sewaId, String alasanTolak) throws SQLException {
        if (alasanTolak == null || alasanTolak.trim().isEmpty()) {
            throw new IllegalArgumentException("Alasan penolakan wajib diisi.");
        }
        String sql = "UPDATE sewa SET status = 'DITOLAK', alasan_tolak = ? WHERE id = ? AND status = 'MENGAJUKAN'";
        try (Connection c = KoneksiDB.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, alasanTolak.trim());
            ps.setInt(2, sewaId);
            if (ps.executeUpdate() == 0) {
                throw new SQLException("Pengajuan tidak ditemukan atau bukan berstatus MENGAJUKAN.");
            }
        }
    }

    @Override
    public void setujuiPengajuanTx(int sewaId, int kamarId, String noKontrak, LocalDate tglKontrak) throws SQLException {
        if (noKontrak == null || noKontrak.trim().isEmpty()) {
            throw new IllegalArgumentException("Nomor kontrak wajib diisi.");
        }
        if (tglKontrak == null) {
            throw new IllegalArgumentException("Tanggal kontrak wajib diisi.");
        }

        try (Connection c = KoneksiDB.getConnection()) {
            c.setAutoCommit(false);
            try {
                // Kunci baris kamar agar tidak terjadi double booking bersamaan
                String sqlCekKamar = "SELECT status FROM kamar WHERE id = ? FOR UPDATE";
                try (PreparedStatement ps = c.prepareStatement(sqlCekKamar)) {
                    ps.setInt(1, kamarId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Kamar tidak ditemukan.");
                        }
                        if (!"KOSONG".equals(rs.getString("status"))) {
                            throw new SQLException("Kamar sudah dipesan atau terisi.");
                        }
                    }
                }

                String sqlSewa = "UPDATE sewa SET status = 'DIPESAN', booking_expired_at = NOW() + INTERVAL 2 HOUR, "
                        + "no_kontrak = ?, tgl_kontrak = ?, alasan_tolak = NULL "
                        + "WHERE id = ? AND status = 'MENGAJUKAN'";
                try (PreparedStatement ps = c.prepareStatement(sqlSewa)) {
                    ps.setString(1, noKontrak.trim());
                    ps.setDate(2, Date.valueOf(tglKontrak));
                    ps.setInt(3, sewaId);
                    if (ps.executeUpdate() == 0) {
                        throw new SQLException("Pengajuan tidak ditemukan atau bukan berstatus MENGAJUKAN.");
                    }
                }

                try (PreparedStatement ps = c.prepareStatement("UPDATE kamar SET status = 'DIPESAN' WHERE id = ?")) {
                    ps.setInt(1, kamarId);
                    ps.executeUpdate();
                }

                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    @Override
    public void serahTerimaKunciTx(int sewaId, int kamarId, int jumlahKunci, String catatanKondisiAwal) throws SQLException {
        if (jumlahKunci < 0) {
            throw new IllegalArgumentException("Jumlah kunci tidak boleh negatif.");
        }

        try (Connection c = KoneksiDB.getConnection()) {
            c.setAutoCommit(false);
            try {
                // Pastikan tagihan AWAL sudah LUNAS sebelum serah terima kunci
                String sqlCek = "SELECT 1 FROM tagihan WHERE sewa_id = ? AND jenis = 'AWAL' AND status = 'LUNAS' LIMIT 1";
                try (PreparedStatement ps = c.prepareStatement(sqlCek)) {
                    ps.setInt(1, sewaId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Tagihan awal belum LUNAS. Serah terima kunci ditolak.");
                        }
                    }
                }

                String sqlSewa = "UPDATE sewa SET status = 'AKTIF', tgl_serah_terima = NOW(), "
                        + "jumlah_kunci = ?, catatan_kondisi_awal = ? WHERE id = ? AND status = 'DIPESAN'";
                try (PreparedStatement ps = c.prepareStatement(sqlSewa)) {
                    ps.setInt(1, jumlahKunci);
                    ps.setString(2, catatanKondisiAwal);
                    ps.setInt(3, sewaId);
                    if (ps.executeUpdate() == 0) {
                        throw new SQLException("Sewa tidak ditemukan atau bukan berstatus DIPESAN.");
                    }
                }

                try (PreparedStatement ps = c.prepareStatement("UPDATE kamar SET status = 'TERISI' WHERE id = ?")) {
                    ps.setInt(1, kamarId);
                    ps.executeUpdate();
                }

                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    @Override
    public void ajukanBerhenti(int sewaId, LocalDate tglKeluarRencana) throws SQLException {
        if (tglKeluarRencana == null) {
            throw new IllegalArgumentException("Tanggal rencana keluar wajib diisi.");
        }
        String sql = "UPDATE sewa SET status = 'PROSES_CHECKOUT', tgl_keluar_rencana = ? "
                + "WHERE id = ? AND status = 'AKTIF'";
        try (Connection c = KoneksiDB.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(tglKeluarRencana));
            ps.setInt(2, sewaId);
            if (ps.executeUpdate() == 0) {
                throw new SQLException("Sewa tidak ditemukan atau bukan berstatus AKTIF.");
            }
        }
    }

    @Override
    public BigDecimal hitungTunggakan(int sewaId) throws SQLException {
        try (Connection c = KoneksiDB.getConnection()) {
            return hitungTunggakan(c, sewaId);
        }
    }

    private BigDecimal hitungTunggakan(Connection c, int sewaId) throws SQLException {
        String sql = "SELECT COALESCE(SUM(total), 0) AS tunggakan FROM tagihan "
                + "WHERE sewa_id = ? AND status IN ('BELUM_BAYAR', 'TERLAMBAT')";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, sewaId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getBigDecimal("tunggakan") : BigDecimal.ZERO;
            }
        }
    }

    @Override
    public BigDecimal selesaiCheckoutTx(int sewaId, int kamarId, LocalDate tglKeluarAktual,
            BigDecimal biayaKerusakan, String catatanCheckout) throws SQLException {
        BigDecimal kerusakan = biayaKerusakan != null ? biayaKerusakan : BigDecimal.ZERO;
        if (kerusakan.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Biaya kerusakan tidak boleh negatif.");
        }
        if (tglKeluarAktual == null) {
            throw new IllegalArgumentException("Tanggal keluar aktual wajib diisi.");
        }

        try (Connection c = KoneksiDB.getConnection()) {
            c.setAutoCommit(false);
            try {
                BigDecimal depositAwal;
                try (PreparedStatement ps = c.prepareStatement("SELECT deposit FROM kamar WHERE id = ? FOR UPDATE")) {
                    ps.setInt(1, kamarId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Kamar tidak ditemukan.");
                        }
                        depositAwal = rs.getBigDecimal("deposit");
                    }
                }

                BigDecimal tunggakan = hitungTunggakan(c, sewaId);
                BigDecimal potongan = kerusakan.add(tunggakan);
                BigDecimal dikembalikan = Sewa.hitungDepositDikembalikan(depositAwal, kerusakan, tunggakan);

                // B-03: lunasi tagihan yang tertutup sisa deposit (setelah biaya kerusakan)
                BigDecimal sisaDeposit = depositAwal.subtract(kerusakan);
                if (sisaDeposit.compareTo(BigDecimal.ZERO) > 0) {
                    String sqlUnpaid = "SELECT id, total FROM tagihan "
                            + "WHERE sewa_id = ? AND status IN ('BELUM_BAYAR', 'TERLAMBAT') "
                            + "ORDER BY periode ASC, id ASC";
                    java.util.List<Integer> tagihanLunas = new ArrayList<>();
                    try (PreparedStatement ps = c.prepareStatement(sqlUnpaid)) {
                        ps.setInt(1, sewaId);
                        try (ResultSet rs = ps.executeQuery()) {
                            while (rs.next()) {
                                BigDecimal tot = rs.getBigDecimal("total");
                                if (sisaDeposit.compareTo(tot) >= 0) {
                                    tagihanLunas.add(rs.getInt("id"));
                                    sisaDeposit = sisaDeposit.subtract(tot);
                                }
                            }
                        }
                    }
                    if (!tagihanLunas.isEmpty()) {
                        try (PreparedStatement ps = c.prepareStatement(
                                "UPDATE tagihan SET status = 'LUNAS', dibayar_pada = NOW() WHERE id = ?")) {
                            for (int tid : tagihanLunas) {
                                ps.setInt(1, tid);
                                ps.addBatch();
                            }
                            ps.executeBatch();
                        }
                    }
                }

                String sqlSewa = "UPDATE sewa SET status = 'SELESAI', tgl_keluar_aktual = ?, "
                        + "potongan_deposit = ?, deposit_dikembalikan = ?, catatan_checkout = ? "
                        + "WHERE id = ? AND status IN ('AKTIF', 'PROSES_CHECKOUT')";
                try (PreparedStatement ps = c.prepareStatement(sqlSewa)) {
                    ps.setDate(1, Date.valueOf(tglKeluarAktual));
                    ps.setBigDecimal(2, potongan);
                    ps.setBigDecimal(3, dikembalikan);
                    ps.setString(4, catatanCheckout);
                    ps.setInt(5, sewaId);
                    if (ps.executeUpdate() == 0) {
                        throw new SQLException("Sewa tidak ditemukan atau belum AKTIF/PROSES_CHECKOUT.");
                    }
                }

                try (PreparedStatement ps = c.prepareStatement("UPDATE kamar SET status = 'KOSONG' WHERE id = ?")) {
                    ps.setInt(1, kamarId);
                    ps.executeUpdate();
                }

                c.commit();
                return dikembalikan;
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    private Sewa mapRow(ResultSet rs) throws SQLException {
        Sewa s = new Sewa();
        s.setId(rs.getInt("id"));
        s.setPenyewaId(rs.getInt("penyewa_id"));
        s.setKamarId(rs.getInt("kamar_id"));
        s.setNamaPenyewa(rs.getString("nama_penyewa"));
        s.setNomorKamar(rs.getString("nomor_kamar"));
        Date tglMasuk = rs.getDate("tgl_masuk");
        if (tglMasuk != null) {
            s.setTglMasuk(tglMasuk.toLocalDate());
        }
        s.setDurasiBulan(rs.getInt("durasi_bulan"));
        s.setStatus(rs.getString("status"));
        s.setAlasanTolak(rs.getString("alasan_tolak"));
        Timestamp exp = rs.getTimestamp("booking_expired_at");
        if (exp != null) {
            s.setBookingExpiredAt(exp.toLocalDateTime());
        }
        s.setNoKontrak(rs.getString("no_kontrak"));
        Date tglKontrak = rs.getDate("tgl_kontrak");
        if (tglKontrak != null) {
            s.setTglKontrak(tglKontrak.toLocalDate());
        }
        Timestamp serah = rs.getTimestamp("tgl_serah_terima");
        if (serah != null) {
            s.setTglSerahTerima(serah.toLocalDateTime());
        }
        s.setJumlahKunci(rs.getInt("jumlah_kunci"));
        s.setCatatanKondisiAwal(rs.getString("catatan_kondisi_awal"));
        Date kr = rs.getDate("tgl_keluar_rencana");
        if (kr != null) {
            s.setTglKeluarRencana(kr.toLocalDate());
        }
        Date ka = rs.getDate("tgl_keluar_aktual");
        if (ka != null) {
            s.setTglKeluarAktual(ka.toLocalDate());
        }
        s.setPotonganDeposit(rs.getBigDecimal("potongan_deposit"));
        s.setDepositDikembalikan(rs.getBigDecimal("deposit_dikembalikan"));
        s.setCatatanCheckout(rs.getString("catatan_checkout"));
        return s;
    }

    public static void main(String[] args) throws SQLException {
        SewaDAO dao = new SewaDAOImpl();
        List<Sewa> semua = dao.ambilByStatus("SEMUA");
        System.out.println("Semua sewa: " + semua.size());
        for (Sewa s : semua) {
            System.out.println(s.getNoKontrak() + " | " + s.getNamaPenyewa() + " | " + s.getNomorKamar()
                    + " | " + s.getStatus() + " | tunggakan=" + dao.hitungTunggakan(s.getId()));
        }
        System.out.println("Uji rumus deposit (600k - 100k - 200k): "
                + Sewa.hitungDepositDikembalikan(new BigDecimal("600000"), new BigDecimal("100000"), new BigDecimal("200000")));
        System.out.println("Uji rumus deposit minus (600k - 500k - 300k -> 0): "
                + Sewa.hitungDepositDikembalikan(new BigDecimal("600000"), new BigDecimal("500000"), new BigDecimal("300000")));
    }
}
