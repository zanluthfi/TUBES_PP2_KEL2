package com.kos.model;

import java.time.LocalDateTime;

public class Keluhan {

    private int id;
    private int sewaId;
    private Integer rekapId;
    private String kategori;
    private String deskripsi;
    private String foto;
    private String status;
    private String alasanTolak;
    private String catatanPerbaikan;
    private Integer ditanganiOleh;
    private LocalDateTime tanggalSelesai;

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

    public Integer getRekapId() {
        return rekapId;
    }

    public void setRekapId(Integer rekapId) {
        this.rekapId = rekapId;
    }

    public String getKategori() {
        return kategori;
    }

    public void setKategori(String kategori) {
        this.kategori = kategori;
    }

    public String getDeskripsi() {
        return deskripsi;
    }

    public void setDeskripsi(String deskripsi) {
        this.deskripsi = deskripsi;
    }

    public String getFoto() {
        return foto;
    }

    public void setFoto(String foto) {
        this.foto = foto;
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

    public String getCatatanPerbaikan() {
        return catatanPerbaikan;
    }

    public void setCatatanPerbaikan(String catatanPerbaikan) {
        this.catatanPerbaikan = catatanPerbaikan;
    }

    public Integer getDitanganiOleh() {
        return ditanganiOleh;
    }

    public void setDitanganiOleh(Integer ditanganiOleh) {
        this.ditanganiOleh = ditanganiOleh;
    }

    public LocalDateTime getTanggalSelesai() {
        return tanggalSelesai;
    }

    public void setTanggalSelesai(LocalDateTime tanggalSelesai) {
        this.tanggalSelesai = tanggalSelesai;
    }
}
