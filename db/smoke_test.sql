-- db/smoke_test.sql  |  BAGIAN A: jalankan SEKALIGUS (satu kali Run) setelah schema.sql + seed.sql.
-- Hasil akhir berupa tabel: setiap uji harus berstatus 'OK - ditolak database'.
CREATE TEMP TABLE hasil (uji TEXT, status TEXT);

DO $$ BEGIN   -- Uji 1: tagihan ganda
  INSERT INTO tagihan (sewa_id, periode, jenis, jumlah_sewa, jumlah_deposit, total, jatuh_tempo)
  VALUES ((SELECT id FROM sewa WHERE no_kontrak='KTR-2026-001'), '2026-12', 'BULANAN', 1800000, 0, 1800000, NOW());
  INSERT INTO hasil VALUES ('1. Tagihan ganda (sewa_id, periode)', 'GAGAL - lolos masuk!');
EXCEPTION WHEN unique_violation THEN
  INSERT INTO hasil VALUES ('1. Tagihan ganda (sewa_id, periode)', 'OK - ditolak database');
END $$;

DO $$ BEGIN   -- Uji 2: NIK ganda
  INSERT INTO users (username, password_hash, role) VALUES ('uji_dup', 'x', 'PENYEWA');
  INSERT INTO penyewa (user_id, nama, nik, no_hp, email, alamat_asal, kontak_darurat, pekerjaan)
  VALUES ((SELECT id FROM users WHERE username='uji_dup'), 'Uji', '3204011205030001', '08111111111', 'u@x.id', '-', '-', '-');
  INSERT INTO hasil VALUES ('2. NIK ganda', 'GAGAL - lolos masuk!');
EXCEPTION WHEN unique_violation THEN
  INSERT INTO hasil VALUES ('2. NIK ganda', 'OK - ditolak database');
END $$;

DO $$ BEGIN   -- Uji 3: nomor kamar ganda
  INSERT INTO kamar (nomor, harga_per_bulan, deposit) VALUES ('A-01', 1000000, 0);
  INSERT INTO hasil VALUES ('3. Nomor kamar ganda', 'GAGAL - lolos masuk!');
EXCEPTION WHEN unique_violation THEN
  INSERT INTO hasil VALUES ('3. Nomor kamar ganda', 'OK - ditolak database');
END $$;

DO $$ BEGIN   -- Uji 4: harga kamar 0
  INSERT INTO kamar (nomor, harga_per_bulan, deposit) VALUES ('Z-99', 0, 0);
  INSERT INTO hasil VALUES ('4. Harga kamar = 0', 'GAGAL - lolos masuk!');
EXCEPTION WHEN check_violation THEN
  INSERT INTO hasil VALUES ('4. Harga kamar = 0', 'OK - ditolak database');
END $$;

DO $$ BEGIN   -- Uji 5: status kamar tidak valid
  INSERT INTO kamar (nomor, harga_per_bulan, deposit, status) VALUES ('Z-98', 1000000, 0, 'RUSAK');
  INSERT INTO hasil VALUES ('5. Status kamar tidak valid', 'GAGAL - lolos masuk!');
EXCEPTION WHEN check_violation THEN
  INSERT INTO hasil VALUES ('5. Status kamar tidak valid', 'OK - ditolak database');
END $$;

SELECT * FROM hasil;

-- ======================================================================
-- BAGIAN B: jalankan satu per satu (pilih query, lalu Run)
-- ======================================================================
-- Uji 6: join 4 tabel -> harus 4 baris
-- SELECT k.nomor, p.nama, t.periode, t.jenis, t.total, t.status
-- FROM tagihan t JOIN sewa s ON s.id=t.sewa_id JOIN penyewa p ON p.id=s.penyewa_id
-- JOIN kamar k ON k.id=s.kamar_id ORDER BY t.periode;

-- Uji 7: harus 8 tabel
-- SELECT table_name FROM information_schema.tables WHERE table_schema='public' ORDER BY 1;

-- Uji 8: RLS aktif di 8 tabel (kolom rowsecurity harus true semua)
-- SELECT tablename, rowsecurity FROM pg_tables WHERE schemaname='public' ORDER BY 1;
