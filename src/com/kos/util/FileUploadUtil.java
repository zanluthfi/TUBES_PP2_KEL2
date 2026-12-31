package com.kos.util;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

public class FileUploadUtil {

    private static final Path UPLOAD_DIR = Paths.get("uploads");
    private static final long MAX_BYTES = 2L * 1024 * 1024; // 2 MB

    /**
     * Salin file ke uploads/ dan kembalikan nama file unik (simpan nama ini
     * saja di DB).
     *
     * @param prefix mis. "ktp", "bukti", "keluhan"
     */
    public static String simpan(File sumber, String prefix) throws IOException {
        if (sumber == null || !sumber.isFile()) {
            throw new IOException("File tidak ditemukan.");
        }
        if (!Validator.isFileGambar(sumber.getName())) {
            throw new IOException("Hanya file JPG/PNG yang diizinkan.");
        }
        if (sumber.length() > MAX_BYTES) {
            throw new IOException("Ukuran file maksimal 2 MB.");
        }

        String ext = sumber.getName().substring(sumber.getName().lastIndexOf('.')).toLowerCase();
        String namaBaru = prefix + "_" + UUID.randomUUID().toString().substring(0, 8) + ext;

        Files.createDirectories(UPLOAD_DIR);
        Files.copy(sumber.toPath(), UPLOAD_DIR.resolve(namaBaru), StandardCopyOption.REPLACE_EXISTING);
        return namaBaru;
    }

    public static File ambil(String namaFile) {
        return UPLOAD_DIR.resolve(namaFile).toFile();
    }
}
