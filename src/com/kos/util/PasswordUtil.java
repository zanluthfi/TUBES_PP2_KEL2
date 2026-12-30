package com.kos.util;

import org.mindrot.jbcrypt.BCrypt;

public class PasswordUtil {
    public static String hash(String plain) {
        return BCrypt.hashpw(plain, BCrypt.gensalt(10));
    }

    public static boolean verify(String plain, String hashed) {
        if (plain == null || hashed == null || hashed.isBlank()) return false;
        try {
            return BCrypt.checkpw(plain, hashed);
        } catch (IllegalArgumentException e) {
            return false; // hash tidak valid
        }
    }

    /** Cetak hash dummy untuk seed.sql */
    public static void main(String[] args) {
        for (String p : new String[]{"admin123", "pengelola123", "budi123", "siti123"}) {
            System.out.println(p + " => " + hash(p));
        }
    }
}
