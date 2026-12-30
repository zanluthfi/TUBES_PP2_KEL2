package com.kos.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Lazy sync pengganti timer/cron. Panggil StatusSync.syncStatusOtomatis()
 * saat login & saat membuka halaman kamar/tagihan/dashboard.
 * Versi MySQL: ambil daftar sewa kedaluwarsa dulu agar tidak kena Error 1093.
 */
public class StatusSync {

    private static final String SQL_SEWA_KEDALUWARSA =
        "SELECT s.id, s.kamar_id FROM sewa s WHERE s.status = 'DIPESAN' " +
        "AND s.booking_expired_at IS NOT NULL AND s.booking_expired_at < NOW() " +
        "AND NOT EXISTS (SELECT 1 FROM tagihan t WHERE t.sewa_id = s.id " +
        "                AND t.jenis = 'AWAL' AND t.status = 'LUNAS')";

    private static final String SQL_BATALKAN_TAGIHAN =
        "UPDATE tagihan SET status = 'DIBATALKAN' " +
        "WHERE sewa_id = ? AND jenis = 'AWAL' AND status IN ('BELUM_BAYAR','MENUNGGU_VERIFIKASI')";

    private static final String SQL_KOSONGKAN_KAMAR =
        "UPDATE kamar SET status = 'KOSONG' WHERE id = ?";

    private static final String SQL_BATALKAN_SEWA =
        "UPDATE sewa SET status = 'BATAL' WHERE id = ?";

    private static final String SQL_TERLAMBAT =
        "UPDATE tagihan SET status = 'TERLAMBAT' " +
        "WHERE jenis = 'BULANAN' AND status = 'BELUM_BAYAR' AND jatuh_tempo < NOW()";

    public static void syncStatusOtomatis() throws SQLException {
        try (Connection conn = KoneksiDB.getConnection()) {
            try {
                conn.setAutoCommit(false);

                List<int[]> kedaluwarsa = new ArrayList<>();
                try (Statement st = conn.createStatement();
                     ResultSet rs = st.executeQuery(SQL_SEWA_KEDALUWARSA)) {
                    while (rs.next()) {
                        kedaluwarsa.add(new int[]{rs.getInt("id"), rs.getInt("kamar_id")});
                    }
                }

                if (!kedaluwarsa.isEmpty()) {
                    try (PreparedStatement psTagihan = conn.prepareStatement(SQL_BATALKAN_TAGIHAN);
                         PreparedStatement psKamar = conn.prepareStatement(SQL_KOSONGKAN_KAMAR);
                         PreparedStatement psSewa = conn.prepareStatement(SQL_BATALKAN_SEWA)) {
                        for (int[] row : kedaluwarsa) {
                            psTagihan.setInt(1, row[0]);
                            psTagihan.addBatch();
                            psKamar.setInt(1, row[1]);
                            psKamar.addBatch();
                            psSewa.setInt(1, row[0]);
                            psSewa.addBatch();
                        }
                        psTagihan.executeBatch();
                        psKamar.executeBatch();
                        psSewa.executeBatch();
                    }
                }

                try (Statement st = conn.createStatement()) {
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
