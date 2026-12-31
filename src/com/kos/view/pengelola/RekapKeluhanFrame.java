package com.kos.view.pengelola;

import com.kos.dao.KeluhanDAO;
import com.kos.dao.KeluhanDAOImpl;
import com.kos.dao.RekapKeluhanDAO;
import com.kos.dao.RekapKeluhanDAOImpl;
import com.kos.model.Keluhan;
import com.kos.model.RekapKeluhan;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;

/**
 * Menampilkan daftar batch rekap keluhan yang dikirim Admin beserta detail isinya.
 */
public class RekapKeluhanFrame extends JFrame {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

    private final RekapKeluhanDAO rekapDAO = new RekapKeluhanDAOImpl();
    private final KeluhanDAO keluhanDAO = new KeluhanDAOImpl();

    private final JComboBox<String> cmbStatus = new JComboBox<>(new String[]{"DIKIRIM", "SELESAI", "SEMUA"});
    private final JButton btnRefresh = new JButton("Muat Ulang");
    private final JButton btnTangani = new JButton("Buka Form Perbaikan");
    private final JButton btnTutup = new JButton("Tutup");
    private final JLabel lblInfo = new JLabel("Memuat daftar rekap...");

    private final DefaultTableModel modelRekap = new DefaultTableModel(
            new Object[]{"ID", "Kode Rekap", "Periode Awal", "Periode Akhir", "Status", "Catatan Admin"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final DefaultTableModel modelKeluhan = new DefaultTableModel(
            new Object[]{"ID", "Sewa ID", "Kategori", "Deskripsi", "Status", "Catatan Perbaikan", "Tgl Selesai"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable tblRekap = new JTable(modelRekap);
    private final JTable tblKeluhan = new JTable(modelKeluhan);
    private List<RekapKeluhan> daftarRekap = new ArrayList<>();
    private List<Keluhan> daftarKeluhan = new ArrayList<>();

    public RekapKeluhanFrame() {
        super("Rekap Keluhan dari Admin - Manajemen Kos");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(880, 560);
        setLocationRelativeTo(null);
        bangunUI();
        pasangAksi();
        muatRekap();
    }

    private void bangunUI() {
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        JPanel pAtas = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        pAtas.add(new JLabel("Filter Status Rekap:"));
        pAtas.add(cmbStatus);
        pAtas.add(btnRefresh);

        tblRekap.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblRekap.setRowHeight(24);
        tblKeluhan.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblKeluhan.setRowHeight(24);

        JScrollPane scRekap = new JScrollPane(tblRekap);
        scRekap.setBorder(BorderFactory.createTitledBorder("Daftar Batch Rekap"));
        JScrollPane scKeluhan = new JScrollPane(tblKeluhan);
        scKeluhan.setBorder(BorderFactory.createTitledBorder("Daftar Keluhan dalam Rekap Terpilih"));

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, scRekap, scKeluhan);
        split.setResizeWeight(0.45);

        JPanel pBawah = new JPanel(new BorderLayout(8, 0));
        pBawah.add(lblInfo, BorderLayout.WEST);
        JPanel pBtn = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pBtn.add(btnTangani);
        pBtn.add(btnTutup);
        pBawah.add(pBtn, BorderLayout.EAST);

        root.add(pAtas, BorderLayout.NORTH);
        root.add(split, BorderLayout.CENTER);
        root.add(pBawah, BorderLayout.SOUTH);
        setContentPane(root);
    }

    private void pasangAksi() {
        cmbStatus.addActionListener(e -> muatRekap());
        btnRefresh.addActionListener(e -> muatRekap());
        tblRekap.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) muatDetailRekap();
        });
        btnTangani.addActionListener(e -> bukaFormPerbaikan());
        btnTutup.addActionListener(e -> dispose());
    }

    private void muatRekap() {
        String filter = (String) cmbStatus.getSelectedItem();
        modelKeluhan.setRowCount(0);
        daftarKeluhan.clear();
        lblInfo.setText("Memuat rekap...");

        new SwingWorker<List<RekapKeluhan>, Void>() {
            @Override
            protected List<RekapKeluhan> doInBackground() throws Exception {
                return rekapDAO.getDaftarRekap(filter);
            }

            @Override
            protected void done() {
                try {
                    daftarRekap = get();
                    modelRekap.setRowCount(0);
                    for (RekapKeluhan r : daftarRekap) {
                        modelRekap.addRow(new Object[]{
                            r.getId(), r.getKodeRekap(), r.getPeriodeAwal(), r.getPeriodeAkhir(),
                            r.getStatus(), r.getCatatanAdmin() != null ? r.getCatatanAdmin() : "-"
                        });
                    }
                    lblInfo.setText(daftarRekap.isEmpty()
                            ? "Belum ada batch rekap untuk status " + filter + "."
                            : "Ditemukan " + daftarRekap.size() + " batch rekap.");
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    Throwable c = ex.getCause();
                    JOptionPane.showMessageDialog(RekapKeluhanFrame.this,
                            "Gagal memuat rekap: " + (c != null ? c.getMessage() : ex.getMessage()),
                            "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void muatDetailRekap() {
        int row = tblRekap.getSelectedRow();
        if (row < 0 || row >= daftarRekap.size()) return;
        int rekapId = daftarRekap.get(row).getId();

        new SwingWorker<List<Keluhan>, Void>() {
            @Override
            protected List<Keluhan> doInBackground() throws Exception {
                return keluhanDAO.getByRekap(rekapId);
            }

            @Override
            protected void done() {
                try {
                    daftarKeluhan = get();
                    modelKeluhan.setRowCount(0);
                    for (Keluhan k : daftarKeluhan) {
                        modelKeluhan.addRow(new Object[]{
                            k.getId(), k.getSewaId(), k.getKategori(), k.getDeskripsi(), k.getStatus(),
                            k.getCatatanPerbaikan() != null ? k.getCatatanPerbaikan() : "-",
                            k.getTanggalSelesai() != null ? k.getTanggalSelesai().format(FMT) : "-"
                        });
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    Throwable c = ex.getCause();
                    JOptionPane.showMessageDialog(RekapKeluhanFrame.this,
                            "Gagal memuat isi rekap: " + (c != null ? c.getMessage() : ex.getMessage()),
                            "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void bukaFormPerbaikan() {
        int row = tblKeluhan.getSelectedRow();
        if (row < 0 || row >= daftarKeluhan.size()) {
            JOptionPane.showMessageDialog(this, "Pilih salah satu keluhan di tabel bawah dulu."); return;
        }
        FormPerbaikanFrame form = new FormPerbaikanFrame(daftarKeluhan.get(row));
        form.addWindowListener(new WindowAdapter() {
            @Override public void windowClosed(WindowEvent e) { muatRekap(); }
        });
        form.setVisible(true);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new RekapKeluhanFrame().setVisible(true));
    }
}