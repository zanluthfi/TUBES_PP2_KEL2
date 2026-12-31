package com.kos.view.penyewa;

import com.kos.dao.KamarDAO;
import com.kos.dao.KamarDAOImpl;
import com.kos.db.StatusSync;
import com.kos.model.Kamar;
import com.kos.util.Validator;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;

/**
 * Pencarian kamar KOSONG berbasis SQL (Fitur F5) lewat KamarDAO.cariKosong().
 */
public class CariKamarFrame extends JFrame {

    private final KamarDAO kamarDAO = new KamarDAOImpl();
    private final NumberFormat formatRupiah = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("id-ID"));

    private final JTextField txtKeyword = new JTextField(12);
    private final JTextField txtHargaMaks = new JTextField(12);
    private final JButton btnCari = new JButton("Cari");
    private final JButton btnReset = new JButton("Reset");
    private final JButton btnAjukan = new JButton("Ajukan Sewa Kamar Terpilih");
    private final JButton btnTutup = new JButton("Tutup");
    private final JLabel lblInfo = new JLabel("Memuat daftar kamar kosong...");

    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"ID", "Nomor Kamar", "Harga / Bulan", "Deposit", "Status"}, 0) {
        @Override public boolean isCellEditable(int row, int col) { return false; }
    };
    private final JTable tabel = new JTable(model);
    private List<Kamar> daftarKamar = new ArrayList<>();

    public CariKamarFrame() {
        super("Cari Kamar Kosong - Manajemen Kos");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(740, 460);
        setLocationRelativeTo(null);
        bangunUI();
        pasangAksi();
        muatKamar();
    }

    private void bangunUI() {
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        JPanel pFilter = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        pFilter.setBorder(BorderFactory.createTitledBorder("Filter Kamar Kosong (SQL F5)"));
        pFilter.add(new JLabel("No. Kamar:"));
        pFilter.add(txtKeyword);
        pFilter.add(new JLabel("Harga Maks (Rp):"));
        pFilter.add(txtHargaMaks);
        pFilter.add(btnCari);
        pFilter.add(btnReset);

        tabel.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabel.setRowHeight(24);

        JPanel pBawah = new JPanel(new BorderLayout(8, 0));
        pBawah.add(lblInfo, BorderLayout.WEST);
        JPanel pBtn = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pBtn.add(btnAjukan);
        pBtn.add(btnTutup);
        pBawah.add(pBtn, BorderLayout.EAST);

        root.add(pFilter, BorderLayout.NORTH);
        root.add(new JScrollPane(tabel), BorderLayout.CENTER);
        root.add(pBawah, BorderLayout.SOUTH);
        setContentPane(root);
    }

    private void pasangAksi() {
        btnCari.addActionListener(e -> muatKamar());
        txtKeyword.addActionListener(e -> muatKamar());
        txtHargaMaks.addActionListener(e -> muatKamar());
        btnReset.addActionListener(e -> { txtKeyword.setText(""); txtHargaMaks.setText(""); muatKamar(); });
        btnAjukan.addActionListener(e -> {
            int row = tabel.getSelectedRow();
            if (row < 0 || row >= daftarKamar.size()) {
                JOptionPane.showMessageDialog(this, "Pilih salah satu kamar kosong dulu.", "Pilih Kamar", JOptionPane.WARNING_MESSAGE);
                return;
            }
            new AjukanSewaFrame(daftarKamar.get(row).getId()).setVisible(true);
        });
        btnTutup.addActionListener(e -> dispose());
    }

    private void muatKamar() {
        String keyword = txtKeyword.getText().trim();
        String hargaStr = txtHargaMaks.getText().trim();
        BigDecimal hargaMaks = null;
        if (!hargaStr.isEmpty()) {
            if (!Validator.isAngkaPositif(hargaStr)) {
                JOptionPane.showMessageDialog(this, "Harga maksimal harus angka > 0 tanpa titik/huruf.", "Validasi", JOptionPane.WARNING_MESSAGE);
                txtHargaMaks.requestFocus();
                return;
            }
            hargaMaks = new BigDecimal(hargaStr);
        }

        BigDecimal filterHarga = hargaMaks;
        btnCari.setEnabled(false);
        lblInfo.setText("Mencari kamar kosong...");

        new SwingWorker<List<Kamar>, Void>() {
            @Override
            protected List<Kamar> doInBackground() throws Exception {
                StatusSync.syncStatusOtomatis(); // Pastikan booking kedaluwarsa kembali KOSONG
                return kamarDAO.cariKosong(keyword, filterHarga);
            }

            @Override
            protected void done() {
                btnCari.setEnabled(true);
                try {
                    daftarKamar = get();
                    model.setRowCount(0);
                    for (Kamar k : daftarKamar) {
                        model.addRow(new Object[]{
                            k.getId(), k.getNomor(), formatRupiah.format(k.getHargaPerBulan()),
                            formatRupiah.format(k.getDeposit()), k.getStatus()
                        });
                    }
                    lblInfo.setText(daftarKamar.isEmpty()
                            ? "Tidak ada kamar kosong yang cocok dengan filter."
                            : "Ditemukan " + daftarKamar.size() + " kamar kosong.");
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    Throwable c = ex.getCause();
                    lblInfo.setText("Gagal memuat kamar.");
                    JOptionPane.showMessageDialog(CariKamarFrame.this,
                            "Gagal memuat data: " + (c != null ? c.getMessage() : ex.getMessage()),
                            "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new CariKamarFrame().setVisible(true));
    }
}