package com.kos;

import java.sql.Connection;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

import com.kos.db.KoneksiDB;

public class App {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try (Connection c = KoneksiDB.getConnection()) {
                // TODO: ganti dengan new LoginFrame().setVisible(true) setelah view/auth dibuat
                JOptionPane.showMessageDialog(null, "Koneksi sukses ke " + c.getCatalog());
            } catch (Exception e) {
                JOptionPane.showMessageDialog(null, "Gagal konek DB: " + e.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
