-- Jalankan seluruh file setelah schema.sql + seed.sql. Semua perubahan uji di-ROLLBACK.
USE db_manajemen_kos;

-- Harus 8 tabel
SHOW TABLES;

START TRANSACTION;
INSERT INTO users (username, password_hash, role) VALUES ('uji_dup', 'x', 'PENYEWA');
SET @u = LAST_INSERT_ID();

INSERT IGNORE INTO penyewa (user_id, nama, no_hp, email, alamat_asal, kontak_darurat, pekerjaan)
VALUES (@u, 'Uji', '081234567890', 'baru@x.id', '-', '-', '-');
SELECT IF(ROW_COUNT()=0, 'OK - ditolak', 'GAGAL') AS uji_no_hp_ganda;

INSERT IGNORE INTO penyewa (user_id, nama, no_hp, email, alamat_asal, kontak_darurat, pekerjaan)
VALUES (@u, 'Uji', '081111111111', 'budi@contoh.ac.id', '-', '-', '-');
SELECT IF(ROW_COUNT()=0, 'OK - ditolak', 'GAGAL') AS uji_email_ganda;

INSERT IGNORE INTO tagihan (sewa_id, periode, total, jumlah_sewa, jatuh_tempo)
VALUES ((SELECT id FROM sewa WHERE no_kontrak='KTR-2026-001'), '2026-12', 1800000, 1800000, NOW());
SELECT IF(ROW_COUNT()=0, 'OK - ditolak', 'GAGAL') AS uji_tagihan_ganda;

INSERT IGNORE INTO kamar (nomor, harga_per_bulan) VALUES ('Z-99', 0);
SELECT IF(ROW_COUNT()=0, 'OK - ditolak', 'GAGAL') AS uji_harga_nol;
ROLLBACK;

-- JOIN 4 tabel: harus 4 baris
SELECT k.nomor, p.nama, t.periode, t.jenis, t.total, t.status
FROM tagihan t
JOIN sewa s    ON s.id = t.sewa_id
JOIN penyewa p ON p.id = s.penyewa_id
JOIN kamar k   ON k.id = s.kamar_id
ORDER BY p.nama, t.periode;