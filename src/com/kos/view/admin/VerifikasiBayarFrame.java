package com.kos.view.admin;

import com.kos.dao.PembayaranDAO;
import com.kos.dao.PembayaranDAOImpl;
import com.kos.model.Pembayaran;
import com.kos.util.FileUploadUtil;
import com.kos.util.Session;
import com.kos.util.Validator;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Image;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import javax.swing.ImageIcon;
import javax.swing.JButton;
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

public class VerifikasiBayarFrame extends JFrame {
    private final PembayaranDAO pembayaranDAO = new PembayaranDAOImpl();
    private List<Pembayaran> data = new ArrayList<>();
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"ID", "Tagihan ID", "Tanggal Bayar", "File Bukti", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int row, int col) { return false; }
    };
    private final JTable table = new JTable(model);

    public VerifikasiBayarFrame() {
        setTitle("Verifikasi Pembayaran — Admin");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(760, 440);
        setLocationRelativeTo(null);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel pBtn = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 8));
        JButton btnMuat = new JButton("Muat Ulang");
        JButton btnLihat = new JButton("Lihat Bukti");
        JButton btnValid = new JButton("Tandai Valid & Lunas");
        JButton btnTolak = new JButton("Tolak Bukti");
        pBtn.add(btnMuat);
        pBtn.add(btnLihat);
        pBtn.add(btnValid);
        pBtn.add(btnTolak);
        add(pBtn, BorderLayout.SOUTH);

        btnMuat.addActionListener(e -> muatData());
        btnLihat.addActionListener(e -> lihatBukti());
        btnValid.addActionListener(e -> verifikasi(true));
        btnTolak.addActionListener(e -> verifikasi(false));
        muatData();
    }

    private void muatData() {
        new SwingWorker<List<Pembayaran>, Void>() {
            @Override
            protected List<Pembayaran> doInBackground() throws Exception {
                return pembayaranDAO.getMenungguVerifikasi();
            }

            @Override
            protected void done() {
                try {
                    data = get();
                    model.setRowCount(0);
                    for (Pembayaran p : data) {
                        model.addRow(new Object[]{
                                p.getId(), p.getTagihanId(), p.getTglBayar(),
                                p.getBuktiTransfer(), p.getStatusVerifikasi()
                        });
                    }
                } catch (Exception ex) {
                    error("Gagal memuat pembayaran: " + rootMsg(ex));
                }
            }
        }.execute();
    }

    private Pembayaran pilih() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= data.size()) {
            error("Pilih pembayaran di tabel terlebih dahulu.");
            return null;
        }
        return data.get(row);
    }

    private void lihatBukti() {
        Pembayaran p = pilih();
        if (p == null) return;
        File f = FileUploadUtil.ambil(p.getBuktiTransfer());
        if (!f.exists()) {
            error("File bukti tidak ditemukan di uploads/: " + p.getBuktiTransfer());
            return;
        }
        ImageIcon raw = new ImageIcon(f.getAbsolutePath());
        Image scaled = raw.getImage().getScaledInstance(480, -1, Image.SCALE_SMOOTH);
        JOptionPane.showMessageDialog(this, new JLabel(new ImageIcon(scaled)),
                "Bukti: " + p.getBuktiTransfer(), JOptionPane.PLAIN_MESSAGE);
    }

    private void verifikasi(boolean valid) {
        Pembayaran p = pilih();
        if (p == null) return;
        String alasan = null;
        if (!valid) {
            alasan = JOptionPane.showInputDialog(this, "Alasan penolakan bukti:");
            if (alasan == null) return;
            if (Validator.isKosong(alasan)) { error("Alasan penolakan wajib diisi."); return; }
        }
        int adminId = Session.getUserId();
        if (adminId == 0) { error("Silakan login sebagai Admin terlebih dahulu."); return; }

        String alasanFinal = alasan != null ? alasan.trim() : null;
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                pembayaranDAO.verifikasiTx(p.getId(), valid, alasanFinal, adminId);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    JOptionPane.showMessageDialog(VerifikasiBayarFrame.this,
                            valid ? "Pembayaran valid. Tagihan ditandai LUNAS."
                                  : "Bukti ditolak. Penyewa dapat mengunggah ulang.");
                    muatData();
                } catch (Exception ex) {
                    error("Gagal memverifikasi: " + rootMsg(ex));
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
        SwingUtilities.invokeLater(() -> new VerifikasiBayarFrame().setVisible(true));
    }
}