package com.kos.view.auth;

import com.kos.dao.UserDAO;
import com.kos.dao.UserDAOImpl;
import com.kos.util.Validator;
import java.awt.Component;
import java.awt.GridLayout;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingWorker;

/** Registrasi akun PENYEWA. Data diri diisi saat mengajukan sewa. */
public class RegisterFrame extends JFrame {
    private final UserDAO userDAO = new UserDAOImpl();
    private final JTextField txtUsername = new JTextField(18);
    private final JPasswordField txtPassword = new JPasswordField(18);
    private final JPasswordField txtUlangi = new JPasswordField(18);
    private final JButton btnDaftar = new JButton("Daftar");

    public RegisterFrame(Component induk) {
        super("Daftar Akun Penyewa");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel p = new JPanel(new GridLayout(0, 2, 8, 8));
        p.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        p.add(new JLabel("Username"));
        p.add(txtUsername);
        p.add(new JLabel("Password (min. 6)"));
        p.add(txtPassword);
        p.add(new JLabel("Ulangi password"));
        p.add(txtUlangi);
        p.add(new JLabel());
        p.add(btnDaftar);
        add(p);

        btnDaftar.addActionListener(e -> daftar());
        getRootPane().setDefaultButton(btnDaftar);
        pack();
        setLocationRelativeTo(induk);
    }

    private void daftar() {
        String username = txtUsername.getText().trim();
        String password = new String(txtPassword.getPassword());
        String ulangi = new String(txtUlangi.getPassword());

        if (!Validator.isUsernameValid(username)) {
            error("Username 4-50 karakter: huruf, angka, atau garis bawah.");
            return;
        }
        if (!Validator.isPasswordValid(password)) {
            error("Password minimal 6 karakter.");
            return;
        }
        if (!password.equals(ulangi)) {
            error("Ulangi password tidak sama.");
            return;
        }
        btnDaftar.setEnabled(false);
        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() throws Exception {
                if (userDAO.cekUsernameAda(username)) return false;
                userDAO.registerPenyewa(username, password);
                return true;
            }

            @Override
            protected void done() {
                btnDaftar.setEnabled(true);
                try {
                    if (!get()) {
                        error("Username sudah dipakai.");
                        return;
                    }
                    JOptionPane.showMessageDialog(RegisterFrame.this, "Akun dibuat. Silakan login.");
                    dispose();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    error("Gagal mendaftar: " + e.getCause().getMessage());
                }
            }
        }.execute();
    }

    private void error(String pesan) {
        JOptionPane.showMessageDialog(this, pesan, "Error", JOptionPane.ERROR_MESSAGE);
    }
}
