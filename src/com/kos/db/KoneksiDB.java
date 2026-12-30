package com.kos.db;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/** Koneksi JDBC ke Supabase (PostgreSQL) via Session pooler. Kredensial dibaca dari db.properties. */
public class KoneksiDB {
    private static final Properties PROPS = new Properties();

    static {
        try (InputStream in = KoneksiDB.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (in == null) {
                throw new RuntimeException("db.properties tidak ditemukan! Salin dari db.properties.example.");
            }
            PROPS.load(in);
        } catch (IOException e) {
            throw new RuntimeException("Gagal membaca db.properties", e);
        }
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(
                PROPS.getProperty("db.url"),
                PROPS.getProperty("db.user"),
                PROPS.getProperty("db.password", ""));
    }

    /** Test koneksi: jalankan main() ini. */
    public static void main(String[] args) {
        try (Connection c = getConnection()) {
            System.out.println("Koneksi sukses: " + c.getCatalog() + " (PostgreSQL " + c.getMetaData().getDatabaseProductVersion() + ")");
        } catch (SQLException e) {
            System.err.println("Koneksi GAGAL: " + e.getMessage());
        }
    }
}
