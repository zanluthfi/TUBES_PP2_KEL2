package com.kos.view.penyewa;

import com.kos.dao.KeluhanDAO;
import com.kos.dao.KeluhanDAOImpl;
import com.kos.dao.PenyewaDAO;
import com.kos.dao.PenyewaDAOImpl;
import com.kos.dao.SewaDAO;
import com.kos.dao.SewaDAOImpl;
import com.kos.model.Keluhan;
import com.kos.model.Penyewa;
import com.kos.model.Sewa;
import com.kos.util.FileUploadUtil;
import com.kos.util.Session;
import com.kos.util.Validator;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Image;
import java.awt.Insets;
import java.io.File;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;

/**
 * Form pengajuan keluhan Penyewa (Fase 5). Hanya aktif saat sewa.status = AKTIF.
 */
public class KeluhanFrame extends JFrame {

    private static final String[] KATEGORI = {
        "Air & Sanitasi", "Listrik", "Furnitur", "Kebersihan", "WiFi / Internet", "Lainnya"
    };
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

    private final PenyewaDAO penyewaDAO = new PenyewaDAOImpl();
    private final SewaDAO sewaDAO = new SewaDAOImpl();
    private final KeluhanDAO keluhanDAO = new KeluhanDAOImpl();

    private Sewa sewaAktif;
    private File fileFotoTerpilih;

    private final JLabel lblStatus = new JLabel("Memeriksa status sewa...");
    private final JComboBox<String> cmbKategori = new JComboBox<>(KATEGORI);
    private final JTextArea txtDeskripsi = new JTextArea(3, 30);
    private final JLabel lblFoto = new JLabel("Tidak ada foto dipilih");
    private final JButton btnPilihFoto = new JButton("Pilih Foto (Opsional)");
    private final JButton btnHapusFoto = new JButton("Hapus Foto");
    private final JButton btnKirim = new JButton("Kirim Keluhan");
    private final JButton btnLihatFoto = new JButton("Lihat Foto Riwayat");
    private final JButton btnRefresh = new JButton("Muat Ulang");
    private final JButton btnTutup = new JButton("Tutup");

    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"ID", "Kategori", "Deskripsi", "Foto", "Status", "Alasan Tolak", "Catatan Perbaikan", "Tgl Selesai"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable tblRiwayat = new JTable(model);
    private List<Keluhan> daftarKeluhan = new ArrayList<>();

    public KeluhanFrame() {
        super("Keluhan Saya - Manajemen Kos");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(880, 580);
        setLocationRelativeTo(null);
        bangunUI();
        pasangAksi();
        muatData();
    }

    private void bangunUI() {
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        JPanel pForm = new JPanel(new GridBagLayout());
        pForm.setBorder(BorderFactory.createTitledBorder("Ajukan Keluhan Baru"));
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(4, 6, 4, 6);
        gc.fill = GridBagConstraints.HORIZONTAL;
        txtDeskripsi.setLineWrap(true);
        txtDeskripsi.setWrapStyleWord(true);

        gc.gridx = 0; gc.gridy = 0; gc.gridwidth = 2; pForm.add(lblStatus, gc);
        gc.gridwidth = 1;
        gc.gridx = 0; gc.gridy = 1; gc.weightx = 0.2; pForm.add(new JLabel("Kategori *"), gc);
        gc.gridx = 1; gc.weightx = 0.8; pForm.add(cmbKategori, gc);
        gc.gridx = 0; gc.gridy = 2; gc.weightx = 0.2; pForm.add(new JLabel("Deskripsi *"), gc);
        gc.gridx = 1; gc.weightx = 0.8; pForm.add(new JScrollPane(txtDeskripsi), gc);

        JPanel pFoto = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        pFoto.add(btnPilihFoto); pFoto.add(btnHapusFoto); pFoto.add(lblFoto);
        gc.gridx = 0; gc.gridy = 3; gc.weightx = 0.2; pForm.add(new JLabel("Lampiran"), gc);
        gc.gridx = 1; gc.weightx = 0.8; pForm.add(pFoto, gc);
        gc.gridx = 1; gc.gridy = 4; pForm.add(btnKirim, gc);

        tblRiwayat.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblRiwayat.setRowHeight(24);
        JScrollPane sc = new JScrollPane(tblRiwayat);
        sc.setBorder(BorderFactory.createTitledBorder("Riwayat Keluhan Anda"));

        JPanel pBawah = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pBawah.add(btnRefresh); pBawah.add(btnLihatFoto); pBawah.add(btnTutup);

        root.add(pForm, BorderLayout.NORTH);
        root.add(sc, BorderLayout.CENTER);
        root.add(pBawah, BorderLayout.SOUTH);
        setContentPane(root);
        setFormAktif(false);
    }

    private void pasangAksi() {
        btnPilihFoto.addActionListener(e -> {
            JFileChooser fc = new JFileChooser();
            fc.setFileFilter(new FileNameExtensionFilter("Gambar (JPG, JPEG, PNG)", "jpg", "jpeg", "png"));
            if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                fileFotoTerpilih = fc.getSelectedFile();
                lblFoto.setText(fileFotoTerpilih.getName());
            }
        });
        btnHapusFoto.addActionListener(e -> { fileFotoTerpilih = null; lblFoto.setText("Tidak ada foto dipilih"); });
        btnKirim.addActionListener(e -> kirimKeluhan());
        btnLihatFoto.addActionListener(e -> lihatFotoRiwayat());
        btnRefresh.addActionListener(e -> muatData());
        btnTutup.addActionListener(e -> dispose());
    }

    private void setFormAktif(boolean aktif) {
        cmbKategori.setEnabled(aktif);
        txtDeskripsi.setEditable(aktif);
        btnPilihFoto.setEnabled(aktif);
        btnHapusFoto.setEnabled(aktif);
        btnKirim.setEnabled(aktif);
    }

    private void muatData() {
        if (!Session.isLogin()) {
            lblStatus.setText("Mode Demo: login sebagai PENYEWA untuk mengajukan keluhan.");
            setFormAktif(false);
            return;
        }
        int userId = Session.getUserId();
        new SwingWorker<List<Keluhan>, Void>() {
            private Sewa aktifTemp;

            @Override
            protected List<Keluhan> doInBackground() throws Exception {
                Penyewa profil = penyewaDAO.cariByUserId(userId);
                if (profil == null) return List.of();
                for (Sewa s : sewaDAO.ambilByStatus("AKTIF")) {
                    if (s.getPenyewaId() == profil.getPenyewaId()) { aktifTemp = s; break; }
                }
                return keluhanDAO.getByPenyewa(profil.getPenyewaId());
            }

            @Override
            protected void done() {
                try {
                    sewaAktif = aktifTemp;
                    daftarKeluhan = get();
                    model.setRowCount(0);
                    for (Keluhan k : daftarKeluhan) {
                        model.addRow(new Object[]{
                            k.getId(), k.getKategori(), k.getDeskripsi(),
                            isiAtauStrip(k.getFoto()), k.getStatus(),
                            isiAtauStrip(k.getAlasanTolak()), isiAtauStrip(k.getCatatanPerbaikan()),
                            k.getTanggalSelesai() != null ? k.getTanggalSelesai().format(FMT) : "-"
                        });
                    }
                    if (sewaAktif != null) {
                        lblStatus.setText("Sewa aktif terdeteksi. Anda dapat mengajukan keluhan baru.");
                        setFormAktif(true);
                    } else {
                        lblStatus.setText("Form nonaktif: pengajuan keluhan hanya tersedia selama status sewa AKTIF.");
                        setFormAktif(false);
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    tampilError("Gagal memuat data keluhan: " + ambilPesan(ex));
                }
            }
        }.execute();
    }

    private void kirimKeluhan() {
        if (sewaAktif == null) { tampilError("Tidak ada sewa berstatus AKTIF."); return; }
        String kategori = (String) cmbKategori.getSelectedItem();
        String deskripsi = txtDeskripsi.getText().trim();
        if (Validator.isKosong(deskripsi)) { tampilError("Deskripsi keluhan wajib diisi."); return; }

        File foto = fileFotoTerpilih;
        int sewaId = sewaAktif.getId();
        btnKirim.setEnabled(false);

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                String namaFoto = null;
                if (foto != null) namaFoto = FileUploadUtil.simpan(foto, "keluhan");
                try {
                    Keluhan k = new Keluhan();
                    k.setSewaId(sewaId);
                    k.setKategori(kategori);
                    k.setDeskripsi(deskripsi);
                    k.setFoto(namaFoto);
                    keluhanDAO.ajukan(k);
                } catch (Exception e) {
                    if (namaFoto != null) Files.deleteIfExists(FileUploadUtil.ambil(namaFoto).toPath());
                    throw e;
                }
                return null;
            }

            @Override
            protected void done() {
                btnKirim.setEnabled(true);
                try {
                    get();
                    txtDeskripsi.setText("");
                    fileFotoTerpilih = null;
                    lblFoto.setText("Tidak ada foto dipilih");
                    JOptionPane.showMessageDialog(KeluhanFrame.this, "Keluhan berhasil diajukan (status DIAJUKAN).");
                    muatData();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    tampilError("Gagal mengajukan keluhan: " + ambilPesan(ex));
                }
            }
        }.execute();
    }

    private void lihatFotoRiwayat() {
        int row = tblRiwayat.getSelectedRow();
        if (row < 0 || row >= daftarKeluhan.size()) {
            JOptionPane.showMessageDialog(this, "Pilih keluhan pada tabel riwayat."); return;
        }
        String namaFoto = daftarKeluhan.get(row).getFoto();
        if (namaFoto == null || namaFoto.isBlank()) {
            JOptionPane.showMessageDialog(this, "Keluhan ini tidak memiliki lampiran foto."); return;
        }
        File file = FileUploadUtil.ambil(namaFoto);
        if (!file.exists()) { tampilError("File foto tidak ditemukan di uploads/: " + namaFoto); return; }
        ImageIcon icon = new ImageIcon(file.getAbsolutePath());
        int w = icon.getIconWidth(), h = icon.getIconHeight();
        if (w <= 0 || h <= 0) { tampilError("Foto tidak dapat dibaca."); return; }
        double s = Math.min(1.0, Math.min(480.0 / w, 480.0 / h));
        Image img = icon.getImage().getScaledInstance((int) (w * s), (int) (h * s), Image.SCALE_SMOOTH);
        JOptionPane.showMessageDialog(this, new JLabel(new ImageIcon(img)), "Foto: " + namaFoto, JOptionPane.PLAIN_MESSAGE);
    }

    private String isiAtauStrip(String s) { return (s == null || s.isBlank()) ? "-" : s; }
    private void tampilError(String s) { JOptionPane.showMessageDialog(this, s, "Error", JOptionPane.ERROR_MESSAGE); }
    private String ambilPesan(ExecutionException ex) {
        Throwable c = ex.getCause();
        return c != null && c.getMessage() != null ? c.getMessage() : ex.getMessage();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new KeluhanFrame().setVisible(true));
    }
}