package com.kos.view.pengelola;

import com.kos.dao.KeluhanDAO;
import com.kos.dao.KeluhanDAOImpl;
import com.kos.model.Keluhan;
import com.kos.view.BaseDashboardFrame;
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
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;

/**
 * Dashboard utama role PENGELOLA.
 * Mewarisi BaseDashboardFrame (header Session & Logout otomatis).
 * Menampilkan keluhan dari rekap Admin dengan filter SQL status & kamar (F5).
 */
public class DashboardPengelola extends BaseDashboardFrame {

    private static final String[] FILTER_STATUS = {"SEMUA", "MENUNGGU_REKAP", "DIPROSES", "SELESAI"};
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

    private final KeluhanDAO keluhanDAO = new KeluhanDAOImpl();

    private final JComboBox<String> cmbStatus = new JComboBox<>(FILTER_STATUS);
    private final JTextField txtKamar = new JTextField(10);
    private final JButton btnFilter = new JButton("Filter");
    private final JButton btnReset = new JButton("Reset");
    private final JButton btnRekap = new JButton("Lihat Rekap Admin");
    private final JButton btnTangani = new JButton("Tangani Keluhan Terpilih");
    private final JLabel lblInfo = new JLabel("Memuat keluhan dari rekap...");

    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"ID", "Sewa ID", "Rekap ID", "Kategori", "Deskripsi", "Status", "Catatan Perbaikan", "Tgl Selesai"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable tabel = new JTable(model);
    private List<Keluhan> daftarKeluhan = new ArrayList<>();

    public DashboardPengelola() {
        super("Dashboard Pengelola");
        setSize(920, 520);
        setLocationRelativeTo(null);
        bangunUI();
        pasangAksi();
        muatData();
    }

    private void bangunUI() {
        JPanel konten = new JPanel(new BorderLayout(10, 10));
        konten.setBorder(BorderFactory.createEmptyBorder(8, 16, 16, 16));

        JPanel pFilter = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        pFilter.setBorder(BorderFactory.createTitledBorder("Filter Keluhan Rekap (SQL F5)"));
        pFilter.add(new JLabel("Status:"));
        pFilter.add(cmbStatus);
        pFilter.add(new JLabel("No. Kamar:"));
        pFilter.add(txtKamar);
        pFilter.add(btnFilter);
        pFilter.add(btnReset);

        tabel.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabel.setRowHeight(24);

        JPanel pBawah = new JPanel(new BorderLayout(8, 0));
        pBawah.add(lblInfo, BorderLayout.WEST);
        JPanel pBtn = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pBtn.add(btnRekap);
        pBtn.add(btnTangani);
        pBawah.add(pBtn, BorderLayout.EAST);

        konten.add(pFilter, BorderLayout.NORTH);
        konten.add(new JScrollPane(tabel), BorderLayout.CENTER);
        konten.add(pBawah, BorderLayout.SOUTH);
        setKonten(konten);
    }

    private void pasangAksi() {
        btnFilter.addActionListener(e -> muatData());
        txtKamar.addActionListener(e -> muatData());
        btnReset.addActionListener(e -> { cmbStatus.setSelectedIndex(0); txtKamar.setText(""); muatData(); });
        btnRekap.addActionListener(e -> bukaDanAutoRefresh(new RekapKeluhanFrame()));
        btnTangani.addActionListener(e -> {
            int row = tabel.getSelectedRow();
            if (row < 0 || row >= daftarKeluhan.size()) {
                info("Pilih salah satu keluhan pada tabel terlebih dahulu.");
                return;
            }
            bukaDanAutoRefresh(new FormPerbaikanFrame(daftarKeluhan.get(row)));
        });
    }

    private void bukaDanAutoRefresh(JFrame frame) {
        frame.addWindowListener(new WindowAdapter() {
            @Override public void windowClosed(WindowEvent e) { muatData(); }
        });
        frame.setVisible(true);
    }

    private void muatData() {
        String status = (String) cmbStatus.getSelectedItem();
        String kamar = txtKamar.getText().trim();
        btnFilter.setEnabled(false);
        lblInfo.setText("Memuat keluhan...");

        new SwingWorker<List<Keluhan>, Void>() {
            @Override
            protected List<Keluhan> doInBackground() throws Exception {
                return keluhanDAO.filterUntukPengelola(status, kamar);
            }

            @Override
            protected void done() {
                btnFilter.setEnabled(true);
                try {
                    daftarKeluhan = get();
                    model.setRowCount(0);
                    for (Keluhan k : daftarKeluhan) {
                        model.addRow(new Object[]{
                            k.getId(), k.getSewaId(), k.getRekapId() != null ? k.getRekapId() : "-",
                            k.getKategori(), k.getDeskripsi(), k.getStatus(),
                            k.getCatatanPerbaikan() != null ? k.getCatatanPerbaikan() : "-",
                            k.getTanggalSelesai() != null ? k.getTanggalSelesai().format(FMT) : "-"
                        });
                    }
                    lblInfo.setText(daftarKeluhan.isEmpty()
                            ? "Tidak ada keluhan rekap yang cocok dengan filter."
                            : "Ditemukan " + daftarKeluhan.size() + " keluhan dari rekap.");
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    Throwable c = ex.getCause();
                    error("Gagal memuat keluhan: " + (c != null ? c.getMessage() : ex.getMessage()));
                }
            }
        }.execute();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new DashboardPengelola().setVisible(true));
    }
}