package com.kos.model;

public class Penyewa extends User {

    private int penyewaId;   // penyewa.id (getId() = users.id)
    private String nama;
    private String noHp;
    private String email;
    private String alamatAsal;
    private String kontakDarurat;
    private String pekerjaan;

    public Penyewa(int userId, String username, String passwordHash) {
        super(userId, username, passwordHash);
    }

    @Override
    public String getRole() {
        return "PENYEWA";
    }

    public int getPenyewaId() {
        return penyewaId;
    }

    public void setPenyewaId(int penyewaId) {
        this.penyewaId = penyewaId;
    }

    public String getNama() {
        return nama;
    }

    public void setNama(String nama) {
        this.nama = nama;
    }

    public String getNoHp() {
        return noHp;
    }

    public void setNoHp(String noHp) {
        this.noHp = noHp;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getAlamatAsal() {
        return alamatAsal;
    }

    public void setAlamatAsal(String alamatAsal) {
        this.alamatAsal = alamatAsal;
    }

    public String getKontakDarurat() {
        return kontakDarurat;
    }

    public void setKontakDarurat(String kontakDarurat) {
        this.kontakDarurat = kontakDarurat;
    }

    public String getPekerjaan() {
        return pekerjaan;
    }

    public void setPekerjaan(String pekerjaan) {
        this.pekerjaan = pekerjaan;
    }
}
