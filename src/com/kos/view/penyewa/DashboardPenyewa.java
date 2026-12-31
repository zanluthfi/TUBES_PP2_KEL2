package com.kos.view.penyewa;

import com.kos.dao.PenyewaDAO;
import com.kos.dao.PenyewaDAOImpl;
import com.kos.dao.SewaDAO;
import com.kos.dao.SewaDAOImpl;
import com.kos.db.StatusSync;
import com.kos.model.Penyewa;
import com.kos.model.Sewa;
import com.kos.util.Session;
import com.kos.util.Validator;
import com.kos.view.BaseDashboardFrame;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

/**
 * Dashboard utama untuk role PENYEWA.
 * Mewarisi BaseDashboardFrame (header Session & tombol Logout sudah tersedia).
 * Memegang tipe interface DAO agar sesuai pola DAO & polimorfisme (OOP R02).
 */
public class DashboardPenyewa extends BaseDashboardFrame {

    private static final String[] STATUS_PRIORITAS = {"AKTIF", "PROSES_CHECKOUT", "DIPESAN", "MENGAJUKAN"};
    private static final String[] STATUS_RIWAYAT = {"DITOLAK", "SELESAI", "BATAL"};
    private static final DateTimeFormatter FMT_WAKTU = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm");

    // Locale.forLanguageTag bebas warning deprecation di Java 25
    private final NumberFormat formatRupiah = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("id-ID"));
    private final PenyewaDAO penyewaDAO = new PenyewaDAOImpl();
    private final SewaDAO sewaDAO = new SewaDAOImpl();

    private final JTextArea txtStatus = new JTextArea(6, 42);
    private final JButton btnCariKamar = new JButton("Cari Kamar Kosong");
    private final JButton btnAjukanSewa = new JButton("Ajukan Sewa / Status");
    private final JButton btnBayar = new JButton("Tagihan & Bayar");
    private final JButton btnKeluhan = new JButton("Keluhan Saya");
    private final JButton btnBerhentiSewa = new JButton("Ajukan Berhenti Sewa");
    private final JButton btnRefresh = new JButton("Muat Ulang Status");

    private Sewa sewaTerbaru;

    private record RingkasanStatus(Penyewa penyewa, Sewa sewa) {}

    public DashboardPenyewa() {
        super("Dashboard Penyewa");
        setSize(720, 490);
        setLocationRelativeTo(null);
        bangunUI();
        pasangAksi();
        muatStatus();
    }

    private void bangunUI() {
        JPanel panelUtama = new JPanel(new BorderLayout(12, 12));
        panelUtama.setBorder(BorderFactory.createEmptyBorder(8, 16, 16, 16));

        JPanel panelStatus = new JPanel(new BorderLayout());
        panelStatus.setBorder(BorderFactory.createTitledBorder("Status Sewa Anda"));
        txtStatus.setEditable(false);
        txtStatus.setLineWrap(true);
        txtStatus.setWrapStyleWord(true);
        txtStatus.setFont(txtStatus.getFont().deriveFont(Font.PLAIN, 13f));
        txtStatus.setText("Memuat status sewa...");
        panelStatus.add(new JScrollPane(txtStatus), BorderLayout.CENTER);

        JPanel panelMenu = new JPanel(new GridLayout(3, 2, 12, 12));
        panelMenu.add(btnCariKamar);
        panelMenu.add(btnAjukanSewa);
        panelMenu.add(btnBayar);
        panelMenu.add(btnKeluhan);
        panelMenu.add(btnBerhentiSewa);
        panelMenu.add(btnRefresh);

        // === AKTIFKAN DI TAHAP 2 (ubah false -> true) DONE ===
        btnBayar.setEnabled(true);
        // === AKTIFKAN DI TAHAP 3 (ubah false -> true) DONE BANG===
        btnKeluhan.setEnabled(true);
        btnBerhentiSewa.setEnabled(false);

        panelUtama.add(panelStatus, BorderLayout.NORTH);
        panelUtama.add(panelMenu, BorderLayout.CENTER);
        setKonten(panelUtama);
    }

    private void pasangAksi() {
        btnCariKamar.addActionListener(e -> bukaDanAutoRefresh(new CariKamarFrame()));
        btnAjukanSewa.addActionListener(e -> bukaDanAutoRefresh(new AjukanSewaFrame()));
        // === AKTIFKAN DI TAHAP 2 (hapus tanda //) mas alvis, DONE===
        btnBayar.addActionListener(e -> bukaDanAutoRefresh(new BayarFrame()));
        // === AKTIFKAN DI TAHAP 3 (hapus tanda //) DONGBANGG===
        btnKeluhan.addActionListener(e -> bukaDanAutoRefresh(new KeluhanFrame()));
        btnBerhentiSewa.addActionListener(e -> prosesAjukanBerhenti());
        btnRefresh.addActionListener(e -> muatStatus());
    }

    /** Membuka frame anak & otomatis me-refresh status dashboard saat frame itu ditutup. */
    private void bukaDanAutoRefresh(JFrame frame) {
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                muatStatus();
            }
        });
        frame.setVisible(true);
    }

    /** Menjalankan StatusSync & mengambil status sewa terbaru lewat SwingWorker. */
    private void muatStatus() {
        if (!Session.isLogin()) {
            sewaTerbaru = null;
            btnBerhentiSewa.setEnabled(false);
            txtStatus.setText("Mode Demo (belum login).\nLogin sebagai PENYEWA lewat LoginFrame untuk data pribadi.");
            return;
        }

        int userId = Session.getUserId();
        btnRefresh.setEnabled(false);
        btnBerhentiSewa.setEnabled(false);
        txtStatus.setText("Menyinkronkan dan memuat status sewa...");

        new SwingWorker<RingkasanStatus, Void>() {
            @Override
            protected RingkasanStatus doInBackground() throws Exception {
                StatusSync.syncStatusOtomatis();
                Penyewa profil = penyewaDAO.cariByUserId(userId);
                if (profil == null) return new RingkasanStatus(null, null);
                return new RingkasanStatus(profil, cariSewaTerbaru(profil.getPenyewaId()));
            }

            @Override
            protected void done() {
                btnRefresh.setEnabled(true);
                try {
                    RingkasanStatus data = get();
                    sewaTerbaru = data.sewa();
                    tampilkanRingkasan(data.penyewa(), data.sewa());
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    txtStatus.setText("Gagal memuat status sewa.");
                    error("Gagal memuat status sewa: " + ambilPesan(ex));
                }
            }
        }.execute();
    }

    /** Mengambil sewa paling relevan memakai SewaDAO.ambilByStatus() tanpa mengubah SewaDAO milik Eki. */
    private Sewa cariSewaTerbaru(int penyewaId) throws Exception {
        Sewa aktif = null;
        for (String st : STATUS_PRIORITAS) {
            for (Sewa s : sewaDAO.ambilByStatus(st)) {
                if (s.getPenyewaId() == penyewaId && (aktif == null || s.getId() > aktif.getId())) aktif = s;
            }
        }
        if (aktif != null) return aktif;

        Sewa riwayat = null;
        for (String st : STATUS_RIWAYAT) {
            for (Sewa s : sewaDAO.ambilByStatus(st)) {
                if (s.getPenyewaId() == penyewaId && (riwayat == null || s.getId() > riwayat.getId())) riwayat = s;
            }
        }
        return riwayat;
    }

    private void tampilkanRingkasan(Penyewa profil, Sewa sewa) {
        btnBerhentiSewa.setEnabled(false);
        if (profil == null) {
            txtStatus.setText("Profil belum diisi. Klik 'Cari Kamar Kosong' lalu 'Ajukan Sewa / Status'.");
            return;
        }
        if (sewa == null) {
            txtStatus.setText("Halo, " + profil.getNama() + ". Anda belum memiliki pengajuan sewa.");
            return;
        }

        String kamar = (sewa.getNomorKamar() != null && !sewa.getNomorKamar().isBlank())
                ? sewa.getNomorKamar() : "ID " + sewa.getKamarId();
        StringBuilder sb = new StringBuilder();
        sb.append("Nama Penyewa : ").append(profil.getNama()).append("\n")
          .append("Kamar        : ").append(kamar).append(" | Status: ").append(sewa.getStatus()).append("\n")
          .append("Tgl Masuk    : ").append(sewa.getTglMasuk()).append(" | Durasi: ").append(sewa.getDurasiBulan()).append(" bulan\n");

        switch (sewa.getStatus()) {
            case "MENGAJUKAN" -> sb.append("Info         : Menunggu verifikasi pengajuan oleh Admin.");
            case "DIPESAN" -> {
                String batas = sewa.getBookingExpiredAt() != null ? sewa.getBookingExpiredAt().format(FMT_WAKTU) : "-";
                sb.append("Batas Bayar  : ").append(batas)
                  .append(" (Sisa: ").append(formatSisaWaktu(sewa.getBookingExpiredAt())).append(")\n")
                  .append("Info         : Segera unggah bukti tagihan awal di menu 'Tagihan & Bayar'.");
            }
            case "DITOLAK" -> sb.append("Alasan Tolak : ").append(isiAtauStrip(sewa.getAlasanTolak()))
                  .append("\nInfo         : Buka 'Ajukan Sewa / Status' untuk merevisi pengajuan.");
            case "AKTIF" -> {
                btnBerhentiSewa.setEnabled(true);
                if (sewa.getNoKontrak() != null && !sewa.getNoKontrak().isBlank()) {
                    sb.append("No. Kontrak  : ").append(sewa.getNoKontrak()).append("\n");
                }
                sb.append("Info         : Sewa aktif. Anda dapat bayar bulanan, ajukan keluhan, atau check-out.");
            }
            case "PROSES_CHECKOUT" -> sb.append("Rencana Keluar: ").append(sewa.getTglKeluarRencana())
                  .append("\nInfo          : Pengajuan berhenti sewa sedang diproses Admin.");
            case "SELESAI" -> {
                BigDecimal pot = sewa.getPotonganDeposit() != null ? sewa.getPotonganDeposit() : BigDecimal.ZERO;
                BigDecimal kmb = sewa.getDepositDikembalikan() != null ? sewa.getDepositDikembalikan() : BigDecimal.ZERO;
                sb.append("Potongan Deposit     : ").append(formatRupiah.format(pot)).append("\n")
                  .append("Deposit Dikembalikan : ").append(formatRupiah.format(kmb)).append("\n")
                  .append("Catatan Check-out    : ").append(isiAtauStrip(sewa.getCatatanCheckout()));
            }
            case "BATAL" -> sb.append("Info         : Booking batal otomatis karena batas waktu bayar habis.");
            default -> sb.append("Info         : Status ").append(sewa.getStatus());
        }
        txtStatus.setText(sb.toString());
    }

    /** Fase 6: Pengajuan berhenti sewa (hanya aktif saat status sewa AKTIF). */
    private void prosesAjukanBerhenti() {
        if (sewaTerbaru == null || !"AKTIF".equals(sewaTerbaru.getStatus())) {
            info("Pengajuan berhenti sewa hanya tersedia saat status sewa AKTIF.");
            return;
        }
        String def = LocalDate.now().plusDays(7).toString();
        String input = JOptionPane.showInputDialog(this, "Tanggal rencana keluar (YYYY-MM-DD):", def);
        if (input == null) return;
        if (Validator.isKosong(input) || !Validator.isTanggalValid(input)) {
            error("Format tanggal tidak valid. Gunakan YYYY-MM-DD (contoh: " + def + ").");
            return;
        }
        LocalDate tglKeluar = LocalDate.parse(input.trim());
        if (tglKeluar.isBefore(LocalDate.now())) {
            error("Tanggal rencana keluar tidak boleh sebelum hari ini.");
            return;
        }
        int konfirmasi = JOptionPane.showConfirmDialog(this,
                "Ajukan berhenti sewa untuk tanggal keluar " + tglKeluar + "?",
                "Konfirmasi Check-out", JOptionPane.YES_NO_OPTION);
        if (konfirmasi != JOptionPane.YES_OPTION) return;

        int sewaId = sewaTerbaru.getId();
        btnBerhentiSewa.setEnabled(false);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                sewaDAO.ajukanBerhenti(sewaId, tglKeluar);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    info("Pengajuan berhenti sewa berhasil. Status sekarang: PROSES_CHECKOUT.");
                    muatStatus();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    error("Gagal mengajukan berhenti sewa: " + ambilPesan(ex));
                    muatStatus();
                }
            }
        }.execute();
    }

    private String formatSisaWaktu(LocalDateTime batas) {
        if (batas == null) return "-";
        Duration d = Duration.between(LocalDateTime.now(), batas);
        if (d.isZero() || d.isNegative()) return "Sudah habis (klik Muat Ulang)";
        return d.toHours() + " jam " + d.toMinutesPart() + " menit";
    }

    private String isiAtauStrip(String s) {
        return (s == null || s.isBlank()) ? "-" : s;
    }

    private String ambilPesan(ExecutionException ex) {
        Throwable c = ex.getCause();
        return c != null && c.getMessage() != null ? c.getMessage() : ex.getMessage();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new DashboardPenyewa().setVisible(true));
    }
}