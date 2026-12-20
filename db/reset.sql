-- db/reset.sql  |  HATI-HATI: menghapus SEMUA data & tabel. Dipakai bila ingin mengulang dari schema.sql.
DROP TABLE IF EXISTS keluhan, rekap_keluhan, pembayaran, tagihan, sewa, kamar, penyewa, users CASCADE;
DROP FUNCTION IF EXISTS set_updated_at();
