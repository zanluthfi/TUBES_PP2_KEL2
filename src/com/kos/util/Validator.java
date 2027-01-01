package com.kos.util;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.regex.Pattern;

public class Validator {

    private static final Pattern HP = Pattern.compile("^(08|\\+628)\\d{8,12}$");
    private static final Pattern EMAIL = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern USER = Pattern.compile("^[A-Za-z0-9_]{4,50}$");

    public static boolean isKosong(String s) {
        return s == null || s.trim().isEmpty();
    }

    public static boolean isHpValid(String s) {
        return s != null && HP.matcher(s.trim()).matches();
    }

    public static boolean isEmailValid(String s) {
        return s != null && EMAIL.matcher(s.trim()).matches();
    }

    public static boolean isUsernameValid(String s) {
        return s != null && USER.matcher(s.trim()).matches();
    }

    public static boolean isPasswordValid(String s) {
        return s != null && s.length() >= 6;
    }

    public static boolean isAngkaPositif(String s) {
        if (s == null) return false;
        try {
            return new java.math.BigDecimal(s.trim()).compareTo(java.math.BigDecimal.ZERO) > 0;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    public static boolean isAngkaNonNegatif(String s) {
        if (s == null) return false;
        try {
            return new java.math.BigDecimal(s.trim()).compareTo(java.math.BigDecimal.ZERO) >= 0;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    public static boolean isTanggalValid(String s) {
        try {
            LocalDate.parse(s.trim());
            return true;
        } catch (DateTimeParseException | NullPointerException e) {
            return false;
        }
    }

    public static boolean isFileGambar(String namaFile) {
        if (namaFile == null) {
            return false;
        }
        String f = namaFile.toLowerCase();
        return f.endsWith(".jpg") || f.endsWith(".jpeg") || f.endsWith(".png");
    }
}
