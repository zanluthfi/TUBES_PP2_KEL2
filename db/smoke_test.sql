-- db/smoke_test.sql  |  Jalankan setelah schema.sql + seed.sql
USE db_manajemen_kos;

-- Uji 1: HARUS GAGAL (Duplicate entry uk_sewa_periode) -> tagihan ganda ditolak
INSERT INTO tagihan (sewa_id, periode, jenis, jumlah_sewa, jumlah_deposit, total, jatuh_tempo)
VALUES ((SELECT id FROM sewa WHERE no_kontrak='KTR-2026-001'), '2026-12', 'BULANAN', 1800000, 0, 1800000, NOW());

-- Uji 2: HARUS GAGAL (Duplicate entry NIK)
INSERT INTO users (username, password_hash, role) VALUES ('uji_dup', 'x', 'PENYEWA');
INSERT INTO penyewa (user_id, nama, nik, no_hp, email, alamat_asal, kontak_darurat, pekerjaan)
VALUES ((SELECT id FROM users WHERE username='uji_dup'), 'Uji', '3204011205030001',
        '08111111111', 'u@x.id', '-', '-', '-');
DELETE FROM users WHERE username='uji_dup';

-- Uji 3: HARUS GAGAL (Duplicate entry nomor kamar)
INSERT INTO kamar (nomor, harga_per_bulan, deposit) VALUES ('A-01', 1000000, 0);

-- Uji 4: HARUS GAGAL (CHECK harga > 0; butuh MySQL 8.0.16+ / MariaDB 10.2+)
INSERT INTO kamar (nomor, harga_per_bulan, deposit) VALUES ('Z-99', 0, 0);

-- Uji 5: Join 4 tabel -> harus 4 baris (3 tagihan Budi + 1 tagihan awal Siti)
SELECT k.nomor, p.nama, t.periode, t.jenis, t.total, t.status
FROM tagihan t JOIN sewa s ON s.id=t.sewa_id JOIN penyewa p ON p.id=s.penyewa_id
JOIN kamar k ON k.id=s.kamar_id ORDER BY t.periode;

-- Uji 6: harus 8 tabel
SHOW TABLES;
