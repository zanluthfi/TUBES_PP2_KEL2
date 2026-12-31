package com.kos.view.auth;

import com.kos.dao.UserDAO;
import com.kos.dao.UserDAOImpl;
import com.kos.db.StatusSync;
import com.kos.model.User;
import com.kos.util.Session;
import com.kos.util.Validator;
import com.kos.view.admin.DashboardAdmin;
import com.kos.view.pengelola.DashboardPengelola;
import com.kos.view.penyewa.DashboardPenyewa;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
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

public class LoginFrame extends JFrame {
    private final UserDAO userDAO = new UserDAOImpl();
    private final JTextField txtUsername = new JTextField(18);
    private final JPasswordField txtPassword = new JPasswordField(18);
    private final JButton btnLogin = new JButton("Login");
    private final JButton btnDaftar = new JButton("Daftar Akun");

    public LoginFrame() {
        super("Login - Manajemen Kos");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JPanel p = new JPanel(new GridLayout(0, 2, 8, 8));
        p.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        p.add(new JLabel("Username"));
        p.add(txtUsername);
        p.add(new JLabel("Password"));
        p.add(txtPassword);
        p.add(btnDaftar);
        p.add(btnLogin);
        add(p);

        btnLogin.addActionListener(e -> login());
        btnDaftar.addActionListener(e -> new RegisterFrame(this).setVisible(true));
        getRootPane().setDefaultButton(btnLogin);
        pack();
        setLocationRelativeTo(null);
    }

    private void login() {
        String username = txtUsername.getText().trim();
        String password = new String(txtPassword.getPassword());
        if (Validator.isKosong(username) || Validator.isKosong(password)) {
            error("Username dan password wajib diisi.");
            return;
        }
        btnLogin.setEnabled(false);
        new SwingWorker<User, Void>() {
            @Override
            protected User doInBackground() throws Exception {
                User user = userDAO.login(username, password);
                if (user != null) StatusSync.syncStatusOtomatis();
                return user;
            }

            @Override
            protected void done() {
                btnLogin.setEnabled(true);
                try {
                    User user = get();
                    if (user == null) {
                        error("Username atau password salah.");
                        return;
                    }
                    Session.login(user);
                    bukaDashboard(user);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    error("Gagal login: " + e.getCause().getMessage());
                }
            }
        }.execute();
    }

    private void bukaDashboard(User user) {
        JFrame dashboard = switch (user.getRole()) {
            case "ADMIN" -> new DashboardAdmin();
            case "PENGELOLA" -> new DashboardPengelola();
            default -> new DashboardPenyewa();
        };
        // Saat dashboard ditutup karena logout, tampilkan lagi halaman login
        dashboard.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                if (!Session.isLogin()) new LoginFrame().setVisible(true);
            }
        });
        dashboard.setVisible(true);
        dispose();
    }

    private void error(String pesan) {
        JOptionPane.showMessageDialog(this, pesan, "Error", JOptionPane.ERROR_MESSAGE);
    }
}
