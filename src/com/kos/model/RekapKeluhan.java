package com.kos.model;

import java.time.LocalDate;

public class RekapKeluhan {

    private int id;
    private String kodeRekap;
    private LocalDate periodeAwal;
    private LocalDate periodeAkhir;
    private String status;
    private int dibuatOleh;
    private String catatanAdmin;

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getKodeRekap() {
        return kodeRekap;
    }

    public void setKodeRekap(String kodeRekap) {
        this.kodeRekap = kodeRekap;
    }

    public LocalDate getPeriodeAwal() {
        return periodeAwal;
    }

    public void setPeriodeAwal(LocalDate periodeAwal) {
        this.periodeAwal = periodeAwal;
    }

    public LocalDate getPeriodeAkhir() {
        return periodeAkhir;
    }

    public void setPeriodeAkhir(LocalDate periodeAkhir) {
        this.periodeAkhir = periodeAkhir;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public int getDibuatOleh() {
        return dibuatOleh;
    }

    public void setDibuatOleh(int dibuatOleh) {
        this.dibuatOleh = dibuatOleh;
    }

    public String getCatatanAdmin() {
        return catatanAdmin;
    }

    public void setCatatanAdmin(String catatanAdmin) {
        this.catatanAdmin = catatanAdmin;
    }
}
