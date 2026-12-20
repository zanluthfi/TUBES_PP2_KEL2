package com.kos.db;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Lazy sync pengganti timer/cron. Panggil StatusSync.syncStatusOtomatis()
 * saat login & saat membuka halaman kamar/tagihan/dashboard.
 * Versi PostgreSQL: UPDATE multi-tabel dipecah jadi 4 query dalam SATU transaksi.
 * URUTAN PENTING: tagihan -> kamar -> sewa (sewa terakhir karena kondisi mengacu status sewa).
 */
public class StatusSync {

    // Sewa DIPESAN yang timer-nya habis & tagihan AWAL-nya belum LUNAS
    private static final String SEWA_KEDALUWARSA =
        "SELECT s.id FROM sewa s WHERE s.status = 'DIPESAN' " +
        "AND s.booking_expired_at IS NOT NULL AND s.booking_expired_at < NOW() " +
        "AND NOT EXISTS (SELECT 1 FROM tagihan t WHERE t.sewa_id = s.id " +
        "                AND t.jenis = 'AWAL' AND t.status = 'LUNAS')";

    private static final String SQL_BATALKAN_TAGIHAN =
        "UPDATE tagihan SET status = 'DIBATALKAN' " +
        "WHERE jenis = 'AWAL' AND status IN ('BELUM_BAYAR','MENUNGGU_VERIFIKASI') " +
        "AND sewa_id IN (" + SEWA_KEDALUWARSA + ")";

    private static final String SQL_KOSONGKAN_KAMAR =
        "UPDATE kamar SET status = 'KOSONG' WHERE id IN (" +
        "SELECT kamar_id FROM sewa WHERE id IN (" + SEWA_KEDALUWARSA + "))";

    private static final String SQL_BATALKAN_SEWA =
        "UPDATE sewa SET status = 'BATAL' WHERE id IN (" + SEWA_KEDALUWARSA + ")";

    private static final String SQL_TERLAMBAT =
        "UPDATE tagihan SET status = 'TERLAMBAT' " +
        "WHERE jenis = 'BULANAN' AND status = 'BELUM_BAYAR' AND jatuh_tempo < NOW()";

    public static void syncStatusOtomatis() throws SQLException {
        try (Connection conn = KoneksiDB.getConnection()) {
            try {
                conn.setAutoCommit(false);
                try (Statement st = conn.createStatement()) {
                    st.executeUpdate(SQL_BATALKAN_TAGIHAN);
                    st.executeUpdate(SQL_KOSONGKAN_KAMAR);
                    st.executeUpdate(SQL_BATALKAN_SEWA);
                    st.executeUpdate(SQL_TERLAMBAT);
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }
}
