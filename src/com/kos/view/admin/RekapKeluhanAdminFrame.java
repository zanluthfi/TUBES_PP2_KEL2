package com.kos.view.admin;

import com.kos.dao.KeluhanDAO;
import com.kos.dao.KeluhanDAOImpl;
import com.kos.dao.RekapKeluhanDAO;
import com.kos.dao.RekapKeluhanDAOImpl;
import com.kos.model.Keluhan;
import com.kos.model.RekapKeluhan;
import com.kos.util.Session;
import com.kos.util.Validator;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;

public class RekapKeluhanAdminFrame extends JFrame {
    private final KeluhanDAO keluhanDAO = new KeluhanDAOImpl();
    private final RekapKeluhanDAO rekapDAO = new RekapKeluhanDAOImpl();
    private List<Keluhan> data = new ArrayList<>();

    private final JComboBox<String> cbStatus = new JComboBox<>(
            new String[]{"SEMUA", "DIAJUKAN", "MENUNGGU_REKAP", "DIPROSES", "SELESAI", "DITOLAK"});
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"ID", "Sewa ID", "Rekap ID", "Kategori", "Deskripsi", "Status", "Catatan/Alasan"}, 0) {
        @Override
        public boolean isCellEditable(int row, int col) { return false; }
    };
    private final JTable table = new JTable(model);

    public RekapKeluhanAdminFrame() {
        setTitle("Verifikasi & Rekap Keluhan — Admin");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(900, 480);
        setLocationRelativeTo(null);

        JPanel pTop = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        JButton btnMuat = new JButton("Tampilkan");
        pTop.add(new JLabel("Filter Status:"));
        pTop.add(cbStatus);
        pTop.add(btnMuat);
        add(pTop, BorderLayout.NORTH);

        table.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel pBtn = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 8));
        JButton btnSetujui = new JButton("Setujui (Menunggu Rekap)");
        JButton btnTolak = new JButton("Tolak");
        JButton btnRekap = new JButton("Buat & Kirim Rekap");
        pBtn.add(btnSetujui);
        pBtn.add(btnTolak);
        pBtn.add(btnRekap);
        add(pBtn, BorderLayout.SOUTH);

        btnMuat.addActionListener(e -> muatData());
        cbStatus.addActionListener(e -> muatData());
        btnSetujui.addActionListener(e -> verifikasi(true));
        btnTolak.addActionListener(e -> verifikasi(false));
        btnRekap.addActionListener(e -> buatRekap());
        muatData();
    }

    private void muatData() {
        String status = (String) cbStatus.getSelectedItem();
        new SwingWorker<List<Keluhan>, Void>() {
            @Override
            protected List<Keluhan> doInBackground() throws Exception {
                return keluhanDAO.getByStatus(status);
            }

            @Override
            protected void done() {
                try {
                    data = get();
                    model.setRowCount(0);
                    for (Keluhan k : data) {
                        String note = k.getAlasanTolak() != null ? k.getAlasanTolak()
                                : (k.getCatatanPerbaikan() != null ? k.getCatatanPerbaikan() : "-");
                        model.addRow(new Object[]{
                                k.getId(), k.getSewaId(), k.getRekapId() != null ? k.getRekapId() : "-",
                                k.getKategori(), k.getDeskripsi(), k.getStatus(), note
                        });
                    }
                } catch (Exception ex) {
                    error("Gagal memuat keluhan: " + rootMsg(ex));
                }
            }
        }.execute();
    }

    private void verifikasi(boolean disetujui) {
        int row = table.getSelectedRow();
        if (row < 0 || row >= data.size()) { error("Pilih 1 keluhan di tabel."); return; }
        Keluhan k = data.get(row);
        String alasan = null;
        if (!disetujui) {
            alasan = JOptionPane.showInputDialog(this, "Alasan penolakan keluhan:");
            if (alasan == null) return;
            if (Validator.isKosong(alasan)) { error("Alasan penolakan wajib diisi."); return; }
        }
        String alasanFinal = alasan != null ? alasan.trim() : null;
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                keluhanDAO.verifikasiAdmin(k.getId(), disetujui, alasanFinal);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    JOptionPane.showMessageDialog(RekapKeluhanAdminFrame.this,
                            disetujui ? "Keluhan disetujui (MENUNGGU_REKAP)." : "Keluhan ditolak.");
                    muatData();
                } catch (Exception ex) {
                    error("Gagal memverifikasi keluhan: " + rootMsg(ex));
                }
            }
        }.execute();
    }

    private void buatRekap() {
        int[] rows = table.getSelectedRows();
        if (rows.length == 0) { error("Pilih minimal 1 keluhan berstatus MENUNGGU_REKAP."); return; }
        int adminId = Session.getUserId();
        if (adminId == 0) { error("Silakan login sebagai Admin terlebih dahulu."); return; }

        List<Integer> ids = new ArrayList<>();
        for (int r : rows) {
            Keluhan k = data.get(r);
            if (!"MENUNGGU_REKAP".equals(k.getStatus())) {
                error("Keluhan ID " + k.getId() + " bukan berstatus MENUNGGU_REKAP.");
                return;
            }
            ids.add(k.getId());
        }

        String kode = JOptionPane.showInputDialog(this, "Kode rekap (unik):", "RKP-" + LocalDate.now());
        if (kode == null) return;
        if (Validator.isKosong(kode)) { error("Kode rekap wajib diisi."); return; }
        String catatan = JOptionPane.showInputDialog(this, "Catatan prioritas untuk Pengelola:", "-");
        if (catatan == null) return;

        RekapKeluhan rekap = new RekapKeluhan();
        rekap.setKodeRekap(kode.trim());
        rekap.setPeriodeAwal(LocalDate.now().minusDays(6));
        rekap.setPeriodeAkhir(LocalDate.now());
        rekap.setStatus("DIKIRIM");
        rekap.setDibuatOleh(adminId);
        rekap.setCatatanAdmin(catatan.trim());

        new SwingWorker<Integer, Void>() {
            @Override
            protected Integer doInBackground() throws Exception {
                return rekapDAO.buatRekapMingguan(rekap, ids);
            }

            @Override
            protected void done() {
                try {
                    int rekapId = get();
                    JOptionPane.showMessageDialog(RekapKeluhanAdminFrame.this,
                            "Rekap berhasil dibuat & dikirim (ID=" + rekapId + ").");
                    muatData();
                } catch (Exception ex) {
                    error("Gagal membuat rekap: " + rootMsg(ex));
                }
            }
        }.execute();
    }

    private void error(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Error", JOptionPane.ERROR_MESSAGE);
    }

    private String rootMsg(Exception ex) {
        return ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new RekapKeluhanAdminFrame().setVisible(true));
    }
}