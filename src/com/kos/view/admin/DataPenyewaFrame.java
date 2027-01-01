package com.kos.view.admin;

import com.kos.dao.PenyewaDAO;
import com.kos.dao.PenyewaDAOImpl;
import com.kos.model.Penyewa;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;

public class DataPenyewaFrame extends JFrame {
    private final PenyewaDAO penyewaDAO = new PenyewaDAOImpl();
    private final JTextField tfCari = new JTextField(20);
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"ID", "Username", "Nama", "No. HP", "Email", "Pekerjaan", "Alamat Asal", "Kontak Darurat"}, 0) {
        @Override
        public boolean isCellEditable(int row, int col) { return false; }
    };

    public DataPenyewaFrame() {
        setTitle("Data Penyewa — Admin");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(900, 480);
        setLocationRelativeTo(null);

        JPanel pTop = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        JButton btnCari = new JButton("Cari");
        JButton btnReset = new JButton("Reset");
        pTop.add(new JLabel("Cari (nama / HP / email):"));
        pTop.add(tfCari);
        pTop.add(btnCari);
        pTop.add(btnReset);
        add(pTop, BorderLayout.NORTH);

        add(new JScrollPane(new JTable(model)), BorderLayout.CENTER);

        btnCari.addActionListener(e -> muatData());
        tfCari.addActionListener(e -> muatData());
        btnReset.addActionListener(e -> { tfCari.setText(""); muatData(); });
        muatData();
    }

    private void muatData() {
        String keyword = tfCari.getText();
        new SwingWorker<List<Penyewa>, Void>() {
            @Override
            protected List<Penyewa> doInBackground() throws Exception {
                return penyewaDAO.cari(keyword);
            }

            @Override
            protected void done() {
                try {
                    List<Penyewa> list = get();
                    model.setRowCount(0);
                    for (Penyewa p : list) {
                        model.addRow(new Object[]{
                                p.getPenyewaId(), p.getUsername(), p.getNama(), p.getNoHp(),
                                p.getEmail(), p.getPekerjaan(), p.getAlamatAsal(), p.getKontakDarurat()
                        });
                    }
                    if (list.isEmpty()) {
                        JOptionPane.showMessageDialog(DataPenyewaFrame.this,
                                "Data penyewa tidak ditemukan.", "Info", JOptionPane.INFORMATION_MESSAGE);
                    }
                } catch (Exception ex) {
                    String msg = ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage();
                    JOptionPane.showMessageDialog(DataPenyewaFrame.this,
                            "Gagal memuat penyewa: " + msg, "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new DataPenyewaFrame().setVisible(true));
    }
}