package com.kos.view;

import com.kos.util.Session;
import java.awt.BorderLayout;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

/** Kerangka bersama dashboard: header user aktif, tombol Logout, dan helper dialog. */
public abstract class BaseDashboardFrame extends JFrame {

    protected BaseDashboardFrame(String judul) {
        super(judul + " - Manajemen Kos");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(640, 420);
        setLocationRelativeTo(null);

        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        JLabel lblJudul = new JLabel(judul);
        lblJudul.setFont(lblJudul.getFont().deriveFont(Font.BOLD, 18f));
        JButton btnLogout = new JButton("Logout");
        btnLogout.addActionListener(e -> {
            Session.logout();
            dispose();   // LoginFrame dibuka lagi oleh listener di LoginFrame
        });
        header.add(lblJudul, BorderLayout.WEST);
        header.add(new JLabel("Login sebagai: " + Session.getUsername()
                + " (" + Session.getRole() + ")", JLabel.RIGHT), BorderLayout.CENTER);
        header.add(btnLogout, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);
    }

    /** Dipanggil subclass di akhir konstruktornya. */
    protected void setKonten(JComponent konten) {
        add(konten, BorderLayout.CENTER);
    }

    protected void info(String pesan) {
        JOptionPane.showMessageDialog(this, pesan);
    }

    protected void error(String pesan) {
        JOptionPane.showMessageDialog(this, pesan, "Error", JOptionPane.ERROR_MESSAGE);
    }
}
