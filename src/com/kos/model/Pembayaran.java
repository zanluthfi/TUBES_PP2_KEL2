package com.kos.model;

import java.time.LocalDateTime;

public class Pembayaran {

    private int id;
    private int tagihanId;
    private LocalDateTime tglBayar;
    private String buktiTransfer;
    private String statusVerifikasi;
    private String alasanTolak;
    private Integer verifiedBy;

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getTagihanId() {
        return tagihanId;
    }

    public void setTagihanId(int tagihanId) {
        this.tagihanId = tagihanId;
    }

    public LocalDateTime getTglBayar() {
        return tglBayar;
    }

    public void setTglBayar(LocalDateTime tglBayar) {
        this.tglBayar = tglBayar;
    }

    public String getBuktiTransfer() {
        return buktiTransfer;
    }

    public void setBuktiTransfer(String buktiTransfer) {
        this.buktiTransfer = buktiTransfer;
    }

    public String getStatusVerifikasi() {
        return statusVerifikasi;
    }

    public void setStatusVerifikasi(String statusVerifikasi) {
        this.statusVerifikasi = statusVerifikasi;
    }

    public String getAlasanTolak() {
        return alasanTolak;
    }

    public void setAlasanTolak(String alasanTolak) {
        this.alasanTolak = alasanTolak;
    }

    public Integer getVerifiedBy() {
        return verifiedBy;
    }

    public void setVerifiedBy(Integer verifiedBy) {
        this.verifiedBy = verifiedBy;
    }
}
