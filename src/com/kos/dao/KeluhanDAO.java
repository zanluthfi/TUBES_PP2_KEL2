package com.kos.dao;

import com.kos.model.Keluhan;
import java.sql.SQLException;
import java.util.List;

/**
 * Interface kontrak akses data untuk tabel keluhan.
 * Dipakai oleh UI Penyewa, UI Admin (verifikasi & rekap),
 * dan UI Pengelola (filter SQL F5 & form perbaikan).
 */
public interface KeluhanDAO {

    /**
     * Mengajukan keluhan baru oleh Penyewa (hanya boleh saat sewa.status = 'AKTIF').
     * Status awal otomatis 'DIAJUKAN'. Foto opsional (boleh null).
     */
    int ajukan(Keluhan keluhan) throws SQLException;

    /**
     * Mengambil riwayat keluhan milik 1 penyewa.
     */
    List<Keluhan> getByPenyewa(int penyewaId) throws SQLException;

    /**
     * Mengambil keluhan berdasarkan status (misal 'DIAJUKAN' atau 'MENUNGGU_REKAP').
     * Isi null atau "SEMUA" untuk mengambil semua keluhan.
     */
    List<Keluhan> getByStatus(String status) throws SQLException;

    /**
     * Mengambil seluruh keluhan yang tergabung dalam 1 batch rekap.
     */
    List<Keluhan> getByRekap(int rekapId) throws SQLException;

    /**
     * Verifikasi keluhan masuk oleh Admin:
     * - disetujui = true  -> status 'MENUNGGU_REKAP'
     * - disetujui = false -> wajib alasanTolak, status 'DITOLAK'
     */
    void verifikasiAdmin(int keluhanId, boolean disetujui, String alasanTolak)
            throws SQLException;

    /**
     * Filter keluhan berbasis SQL (F5) untuk Pengelola.
     * Hanya menampilkan keluhan dari rekap yang berstatus DIKIRIM atau SELESAI.
     */
    List<Keluhan> filterUntukPengelola(String status, String keywordKamar)
            throws SQLException;

    /**
     * Penanganan keluhan oleh Pengelola dalam 1 transaksi JDBC:
     * - Ubah status ke DIPROSES atau SELESAI.
     * - Jika SELESAI, catatanPerbaikan wajib diisi & tanggal_selesai diisi otomatis.
     * - Jika semua keluhan dalam 1 rekap sudah SELESAI, rekap_keluhan ikut jadi SELESAI.
     */
    void tanganiPengelola(int keluhanId, String statusBaru,
                          String catatanPerbaikan, int pengelolaUserId) throws SQLException;
}