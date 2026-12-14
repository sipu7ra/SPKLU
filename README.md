# VoltExpress — Aplikasi Manajemen Layanan Pengisian Daya Mobil Listrik (SPKLU)

VoltExpress adalah proyek aplikasi berbasis Java Pemrograman Berorientasi Objek (PBO) dari **Proposal Kelompok 5** (Pendidikan Teknik Informatika dan Komputer, Fakultas Teknik, Universitas Negeri Jakarta) yang menyediakan **antarmuka desktop JavaFX** dan **antarmuka kedua CLI** yang terhubung ke satu layanan bisnis dan aturan kepemilikan yang sama (`VoltExpressService`).

---

## Prasyarat

- **JDK 21 atau lebih baru** (teruji di lingkungan ini menggunakan `Java 27.0.1.0.3` / `javac 27.0.1.0.3`).
- Tidak perlu menginstal Maven secara global karena repositori ini sudah menyertakan **Maven Wrapper** (`mvnw.cmd` untuk Windows, `mvnw` untuk Linux/macOS) yang mengunduh Apache Maven 3.9.14 serta dependensi JavaFX 25.0.5 dan JUnit Jupiter 5.14.3 secara otomatis.

---

## Struktur Proyek

```text
VoltExpress/
├── pom.xml
├── mvnw / mvnw.cmd
├── .mvn/wrapper/maven-wrapper.properties
├── src/
│   ├── main/
│   │   ├── java/voltexpress/
│   │   │   ├── model/                 # 8 kelas domain + Validasi
│   │   │   ├── service/               # VoltExpressService, PenyimpananLokal, DataContohSeeder, FormatUtils
│   │   │   └── app/
│   │   │       ├── cli/               # Antarmuka CLI (VoltExpressCli, CliInput)
│   │   │       └── ui/                # Antarmuka Desktop JavaFX (VoltExpressApp, Launcher)
│   │   │           ├── components/    # Komponen bersama (IkonSvg, StatusBadge, StatCard, PanelPesan, NavigasiContext)
│   │   │           └── pages/         # Setiap halaman memiliki direktori sendiri:
│   │   │               ├── beranda/   # HalamanBeranda
│   │   │               ├── stasiun/   # HalamanStasiun (Stasiun, Charger, Cek Slot, Estimasi, Reservasi)
│   │   │               ├── peta/      # HalamanPeta (Peta koordinat, Nominatim OSM, jarak terdekat)
│   │   │               ├── reservasi/ # HalamanReservasi (Status, Catat kWh Aktual, Pembatalan)
│   │   │               ├── pembayaran/# HalamanPembayaran (Menu khusus Simulasi Pembayaran)
│   │   │               ├── kendaraan/ # HalamanKendaraan (CRUD Data Kendaraan)
│   │   │               ├── riwayat/   # HalamanRiwayat (Riwayat & Perbandingan Estimasi vs Aktual)
│   │   │               └── admin/     # HalamanAdmin (Kelola Stasiun, Koordinat, Charger, Tarif, Status)
│   │   │       └── web/               # Server Lokal & Peta (VoltExpressWebServer, JsonLite)
│   │   └── resources/voltexpress/
│   │       ├── ui/voltexpress.css     # Tema visual JavaFX Clean Nordic EV Mobility
│   │       └── web/                   # UI Web Desktop, Peta Leaflet/OSM, & UI Responsif Android
│   └── test/java/voltexpress/         # Tes otomatis JUnit 5
└── .voltexpress/voltexpress-data.ser  # Penyimpanan lokal otomatis (terbentuk saat aplikasi berjalan)
```

---

## Perintah Build, Uji, dan Menjalankan Aplikasi

### 1. Menjalankan Pengujian Otomatis
Windows (PowerShell / CMD):
```powershell
.\mvnw.cmd test
```
Linux / macOS:
```bash
./mvnw test
```

### 2. Menjalankan Antarmuka Desktop JavaFX
```powershell
.\mvnw.cmd javafx:run
```

### 3. Menjalankan Antarmuka CLI
```powershell
.\mvnw.cmd -q compile exec:java
```

### 4. Menjalankan Pratinjau Web Lokal (`http://localhost:8080`)
```powershell
.\mvnw.cmd -q compile exec:java "-Dexec.mainClass=voltexpress.app.web.VoltExpressWebServer"
```
Lalu buka `http://localhost:8080` di browser.

---

## Aturan Bisnis & Kebijakan Demo yang Dipilih

Karena proposal belum menetapkan nominal tarif, daftar status rinci, metode pembayaran, kebijakan durasi, dan mekanisme pencatatan kWh aktual, proyek ini menetapkan aturan demo yang konsisten di CLI maupun JavaFX:

1. **Perhitungan & Pembulatan Biaya**: Seluruh tarif dan energi menggunakan `BigDecimal`. Biaya dihitung dari `energi (kWh) × tarifPerKwh` dengan pembulatan **rupiah bulat terdekat (`RoundingMode.HALF_UP`, skala 0)**.
2. **Kebijakan Durasi Reservasi**: Waktu selesai harus setelah waktu mulai, dengan durasi **minimal 15 menit** dan **maksimal 12 jam**.
3. **Aturan Benturan & Slot Berurutan**: Dua reservasi `AKTIF` pada charger yang sama tidak boleh bertumpang tindih (`mulai < akhir && selesai > awal`), termasuk saat permintaan masuk bersamaan (`synchronized` di `VoltExpressService`). Slot **berurutan** diizinkan ketika satu reservasi berakhir tepat saat reservasi berikutnya dimulai (mis. `10:00–11:00` lalu `11:00–12:00`).
4. **Isolasi Tarif Historis**: Saat reservasi dibuat, `tarifPerKwh` charger dikunci (*snapshot*) pada `Reservasi`, lalu disalin ke `Transaksi`. Jika Admin mengubah tarif charger di kemudian hari, tarif dan total transaksi maupun reservasi lama tidak ikut berubah.
5. **Status Charger**: `OPERASIONAL` dan `NONAKTIF`. Charger `NONAKTIF` ditolak saat cek ketersediaan maupun saat pembuatan reservasi.
6. **Status Reservasi**: `AKTIF`, `SELESAI`, dan `DIBATALKAN`. Pembatalan hanya diizinkan dari status `AKTIF` dengan konfirmasi pengguna, dan langsung membebaskan slot.
7. **Pencatatan Energi Aktual & Estimasi**: Sebelum reservasi, pengguna dapat menghitung **Estimasi** biaya dari `targetKwh`. Untuk menyelesaikan pengisian pada demo, pengguna memilih reservasi `AKTIF` lalu memasukkan **energi aktual (kWh)** yang terpakai; aplikasi menampilkan **Estimasi Awal** dan **Biaya Aktual** secara terpisah.
8. **Simulasi Pembayaran & Anti-Bayar Ganda**: Status pembayaran terdiri atas `BELUM_DIBAYAR` dan `LUNAS` dengan pilihan metode demo (`QRIS (Simulasi)`, `Virtual Account (Simulasi)`, `E-Wallet (Simulasi)`, `Kartu Debit (Simulasi)`). Transaksi `LUNAS` ditolak jika dicoba dibayar ulang.
9. **Kepemilikan Data & Penghapusan Kendaraan**: Seluruh mutasi di `VoltExpressService` memverifikasi kepemilikan `pelangganId` atau hak akses `adminId`. Kendaraan yang masih memiliki reservasi `AKTIF` tidak boleh dihapus; jika tidak ada reservasi aktif, kendaraan diarsipkan dari daftar aktif sehingga referensi pada reservasi dan riwayat transaksi lama tetap terjaga.
10. **Data Contoh Berlabel & Penyimpanan Lokal**: Saat berkas `.voltexpress/voltexpress-data.ser` belum ada, aplikasi otomatis mengisi data contoh berlabel `[Contoh]` (2 Pelanggan, 1 Admin, 10 Stasiun SPKLU Jabodetabek berkoordinat peta, 22 Charger, 3 Kendaraan, 4 Reservasi, 3 Transaksi, 3 Pembayaran) dan menyimpannya secara atomik pada setiap perubahan.

---

## Panduan Demo Singkat

### Skenario Pelanggan (JavaFX & CLI)
1. Masuk sebagai **Farhan Aditya [Contoh] (`PLG-001`)**.
2. Buka **Stasiun & Charger**, cari mis. `Senayan`, pilih `SPKLU VoltExpress Senayan [Contoh]`, lalu pilih charger `CHG-01` (`OPERASIONAL`, `Rp 2.800/kWh`).
3. Uji **Cek Ketersediaan**: periksa slot bentrok dengan jadwal `RSV-003` (`besok 10:00–11:00`), lalu uji slot berurutan (`11:00–12:00`).
4. Masukkan target `25` kWh untuk melihat kotak **Estimasi**, pilih kendaraan `Hyundai Ioniq 5 (B 1512 EV)`, lalu klik **Buat Reservasi Slot**.
5. Buka **Reservasi Saya**, pilih reservasi `AKTIF`, klik **Catat Energi Aktual & Selesaikan**, lalu masukkan mis. `22.5` kWh.
6. Buka **Riwayat & Bayar**, lihat perbandingan **Estimasi Awal** vs **Biaya Aktual**, klik **Simulasi Pembayaran**, pilih metode (mis. `QRIS (Simulasi)`), lalu pastikan status berubah menjadi `LUNAS` dan tombol bayar ulang dinonaktifkan.
7. Uji **Kendaraan Saya** (tambah/ubah/hapus kendaraan) serta pembatalan reservasi `AKTIF` (dengan konfirmasi) untuk memastikan slot kembali tersedia.

### Skenario Admin (JavaFX & CLI)
1. Ubah **Mode Pengguna** di sidebar (atau menu CLI) menjadi **Admin SPKLU (`ADM-001`)**.
2. Pada **Panel Admin SPKLU**, klik **+ Tambah Stasiun** atau **Ubah Stasiun**.
3. Tambah atau ubah unit charger (jenis & tarif per kWh), lalu uji tombol **Nonaktifkan / Aktifkan** pada charger (mis. `CHG-01`).
4. Kembali ke mode **Pelanggan** untuk memverifikasi bahwa charger `NONAKTIF` tidak bisa dipesan dan transaksi lama tetap mempertahankan tarif historisnya.

---

## Ringkasan Hasil Uji Terverifikasi

Dijalankan dengan `.\mvnw.cmd test` (JUnit Jupiter 5.14.3 pada JDK 27.0.1):
- `voltexpress.ModelValidasiTest`: 4 tes lulus (0 gagal, 0 error, 0 dilewati)
- `voltexpress.VoltExpressCliTest`: 1 tes integrasi CLI + persistensi lulus (0 gagal, 0 error, 0 dilewati)
- `voltexpress.VoltExpressServiceTest`: 6 tes end-to-end lulus (alur lengkap + persistensi, bentrok/berurutan/nonaktif/pembatalan, reservasi konkuren 2 thread, isolasi tarif historis, hak akses kepemilikan & hapus kendaraan aman, admin CRUD + validasi)
- `voltexpress.VoltExpressWebServerTest`: 1 tes integrasi HTTP localhost & API bisnis lulus (0 gagal, 0 error, 0 dilewati)
- **Total: 12 tes dijalankan, 12 lulus, 0 gagal, 0 error, 0 dilewati.**
