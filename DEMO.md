# Panduan Demo Presentasi — SmartClinic

Urutan demo dari login sampai logout. Estimasi waktu 10–12 menit.
Semua nama tombol mengikuti yang tampil di layar.

---

## 1. Persiapan (sebelum masuk ruangan)

1. Buka Git Bash, lalu jalankan server:

   ```bash
   cd SmartClinic
   set -a; . ./.env.local; set +a
   java -cp "out;lib/postgresql-42.7.15.jar" web.ApiServer
   ```

   Tunggu sampai muncul:

   ```text
   SmartClinic berjalan di http://127.0.0.1:8787
   Sumber data: PostgreSQL
   Login admin: admin@smartclinic.id
   ```

   Kalau tertulis `data contoh lokal`, file `.env.local` belum terbaca.

2. Buka `http://127.0.0.1:8787` di browser.

3. Siapkan akun login demo:

   ```text
   Email    : admin@smartclinic.id
   Password : admin123
   ```

4. Data awal di database (bisa dipakai untuk menjelaskan angka):

   | Data | Jumlah |
   |---|---|
   | Pasien | 9 |
   | Dokter | 7 |
   | Appointment | 7 (semua status Terjadwal) |
   | Antrean menunggu | 9 |
   | Pendapatan lunas (Dashboard & Laporan) | Rp850.000 |
   | Transaksi lunas (Laporan) | 9 |

> **Penting:** demo ini menambah data uji ke database. ID baru yang akan dibuat:
> pasien `P001`, appointment `A001` / `A002`, antrean nomor `010`, pembayaran `PAY001`.
> Di bagian akhir ada SQL opsional untuk membersihkan data uji.

---

## 2. Alur demo utama

### Langkah 1 — Halaman Login

- Tampilkan halaman login di layar desktop.
- Tunjukkan: form di kiri, ilustrasi ungu di kanan, tombol ungu `#6650D8`, font Inter.
- Buka `Tampilkan password` sebentar untuk menunjukkan password bisa dilihat.
- Klik `Login`.

**Poin bicara:** login memakai sesi token; halaman ini terkunci (tidak bisa di-scroll).

**Opsional (tampilan HP/tablet):** kecilkan jendela browser ke lebar tablet (±820 px) atau HP (±390 px). Ilustrasi hilang, latar jadi gradasi ungu–putih, dan form tampil sebagai kartu pop-up di tengah.

---

### Langkah 2 — Dashboard

- Halaman terbuka di **Dashboard**.
- Tunjukkan 5 kartu: Total pasien 9, Total dokter 7, Appointment 7, Dalam antrean 9, Pendapatan Rp850.000.
- Tunjukkan tabel **Appointment terbaru** di bawahnya.

**Poin bicara:** semua angka dihitung langsung dari database PostgreSQL, bukan angka tetap.

---

### Langkah 3 — Data Pasien

1. Klik menu **Data Pasien**.
2. Coba ketik di kotak `Cari nama / ID pasien…` (misal `Rina`) untuk menunjukkan filter berjalan.
3. Hapus pencarian, lalu klik tombol `Tambah pasien`.
4. Isi nama, misal `Pasien Demo`, lalu klik `Simpan pasien`.
   - Muncul notifikasi "Pasien berhasil ditambahkan." dan baris baru `P001`.
   - (Opsional) Kosongkan nama lalu klik `Simpan pasien` untuk menunjukkan validasi "Nama pasien wajib diisi."
5. Pada baris `P001`, klik `Detail & riwayat`.
   - Dialog **Detail pasien** menampilkan Riwayat kunjungan dan Appointment mendatang (masih kosong).
6. Klik `Buat appointment` di dalam dialog.

**Poin bicara:** pasien baru langsung bisa dibuatkan appointment; riwayat hanya berasal dari appointment berstatus Selesai.

---

### Langkah 4 — Buat Appointment (validasi jadwal)

Dialog **Buat appointment** sudah terbuka dengan pasien `P001` terpilih.

1. Pilih **Dokter** bebas (misal dua pilihan teratas), **Layanan** `Konsultasi`, **Tanggal** besok (atau tanggal setelah hari ini), **Waktu** `10:00`.
2. Klik `Validasi jadwal`.
   - Panel berubah jadi "Jadwal tersedia", tombol `Simpan appointment` aktif.
3. Klik `Simpan appointment`.
   - Notifikasi "Appointment A001 tersimpan."
4. Klik menu **Appointment**, tunjukkan `A001 · Pasien Demo` di tabel.

**Poin bicara:** appointment tidak bisa disimpan sebelum jadwal divalidasi (jam praktik dokter dan bentrok jadwal).

#### Demo jadwal bentrok (opsional)

1. Klik `Buat appointment` lagi.
2. Pilih dokter mana pun (semua dokter sudah punya appointment), **Tanggal** 7 Desember 2026, **Waktu** `09:00`.
   - Semua appointment lama ada di 7 Des 2026 pukul 09.00.
3. Klik `Validasi jadwal`.
   - Panel jadi "Jadwal tidak tersedia" dan menyebut ID appointment yang bentrok.
4. Klik `Ubah dokter / waktu`, lalu `Batal`.

> Catatan: tombol `Lihat contoh jadwal bentrok` memakai jadwal 4 Des 2026 09.30. Di database sekarang tidak ada jadwal di waktu itu, jadi hasilnya justru "tersedia". Pakai langkah manual di atas.

#### Demo batalkan appointment (opsional)

1. Buat satu appointment lagi (misal `A002`), atau pakai appointment yang tidak dipakai.
2. Klik `Detail` pada barisnya → klik `Batalkan` → klik `Ya, batalkan`.
3. Statusnya jadi Dibatalkan dan tidak masuk antrean/pembayaran.
   - Jangan batalkan `A001`, karena dipakai untuk demo berikutnya.

---

### Langkah 5 — Data Dokter

1. Klik menu **Data Dokter**.
2. Tunjukkan daftar dokter, spesialisasi, dan jadwal praktik.
3. Klik `Detail jadwal` pada salah satu dokter.
   - Dialog menampilkan jadwal praktik dan appointment dokter tersebut.
4. Klik `Tutup`.

**Poin bicara:** detail dokter hanya untuk melihat jadwal; ketersediaan slot tetap dicek saat membuat appointment.

---

### Langkah 6 — Antrean Pasien

1. Klik menu **Antrean Pasien**.
   - Ada 9 pasien menunggu, posisi 1–9.
2. Klik `Tambah pasien`.
3. Di **Appointment pasien**, pilih `A001 · Pasien Demo`.
   - Ringkasan kedatangan menampilkan nomor berikutnya `010` · posisi `10`.
4. Klik `Tambahkan ke antrean`.
   - Notifikasi "Antrean 010 ditambahkan."
5. Klik `Panggil berikutnya`.
   - Layar berpindah ke tampilan **Pasien dipanggil** dengan nomor antrean besar (dimulai dari nomor `001`).
   - Klik `Kembali ke antrean` untuk kembali.

**Poin bicara:** `Panggil berikutnya` mengambil pasien pertama pada daftar tunggu; antrean yang sedang dipanggil otomatis selesai saat nomor berikutnya dipanggil.

> **Catatan data:** 9 antrean lama belum terhubung ke appointment (`appointment_id` kosong). Jadi kalau dari layar panggilan nomor lama Anda klik `Selesaikan appointment`, muncul pesan "Appointment tidak ditemukan.". Untuk demo penyelesaian, lanjut ke langkah 7 lewat menu **Appointment**, atau panggil terus sampai nomor `010` (`A001`) lalu selesaikan dari layar itu.

---

### Langkah 7 — Selesaikan & Pembayaran

**Lewat menu Appointment (paling cepat):**

1. Klik menu **Appointment**.
2. Pada baris `A001 · Pasien Demo`, klik `Detail`.
3. Klik `Selesaikan` → klik `Selesai & lanjut pembayaran`.
   - Notifikasi "Appointment selesai. Lanjut catat pembayaran."
   - Dialog **Catat pembayaran** langsung terbuka.
4. Tunjukkan rincian biaya otomatis: `Konsultasi`, biaya Rp150.000 (tidak bisa diubah).
5. Pilih **Metode pembayaran** (misal `QRIS`), lalu klik `Tandai lunas`.
   - Dialog **Pembayaran ditandai lunas** muncul, isinya:
     - Pendapatan sebelum: Rp850.000
     - Transaksi baru: Rp150.000
     - Pendapatan setelah: Rp1.000.000
6. Klik `Lihat laporan`.

**Poin bicara:** biaya diambil dari layanan pada appointment; hanya appointment Selesai yang bisa dibayar; satu appointment hanya bisa lunas satu kali.

> **Catatan data:** di menu **Pembayaran**, data awal tampil Rp0 dan daftar kosong karena pembayaran hanya menampilkan appointment yang sudah Selesai. Angka Rp850.000 di Dashboard dan Laporan berasal dari transaksi lunas yang tersimpan di database. Setelah langkah ini, `A001` muncul di halaman Pembayaran dengan status Lunas.

---

### Langkah 8 — Laporan Klinik

- Setelah klik `Lihat laporan`, halaman **Laporan Klinik** tampil.
- Tunjukkan:
  - Pasien unik: 10 (9 lama + `P001`)
  - Total appointment: 8 (7 lama + `A001`), atau 9 jika tadi membuat `A002` untuk demo batal
  - Pendapatan: Rp1.000.000
  - Daftar transaksi lunas, termasuk `A001` Rp150.000 QRIS.

**Poin bicara:** pendapatan hanya menjumlahkan transaksi berstatus Lunas; appointment batal atau belum lunas tidak menambah pendapatan. Total appointment menghitung semua appointment, termasuk yang dibatalkan.

---

### Langkah 9 — Pembayaran (opsional ditampilkan)

- Klik menu **Pembayaran**.
- Tunjukkan kartu "Belum lunas" Rp0 dan "Sudah lunas" Rp150.000, serta baris `A001 · Pasien Demo` berstatus Lunas.
- Klik `Rincian` untuk menunjukkan detail pembayaran.
- Klik `Tutup`.

---

### Langkah 10 — Logout

- Klik `Keluar` di kiri bawah sidebar.
- Halaman kembali ke login.

**Poin bicara:** sesi dihapus di server dan token di browser ikut dihapus.

---

## 3. Versi demo cepat (5 menit)

Kalau waktu mepet, pakai urutan ini:

1. Login → Dashboard (angka 9/7/7/9/Rp850.000).
2. Data Pasien → `Tambah pasien` → isi `Pasien Demo` → `Simpan pasien`.
3. `Detail & riwayat` → `Buat appointment` → pilih dokter, `Konsultasi`, tanggal besok, jam `10:00` → `Validasi jadwal` → `Simpan appointment`.
4. Menu Appointment → `Detail` pada `A001` → `Selesaikan` → `Selesai & lanjut pembayaran` → pilih `QRIS` → `Tandai lunas` → `Lihat laporan`.
5. Tunjukkan Laporan Klinik, lalu `Keluar`.

Lewati demo bentrok, batal, dan antrean bila waktu kurang.

---

## 4. Hal yang sering ditanyakan saat presentasi

| Pertanyaan | Jawaban singkat |
|---|---|
| Datanya disimpan di mana? | Database PostgreSQL (Neon) lewat JDBC. Log server menampilkan `Sumber data: PostgreSQL`. |
| Kenapa menu pindah cepat? | Koneksi database dipakai ulang dan data halaman diambil bersamaan dengan ringkasan. |
| Kenapa ada "Memuat data…" sebentar? | Data halaman diambil dari server setiap pindah menu, lalu langsung tampil. |
| Login-nya aman? | Endpoint selain login butuh token sesi; tanpa token server menjawab 401. |
| Kenapa tombol "Selesaikan appointment" dari antrean lama gagal? | Data antrean lama belum punya `appointment_id`; pakai `A001` atau selesaikan lewat menu Appointment. |
| Kenapa Pembayaran awalnya Rp0? | Hanya appointment berstatus Selesai yang tampil. Semua appointment awal masih Terjadwal. |
| Perubahan setelah logout hilang? | Tidak. Semua tersimpan di database. |

---

## 5. Jika ada masalah

| Masalah | Perbaikan |
|---|---|
| `Address already in use` / port 8787 terpakai | Tutup server lama (`Ctrl+C` di jendelanya) lalu jalankan lagi. |
| Halaman bilang "Tidak dapat menghubungi server" | Server belum jalan. Jalankan `ApiServer` lalu muat ulang halaman. |
| Muncul "Sesi berakhir. Silakan login kembali." | Server baru di-restart sehingga sesi lama hilang. Login ulang. |
| Log server tertulis `data contoh lokal` | `.env.local` belum ada/terbaca. Jalankan perintah start dari folder `SmartClinic` dengan `. ./.env.local` seperti di bagian 1. |
| Perubahan `src/` tidak berefek | Kompilasi ulang: `javac -encoding UTF-8 -d out -cp "lib/postgresql-42.7.15.jar" $(find src -name "*.java")`, lalu restart server. |
| Perubahan `web/` tidak berefek | Cukup muat ulang halaman di browser (`Ctrl+F5`). |

---

## 6. Membersihkan data uji setelah demo (opsional)

Hapus data uji yang dibuat saat demo ini, lalu kembalikan status antrean:

```sql
DELETE FROM payments WHERE id = 'PAY001';
DELETE FROM queues WHERE appointment_id IN ('A001', 'A002');
DELETE FROM appointments WHERE id IN ('A001', 'A002');
DELETE FROM patients WHERE id = 'P001';
UPDATE queues SET status = 'WAITING' WHERE status <> 'WAITING';
```

Catatan: appointment dan pasien lama tetap utuh. Status appointment lama yang diubah (misal `A001` yang dibuat saat demo) dihapus oleh baris di atas.
