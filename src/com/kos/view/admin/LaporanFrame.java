package com.kos.view.admin;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.math.BigDecimal;
import java.text.MessageFormat;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;

import com.kos.dao.TagihanDAO;
import com.kos.dao.TagihanDAOImpl;
import com.kos.model.Tagihan;

public class LaporanFrame extends JFrame {

    private final TagihanDAO tagihanDAO = new TagihanDAOImpl();
    private final NumberFormat rupiah = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("id-ID"));

    private final JTextField tfPeriode = new JTextField(8);
    private final JComboBox<String> cbStatus = new JComboBox<>(
            new String[]{"SEMUA", "BELUM_BAYAR", "MENUNGGU_VERIFIKASI", "TERLAMBAT", "LUNAS", "DIBATALKAN"});

    private final JLabel lblJudul = new JLabel("Laporan Tagihan Kos");
    private final JLabel lblParam = new JLabel("Parameter: Periode=SEMUA | Status=SEMUA");
    private final JLabel lblTotal = new JLabel("Total: 0 tagihan | Rp0");

    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"Periode", "Kamar", "Penyewa", "Jenis", "Sewa", "Deposit", "Total", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int row, int col) {
            return false;
        }
    };
    private final JTable table = new JTable(model);

    public LaporanFrame() {
        setTitle("Laporan Tagihan Berparameter — Admin");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(860, 540);
        setLocationRelativeTo(null);
        initUI();
        muatLaporan();
    }

    private void initUI() {
        setLayout(new BorderLayout(8, 8));

        JPanel pTop = new JPanel(new BorderLayout(4, 4));
        JPanel pFilter = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        JButton btnTampil = new JButton("Tampilkan");
        JButton btnReset = new JButton("Reset");
        pFilter.add(new JLabel("Periode (YYYY-MM):"));
        pFilter.add(tfPeriode);
        pFilter.add(new JLabel("Status:"));
        pFilter.add(cbStatus);
        pFilter.add(btnTampil);
        pFilter.add(btnReset);

        JPanel pInfo = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 2));
        lblJudul.setFont(lblJudul.getFont().deriveFont(Font.BOLD, 16f));
        pInfo.add(lblJudul);
        pInfo.add(lblParam);

        pTop.add(pFilter, BorderLayout.NORTH);
        pTop.add(pInfo, BorderLayout.SOUTH);
        add(pTop, BorderLayout.NORTH);

        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel pBottom = new JPanel(new BorderLayout(8, 6));
        lblTotal.setFont(lblTotal.getFont().deriveFont(Font.BOLD));
        JPanel pTotal = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 6));
        pTotal.add(lblTotal);

        JPanel pAksi = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
        JButton btnPratinjau = new JButton("Pratinjau");
        JButton btnCetak = new JButton("Cetak");
        pAksi.add(btnPratinjau);
        pAksi.add(btnCetak);

        pBottom.add(pTotal, BorderLayout.WEST);
        pBottom.add(pAksi, BorderLayout.EAST);
        add(pBottom, BorderLayout.SOUTH);

        btnTampil.addActionListener(e -> muatLaporan());
        tfPeriode.addActionListener(e -> muatLaporan());
        btnReset.addActionListener(e -> {
            tfPeriode.setText("");
            cbStatus.setSelectedIndex(0);
            muatLaporan();
        });
        btnPratinjau.addActionListener(e -> tampilPratinjau());
        btnCetak.addActionListener(e -> cetak());
    }

    private void muatLaporan() {
        String periode = tfPeriode.getText().trim();
        if (!periode.isEmpty() && !periode.matches("\\d{4}-(0[1-9]|1[0-2])")) {
            JOptionPane.showMessageDialog(this, "Format periode harus YYYY-MM dengan bulan 01-12 (contoh: 2026-12).",
                    "Validasi", JOptionPane.ERROR_MESSAGE);
            return;
        }
        String status = (String) cbStatus.getSelectedItem();
        String labelPeriode = periode.isEmpty() ? "SEMUA" : periode;

        new SwingWorker<List<Tagihan>, Void>() {
            @Override
            protected List<Tagihan> doInBackground() throws Exception {
                return tagihanDAO.laporanTagihan(periode, status);
            }

            @Override
            protected void done() {
                try {
                    List<Tagihan> list = get();
                    model.setRowCount(0);
                    BigDecimal sumTotal = BigDecimal.ZERO;
                    for (Tagihan t : list) {
                        sumTotal = sumTotal.add(t.getTotal());
                        model.addRow(new Object[]{
                            t.getPeriode(), t.getNomorKamar(), t.getNamaPenyewa(), t.getJenis(),
                            rupiah.format(t.getJumlahSewa()), rupiah.format(t.getJumlahDeposit()),
                            rupiah.format(t.getTotal()), t.getStatus()
                        });
                    }
                    lblParam.setText("Parameter: Periode=" + labelPeriode + " | Status=" + status);
                    lblTotal.setText("Total: " + list.size() + " tagihan | " + rupiah.format(sumTotal));
                    if (list.isEmpty()) {
                        JOptionPane.showMessageDialog(LaporanFrame.this,
                                "Tidak ada tagihan untuk parameter tersebut.", "Info", JOptionPane.INFORMATION_MESSAGE);
                    }
                } catch (Exception ex) {
                    String msg = ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage();
                    JOptionPane.showMessageDialog(LaporanFrame.this,
                            "Gagal memuat laporan: " + msg, "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void tampilPratinjau() {
        StringBuilder sb = new StringBuilder();
        sb.append(lblJudul.getText()).append("\n");
        sb.append(lblParam.getText()).append("\n");
        sb.append("-".repeat(78)).append("\n");
        for (int r = 0; r < model.getRowCount(); r++) {
            sb.append(String.format("%s | %-4s | %-15s | %-7s | %-14s | %s%n",
                    model.getValueAt(r, 0), model.getValueAt(r, 1), model.getValueAt(r, 2),
                    model.getValueAt(r, 3), model.getValueAt(r, 6), model.getValueAt(r, 7)));
        }
        sb.append("-".repeat(78)).append("\n");
        sb.append(lblTotal.getText()).append("\n");

        JTextArea area = new JTextArea(sb.toString(), 18, 72);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        area.setEditable(false);
        JOptionPane.showMessageDialog(this, new JScrollPane(area),
                "Pratinjau Laporan", JOptionPane.PLAIN_MESSAGE);
    }

    private void cetak() {
        if (model.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "Tidak ada data untuk dicetak.", "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        try {
            MessageFormat header = new MessageFormat(lblJudul.getText() + " (" + lblParam.getText() + ")");
            MessageFormat footer = new MessageFormat(lblTotal.getText() + " — Halaman {0}");
            table.print(JTable.PrintMode.FIT_WIDTH, header, footer);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Gagal mencetak: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new LaporanFrame().setVisible(true));
    }
}
