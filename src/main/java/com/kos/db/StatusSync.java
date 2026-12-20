package com.kos.db;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Lazy sync pengganti timer/cron. Panggil StatusSync.syncStatusOtomatis()
 * saat login & saat membuka halaman kamar/tagihan/dashboard.
 */
public class StatusSync {

    private static final String SQL_BATAL_BOOKING =
        "UPDATE sewa s JOIN kamar k ON k.id = s.kamar_id " +
        "LEFT JOIN tagihan t ON t.sewa_id = s.id AND t.jenis = 'AWAL' " +
        "SET s.status = 'BATAL', k.status = 'KOSONG', " +
        "    t.status = IF(t.id IS NOT NULL AND t.status IN ('BELUM_BAYAR','MENUNGGU_VERIFIKASI'), 'DIBATALKAN', t.status) " +
        "WHERE s.status = 'DIPESAN' AND s.booking_expired_at IS NOT NULL " +
        "AND s.booking_expired_at < NOW() AND (t.status IS NULL OR t.status <> 'LUNAS')";

    private static final String SQL_TERLAMBAT =
        "UPDATE tagihan SET status = 'TERLAMBAT' " +
        "WHERE jenis = 'BULANAN' AND status = 'BELUM_BAYAR' AND jatuh_tempo < NOW()";

    public static void syncStatusOtomatis() throws SQLException {
        try (Connection conn = KoneksiDB.getConnection()) {
            try {
                conn.setAutoCommit(false);
                try (Statement st = conn.createStatement()) {
                    st.executeUpdate(SQL_BATAL_BOOKING);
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
