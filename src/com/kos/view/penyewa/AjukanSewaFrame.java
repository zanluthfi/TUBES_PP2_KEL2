package com.kos.view.penyewa;

import com.kos.dao.KamarDAO;
import com.kos.dao.KamarDAOImpl;
import com.kos.dao.PenyewaDAO;
import com.kos.dao.PenyewaDAOImpl;
import com.kos.dao.SewaDAO;
import com.kos.dao.SewaDAOImpl;
import com.kos.db.StatusSync;
import com.kos.model.Kamar;
import com.kos.model.Penyewa;
import com.kos.model.Sewa;
import com.kos.util.Session;
import com.kos.util.Validator;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.SQLIntegrityConstraintViolationException;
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
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

/**
 * Form pengajuan sewa kamar (Fase 1) tanpa upload KTP.
 * Menangani revisi pengajuan DITOLAK lewat UPDATE profil lama (anti crash UNIQUE).
 */
public class AjukanSewaFrame extends JFrame {

    private static final String[] STATUS_PRIORITAS = {"AKTIF", "PROSES_CHECKOUT", "DIPESAN", "MENGAJUKAN"};
    private static final String[] STATUS_RIWAYAT = {"DITOLAK", "SELESAI", "BATAL"};
    private static final DateTimeFormatter FMT_WAKTU = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm");

    private final KamarDAO kamarDAO = new KamarDAOImpl();
    private final PenyewaDAO penyewaDAO = new PenyewaDAOImpl();
    private final SewaDAO sewaDAO = new SewaDAOImpl();
    private final NumberFormat formatRupiah = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("id-ID"));

    private final Integer kamarIdAwal;
    private Sewa sewaTerbaru;

    private final JTextArea txtInfoStatus = new JTextArea(3, 40);
    private final JComboBox<KamarItem> cmbKamar = new JComboBox<>();
    private final JTextField txtNama = new JTextField(24);
    private final JTextField txtNoHp = new JTextField(24);
    private final JTextField txtEmail = new JTextField(24);
    private final JTextArea txtAlamat = new JTextArea(3, 24);
    private final JTextField txtDarurat = new JTextField(24);
    private final JTextField txtPekerjaan = new JTextField(24);
    private final JTextField txtTglMasuk = new JTextField(LocalDate.now().plusDays(1).toString(), 24);
    private final JTextField txtDurasi = new JTextField("1", 24);
    private final JButton btnKirim = new JButton("Kirim Pengajuan Sewa");
    private final JButton btnMuatUlang = new JButton("Muat Ulang");
    private final JButton btnTutup = new JButton("Tutup");

    private record KamarItem(int id, String label) {
        @Override public String toString() { return label; }
    }
    private record DataAwal(List<Kamar> kamarKosong, Penyewa profil, Sewa sewa) {}

    public AjukanSewaFrame() { this(null); }

    public AjukanSewaFrame(Integer kamarIdAwal) {
        super("Ajukan Sewa & Status Pengajuan - Manajemen Kos");
        this.kamarIdAwal = kamarIdAwal;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(610, 600);
        setLocationRelativeTo(null);
        bangunUI();
        btnKirim.addActionListener(e -> kirimPengajuan());
        btnMuatUlang.addActionListener(e -> muatDataAwal());
        btnTutup.addActionListener(e -> dispose());
        muatDataAwal();
    }

    private void bangunUI() {
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        JPanel pStatus = new JPanel(new BorderLayout());
        pStatus.setBorder(BorderFactory.createTitledBorder("Status Pengajuan"));
        txtInfoStatus.setEditable(false);
        txtInfoStatus.setLineWrap(true);
        txtInfoStatus.setWrapStyleWord(true);
        pStatus.add(new JScrollPane(txtInfoStatus), BorderLayout.CENTER);

        JPanel pForm = new JPanel(new GridBagLayout());
        pForm.setBorder(BorderFactory.createTitledBorder("Data Diri & Pilihan Sewa"));
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(5, 6, 5, 6);
        gc.fill = GridBagConstraints.HORIZONTAL;
        txtAlamat.setLineWrap(true);
        txtAlamat.setWrapStyleWord(true);

        int r = 0;
        baris(pForm, gc, r++, "Pilih Kamar Kosong *", cmbKamar);
        baris(pForm, gc, r++, "Nama Lengkap *", txtNama);
        baris(pForm, gc, r++, "No. HP (08/+628) *", txtNoHp);
        baris(pForm, gc, r++, "Email *", txtEmail);
        baris(pForm, gc, r++, "Alamat Asal *", new JScrollPane(txtAlamat));
        baris(pForm, gc, r++, "Kontak Darurat *", txtDarurat);
        baris(pForm, gc, r++, "Pekerjaan (opsional)", txtPekerjaan);
        baris(pForm, gc, r++, "Tanggal Masuk (YYYY-MM-DD) *", txtTglMasuk);
        baris(pForm, gc, r, "Durasi Sewa (bulan) *", txtDurasi);

        JPanel pBtn = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pBtn.add(btnMuatUlang);
        pBtn.add(btnKirim);
        pBtn.add(btnTutup);

        root.add(pStatus, BorderLayout.NORTH);
        root.add(new JScrollPane(pForm), BorderLayout.CENTER);
        root.add(pBtn, BorderLayout.SOUTH);
        setContentPane(root);
    }

    private void baris(JPanel p, GridBagConstraints gc, int r, String label, JComponent comp) {
        gc.gridx = 0; gc.gridy = r; gc.weightx = 0.35; p.add(new JLabel(label), gc);
        gc.gridx = 1; gc.weightx = 0.65; p.add(comp, gc);
    }

    private void muatDataAwal() {
        btnKirim.setEnabled(false);
        btnMuatUlang.setEnabled(false);
        txtInfoStatus.setText("Memuat data...");
        boolean login = Session.isLogin();
        int userId = Session.getUserId();

        new SwingWorker<DataAwal, Void>() {
            @Override
            protected DataAwal doInBackground() throws Exception {
                StatusSync.syncStatusOtomatis();
                List<Kamar> kamar = kamarDAO.cariKosong("", null);
                if (!login) return new DataAwal(kamar, null, null);
                Penyewa profil = penyewaDAO.cariByUserId(userId);
                return new DataAwal(kamar, profil, profil != null ? cariSewaTerbaru(profil.getPenyewaId()) : null);
            }

            @Override
            protected void done() {
                btnMuatUlang.setEnabled(true);
                try {
                    DataAwal d = get();
                    sewaTerbaru = d.sewa();
                    isiDropdownKamar(d.kamarKosong());
                    if (d.profil() != null) {
                        txtNama.setText(aman(d.profil().getNama()));
                        txtNoHp.setText(aman(d.profil().getNoHp()));
                        txtEmail.setText(aman(d.profil().getEmail()));
                        txtAlamat.setText(aman(d.profil().getAlamatAsal()));
                        txtDarurat.setText(aman(d.profil().getKontakDarurat()));
                        txtPekerjaan.setText(aman(d.profil().getPekerjaan()));
                    }
                    perbaruiStatus();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    txtInfoStatus.setText("Gagal memuat data.");
                    tampilError("Gagal memuat data: " + ambilPesan(ex));
                }
            }
        }.execute();
    }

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

    private void isiDropdownKamar(List<Kamar> daftar) {
        cmbKamar.removeAllItems();
        int idx = -1;
        for (int i = 0; i < daftar.size(); i++) {
            Kamar k = daftar.get(i);
            cmbKamar.addItem(new KamarItem(k.getId(), k.getNomor() + " | "
                    + formatRupiah.format(k.getHargaPerBulan()) + "/bln | Dep " + formatRupiah.format(k.getDeposit())));
            if (kamarIdAwal != null && k.getId() == kamarIdAwal) idx = i;
        }
        if (idx >= 0) cmbKamar.setSelectedIndex(idx);
    }

    private void perbaruiStatus() {
        if (!Session.isLogin()) {
            txtInfoStatus.setText("Mode Demo (belum login). Login sebagai PENYEWA untuk mengajukan sewa.");
            setEditable(false);
            btnKirim.setEnabled(false);
            return;
        }
        boolean terkunci = false;
        if (sewaTerbaru == null) {
            txtInfoStatus.setText(cmbKamar.getItemCount() == 0
                    ? "Belum ada kamar berstatus KOSONG."
                    : "Lengkapi data diri dan pilih kamar untuk mengajukan sewa.");
            btnKirim.setText("Kirim Pengajuan Sewa");
        } else {
            switch (sewaTerbaru.getStatus()) {
                case "MENGAJUKAN" -> { terkunci = true; txtInfoStatus.setText("Pengajuan sedang MENUNGGU verifikasi Admin."); }
                case "DIPESAN" -> {
                    terkunci = true;
                    String batas = sewaTerbaru.getBookingExpiredAt() != null ? sewaTerbaru.getBookingExpiredAt().format(FMT_WAKTU) : "-";
                    txtInfoStatus.setText("Status DIPESAN. Batas bayar awal: " + batas + " (Sisa: " + sisaWaktu(sewaTerbaru.getBookingExpiredAt()) + ").");
                }
                case "AKTIF" -> { terkunci = true; txtInfoStatus.setText("Anda memiliki sewa berstatus AKTIF."); }
                case "PROSES_CHECKOUT" -> { terkunci = true; txtInfoStatus.setText("Sewa sedang dalam PROSES_CHECKOUT."); }
                case "DITOLAK" -> {
                    String alasan = aman(sewaTerbaru.getAlasanTolak());
                    txtInfoStatus.setText("Pengajuan sebelumnya DITOLAK (Alasan: " + (alasan.isEmpty() ? "-" : alasan)
                            + ").\nPerbaiki data lalu kirim ulang (profil lama akan diperbarui).");
                    btnKirim.setText("Kirim Ulang Pengajuan");
                }
                case "BATAL" -> {
                    txtInfoStatus.setText("Booking sebelumnya BATAL otomatis. Silakan ajukan ulang.");
                    btnKirim.setText("Ajukan Sewa Lagi");
                }
                case "SELESAI" -> {
                    txtInfoStatus.setText("Sewa sebelumnya SELESAI. Anda dapat mengajukan sewa baru.");
                    btnKirim.setText("Ajukan Sewa Baru");
                }
                default -> txtInfoStatus.setText("Status: " + sewaTerbaru.getStatus());
            }
        }
        setEditable(!terkunci);
        btnKirim.setEnabled(!terkunci && cmbKamar.getItemCount() > 0);
    }

    private void setEditable(boolean ok) {
        cmbKamar.setEnabled(ok);
        txtNama.setEditable(ok); txtNoHp.setEditable(ok); txtEmail.setEditable(ok);
        txtAlamat.setEditable(ok); txtDarurat.setEditable(ok); txtPekerjaan.setEditable(ok);
        txtTglMasuk.setEditable(ok); txtDurasi.setEditable(ok);
    }

    private void kirimPengajuan() {
        KamarItem kamar = (KamarItem) cmbKamar.getSelectedItem();
        if (kamar == null) { tampilError("Pilih kamar kosong terlebih dahulu."); return; }

        String nama = txtNama.getText().trim(), hp = txtNoHp.getText().trim(), email = txtEmail.getText().trim();
        String alamat = txtAlamat.getText().trim(), darurat = txtDarurat.getText().trim();
        // Kolom pekerjaan di schema.sql NOT NULL, default "-" bila dikosongkan
        String pekerjaan = txtPekerjaan.getText().trim().isEmpty() ? "-" : txtPekerjaan.getText().trim();
        String tglStr = txtTglMasuk.getText().trim(), durStr = txtDurasi.getText().trim();

        if (Validator.isKosong(nama) || Validator.isKosong(hp) || Validator.isKosong(email)
                || Validator.isKosong(alamat) || Validator.isKosong(darurat)
                || Validator.isKosong(tglStr) || Validator.isKosong(durStr)) {
            tampilError("Semua field bertanda * wajib diisi."); return;
        }
        if (nama.length() > 100 || email.length() > 100 || pekerjaan.length() > 100
                || hp.length() > 20 || darurat.length() > 50) {
            tampilError("Salah satu input melebihi batas panjang karakter database."); return;
        }
        if (!Validator.isHpValid(hp)) { tampilError("No. HP harus diawali 08 atau +628 (10-14 digit)."); return; }
        if (!Validator.isEmailValid(email)) { tampilError("Format email tidak valid."); return; }
        if (!Validator.isTanggalValid(tglStr)) { tampilError("Tanggal masuk harus format YYYY-MM-DD."); return; }

        int durasi;
        try {
            durasi = Integer.parseInt(durStr);
            if (durasi <= 0) { tampilError("Durasi sewa harus > 0 bulan."); return; }
        } catch (NumberFormatException ex) {
            tampilError("Durasi sewa harus berupa angka bulat positif."); return;
        }

        LocalDate tglMasuk = LocalDate.parse(tglStr);
        int userId = Session.getUserId();
        String username = Session.getUsername();
        btnKirim.setEnabled(false);

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                // Jika user sudah punya baris penyewa (mis. revisi DITOLAK), lakukan UPDATE bukan INSERT
                Penyewa existing = penyewaDAO.cariByUserId(userId);
                Penyewa target;
                if (existing == null) {
                    target = new Penyewa(userId, username, "");
                    isiProfil(target, nama, hp, email, alamat, darurat, pekerjaan);
                    penyewaDAO.insert(target);
                    target = penyewaDAO.cariByUserId(userId);
                    if (target == null) throw new IllegalStateException("Gagal membaca profil tersimpan.");
                } else {
                    target = existing;
                    isiProfil(target, nama, hp, email, alamat, darurat, pekerjaan);
                    penyewaDAO.update(target);
                }
                Sewa sewa = new Sewa();
                sewa.setPenyewaId(target.getPenyewaId());
                sewa.setKamarId(kamar.id());
                sewa.setTglMasuk(tglMasuk);
                sewa.setDurasiBulan(durasi);
                sewa.setStatus("MENGAJUKAN");
                sewaDAO.ajukanSewa(sewa);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    JOptionPane.showMessageDialog(AjukanSewaFrame.this, "Pengajuan sewa berhasil dikirim!");
                    muatDataAwal();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    btnKirim.setEnabled(true);
                    String msg = ambilPesan(ex);
                    if (ex.getCause() instanceof SQLIntegrityConstraintViolationException
                            || (msg != null && msg.toLowerCase().contains("duplicate"))) {
                        tampilError("No. HP atau email sudah dipakai akun lain.");
                    } else {
                        tampilError("Gagal mengirim pengajuan: " + msg);
                    }
                }
            }
        }.execute();
    }

    private void isiProfil(Penyewa p, String nama, String hp, String email, String alamat, String darurat, String pekerjaan) {
        p.setNama(nama); p.setNoHp(hp); p.setEmail(email);
        p.setAlamatAsal(alamat); p.setKontakDarurat(darurat); p.setPekerjaan(pekerjaan);
    }

    private String sisaWaktu(LocalDateTime batas) {
        if (batas == null) return "-";
        Duration d = Duration.between(LocalDateTime.now(), batas);
        return (d.isZero() || d.isNegative()) ? "Sudah habis" : d.toHours() + " jam " + d.toMinutesPart() + " menit";
    }

    private String aman(String s) { return s == null ? "" : s; }
    private void tampilError(String s) { JOptionPane.showMessageDialog(this, s, "Error / Validasi", JOptionPane.ERROR_MESSAGE); }
    private String ambilPesan(ExecutionException ex) {
        Throwable c = ex.getCause();
        return c != null && c.getMessage() != null ? c.getMessage() : ex.getMessage();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new AjukanSewaFrame().setVisible(true));
    }
}