CREATE DATABASE IF NOT EXISTS db_manajemen_kos CHARACTER SET utf8mb4;
USE db_manajemen_kos;

-- 1. USERS
CREATE TABLE users (
    id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(10) NOT NULL CHECK (role IN ('PENYEWA','ADMIN','PENGELOLA')),
    created_at DATETIME NOT NULL DEFAULT NOW()
) ENGINE=InnoDB;

-- 2. PENYEWA
CREATE TABLE penyewa (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL UNIQUE,
    nama VARCHAR(100) NOT NULL,
    no_hp VARCHAR(20) NOT NULL UNIQUE,
    email VARCHAR(100) NOT NULL UNIQUE,
    alamat_asal TEXT NOT NULL,
    kontak_darurat VARCHAR(50) NOT NULL,
    pekerjaan VARCHAR(100) NOT NULL,
    CONSTRAINT fk_penyewa_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;
CREATE INDEX idx_penyewa_nama ON penyewa (nama);

-- 3. KAMAR
CREATE TABLE kamar (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nomor VARCHAR(20) NOT NULL UNIQUE,
    harga_per_bulan NUMERIC(12,2) NOT NULL CHECK (harga_per_bulan > 0),
    deposit NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (deposit >= 0),
    status VARCHAR(10) NOT NULL DEFAULT 'KOSONG' CHECK (status IN ('KOSONG','DIPESAN','TERISI'))
) ENGINE=InnoDB;
CREATE INDEX idx_kamar_status_harga ON kamar (status, harga_per_bulan);

-- 4. SEWA
CREATE TABLE sewa (
    id INT AUTO_INCREMENT PRIMARY KEY,
    penyewa_id INT NOT NULL,
    kamar_id INT NOT NULL,
    tgl_masuk DATE NOT NULL,
    durasi_bulan INT NOT NULL CHECK (durasi_bulan > 0),
    status VARCHAR(20) NOT NULL DEFAULT 'MENGAJUKAN'
        CHECK (status IN ('MENGAJUKAN','DITOLAK','DIPESAN','AKTIF','PROSES_CHECKOUT','SELESAI','BATAL')),
    alasan_tolak TEXT NULL,
    -- Fase 2
    booking_expired_at DATETIME NULL,
    no_kontrak VARCHAR(50) NULL UNIQUE,
    tgl_kontrak DATE NULL,
    -- Fase 3
    tgl_serah_terima DATETIME NULL,
    jumlah_kunci INT NOT NULL DEFAULT 0 CHECK (jumlah_kunci >= 0),
    catatan_kondisi_awal TEXT NULL,
    -- Fase 6
    tgl_keluar_rencana DATE NULL,
    tgl_keluar_aktual DATE NULL,
    potongan_deposit NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (potongan_deposit >= 0),
    deposit_dikembalikan NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (deposit_dikembalikan >= 0),
    catatan_checkout TEXT NULL,
    created_at DATETIME NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_sewa_penyewa FOREIGN KEY (penyewa_id) REFERENCES penyewa(id),
    CONSTRAINT fk_sewa_kamar FOREIGN KEY (kamar_id) REFERENCES kamar(id)
) ENGINE=InnoDB;
CREATE INDEX idx_sewa_status_exp ON sewa (status, booking_expired_at);
CREATE INDEX idx_sewa_penyewa ON sewa (penyewa_id);
CREATE INDEX idx_sewa_kamar ON sewa (kamar_id);

-- 5. TAGIHAN
CREATE TABLE tagihan (
    id INT AUTO_INCREMENT PRIMARY KEY,
    sewa_id INT NOT NULL,
    periode VARCHAR(7) NOT NULL,                       -- 'YYYY-MM'
    jenis VARCHAR(10) NOT NULL DEFAULT 'BULANAN' CHECK (jenis IN ('AWAL','BULANAN')),
    jumlah_sewa NUMERIC(12,2) NOT NULL CHECK (jumlah_sewa >= 0),
    jumlah_deposit NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (jumlah_deposit >= 0),
    total NUMERIC(12,2) NOT NULL CHECK (total >= 0),
    jatuh_tempo DATETIME NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'BELUM_BAYAR'
        CHECK (status IN ('BELUM_BAYAR','MENUNGGU_VERIFIKASI','TERLAMBAT','LUNAS','DIBATALKAN')),
    dibayar_pada DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_sewa_periode UNIQUE (sewa_id, periode),
    CONSTRAINT fk_tagihan_sewa FOREIGN KEY (sewa_id) REFERENCES sewa(id)
) ENGINE=InnoDB;
CREATE INDEX idx_tagihan_status_jt ON tagihan (status, jatuh_tempo);

-- 6. PEMBAYARAN
CREATE TABLE pembayaran (
    id INT AUTO_INCREMENT PRIMARY KEY,
    tagihan_id INT NOT NULL,
    tgl_bayar DATETIME NOT NULL DEFAULT NOW(),
    bukti_transfer VARCHAR(255) NOT NULL,
    status_verifikasi VARCHAR(12) NOT NULL DEFAULT 'MENUNGGU'
        CHECK (status_verifikasi IN ('MENUNGGU','VALID','TIDAK_VALID')),
    alasan_tolak TEXT NULL,
    verified_by INT NULL,
    CONSTRAINT fk_pembayaran_tagihan FOREIGN KEY (tagihan_id) REFERENCES tagihan(id),
    CONSTRAINT fk_pembayaran_admin FOREIGN KEY (verified_by) REFERENCES users(id)
) ENGINE=InnoDB;
CREATE INDEX idx_pembayaran_tagihan ON pembayaran (tagihan_id);

-- 7. REKAP_KELUHAN
CREATE TABLE rekap_keluhan (
    id INT AUTO_INCREMENT PRIMARY KEY,
    kode_rekap VARCHAR(30) NOT NULL UNIQUE,
    periode_awal DATE NOT NULL,
    periode_akhir DATE NOT NULL,
    status VARCHAR(10) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT','DIKIRIM','SELESAI')),
    dibuat_oleh INT NOT NULL,
    catatan_admin TEXT NULL,
    created_at DATETIME NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_rekap_admin FOREIGN KEY (dibuat_oleh) REFERENCES users(id)
) ENGINE=InnoDB;

-- 8. KELUHAN
CREATE TABLE keluhan (
    id INT AUTO_INCREMENT PRIMARY KEY,
    sewa_id INT NOT NULL,
    rekap_id INT NULL,
    kategori VARCHAR(50) NOT NULL,
    deskripsi TEXT NOT NULL,
    foto VARCHAR(255) NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'DIAJUKAN'
        CHECK (status IN ('DIAJUKAN','DITOLAK','MENUNGGU_REKAP','DIPROSES','SELESAI')),
    alasan_tolak TEXT NULL,
    catatan_perbaikan TEXT NULL,
    ditangani_oleh INT NULL,
    tanggal_selesai DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT NOW(),
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_keluhan_sewa FOREIGN KEY (sewa_id) REFERENCES sewa(id),
    CONSTRAINT fk_keluhan_rekap FOREIGN KEY (rekap_id) REFERENCES rekap_keluhan(id),
    CONSTRAINT fk_keluhan_pengelola FOREIGN KEY (ditangani_oleh) REFERENCES users(id)
) ENGINE=InnoDB;
CREATE INDEX idx_keluhan_status ON keluhan (status);
CREATE INDEX idx_keluhan_sewa ON keluhan (sewa_id);
