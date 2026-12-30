package com.kos.dao;

import com.kos.model.Sewa;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public interface SewaDAO {
    List<Sewa> ambilByStatus(String status) throws SQLException;
    void ajukanSewa(Sewa s) throws SQLException;
    void updatePengajuanDitolak(int sewaId, String alasanTolak) throws SQLException;
    void setujuiPengajuanTx(int sewaId, int kamarId, String noKontrak, LocalDate tglKontrak) throws SQLException;
    void serahTerimaKunciTx(int sewaId, int kamarId, int jumlahKunci, String catatanKondisiAwal) throws SQLException;
    void ajukanBerhenti(int sewaId, LocalDate tglKeluarRencana) throws SQLException;
    BigDecimal hitungTunggakan(int sewaId) throws SQLException;
    BigDecimal selesaiCheckoutTx(int sewaId, int kamarId, LocalDate tglKeluarAktual,
                                 BigDecimal biayaKerusakan, String catatanCheckout) throws SQLException;
}