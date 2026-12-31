package com.kos;

import javax.swing.SwingUtilities;

import com.kos.view.auth.LoginFrame;

public class App {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}
