package com.kos.dao;

import com.kos.model.Tagihan;
import java.sql.SQLException;
import java.util.List;

public interface TagihanDAO {
    void buatTagihanAwal(int sewaId, String periode) throws SQLException;
    void generateBulanan(int sewaId, String periode) throws SQLException;
    List<Tagihan> cariTagihanPenyewa(int penyewaId) throws SQLException;
    List<Tagihan> laporanTagihan(String periode, String status) throws SQLException;
}