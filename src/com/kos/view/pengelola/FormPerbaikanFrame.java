package com.kos.view.pengelola;

import com.kos.dao.KeluhanDAO;
import com.kos.dao.KeluhanDAOImpl;
import com.kos.model.Keluhan;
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
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingWorker;

/**
 * Form penanganan keluhan oleh Pengelola (DIPROSES -> SELESAI).
 * KeluhanDAOImpl otomatis menutup rekap_keluhan menjadi SELESAI
 * ketika seluruh keluhan dalam 1 batch rekap sudah SELESAI.
 */
public class FormPerbaikanFrame extends JFrame {

    private final KeluhanDAO keluhanDAO = new KeluhanDAOImpl();
    private final Keluhan keluhan;

    private final JComboBox<String> cmbStatus = new JComboBox<>(new String[]{"DIPROSES", "SELESAI"});
    private final JTextArea txtCatatan = new JTextArea(4, 30);
    private final JButton btnLihatFoto = new JButton("Lihat Foto Lampiran");
    private final JButton btnSimpan = new JButton("Simpan Penanganan");
    private final JButton btnBatal = new JButton("Batal");

    public FormPerbaikanFrame(Keluhan keluhan) {
        super("Form Perbaikan Keluhan #" + keluhan.getId() + " - Manajemen Kos");
        this.keluhan = keluhan;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(520, 440);
        setLocationRelativeTo(null);
        bangunUI();
        btnLihatFoto.addActionListener(e -> lihatFoto());
        btnSimpan.addActionListener(e -> simpan());
        btnBatal.addActionListener(e -> dispose());
    }

    private void bangunUI() {
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        JTextArea info = new JTextArea(
                "ID Keluhan : " + keluhan.getId() + " | Sewa ID: " + keluhan.getSewaId()
                + " | Rekap ID: " + (keluhan.getRekapId() != null ? keluhan.getRekapId() : "-") + "\n"
                + "Kategori   : " + keluhan.getKategori() + "\n"
                + "Status     : " + keluhan.getStatus() + "\n"
                + "Deskripsi  : " + keluhan.getDeskripsi());
        info.setEditable(false);
        info.setLineWrap(true);
        info.setWrapStyleWord(true);
        JScrollPane scInfo = new JScrollPane(info);
        scInfo.setBorder(BorderFactory.createTitledBorder("Detail Keluhan"));

        JPanel pForm = new JPanel(new GridBagLayout());
        pForm.setBorder(BorderFactory.createTitledBorder("Update Penanganan"));
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(5, 6, 5, 6);
        gc.fill = GridBagConstraints.HORIZONTAL;
        txtCatatan.setLineWrap(true);
        txtCatatan.setWrapStyleWord(true);
        txtCatatan.setText(keluhan.getCatatanPerbaikan() != null ? keluhan.getCatatanPerbaikan() : "");

        gc.gridx = 0; gc.gridy = 0; gc.weightx = 0.3; pForm.add(new JLabel("Status Baru *"), gc);
        gc.gridx = 1; gc.weightx = 0.7; pForm.add(cmbStatus, gc);
        gc.gridx = 0; gc.gridy = 1; gc.weightx = 0.3; pForm.add(new JLabel("Catatan Perbaikan"), gc);
        gc.gridx = 1; gc.weightx = 0.7; pForm.add(new JScrollPane(txtCatatan), gc);
        gc.gridx = 1; gc.gridy = 2; pForm.add(btnLihatFoto, gc);

        boolean adaFoto = keluhan.getFoto() != null && !keluhan.getFoto().isBlank();
        btnLihatFoto.setEnabled(adaFoto);

        // Kunci tombol simpan jika keluhan sudah SELESAI atau belum siap ditangani
        boolean bisaUbah = "MENUNGGU_REKAP".equals(keluhan.getStatus()) || "DIPROSES".equals(keluhan.getStatus());
        btnSimpan.setEnabled(bisaUbah);
        cmbStatus.setEnabled(bisaUbah);
        txtCatatan.setEditable(bisaUbah);

        JPanel pBtn = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pBtn.add(btnSimpan);
        pBtn.add(btnBatal);

        root.add(scInfo, BorderLayout.NORTH);
        root.add(pForm, BorderLayout.CENTER);
        root.add(pBtn, BorderLayout.SOUTH);
        setContentPane(root);
    }

    private void lihatFoto() {
        File file = FileUploadUtil.ambil(keluhan.getFoto());
        if (!file.exists()) {
            JOptionPane.showMessageDialog(this, "File foto tidak ditemukan di uploads/: " + keluhan.getFoto(),
                    "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        ImageIcon icon = new ImageIcon(file.getAbsolutePath());
        int w = icon.getIconWidth(), h = icon.getIconHeight();
        if (w <= 0 || h <= 0) {
            JOptionPane.showMessageDialog(this, "File foto tidak dapat dibaca.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        double s = Math.min(1.0, Math.min(480.0 / w, 480.0 / h));
        Image img = icon.getImage().getScaledInstance((int) (w * s), (int) (h * s), Image.SCALE_SMOOTH);
        JOptionPane.showMessageDialog(this, new JLabel(new ImageIcon(img)),
                "Foto: " + keluhan.getFoto(), JOptionPane.PLAIN_MESSAGE);
    }

    private void simpan() {
        if (!Session.isLogin()) {
            JOptionPane.showMessageDialog(this,
                    "Login sebagai PENGELOLA lewat LoginFrame terlebih dahulu.",
                    "Belum Login", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String statusBaru = (String) cmbStatus.getSelectedItem();
        String catatan = txtCatatan.getText().trim();
        if ("SELESAI".equals(statusBaru) && Validator.isKosong(catatan)) {
            JOptionPane.showMessageDialog(this,
                    "Catatan perbaikan wajib diisi saat menandai keluhan SELESAI.",
                    "Validasi", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int pengelolaId = Session.getUserId();
        btnSimpan.setEnabled(false);

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                keluhanDAO.tanganiPengelola(keluhan.getId(), statusBaru, catatan, pengelolaId);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    String pesan = "SELESAI".equals(statusBaru)
                            ? "Keluhan ditandai SELESAI.\n(Jika seluruh keluhan dalam rekap ini sudah SELESAI, status rekap ikut ditutup menjadi SELESAI.)"
                            : "Status keluhan diperbarui menjadi DIPROSES.";
                    JOptionPane.showMessageDialog(FormPerbaikanFrame.this, pesan);
                    dispose();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    btnSimpan.setEnabled(true);
                    Throwable c = ex.getCause();
                    JOptionPane.showMessageDialog(FormPerbaikanFrame.this,
                            "Gagal menyimpan penanganan: " + (c != null ? c.getMessage() : ex.getMessage()),
                            "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }
}