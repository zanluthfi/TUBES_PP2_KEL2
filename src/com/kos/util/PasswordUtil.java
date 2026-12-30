package com.kos.util;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class PasswordUtil {

    private static final int ITER = 120_000;

    private static byte[] pbkdf2(char[] pw, byte[] salt, int iter) {
        try {
            PBEKeySpec spec = new PBEKeySpec(pw, salt, iter, 256);
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    public static String hash(String plain) {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        Base64.Encoder b64 = Base64.getEncoder();
        return ITER + ":" + b64.encodeToString(salt) + ":" + b64.encodeToString(pbkdf2(plain.toCharArray(), salt, ITER));
    }

    public static boolean verify(String plain, String stored) {
        if (plain == null || stored == null) {
            return false;
        }
        String[] p = stored.split(":");
        if (p.length != 3) {
            return false;
        }
        Base64.Decoder d = Base64.getDecoder();
        byte[] hasil = pbkdf2(plain.toCharArray(), d.decode(p[1]), Integer.parseInt(p[0]));
        return MessageDigest.isEqual(hasil, d.decode(p[2]));
    }

    public static void main(String[] args) {
        for (String pw : new String[]{"admin123", "pengelola123", "budi123", "siti123"}) {
            String h = hash(pw);
            System.out.println(pw + " => " + h + "  cocok=" + verify(pw, h) + " salah=" + verify("x", h) + " len=" + h.length());
        }
    }
}
