package com.kos.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Tagihan {

    private int id;
    private int sewaId;
    private String nomorKamar;    // opsional hasil JOIN
    private String namaPenyewa;   // opsional hasil JOIN
    private String periode;       // YYYY-MM
    private String jenis;         // AWAL | BULANAN
    private BigDecimal jumlahSewa = BigDecimal.ZERO;
    private BigDecimal jumlahDeposit = BigDecimal.ZERO;
    private BigDecimal total = BigDecimal.ZERO;
    private LocalDateTime jatuhTempo;
    private String status;
    private LocalDateTime dibayarPada;

    public void hitungTotal() {
        BigDecimal s = jumlahSewa != null ? jumlahSewa : BigDecimal.ZERO;
        BigDecimal d = jumlahDeposit != null ? jumlahDeposit : BigDecimal.ZERO;
        this.total = s.add(d);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getSewaId() {
        return sewaId;
    }

    public void setSewaId(int sewaId) {
        this.sewaId = sewaId;
    }

    public String getNomorKamar() {
        return nomorKamar;
    }

    public void setNomorKamar(String nomorKamar) {
        this.nomorKamar = nomorKamar;
    }

    public String getNamaPenyewa() {
        return namaPenyewa;
    }

    public void setNamaPenyewa(String namaPenyewa) {
        this.namaPenyewa = namaPenyewa;
    }

    public String getPeriode() {
        return periode;
    }

    public void setPeriode(String periode) {
        this.periode = periode;
    }

    public String getJenis() {
        return jenis;
    }

    public void setJenis(String jenis) {
        this.jenis = jenis;
    }

    public BigDecimal getJumlahSewa() {
        return jumlahSewa;
    }

    public void setJumlahSewa(BigDecimal jumlahSewa) {
        if (jumlahSewa == null || jumlahSewa.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Jumlah sewa tidak boleh negatif.");
        }
        this.jumlahSewa = jumlahSewa;
    }

    public BigDecimal getJumlahDeposit() {
        return jumlahDeposit;
    }

    public void setJumlahDeposit(BigDecimal jumlahDeposit) {
        if (jumlahDeposit == null || jumlahDeposit.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Jumlah deposit tidak boleh negatif.");
        }
        this.jumlahDeposit = jumlahDeposit;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    public LocalDateTime getJatuhTempo() {
        return jatuhTempo;
    }

    public void setJatuhTempo(LocalDateTime jatuhTempo) {
        this.jatuhTempo = jatuhTempo;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getDibayarPada() {
        return dibayarPada;
    }

    public void setDibayarPada(LocalDateTime dibayarPada) {
        this.dibayarPada = dibayarPada;
    }
}
