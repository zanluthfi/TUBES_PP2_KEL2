package com.kos.db;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Koneksi JDBC ke MySQL (Laragon). Kredensial dibaca dari config/db.properties.
 */
public class KoneksiDB {

    private static final String FILE_CONFIG = "config/db.properties";

    public static Connection getConnection() throws SQLException {
        Properties props = new Properties();
        try (InputStream in = new FileInputStream(FILE_CONFIG)) {
            props.load(in);
        } catch (IOException e) {
            throw new SQLException("Gagal membaca " + FILE_CONFIG
                    + ". Salin dari config/db.properties.example.", e);
        }
        return DriverManager.getConnection(
                props.getProperty("db.url"),
                props.getProperty("db.user"),
                props.getProperty("db.password", ""));
    }

    /**
     * Uji koneksi: jalankan main() ini.
     */
    public static void main(String[] args) {
        try (Connection c = getConnection()) {
            System.out.println("Koneksi sukses: " + c.getCatalog()
                    + " (MySQL " + c.getMetaData().getDatabaseProductVersion() + ")");
        } catch (SQLException e) {
            System.err.println("Koneksi GAGAL: " + e.getMessage());
        }
    }
}
