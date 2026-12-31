package com.kos.model;

import java.math.BigDecimal;
import java.util.Set;

public class Kamar {

    private static final Set<String> STATUS_VALID = Set.of("KOSONG", "DIPESAN", "TERISI");

    private int id;
    private String nomor;
    private BigDecimal hargaPerBulan;
    private BigDecimal deposit;
    private String status;

    public Kamar() {
        this.deposit = BigDecimal.ZERO;
        this.status = "KOSONG";
    }

    public Kamar(int id, String nomor, BigDecimal hargaPerBulan, BigDecimal deposit, String status) {
        this.id = id;
        setNomor(nomor);
        setHargaPerBulan(hargaPerBulan);
        setDeposit(deposit);
        setStatus(status);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getNomor() {
        return nomor;
    }

    public void setNomor(String nomor) {
        if (nomor == null || nomor.trim().isEmpty()) {
            throw new IllegalArgumentException("Nomor kamar wajib diisi.");
        }
        this.nomor = nomor.trim();
    }

    public BigDecimal getHargaPerBulan() {
        return hargaPerBulan;
    }

    public void setHargaPerBulan(BigDecimal hargaPerBulan) {
        if (hargaPerBulan == null || hargaPerBulan.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Harga per bulan harus lebih dari 0.");
        }
        this.hargaPerBulan = hargaPerBulan;
    }

    public BigDecimal getDeposit() {
        return deposit;
    }

    public void setDeposit(BigDecimal deposit) {
        if (deposit == null || deposit.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Deposit tidak boleh negatif.");
        }
        this.deposit = deposit;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        if (status == null || !STATUS_VALID.contains(status)) {
            throw new IllegalArgumentException("Status kamar tidak valid: " + status);
        }
        this.status = status;
    }
}
