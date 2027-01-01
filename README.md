# Aplikasi Desktop Manajemen Kos (SK-08)

Proyek Akhir **IF21W0508 – Praktikum Pemrograman II** — **Kelompok 2** (`TUBES_PP2_KEL2`).

## Anggota Kelompok

| No | Nama | NIM | Peran / Modul |
|---|---|---|---|
| 1 | Fauzan Muhammad Luthfi | `243040043` | Fondasi, Database, Auth (`UserDAO`, `PenyewaDAO`, `LoginFrame`, `RegisterFrame`) |
| 2 | Rezky Rizqullah | `243040037` | Modul Admin (`KamarDAO`, `SewaDAO`, `TagihanDAO`, `view/admin/`, Laporan F6) |
| 3 | Muhammad Alvis Rafiffawaz | `243040046` | Modul Penyewa & Pengelola (`PembayaranDAO`, `KeluhanDAO`, `RekapKeluhanDAO`, `view/penyewa/`, `view/pengelola/`) |

## Deskripsi Kasus

Aplikasi desktop Java Swing untuk mengelola operasional kos secara terintegrasi: pengajuan sewa kamar, booking berbatas waktu (timer 2 jam), pembayaran awal (deposit + sewa bulan pertama), serah terima kunci, tagihan bulanan (jatuh tempo +2 hari, status `TERLAMBAT` tanpa denda), pelaporan & rekap keluhan mingguan ke Pengelola, check-out dengan perhitungan pengembalian deposit, pencarian SQL (**F5**), serta laporan berparameter dengan pratinjau dan cetak Swing (**F6**).

## Lingkungan & Versi

- **JDK:** OpenJDK Temurin `25.0.2` LTS
- **IDE:** Visual Studio Code (Extension Pack for Java) / IDE Java lain
- **Database:** MySQL (via **Laragon** — `2026 v8.9.0`)
- **MySQL Server:** `v8.4.3`
- **Driver JDBC:** MySQL Connector/J `9.5.0` (`lib/mysql-connector-j-9.5.0.jar`)
- **Build:** Tanpa Maven (project Java standar, konfigurasi VS Code di `.vscode/settings.json`)
- **Password Hashing:** `PBKDF2WithHmacSHA256` bawaan JDK (tanpa library eksternal tambahan)

## Struktur Direktori

```text
TUBES_PP2_KEL2/
├── config/
│   └── db.properties.example     # Template konfigurasi DB (tanpa password asli)
├── db/
│   ├── schema.sql                # DDL 8 tabel relasional (InnoDB, utf8mb4)
│   ├── seed.sql                  # Data uji sintetis multi-skenario
│   └── smoke_test.sql            # Uji constraint & relasi SQL
├── lib/
│   └── mysql-connector-j-9.5.0.jar
├── uploads/                      # Folder lampiran bukti transfer & foto keluhan
├── src/com/kos/
│   ├── App.java                  # Entry point (membuka LoginFrame)
│   ├── db/                       # KoneksiDB, StatusSync
│   ├── util/                     # PasswordUtil, Validator, Session, FileUploadUtil
│   ├── model/                    # User (abstract), Admin, Pengelola, Penyewa, Kamar, Sewa, Tagihan, Pembayaran, Keluhan, RekapKeluhan
│   ├── dao/                      # 8 interface DAO + implementasi JDBC
│   └── view/                     # BaseDashboardFrame (abstract), auth/, admin/, penyewa/, pengelola/
└── .gitignore
```

## Cara Menjalankan Proyek

### 1. Jalankan MySQL & Impor Basis Data

1. Buka **Laragon** → klik **Start All** (pastikan service **MySQL** aktif di port `3306`).
2. Impor `db/schema.sql`, lalu `db/seed.sql` (sekali pada database kosong):
   - **Via HeidiSQL (Laragon):** klik **Database** → **Open** → **File → Run SQL file...** → pilih `db/schema.sql`, ulangi untuk `db/seed.sql`.
   - **Via Terminal Laragon (CMD/Cmder):**
     ```cmd
     cd /d "<path-ke-folder-TUBES_PP2_KEL2>"
     mysql -u root < db\schema.sql
     mysql -u root < db\seed.sql
     ```
   - *(Opsional)* Jalankan `db/smoke_test.sql` untuk memverifikasi 8 tabel, constraint unik/check, dan relasi JOIN 4 tabel.

### 2. Konfigurasi Koneksi Basis Data

Salin file contoh menjadi file konfigurasi lokal (file `config/db.properties` sudah di-`.gitignore` dan **tidak boleh** di-commit):

```powershell
Copy-Item config\db.properties.example config\db.properties
```

Isi default untuk Laragon:
```properties
db.url=jdbc:mysql://localhost:3306/db_manajemen_kos
db.user=root
db.password=
```

Sesuaikan `db.user`, `db.password`, atau port jika MySQL lokal Anda berbeda.

### 3. Build & Run

#### Via Visual Studio Code
1. Buka folder `TUBES_PP2_KEL2` di VS Code (pastikan *Extension Pack for Java* terpasang).
2. Jika muncul error cache setelah pull, tekan `Ctrl+Shift+P` → **Java: Clean Java Language Server Workspace** → **Restart and Delete**.
3. Uji koneksi: buka `src/com/kos/db/KoneksiDB.java` → klik **Run** di atas `main()`.
4. Jalankan aplikasi: buka `src/com/kos/App.java` → klik **Run** di atas `main()`.

#### Via Terminal PowerShell
```powershell
$files = Get-ChildItem -Recurse src -Filter "*.java" | Select-Object -ExpandProperty FullName
javac -cp "lib\mysql-connector-j-9.5.0.jar" -d bin $files
java -cp "bin;lib\mysql-connector-j-9.5.0.jar" com.kos.App
```

## Akun Dummy Pengujian

Setelah mengimpor `db/seed.sql`, akun uji berikut siap digunakan:

| Username | Password | Role | Keterangan |
|---|---|---|---|
| `admin` | `admin123` | `ADMIN` | Operasional kamar, sewa, kontrak, tagihan, pembayaran, rekap keluhan, check-out, laporan |
| `pengelola` | `pengelola123` | `PENGELOLA` | Melihat rekap keluhan dari Admin dan memperbarui status perbaikan |
| `budi` | `budi123` | `PENYEWA` | Sewa `AKTIF` di kamar `B-01` (ada tagihan `LUNAS`, `TERLAMBAT`, `BELUM_BAYAR`, dan contoh keluhan) |
| `siti` | `siti123` | `PENYEWA` | Booking `DIPESAN` di kamar `A-03` (timer 2 jam sejak `seed.sql` diimpor) |

## Aturan Tim & Repositori

- Satu fitur satu branch (`fitur/nama-fitur`), digabung ke `main` lewat Pull Request.
- Selalu jalankan `git pull origin main` sebelum mulai bekerja.
- File sensitif (`config/db.properties`), lampiran uji (`uploads/*` kecuali `.gitkeep`), dan folder build (`bin/`, `build/`, `dist/`, `out/`) wajib dikecualikan di `.gitignore`.
- Skema database (`db/schema.sql`) dikunci; perubahan skema harus disepakati seluruh tim.
