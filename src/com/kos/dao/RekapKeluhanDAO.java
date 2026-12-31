package com.kos.dao;

import com.kos.model.RekapKeluhan;
import java.sql.SQLException;
import java.util.List;

/**
 * Interface kontrak akses data untuk tabel rekap_keluhan.
 * Dipakai UI Admin (membuat batch rekap mingguan) dan UI Pengelola
 * (melihat daftar rekap yang dikirim Admin).
 */
public interface RekapKeluhanDAO {

    /**
     * Membuat 1 batch rekap mingguan sekaligus menautkan daftar keluhan
     * berstatus MENUNGGU_REKAP ke rekap tersebut dalam 1 transaksi JDBC.
     */
    int buatRekapMingguan(RekapKeluhan rekap, List<Integer> keluhanIds) throws SQLException;

    /**
     * Mengambil daftar rekap keluhan. Isi filterStatus dengan "DIKIRIM", "DRAFT",
     * "SELESAI", atau null/"SEMUA" untuk semua status.
     */
    List<RekapKeluhan> getDaftarRekap(String filterStatus) throws SQLException;

    /**
     * Mengubah status rekap (DRAFT / DIKIRIM / SELESAI).
     */
    void updateStatusRekap(int rekapId, String statusBaru) throws SQLException;
}