package com.kos.view.admin;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import com.kos.util.Session;

public class DashboardAdmin extends JFrame {

    public DashboardAdmin() {
        setTitle("Dashboard Admin — Manajemen Kos");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(560, 380);
        setLocationRelativeTo(null);
        initUI();
    }

    private void initUI() {
        setLayout(new BorderLayout(10, 10));

        // Header info user aktif (Session)
        JPanel pHeader = new JPanel(new BorderLayout());
        pHeader.setBorder(BorderFactory.createEmptyBorder(12, 16, 4, 16));
        String user = Session.isLogin() ? Session.getUsername() + " (" + Session.getRole() + ")" : "ADMIN (Mode Demo)";
        JLabel lblJudul = new JLabel("Dashboard Admin");
        lblJudul.setFont(lblJudul.getFont().deriveFont(Font.BOLD, 18f));
        JLabel lblUser = new JLabel("Login sebagai: " + user);
        pHeader.add(lblJudul, BorderLayout.WEST);
        pHeader.add(lblUser, BorderLayout.EAST);
        add(pHeader, BorderLayout.NORTH);

        // Menu utama
        JPanel pMenu = new JPanel(new GridLayout(3, 2, 12, 12));
        pMenu.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));

        JButton btnKamar = new JButton("Kelola Kamar");
        JButton btnSewa = new JButton("Operasional Sewa & CO");
        JButton btnLaporan = new JButton("Laporan Tagihan (F6)");
        JButton btnPenyewa = new JButton("Data Penyewa (Menunggu DAO)");
        JButton btnBayar = new JButton("Verifikasi Bayar (Menunggu DAO)");
        JButton btnKeluhan = new JButton("Rekap Keluhan (Menunggu DAO)");

        btnPenyewa.setEnabled(false);
        btnBayar.setEnabled(false);
        btnKeluhan.setEnabled(false);

        pMenu.add(btnKamar);
        pMenu.add(btnSewa);
        pMenu.add(btnLaporan);
        pMenu.add(btnPenyewa);
        pMenu.add(btnBayar);
        pMenu.add(btnKeluhan);
        add(pMenu, BorderLayout.CENTER);

        // Footer Logout
        JPanel pFooter = new JPanel(new FlowLayout(FlowLayout.RIGHT, 16, 8));
        JButton btnLogout = new JButton("Logout");
        pFooter.add(btnLogout);
        add(pFooter, BorderLayout.SOUTH);

        btnKamar.addActionListener(e -> new KelolaKamarFrame().setVisible(true));
        btnSewa.addActionListener(e -> new VerifikasiSewaFrame().setVisible(true));
        btnLaporan.addActionListener(e -> new LaporanFrame().setVisible(true));
        btnLogout.addActionListener(e -> {
            Session.logout();
            JOptionPane.showMessageDialog(this, "Anda telah logout.");
            dispose();
            // TODO: buka new LoginFrame().setVisible(true) setelah Fauzan selesai
        });
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new DashboardAdmin().setVisible(true));
    }
}
