package com.kos.view.admin;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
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

import com.kos.dao.KamarDAO;
import com.kos.dao.KamarDAOImpl;
import com.kos.model.Kamar;
import com.kos.util.Validator;

public class KelolaKamarFrame extends JFrame {

    private final KamarDAO kamarDAO = new KamarDAOImpl();

    private final JTextField tfCari = new JTextField(14);
    private final JComboBox<String> cbFilterStatus = new JComboBox<>(new String[]{"SEMUA", "KOSONG", "DIPESAN", "TERISI"});

    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"ID", "Nomor", "Harga / Bulan", "Deposit", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int row, int col) {
            return false;
        }
    };
    private final JTable table = new JTable(model);

    private int selectedId = 0;
    private final JTextField tfNomor = new JTextField(12);
    private final JTextField tfHarga = new JTextField(12);
    private final JTextField tfDeposit = new JTextField(12);
    private final JComboBox<String> cbStatus = new JComboBox<>(new String[]{"KOSONG", "DIPESAN", "TERISI"});

    public KelolaKamarFrame() {
        setTitle("Kelola Kamar — Admin");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(780, 520);
        setLocationRelativeTo(null);
        initUI();
        muatData();
    }

    private void initUI() {
        setLayout(new BorderLayout(8, 8));

        // Filter bar (F5)
        JPanel pFilter = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        JButton btnFilter = new JButton("Cari");
        JButton btnReset = new JButton("Reset");
        pFilter.add(new JLabel("Nomor:"));
        pFilter.add(tfCari);
        pFilter.add(new JLabel("Status:"));
        pFilter.add(cbFilterStatus);
        pFilter.add(btnFilter);
        pFilter.add(btnReset);
        add(pFilter, BorderLayout.NORTH);

        // Tabel
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                isiFormDariTabel();
            }
        });
        add(new JScrollPane(table), BorderLayout.CENTER);

        // Form bawah
        JPanel pBawah = new JPanel(new BorderLayout(8, 8));
        pBawah.setBorder(BorderFactory.createTitledBorder("Form Kamar"));

        JPanel pForm = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 6, 4, 6);
        g.anchor = GridBagConstraints.WEST;

        g.gridx = 0;
        g.gridy = 0;
        pForm.add(new JLabel("Nomor Kamar:"), g);
        g.gridx = 1;
        pForm.add(tfNomor, g);
        g.gridx = 2;
        pForm.add(new JLabel("Harga / Bulan:"), g);
        g.gridx = 3;
        pForm.add(tfHarga, g);

        g.gridx = 0;
        g.gridy = 1;
        pForm.add(new JLabel("Deposit:"), g);
        g.gridx = 1;
        pForm.add(tfDeposit, g);
        g.gridx = 2;
        pForm.add(new JLabel("Status:"), g);
        g.gridx = 3;
        pForm.add(cbStatus, g);

        JPanel pTombol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        JButton btnTambah = new JButton("Tambah");
        JButton btnUbah = new JButton("Ubah");
        JButton btnHapus = new JButton("Hapus");
        JButton btnBersih = new JButton("Bersihkan");
        pTombol.add(btnTambah);
        pTombol.add(btnUbah);
        pTombol.add(btnHapus);
        pTombol.add(btnBersih);

        pBawah.add(pForm, BorderLayout.CENTER);
        pBawah.add(pTombol, BorderLayout.SOUTH);
        add(pBawah, BorderLayout.SOUTH);

        // Event handlers
        btnFilter.addActionListener(e -> muatData());
        tfCari.addActionListener(e -> muatData());
        btnReset.addActionListener(e -> {
            tfCari.setText("");
            cbFilterStatus.setSelectedIndex(0);
            muatData();
        });
        btnTambah.addActionListener(e -> simpan(false));
        btnUbah.addActionListener(e -> simpan(true));
        btnHapus.addActionListener(e -> hapus());
        btnBersih.addActionListener(e -> bersihkanForm());
    }

    private void muatData() {
        String keyword = tfCari.getText();
        String status = (String) cbFilterStatus.getSelectedItem();

        new SwingWorker<List<Kamar>, Void>() {
            @Override
            protected List<Kamar> doInBackground() throws Exception {
                return kamarDAO.ambilSemua(keyword, status);
            }

            @Override
            protected void done() {
                try {
                    List<Kamar> list = get();
                    model.setRowCount(0);
                    for (Kamar k : list) {
                        model.addRow(new Object[]{
                            k.getId(), k.getNomor(), k.getHargaPerBulan(), k.getDeposit(), k.getStatus()
                        });
                    }
                    if (list.isEmpty()) {
                        JOptionPane.showMessageDialog(KelolaKamarFrame.this,
                                "Data kamar tidak ditemukan.", "Info", JOptionPane.INFORMATION_MESSAGE);
                    }
                } catch (Exception ex) {
                    tampilError("Gagal memuat data kamar: " + rootMessage(ex));
                }
            }
        }.execute();
    }

    private void simpan(boolean isUbah) {
        if (isUbah && selectedId == 0) {
            tampilError("Pilih kamar di tabel terlebih dahulu.");
            return;
        }
        String nomor = tfNomor.getText().trim();
        String hargaStr = tfHarga.getText().trim();
        String depositStr = tfDeposit.getText().trim();
        String status = (String) cbStatus.getSelectedItem();

        if (Validator.isKosong(nomor)) {
            tampilError("Nomor kamar wajib diisi.");
            return;
        }
        if (!Validator.isAngkaPositif(hargaStr)) {
            tampilError("Harga per bulan harus angka lebih dari 0.");
            return;
        }
        if (!Validator.isAngkaNonNegatif(depositStr)) {
            tampilError("Deposit harus angka 0 atau lebih.");
            return;
        }

        int idTarget = isUbah ? selectedId : 0;
        Kamar k = new Kamar(idTarget, nomor, new BigDecimal(hargaStr), new BigDecimal(depositStr), status);

        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() throws Exception {
                if (kamarDAO.cekNomorAda(k.getNomor(), idTarget)) {
                    return false;
                }
                if (isUbah) {
                    kamarDAO.ubah(k);
                } else {
                    kamarDAO.tambah(k);
                }
                return true;
            }

            @Override
            protected void done() {
                try {
                    if (!get()) {
                        tampilError("Nomor kamar sudah terdaftar.");
                        return;
                    }
                    JOptionPane.showMessageDialog(KelolaKamarFrame.this,
                            isUbah ? "Kamar berhasil diperbarui." : "Kamar berhasil ditambahkan.");
                    bersihkanForm();
                    muatData();
                } catch (Exception ex) {
                    tampilError(pesanSqlRamah(ex, "Gagal menyimpan kamar."));
                }
            }
        }.execute();
    }

    private void hapus() {
        if (selectedId == 0) {
            tampilError("Pilih kamar di tabel terlebih dahulu.");
            return;
        }
        int konf = JOptionPane.showConfirmDialog(this,
                "Hapus kamar " + tfNomor.getText() + "?", "Konfirmasi", JOptionPane.YES_NO_OPTION);
        if (konf != JOptionPane.YES_OPTION) {
            return;
        }

        int idTarget = selectedId;
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                kamarDAO.hapus(idTarget);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    JOptionPane.showMessageDialog(KelolaKamarFrame.this, "Kamar berhasil dihapus.");
                    bersihkanForm();
                    muatData();
                } catch (Exception ex) {
                    tampilError(pesanSqlRamah(ex, "Gagal menghapus kamar."));
                }
            }
        }.execute();
    }

    private void isiFormDariTabel() {
        int row = table.getSelectedRow();
        if (row < 0) {
            return;
        }
        selectedId = (int) model.getValueAt(row, 0);
        tfNomor.setText(String.valueOf(model.getValueAt(row, 1)));
        tfHarga.setText(String.valueOf(model.getValueAt(row, 2)));
        tfDeposit.setText(String.valueOf(model.getValueAt(row, 3)));
        cbStatus.setSelectedItem(String.valueOf(model.getValueAt(row, 4)));
    }

    private void bersihkanForm() {
        selectedId = 0;
        tfNomor.setText("");
        tfHarga.setText("");
        tfDeposit.setText("");
        cbStatus.setSelectedIndex(0);
        table.clearSelection();
    }

    private void tampilError(String pesan) {
        JOptionPane.showMessageDialog(this, pesan, "Validasi / Error", JOptionPane.ERROR_MESSAGE);
    }

    private String pesanSqlRamah(Exception ex, String fallback) {
        Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
        if (cause instanceof SQLException sqlEx) {
            if (sqlEx.getErrorCode() == 1062) {
                return "Nomor kamar sudah terdaftar.";
            }
            if (sqlEx.getErrorCode() == 1451) {
                return "Kamar tidak bisa dihapus karena sudah dipakai di data sewa.";
            }
        }
        return fallback + " (" + rootMessage(ex) + ")";
    }

    private String rootMessage(Exception ex) {
        return ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new KelolaKamarFrame().setVisible(true));
    }
}
