package com.kos.dao;

import java.sql.SQLException;
import java.util.List;

import com.kos.model.Penyewa;

public interface PenyewaDAO {

    void insert(Penyewa p) throws SQLException;

    void update(Penyewa p) throws SQLException;

    /**
     * @return null jika user belum mengisi profil
     */
    Penyewa cariByUserId(int userId) throws SQLException;

    /**
     * Cari berdasarkan nama, no. HP, atau email (F5). Keyword kosong = semua.
     */
    List<Penyewa> cari(String keyword) throws SQLException;
}
