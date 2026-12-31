package com.kos.dao;

import com.kos.model.Pembayaran;
import java.sql.SQLException;
import java.util.List;

/**
 * Interface kontrak akses data untuk tabel pembayaran.
 * Dipakai oleh UI Penyewa (upload bukti) dan UI Admin milik Eki/Rezky (verifikasi).
 * Dengan memakai tipe interface ini di GUI, arsitektur proyek tetap menerapkan
 * pola DAO, abstraksi, dan polimorfisme (OOP R02).
 */
public interface PembayaranDAO {

    /**
     * Menyimpan bukti pembayaran baru (status MENUNGGU) dan mengubah status
     * tagihan menjadi MENUNGGU_VERIFIKASI dalam 1 transaksi JDBC.
     *
     * @param tagihanId     ID tagihan yang dibayar
     * @param namaFileBukti Nama file unik saja di folder uploads/ (bukan path absolut)
     * @return ID pembayaran yang baru tersimpan
     */
    int uploadBukti(int tagihanId, String namaFileBukti) throws SQLException;

    /**
     * Mengambil riwayat pembayaran untuk 1 tagihan (urut terbaru di atas).
     */
    List<Pembayaran> getByTagihan(int tagihanId) throws SQLException;

    /**
     * Mengambil seluruh pembayaran berstatus MENUNGGU untuk antrean verifikasi Admin.
     */
    List<Pembayaran> getMenungguVerifikasi() throws SQLException;

    /**
     * Verifikasi bukti pembayaran dalam 1 transaksi JDBC (dipanggil UI Admin):
     * - valid = true  -> pembayaran VALID, tagihan LUNAS + dibayar_pada = NOW().
     * - valid = false -> wajib alasanTolak, pembayaran TIDAK_VALID.
     *                    Khusus tagihan BULANAN yang lewat jatuh_tempo, status
     *                    tagihan dikembalikan ke TERLAMBAT (bukan BELUM_BAYAR).
     */
    void verifikasiTx(int pembayaranId, boolean valid, String alasanTolak, int adminUserId)
            throws SQLException;
}