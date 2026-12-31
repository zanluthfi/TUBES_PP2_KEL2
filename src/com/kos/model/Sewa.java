package com.kos.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class Sewa {

    private int id;
    private int penyewaId;
    private int kamarId;
    private String namaPenyewa;   // opsional hasil JOIN
    private String nomorKamar;    // opsional hasil JOIN
    private LocalDate tglMasuk;
    private int durasiBulan;
    private String status;
    private String alasanTolak;
    private LocalDateTime bookingExpiredAt;
    private String noKontrak;
    private LocalDate tglKontrak;
    private LocalDateTime tglSerahTerima;
    private int jumlahKunci;
    private String catatanKondisiAwal;
    private LocalDate tglKeluarRencana;
    private LocalDate tglKeluarAktual;
    private BigDecimal potonganDeposit = BigDecimal.ZERO;
    private BigDecimal depositDikembalikan = BigDecimal.ZERO;
    private String catatanCheckout;

    public static BigDecimal hitungDepositDikembalikan(
            BigDecimal depositAwal, BigDecimal biayaKerusakan, BigDecimal tunggakan) {
        BigDecimal d = depositAwal != null ? depositAwal : BigDecimal.ZERO;
        BigDecimal k = biayaKerusakan != null ? biayaKerusakan : BigDecimal.ZERO;
        BigDecimal t = tunggakan != null ? tunggakan : BigDecimal.ZERO;
        BigDecimal sisa = d.subtract(k).subtract(t);
        return sisa.compareTo(BigDecimal.ZERO) > 0 ? sisa : BigDecimal.ZERO;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getPenyewaId() {
        return penyewaId;
    }

    public void setPenyewaId(int penyewaId) {
        this.penyewaId = penyewaId;
    }

    public int getKamarId() {
        return kamarId;
    }

    public void setKamarId(int kamarId) {
        this.kamarId = kamarId;
    }

    public String getNamaPenyewa() {
        return namaPenyewa;
    }

    public void setNamaPenyewa(String namaPenyewa) {
        this.namaPenyewa = namaPenyewa;
    }

    public String getNomorKamar() {
        return nomorKamar;
    }

    public void setNomorKamar(String nomorKamar) {
        this.nomorKamar = nomorKamar;
    }

    public LocalDate getTglMasuk() {
        return tglMasuk;
    }

    public void setTglMasuk(LocalDate tglMasuk) {
        this.tglMasuk = tglMasuk;
    }

    public int getDurasiBulan() {
        return durasiBulan;
    }

    public void setDurasiBulan(int durasiBulan) {
        if (durasiBulan <= 0) {
            throw new IllegalArgumentException("Durasi sewa harus lebih dari 0 bulan.");
        }
        this.durasiBulan = durasiBulan;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getAlasanTolak() {
        return alasanTolak;
    }

    public void setAlasanTolak(String alasanTolak) {
        this.alasanTolak = alasanTolak;
    }

    public LocalDateTime getBookingExpiredAt() {
        return bookingExpiredAt;
    }

    public void setBookingExpiredAt(LocalDateTime bookingExpiredAt) {
        this.bookingExpiredAt = bookingExpiredAt;
    }

    public String getNoKontrak() {
        return noKontrak;
    }

    public void setNoKontrak(String noKontrak) {
        this.noKontrak = noKontrak;
    }

    public LocalDate getTglKontrak() {
        return tglKontrak;
    }

    public void setTglKontrak(LocalDate tglKontrak) {
        this.tglKontrak = tglKontrak;
    }

    public LocalDateTime getTglSerahTerima() {
        return tglSerahTerima;
    }

    public void setTglSerahTerima(LocalDateTime tglSerahTerima) {
        this.tglSerahTerima = tglSerahTerima;
    }

    public int getJumlahKunci() {
        return jumlahKunci;
    }

    public void setJumlahKunci(int jumlahKunci) {
        if (jumlahKunci < 0) {
            throw new IllegalArgumentException("Jumlah kunci tidak boleh negatif.");
        }
        this.jumlahKunci = jumlahKunci;
    }

    public String getCatatanKondisiAwal() {
        return catatanKondisiAwal;
    }

    public void setCatatanKondisiAwal(String catatanKondisiAwal) {
        this.catatanKondisiAwal = catatanKondisiAwal;
    }

    public LocalDate getTglKeluarRencana() {
        return tglKeluarRencana;
    }

    public void setTglKeluarRencana(LocalDate tglKeluarRencana) {
        this.tglKeluarRencana = tglKeluarRencana;
    }

    public LocalDate getTglKeluarAktual() {
        return tglKeluarAktual;
    }

    public void setTglKeluarAktual(LocalDate tglKeluarAktual) {
        this.tglKeluarAktual = tglKeluarAktual;
    }

    public BigDecimal getPotonganDeposit() {
        return potonganDeposit;
    }

    public void setPotonganDeposit(BigDecimal potonganDeposit) {
        this.potonganDeposit = potonganDeposit;
    }

    public BigDecimal getDepositDikembalikan() {
        return depositDikembalikan;
    }

    public void setDepositDikembalikan(BigDecimal depositDikembalikan) {
        this.depositDikembalikan = depositDikembalikan;
    }

    public String getCatatanCheckout() {
        return catatanCheckout;
    }

    public void setCatatanCheckout(String catatanCheckout) {
        this.catatanCheckout = catatanCheckout;
    }
}
