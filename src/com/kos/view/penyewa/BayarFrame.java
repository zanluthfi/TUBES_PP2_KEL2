package com.kos.view.penyewa;

import com.kos.dao.PembayaranDAO;
import com.kos.dao.PembayaranDAOImpl;
import com.kos.dao.PenyewaDAO;
import com.kos.dao.PenyewaDAOImpl;
import com.kos.dao.TagihanDAO;
import com.kos.dao.TagihanDAOImpl;
import com.kos.db.StatusSync;
import com.kos.model.Pembayaran;
import com.kos.model.Penyewa;
import com.kos.model.Tagihan;
import com.kos.util.FileUploadUtil;
import com.kos.util.Session;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Image;
import java.io.File;
import java.nio.file.Files;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFileChooser;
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
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;

/**
 * Daftar tagihan penyewa, upload bukti transfer ke uploads/, riwayat verifikasi,
 * dan upload ulang jika ditolak (Fase 2 & 4).
 */
public class BayarFrame extends JFrame {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

    private final PenyewaDAO penyewaDAO = new PenyewaDAOImpl();
    private final TagihanDAO tagihanDAO = new TagihanDAOImpl();
    private final PembayaranDAO pembayaranDAO = new PembayaranDAOImpl();
    private final NumberFormat rupiah = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("id-ID"));

    private final JLabel lblInfo = new JLabel("Memuat daftar tagihan...");
    private final JButton btnUpload = new JButton("Upload / Upload Ulang Bukti");
    private final JButton btnLihatBukti = new JButton("Lihat Gambar Bukti");
    private final JButton btnRefresh = new JButton("Muat Ulang");
    private final JButton btnTutup = new JButton("Tutup");

    private final DefaultTableModel modelTagihan = new DefaultTableModel(
            new Object[]{"ID", "Periode", "Jenis", "Total", "Jatuh Tempo", "Status", "Dibayar Pada"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final DefaultTableModel modelRiwayat = new DefaultTableModel(
            new Object[]{"ID", "Tgl Bayar", "Nama File Bukti", "Status Verif", "Alasan Tolak"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };

    private final JTable tblTagihan = new JTable(modelTagihan);
    private final JTable tblRiwayat = new JTable(modelRiwayat);
    private List<Tagihan> daftarTagihan = new ArrayList<>();
    private List<Pembayaran> daftarRiwayat = new ArrayList<>();

    public BayarFrame() {
        super("Tagihan & Pembayaran - Manajemen Kos");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(860, 560);
        setLocationRelativeTo(null);
        bangunUI();
        pasangAksi();
        muatTagihan();
    }

    private void bangunUI() {
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        tblTagihan.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblTagihan.setRowHeight(24);
        tblRiwayat.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblRiwayat.setRowHeight(24);

        JScrollPane scTagihan = new JScrollPane(tblTagihan);
        scTagihan.setBorder(BorderFactory.createTitledBorder("Daftar Tagihan Anda"));
        JScrollPane scRiwayat = new JScrollPane(tblRiwayat);
        scRiwayat.setBorder(BorderFactory.createTitledBorder("Riwayat Pembayaran Tagihan Terpilih"));

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, scTagihan, scRiwayat);
        split.setResizeWeight(0.55);

        JPanel pBawah = new JPanel(new BorderLayout(8, 0));
        pBawah.add(lblInfo, BorderLayout.WEST);
        JPanel pBtn = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pBtn.add(btnRefresh);
        pBtn.add(btnLihatBukti);
        pBtn.add(btnUpload);
        pBtn.add(btnTutup);
        pBawah.add(pBtn, BorderLayout.EAST);

        root.add(split, BorderLayout.CENTER);
        root.add(pBawah, BorderLayout.SOUTH);
        setContentPane(root);
    }

    private void pasangAksi() {
        tblTagihan.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) muatRiwayatTerpilih();
        });
        btnUpload.addActionListener(e -> prosesUploadBukti());
        btnLihatBukti.addActionListener(e -> lihatGambarBukti());
        btnRefresh.addActionListener(e -> muatTagihan());
        btnTutup.addActionListener(e -> dispose());
    }

    private void muatTagihan() {
        if (!Session.isLogin()) {
            lblInfo.setText("Mode Demo: login sebagai PENYEWA untuk melihat tagihan.");
            btnUpload.setEnabled(false);
            return;
        }
        int userId = Session.getUserId();
        btnRefresh.setEnabled(false);
        lblInfo.setText("Menyinkronkan dan memuat tagihan...");
        modelRiwayat.setRowCount(0);
        daftarRiwayat.clear();

        new SwingWorker<List<Tagihan>, Void>() {
            @Override
            protected List<Tagihan> doInBackground() throws Exception {
                StatusSync.syncStatusOtomatis();
                Penyewa profil = penyewaDAO.cariByUserId(userId);
                if (profil == null) return List.of();
                return tagihanDAO.cariTagihanPenyewa(profil.getPenyewaId());
            }

            @Override
            protected void done() {
                btnRefresh.setEnabled(true);
                try {
                    daftarTagihan = get();
                    modelTagihan.setRowCount(0);
                    for (Tagihan t : daftarTagihan) {
                        modelTagihan.addRow(new Object[]{
                            t.getId(), t.getPeriode(), t.getJenis(), rupiah.format(t.getTotal()),
                            fmtWaktu(t.getJatuhTempo()), t.getStatus(), fmtWaktu(t.getDibayarPada())
                        });
                    }
                    lblInfo.setText(daftarTagihan.isEmpty()
                            ? "Belum ada tagihan untuk akun Anda."
                            : "Ditemukan " + daftarTagihan.size() + " tagihan. Pilih baris untuk melihat riwayat/upload.");
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    tampilError("Gagal memuat tagihan: " + ambilPesan(ex));
                }
            }
        }.execute();
    }

    private void muatRiwayatTerpilih() {
        int row = tblTagihan.getSelectedRow();
        if (row < 0 || row >= daftarTagihan.size()) {
            modelRiwayat.setRowCount(0);
            daftarRiwayat.clear();
            return;
        }
        int tagihanId = daftarTagihan.get(row).getId();

        new SwingWorker<List<Pembayaran>, Void>() {
            @Override
            protected List<Pembayaran> doInBackground() throws Exception {
                return pembayaranDAO.getByTagihan(tagihanId);
            }

            @Override
            protected void done() {
                try {
                    daftarRiwayat = get();
                    modelRiwayat.setRowCount(0);
                    for (Pembayaran p : daftarRiwayat) {
                        modelRiwayat.addRow(new Object[]{
                            p.getId(), fmtWaktu(p.getTglBayar()), p.getBuktiTransfer(),
                            p.getStatusVerifikasi(), p.getAlasanTolak() != null ? p.getAlasanTolak() : "-"
                        });
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    tampilError("Gagal memuat riwayat pembayaran: " + ambilPesan(ex));
                }
            }
        }.execute();
    }

    private void prosesUploadBukti() {
        int row = tblTagihan.getSelectedRow();
        if (row < 0 || row >= daftarTagihan.size()) {
            JOptionPane.showMessageDialog(this, "Pilih tagihan pada tabel atas terlebih dahulu.");
            return;
        }
        Tagihan t = daftarTagihan.get(row);
        String st = t.getStatus();
        if ("LUNAS".equals(st) || "DIBATALKAN".equals(st)) {
            JOptionPane.showMessageDialog(this, "Tagihan berstatus " + st + " tidak dapat dibayar lagi.");
            return;
        }
        if ("MENUNGGU_VERIFIKASI".equals(st)) {
            JOptionPane.showMessageDialog(this, "Bukti sebelumnya masih menunggu verifikasi Admin.");
            return;
        }
        // Tagihan BULANAN boleh dibayar/upload ulang kapan saja (termasuk TERLAMBAT).
        // Tagihan AWAL ditolak jika timer booking 2 jam sudah habis.
        if ("AWAL".equals(t.getJenis()) && t.getJatuhTempo() != null
                && LocalDateTime.now().isAfter(t.getJatuhTempo())) {
            tampilError("Batas waktu booking awal (2 jam) sudah habis. Klik Muat Ulang.");
            return;
        }

        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Pilih Bukti Transfer (JPG/PNG, maks 2 MB)");
        fc.setFileFilter(new FileNameExtensionFilter("Gambar (JPG, JPEG, PNG)", "jpg", "jpeg", "png"));
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;

        File fileSumber = fc.getSelectedFile();
        int tagihanId = t.getId();
        btnUpload.setEnabled(false);

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                // Salin ke uploads/ (mengembalikan nama file unik saja, bukan path absolut)
                String namaFile = FileUploadUtil.simpan(fileSumber, "bukti");
                try {
                    pembayaranDAO.uploadBukti(tagihanId, namaFile);
                } catch (Exception e) {
                    // Bersihkan file yatim di uploads/ jika transaksi DB gagal
                    Files.deleteIfExists(FileUploadUtil.ambil(namaFile).toPath());
                    throw e;
                }
                return null;
            }

            @Override
            protected void done() {
                btnUpload.setEnabled(true);
                try {
                    get();
                    JOptionPane.showMessageDialog(BayarFrame.this,
                            "Bukti transfer berhasil diunggah. Menunggu verifikasi Admin.");
                    muatTagihan();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    tampilError("Gagal mengunggah bukti: " + ambilPesan(ex));
                }
            }
        }.execute();
    }

    private void lihatGambarBukti() {
        int row = tblRiwayat.getSelectedRow();
        if (row < 0 || row >= daftarRiwayat.size()) {
            JOptionPane.showMessageDialog(this, "Pilih salah satu baris di tabel Riwayat Pembayaran.");
            return;
        }
        String namaFile = daftarRiwayat.get(row).getBuktiTransfer();
        if (namaFile == null || namaFile.isBlank()) return;
        File file = FileUploadUtil.ambil(namaFile);
        if (!file.exists()) {
            tampilError("File gambar tidak ditemukan di folder uploads/: " + namaFile);
            return;
        }
        ImageIcon icon = new ImageIcon(file.getAbsolutePath());
        int w = icon.getIconWidth(), h = icon.getIconHeight();
        if (w <= 0 || h <= 0) { tampilError("File gambar tidak dapat dibaca."); return; }
        double scale = Math.min(1.0, Math.min(480.0 / w, 480.0 / h));
        Image scaled = icon.getImage().getScaledInstance((int) (w * scale), (int) (h * scale), Image.SCALE_SMOOTH);
        JOptionPane.showMessageDialog(this, new JLabel(new ImageIcon(scaled)),
                "Bukti: " + namaFile, JOptionPane.PLAIN_MESSAGE);
    }

    private String fmtWaktu(LocalDateTime dt) { return dt == null ? "-" : dt.format(FMT); }
    private void tampilError(String s) { JOptionPane.showMessageDialog(this, s, "Error", JOptionPane.ERROR_MESSAGE); }
    private String ambilPesan(ExecutionException ex) {
        Throwable c = ex.getCause();
        return c != null && c.getMessage() != null ? c.getMessage() : ex.getMessage();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new BayarFrame().setVisible(true));
    }
}