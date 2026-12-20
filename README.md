# TUBES_PP2_KEL2 — Manajemen Kos (SK-08)
Java 17 • Swing • Maven • MySQL (JDBC)

## Setup lokal (tiap anggota)
1. Start MySQL di XAMPP.
2. Import `db/schema.sql`, lalu `db/seed.sql`, lalu cek dengan `db/smoke_test.sql`.
3. Salin `src/main/resources/db.properties.example` -> `db.properties` (sesuaikan user/password).
4. `mvn compile`, lalu jalankan `com.kos.db.KoneksiDB` (harus mencetak "Koneksi sukses").

## Akun dummy
admin/admin123 • pengelola/pengelola123 • budi/budi123 • siti/siti123

## Aturan
Satu fitur satu branch, `git pull origin main` setiap hari, skema DB terkunci setelah merge.
