-- db/seed.sql  |  Jalankan SEKALI pada DB kosong (setelah schema.sql)
-- Login dev: admin/admin123 | pengelola/pengelola123 | budi/budi123 | siti/siti123
USE db_manajemen_kos;

INSERT INTO users (username, password_hash, role) VALUES
('admin',     '$2a$10$Nns5H82GVnPe1rPyh0xEAeNL1QjeNDqEP3rRavwkbleU7H/vjaKnS', 'ADMIN'),
('pengelola', '$2a$10$bI/uEGhPyGWNppoS/2R0pO7hziuOevPK.wm6.Np4u8TfIubDfEyNK', 'PENGELOLA'),
('budi',      '$2a$10$Jmq3FaUqSFww7k6ZV0.zmOv3Nkn6ggeiRKm1jiCXfTlyWtjKVnhCu', 'PENYEWA'),
('siti',      '$2a$10$bDR7jr65RsWOb87EZP.sVO1H23V6wDdQCyP6XaD61w.wE1Z8urI7y', 'PENYEWA');

INSERT INTO penyewa (user_id, nama, nik, no_hp, email, alamat_asal, kontak_darurat, pekerjaan, foto_ktp) VALUES
((SELECT id FROM users WHERE username='budi'), 'Budi Santoso', '3204011205030001',
 '081234567890', 'budi@contoh.ac.id', 'Jl. Merdeka No. 12, Bandung',
 'Ibu Budi (081299990001)', 'Mahasiswa', 'ktp_budi_dummy.jpg'),
((SELECT id FROM users WHERE username='siti'), 'Siti Aminah', '3204014508040002',
 '085612345678', 'siti@contoh.ac.id', 'Jl. Diponegoro No. 45, Garut',
 'Ayah Siti (085699990002)', 'Karyawan', 'ktp_siti_dummy.jpg');

INSERT INTO kamar (nomor, harga_per_bulan, deposit, status) VALUES
('A-01', 1200000.00, 400000.00, 'KOSONG'),
('A-02', 1500000.00, 500000.00, 'KOSONG'),
('A-03', 1500000.00, 500000.00, 'DIPESAN'),
('B-01', 1800000.00, 600000.00, 'TERISI'),
('B-02', 2000000.00, 750000.00, 'KOSONG');

-- Sewa 1: Budi AKTIF di B-01
INSERT INTO sewa (penyewa_id, kamar_id, tgl_masuk, durasi_bulan, status, no_kontrak,
                  tgl_kontrak, tgl_serah_terima, jumlah_kunci, catatan_kondisi_awal)
VALUES ((SELECT id FROM penyewa WHERE nik='3204011205030001'),
        (SELECT id FROM kamar WHERE nomor='B-01'),
        '2026-10-01', 6, 'AKTIF', 'KTR-2026-001', '2026-09-29', '2026-10-01 10:00:00',
        2, 'Kasur, lemari, meja belajar, AC berfungsi baik.');

-- Sewa 2: Siti DIPESAN di A-03 (timer 2 jam dari saat seed dijalankan)
INSERT INTO sewa (penyewa_id, kamar_id, tgl_masuk, durasi_bulan, status,
                  booking_expired_at, no_kontrak, tgl_kontrak)
VALUES ((SELECT id FROM penyewa WHERE nik='3204014508040002'),
        (SELECT id FROM kamar WHERE nomor='A-03'),
        '2026-12-22', 3, 'DIPESAN', DATE_ADD(NOW(), INTERVAL 2 HOUR), 'KTR-2026-002', CURDATE());

INSERT INTO tagihan (sewa_id, periode, jenis, jumlah_sewa, jumlah_deposit, total, jatuh_tempo, status, dibayar_pada) VALUES
((SELECT id FROM sewa WHERE no_kontrak='KTR-2026-001'), '2026-10', 'AWAL',
  1800000.00, 600000.00, 2400000.00, '2026-09-29 14:00:00', 'LUNAS', '2026-09-29 13:15:00'),
((SELECT id FROM sewa WHERE no_kontrak='KTR-2026-001'), '2026-11', 'BULANAN',
  1800000.00, 0.00, 1800000.00, '2026-11-03 23:59:59', 'TERLAMBAT', NULL),
((SELECT id FROM sewa WHERE no_kontrak='KTR-2026-001'), '2026-12', 'BULANAN',
  1800000.00, 0.00, 1800000.00, DATE_ADD(NOW(), INTERVAL 2 DAY), 'BELUM_BAYAR', NULL),
-- Tagihan awal Siti (deposit + bulan 1), jatuh tempo = batas booking
((SELECT id FROM sewa WHERE no_kontrak='KTR-2026-002'), '2026-12', 'AWAL',
  1500000.00, 500000.00, 2000000.00, DATE_ADD(NOW(), INTERVAL 2 HOUR), 'BELUM_BAYAR', NULL);

INSERT INTO pembayaran (tagihan_id, tgl_bayar, bukti_transfer, status_verifikasi, verified_by) VALUES
((SELECT t.id FROM tagihan t JOIN sewa s ON s.id=t.sewa_id
   WHERE s.no_kontrak='KTR-2026-001' AND t.periode='2026-10'),
 '2026-09-29 13:05:00', 'bukti_budi_okt.jpg', 'VALID', (SELECT id FROM users WHERE username='admin'));

INSERT INTO rekap_keluhan (kode_rekap, periode_awal, periode_akhir, status, dibuat_oleh, catatan_admin) VALUES
('RKP-2026-W51', '2026-12-14', '2026-12-20', 'DIKIRIM',
 (SELECT id FROM users WHERE username='admin'), 'Mohon cek kebocoran air di lantai 2.');

INSERT INTO keluhan (sewa_id, rekap_id, kategori, deskripsi, status, ditangani_oleh) VALUES
((SELECT id FROM sewa WHERE no_kontrak='KTR-2026-001'),
 (SELECT id FROM rekap_keluhan WHERE kode_rekap='RKP-2026-W51'),
 'AIR', 'Kran kamar mandi sedikit menetes.', 'DIPROSES',
 (SELECT id FROM users WHERE username='pengelola')),
((SELECT id FROM sewa WHERE no_kontrak='KTR-2026-001'), NULL,
 'LISTRIK', 'Lampu belajar berkedip saat dinyalakan.', 'DIAJUKAN', NULL);
