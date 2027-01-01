package com.kos.view.admin;

import com.kos.view.BaseDashboardFrame;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

public class DashboardAdmin extends BaseDashboardFrame {

    public DashboardAdmin() {
        super("Dashboard Admin");
        JPanel pMenu = new JPanel(new GridLayout(3, 2, 12, 12));
        pMenu.setBorder(BorderFactory.createEmptyBorder(12, 16, 16, 16));

        JButton btnKamar = new JButton("Kelola Kamar");
        JButton btnSewa = new JButton("Operasional Sewa & CO");
        JButton btnLaporan = new JButton("Laporan Tagihan (F6)");
        JButton btnPenyewa = new JButton("Data Penyewa (F5)");
        JButton btnBayar = new JButton("Verifikasi Pembayaran");
        JButton btnKeluhan = new JButton("Verifikasi & Rekap Keluhan");

        btnKamar.addActionListener(e -> new KelolaKamarFrame().setVisible(true));
        btnSewa.addActionListener(e -> new VerifikasiSewaFrame().setVisible(true));
        btnLaporan.addActionListener(e -> new LaporanFrame().setVisible(true));
        btnPenyewa.addActionListener(e -> new DataPenyewaFrame().setVisible(true));
        btnBayar.addActionListener(e -> new VerifikasiBayarFrame().setVisible(true));
        btnKeluhan.addActionListener(e -> new RekapKeluhanAdminFrame().setVisible(true));

        pMenu.add(btnKamar);
        pMenu.add(btnSewa);
        pMenu.add(btnLaporan);
        pMenu.add(btnPenyewa);
        pMenu.add(btnBayar);
        pMenu.add(btnKeluhan);
        setKonten(pMenu);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new DashboardAdmin().setVisible(true));
    }
}