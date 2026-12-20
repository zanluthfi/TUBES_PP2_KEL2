# TUBES_PP2_KEL2 — Manajemen Kos (SK-08)
Java 17 • Swing • Maven • PostgreSQL di Supabase (JDBC)

## Setup lokal (tiap anggota)
1. Minta kredensial Supabase ke Fauzan (host pooler, user `postgres.<ref>`, password database).
2. Salin `src/main/resources/db.properties.example` -> `db.properties`, isi kredensial. JANGAN di-commit.
3. `mvn compile`, lalu jalankan `com.kos.db.KoneksiDB` (harus mencetak "Koneksi sukses").
4. Skema & seed SUDAH diimport Fauzan ke Supabase. Jangan jalankan ulang `schema.sql`/`seed.sql`.

## Akun dummy
admin/admin123 • pengelola/pengelola123 • budi/budi123 • siti/siti123

## Aturan
- Satu fitur satu branch, `git pull origin main` setiap hari, skema DB terkunci setelah merge.
- Database cloud ini DIBAGI bertiga: jangan `DROP`/`reset.sql` tanpa kabar ke grup.
- Insert yang butuh ID baru: `conn.prepareStatement(sql, new String[]{"id"})` lalu `getGeneratedKeys()`.
