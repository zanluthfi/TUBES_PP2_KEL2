package com.kos.dao;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

import com.kos.model.Kamar;

public interface KamarDAO {

    List<Kamar> ambilSemua(String keyword, String status) throws SQLException;

    List<Kamar> cariKosong(String keyword, BigDecimal hargaMaks) throws SQLException;

    boolean cekNomorAda(String nomor, int excludeId) throws SQLException;

    void tambah(Kamar k) throws SQLException;

    void ubah(Kamar k) throws SQLException;

    void hapus(int id) throws SQLException;

    void ubahStatus(int id, String status) throws SQLException;
}
