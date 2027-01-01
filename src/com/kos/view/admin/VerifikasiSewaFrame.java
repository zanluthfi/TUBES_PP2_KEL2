package com.kos.view.admin;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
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

import com.kos.dao.KamarDAO;
import com.kos.dao.KamarDAOImpl;
import com.kos.dao.SewaDAO;
import com.kos.dao.SewaDAOImpl;
import com.kos.dao.TagihanDAO;
import com.kos.dao.TagihanDAOImpl;
import com.kos.model.Kamar;
import com.kos.model.Sewa;
import com.kos.util.Validator;

public class VerifikasiSewaFrame extends JFrame {

    private final KamarDAO kamarDAO = new KamarDAOImpl();
    private final SewaDAO sewaDAO = new SewaDAOImpl();
    private final TagihanDAO tagihanDAO = new TagihanDAOImpl();
    private List<Sewa> dataSewa = new ArrayList<>();

    private final JComboBox<String> cbStatus = new JComboBox<>(
            new String[]{"SEMUA", "MENGAJUKAN", "DIPESAN", "AKTIF", "PROSES_CHECKOUT", "SELESAI", "DITOLAK", "BATAL"});

    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"ID", "No. Kontrak", "Penyewa", "Kamar", "Tgl Masuk", "Durasi", "Status", "Deposit Kembali"}, 0) {
        @Override
        public boolean isCellEditable(int row, int col) {
            return false;
        }
    };
    private final JTable table = new JTable(model);

    public VerifikasiSewaFrame() {
        setTitle("Operasional Sewa & Kontrak — Admin");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(900, 520);
        setLocationRelativeTo(null);
        initUI();
        muatData();
    }

    private void initUI() {
        setLayout(new BorderLayout(8, 8));

        JPanel pFilter = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        JButton btnMuat = new JButton("Tampilkan");
        pFilter.add(new JLabel("Filter Status:"));
        pFilter.add(cbStatus);
        pFilter.add(btnMuat);
        add(pFilter, BorderLayout.NORTH);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel pAksi = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 8));
        JButton btnSetujui = new JButton("Setujui & Tagihan Awal");
        JButton btnTolak = new JButton("Tolak");
        JButton btnSerah = new JButton("Serah Terima Kunci");
        JButton btnBulanan = new JButton("Tagihan Bulanan");
        JButton btnCheckout = new JButton("Check-out");

        pAksi.add(btnSetujui);
        pAksi.add(btnTolak);
        pAksi.add(btnSerah);
        pAksi.add(btnBulanan);
        pAksi.add(btnCheckout);
        add(pAksi, BorderLayout.SOUTH);

        btnMuat.addActionListener(e -> muatData());
        cbStatus.addActionListener(e -> muatData());
        btnSetujui.addActionListener(e -> setujui());
        btnTolak.addActionListener(e -> tolak());
        btnSerah.addActionListener(e -> serahTerima());
        btnBulanan.addActionListener(e -> generateBulanan());
        btnCheckout.addActionListener(e -> checkout());
    }

    private void muatData() {
        String status = (String) cbStatus.getSelectedItem();
        new SwingWorker<List<Sewa>, Void>() {
            @Override
            protected List<Sewa> doInBackground() throws Exception {
                return sewaDAO.ambilByStatus(status);
            }

            @Override
            protected void done() {
                try {
                    dataSewa = get();
                    model.setRowCount(0);
                    for (Sewa s : dataSewa) {
                        model.addRow(new Object[]{
                            s.getId(),
                            s.getNoKontrak() != null ? s.getNoKontrak() : "-",
                            s.getNamaPenyewa(),
                            s.getNomorKamar(),
                            s.getTglMasuk(),
                            s.getDurasiBulan() + " bln",
                            s.getStatus(),
                            s.getDepositDikembalikan()
                        });
                    }
                } catch (Exception ex) {
                    tampilError("Gagal memuat data sewa: " + rootMessage(ex));
                }
            }
        }.execute();
    }

    private Sewa pilihSewa() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= dataSewa.size()) {
            tampilError("Pilih baris sewa di tabel terlebih dahulu.");
            return null;
        }
        return dataSewa.get(row);
    }

    private void setujui() {
        Sewa s = pilihSewa();
        if (s == null) {
            return;
        }
        String noKontrak = JOptionPane.showInputDialog(this, "Nomor Kontrak (unik):", "KTR-" + LocalDate.now().getYear() + "-");
        if (noKontrak == null) {
            return;
        }
        if (Validator.isKosong(noKontrak)) {
            tampilError("Nomor kontrak wajib diisi.");
            return;
        }

        String periode = YearMonth.now().toString();
        jalankanTx(() -> {
            sewaDAO.setujuiPengajuanTx(s.getId(), s.getKamarId(), noKontrak.trim(), LocalDate.now());
            tagihanDAO.buatTagihanAwal(s.getId(), periode);
            return "Pengajuan disetujui (kamar DIPESAN, timer 2 jam) & tagihan awal " + periode + " diterbitkan.";
        });
    }

    private void tolak() {
        Sewa s = pilihSewa();
        if (s == null) {
            return;
        }
        String alasan = JOptionPane.showInputDialog(this, "Alasan penolakan:");
        if (alasan == null) {
            return;
        }
        if (Validator.isKosong(alasan)) {
            tampilError("Alasan penolakan wajib diisi.");
            return;
        }

        jalankanTx(() -> {
            sewaDAO.updatePengajuanDitolak(s.getId(), alasan.trim());
            return "Pengajuan sewa ditolak.";
        });
    }

    private void serahTerima() {
        Sewa s = pilihSewa();
        if (s == null) {
            return;
        }
        String jmlStr = JOptionPane.showInputDialog(this, "Jumlah kunci diserahkan:", "2");
        if (jmlStr == null) {
            return;
        }
        if (!Validator.isAngkaNonNegatif(jmlStr)) {
            tampilError("Jumlah kunci harus angka 0 atau lebih.");
            return;
        }

        int jmlKunci;
        try {
            jmlKunci = Integer.parseInt(jmlStr.trim());
        } catch (NumberFormatException e) {
            tampilError("Jumlah kunci harus bilangan bulat.");
            return;
        }
        String catatan = JOptionPane.showInputDialog(this, "Catatan kondisi kamar awal:", "Kondisi baik & lengkap");
        if (catatan == null) {
            return;
        }

        jalankanTx(() -> {
            sewaDAO.serahTerimaKunciTx(s.getId(), s.getKamarId(), jmlKunci, catatan.trim());
            return "Serah terima selesai. Sewa AKTIF dan kamar TERISI.";
        });
    }

    private void generateBulanan() {
        Sewa s = pilihSewa();
        if (s == null) {
            return;
        }
        String periode = JOptionPane.showInputDialog(this, "Periode tagihan (YYYY-MM):", YearMonth.now().toString());
        if (periode == null) {
            return;
        }
        if (!periode.trim().matches("\\d{4}-(0[1-9]|1[0-2])")) {
            tampilError("Format periode harus YYYY-MM dengan bulan 01-12.");
            return;
        }

        jalankanTx(() -> {
            tagihanDAO.generateBulanan(s.getId(), periode.trim());
            return "Tagihan bulanan periode " + periode.trim() + " berhasil diterbitkan.";
        });
    }

    private void checkout() {
        Sewa s = pilihSewa();
        if (s == null) {
            return;
        }
        String kerusakanStr = JOptionPane.showInputDialog(this, "Biaya kerusakan (Rp, 0 jika tidak ada):", "0");
        if (kerusakanStr == null) {
            return;
        }
        if (!Validator.isAngkaNonNegatif(kerusakanStr)) {
            tampilError("Biaya kerusakan harus angka 0 atau lebih.");
            return;
        }

        String catatan = JOptionPane.showInputDialog(this, "Catatan check-out:", "Kunci dikembalikan");
        if (catatan == null) {
            return;
        }

        BigDecimal kerusakan = new BigDecimal(kerusakanStr.trim());
        jalankanTx(() -> {
            BigDecimal depositAwal = BigDecimal.ZERO;
            for (Kamar km : kamarDAO.ambilSemua(s.getNomorKamar(), "SEMUA")) {
                if (km.getId() == s.getKamarId()) {
                    depositAwal = km.getDeposit();
                    break;
                }
            }
            BigDecimal tunggakan = sewaDAO.hitungTunggakan(s.getId());
            BigDecimal potongan = kerusakan.add(tunggakan);
            BigDecimal kembali = sewaDAO.selesaiCheckoutTx(
                    s.getId(), s.getKamarId(), LocalDate.now(), kerusakan, catatan.trim());
            BigDecimal kurang = potongan.subtract(depositAwal);
            String infoKurang = kurang.compareTo(BigDecimal.ZERO) > 0
                    ? "\nKekurangan bayar: Rp" + kurang
                    : "";
            return "Check-out selesai! Kamar kembali KOSONG.\n"
                    + "Deposit awal: Rp" + depositAwal + "\n"
                    + "Tunggakan: Rp" + tunggakan + "\n"
                    + "Biaya kerusakan: Rp" + kerusakan + "\n"
                    + "Deposit dikembalikan: Rp" + kembali
                    + infoKurang;
        });
    }

    @FunctionalInterface
    private interface AksiDb {

        String run() throws Exception;
    }

    private void jalankanTx(AksiDb aksi) {
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                return aksi.run();
            }

            @Override
            protected void done() {
                try {
                    JOptionPane.showMessageDialog(VerifikasiSewaFrame.this, get(), "Sukses", JOptionPane.INFORMATION_MESSAGE);
                    muatData();
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    if (cause instanceof SQLException sqlEx && sqlEx.getErrorCode() == 1062) {
                        tampilError("Data duplikat (nomor kontrak atau tagihan periode tersebut sudah ada).");
                    } else {
                        tampilError(rootMessage(ex));
                    }
                }
            }
        }.execute();
    }

    private void tampilError(String pesan) {
        JOptionPane.showMessageDialog(this, pesan, "Validasi / Error", JOptionPane.ERROR_MESSAGE);
    }

    private String rootMessage(Exception ex) {
        return ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new VerifikasiSewaFrame().setVisible(true));
    }
}
