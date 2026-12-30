-- Jalankan SEKALI pada database kosong, setelah schema.sql
-- Login: admin/admin123 | pengelola/pengelola123 | budi/budi123 | siti/siti123
USE db_manajemen_kos;

INSERT INTO users (username, password_hash, role) VALUES
('admin',     '120000:8gXumenT66+fnZQ4uHuvqQ==:8cJ8O7NyoZjrJXbyWzYA7ucZvcgrySHm5fyu/nKBXkw=', 'ADMIN'),
('pengelola', '120000:loN3Q4Xw+Doi+3caq6XyHw==:ElcztfR2IDI2ONJS1zY5W7F4jw4TYtcxhiH2vNMf0zA=', 'PENGELOLA'),
('budi',      '120000:rizWmpZfJDZw9mT37aVLjA==:oZYbOBcBm5V2BQmLzFNjDdlFi1g5bBFpWp7h5YQDbqY=', 'PENYEWA'),
('siti',      '120000:7Pv1p/aXPVK0dO/4aCnqNw==:XKNNYPY9lRZ5a2axr9d3DyqNN4FkIyCfdptG/UEqQGQ=', 'PENYEWA');

INSERT INTO penyewa (user_id, nama, no_hp, email, alamat_asal, kontak_darurat, pekerjaan) VALUES
((SELECT id FROM users WHERE username='budi'), 'Budi Santoso', '081234567890', 'budi@contoh.ac.id',
 'Jl. Merdeka No. 12, Bandung', 'Ibu Budi (081299990001)', 'Mahasiswa'),
((SELECT id FROM users WHERE username='siti'), 'Siti Aminah', '085612345678', 'siti@contoh.ac.id',
 'Jl. Diponegoro No. 45, Garut', 'Ayah Siti (085699990002)', 'Karyawan');

INSERT INTO kamar (nomor, harga_per_bulan, deposit, status) VALUES
('A-01', 1200000, 400000, 'KOSONG'),
('A-02', 1500000, 500000, 'KOSONG'),
('A-03', 1500000, 500000, 'DIPESAN'),
('B-01', 1800000, 600000, 'TERISI'),
('B-02', 2000000, 750000, 'KOSONG');

-- Budi: sewa AKTIF di B-01
INSERT INTO sewa (penyewa_id, kamar_id, tgl_masuk, durasi_bulan, status, no_kontrak,
                  tgl_kontrak, tgl_serah_terima, jumlah_kunci, catatan_kondisi_awal) VALUES
((SELECT id FROM penyewa WHERE no_hp='081234567890'), (SELECT id FROM kamar WHERE nomor='B-01'),
 '2026-10-01', 6, 'AKTIF', 'KTR-2026-001', '2026-09-29', '2026-10-01 10:00:00', 2,
 'Kasur, lemari, meja belajar, AC berfungsi baik.');

-- Siti: booking DIPESAN di A-03, hangus 2 jam setelah seed diimpor
INSERT INTO sewa (penyewa_id, kamar_id, tgl_masuk, durasi_bulan, status,
                  booking_expired_at, no_kontrak, tgl_kontrak) VALUES
((SELECT id FROM penyewa WHERE no_hp='085612345678'), (SELECT id FROM kamar WHERE nomor='A-03'),
 CURDATE() + INTERVAL 3 DAY, 3, 'DIPESAN', NOW() + INTERVAL 2 HOUR, 'KTR-2026-002', CURDATE());

SET @budi = (SELECT id FROM sewa WHERE no_kontrak='KTR-2026-001');
SET @siti = (SELECT id FROM sewa WHERE no_kontrak='KTR-2026-002');

INSERT INTO tagihan (sewa_id, periode, jenis, jumlah_sewa, jumlah_deposit, total, jatuh_tempo, status, dibayar_pada) VALUES
(@budi, '2026-10', 'AWAL',    1800000, 600000, 2400000, '2026-09-29 14:00:00', 'LUNAS', '2026-09-29 13:15:00'),
(@budi, '2026-11', 'BULANAN', 1800000, 0, 1800000, '2026-11-03 23:59:59', 'TERLAMBAT', NULL),
(@budi, '2026-12', 'BULANAN', 1800000, 0, 1800000, NOW() + INTERVAL 2 DAY, 'BELUM_BAYAR', NULL),
(@siti, DATE_FORMAT(CURDATE(), '%Y-%m'), 'AWAL', 1500000, 500000, 2000000, NOW() + INTERVAL 2 HOUR, 'BELUM_BAYAR', NULL);

INSERT INTO pembayaran (tagihan_id, tgl_bayar, bukti_transfer, status_verifikasi, verified_by) VALUES
((SELECT id FROM tagihan WHERE sewa_id=@budi AND periode='2026-10'), '2026-09-29 13:05:00',
 'bukti_budi_okt.jpg', 'VALID', (SELECT id FROM users WHERE username='admin'));

INSERT INTO rekap_keluhan (kode_rekap, periode_awal, periode_akhir, status, dibuat_oleh, catatan_admin) VALUES
('RKP-2026-W51', '2026-12-14', '2026-12-20', 'DIKIRIM',
 (SELECT id FROM users WHERE username='admin'), 'Mohon cek kebocoran air di lantai 2.');

INSERT INTO keluhan (sewa_id, rekap_id, kategori, deskripsi, status, ditangani_oleh) VALUES
(@budi, (SELECT id FROM rekap_keluhan WHERE kode_rekap='RKP-2026-W51'), 'AIR',
 'Kran kamar mandi sedikit menetes.', 'DIPROSES', (SELECT id FROM users WHERE username='pengelola')),
(@budi, NULL, 'LISTRIK', 'Lampu belajar berkedip saat dinyalakan.', 'DIAJUKAN', NULL);