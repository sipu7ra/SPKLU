package voltexpress.app.cli;

import voltexpress.model.Admin;
import voltexpress.model.Charger;
import voltexpress.model.Kendaraan;
import voltexpress.model.Pelanggan;
import voltexpress.model.Pembayaran;
import voltexpress.model.Reservasi;
import voltexpress.model.StasiunSPKLU;
import voltexpress.model.Transaksi;
import voltexpress.service.FormatUtils;
import voltexpress.service.HasilKetersediaan;
import voltexpress.service.RingkasanReservasi;
import voltexpress.service.RingkasanTransaksi;
import voltexpress.service.VoltExpressService;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Antarmuka kedua VoltExpress berbasis Command Line Interface (CLI).
 * Terhubung langsung ke VoltExpressService sehingga seluruh aturan bisnis sama dengan JavaFX.
 */
public final class VoltExpressCli {
    private final VoltExpressService service;
    private final CliInput input;
    private final PrintStream out;

    private Pelanggan pelangganAktif;
    private Admin adminAktif;

    public VoltExpressCli(VoltExpressService service, BufferedReader reader, PrintStream out) {
        this.service = service;
        this.input = new CliInput(reader, out);
        this.out = out;
    }

    public static void main(String[] args) {
        VoltExpressService service = new VoltExpressService();
        BufferedReader reader = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        new VoltExpressCli(service, reader, System.out).jalankan();
    }

    public void jalankan() {
        cetakHeader();
        if (!pilihPeranAwal()) {
            out.println("Terima kasih telah menggunakan VoltExpress.");
            return;
        }

        boolean berjalan = true;
        while (berjalan) {
            if (adminAktif != null) {
                berjalan = menuAdmin();
            } else {
                berjalan = menuPelanggan();
            }
        }
        out.println("\nSesi selesai. Data tersimpan aman di: " + service.getLokasiPenyimpanan());
    }

    private void cetakHeader() {
        out.println("============================================================");
        out.println("  VOLTEXPRESS — Layanan Pengisian Daya Mobil Listrik (SPKLU)");
        out.println("  Proyek PBO Kelompok 5 | Antarmuka CLI");
        out.println("============================================================");
    }

    private boolean pilihPeranAwal() {
        out.println("\nPilih Mode Pengguna:");
        out.println("  1. Masuk sebagai Pelanggan (Pemilik Mobil Listrik)");
        out.println("  2. Masuk sebagai Admin SPKLU");
        out.println("  0. Keluar");
        int pilih = input.bacaPilihan("Pilihan [0-2]: ", 0, 2);
        if (pilih == 0) {
            return false;
        }
        if (pilih == 1) {
            pilihAkunPelanggan();
        } else {
            pilihAkunAdmin();
        }
        return true;
    }

    private void pilihAkunPelanggan() {
        List<Pelanggan> daftar = service.daftarPelanggan();
        out.println("\n--- Pilih Akun Pelanggan ---");
        for (int i = 0; i < daftar.size(); i++) {
            Pelanggan p = daftar.get(i);
            out.printf("  %d. %s [%s] — %s%n", i + 1, p.getNama(), p.getId(), p.getEmail());
        }
        out.printf("  %d. Daftar Pelanggan Baru%n", daftar.size() + 1);
        int pilih = input.bacaPilihan("Pilih akun: ", 1, daftar.size() + 1);
        if (pilih <= daftar.size()) {
            pelangganAktif = daftar.get(pilih - 1);
        } else {
            String nama = input.bacaWajib("Nama lengkap: ");
            String email = input.bacaWajib("Email: ");
            try {
                pelangganAktif = service.daftarPelangganBaru(nama, email);
                out.println("  [OK] Akun baru dibuat: " + pelangganAktif.getId());
            } catch (RuntimeException e) {
                out.println("  [GAGAL] " + e.getMessage());
                pelangganAktif = daftar.getFirst();
            }
        }
        adminAktif = null;
    }

    private void pilihAkunAdmin() {
        List<Admin> daftar = service.daftarAdmin();
        adminAktif = daftar.getFirst();
        pelangganAktif = null;
        out.println("\n[INFO] Masuk sebagai Admin: " + adminAktif.getNama() + " (" + adminAktif.getId() + ")");
    }

    // ==================== MENU PELANGGAN ====================

    private boolean menuPelanggan() {
        out.println("\n------------------------------------------------------------");
        out.println("PELANGGAN AKTIF: " + pelangganAktif.getNama() + " (" + pelangganAktif.getId() + ")");
        out.println("  1. Daftar Stasiun SPKLU & Charger");
        out.println("  2. Cek Ketersediaan Charger & Estimasi Biaya");
        out.println("  3. Reservasi Slot Pengisian Daya");
        out.println("  4. Status Reservasi Saya (Selesaikan / Batalkan)");
        out.println("  5. Pembayaran (Simulasi Pembayaran Tagihan)");
        out.println("  6. Riwayat Transaksi");
        out.println("  7. Kelola Data Kendaraan Saya");
        out.println("  8. Ganti Akun / Pindah ke Mode Admin");
        out.println("  0. Keluar");
        int pilih = input.bacaPilihan("Pilih menu [0-8]: ", 0, 8);
        try {
            switch (pilih) {
                case 1 -> alurLihatStasiunDanCharger();
                case 2 -> alurCekKetersediaanDanEstimasi();
                case 3 -> alurBuatReservasi();
                case 4 -> alurStatusReservasi();
                case 5 -> alurPembayaran();
                case 6 -> alurRiwayatDanPembayaran();
                case 7 -> alurKelolaKendaraan();
                case 8 -> {
                    return pilihPeranAwal();
                }
                case 0 -> {
                    return false;
                }
            }
        } catch (RuntimeException e) {
            out.println("\n  [PERINGATAN] " + e.getMessage());
        }
        return true;
    }

    private void alurLihatStasiunDanCharger() {
        String cari = input.bacaTeks("Cari stasiun (nama/lokasi, kosong = semua): ");
        List<StasiunSPKLU> stasiunList = service.daftarStasiun(cari);
        if (stasiunList.isEmpty()) {
            out.println("  Tidak ada stasiun yang cocok.");
            return;
        }
        out.println("\n=== DAFTAR STASIUN SPKLU ===");
        for (int i = 0; i < stasiunList.size(); i++) {
            StasiunSPKLU st = stasiunList.get(i);
            List<Charger> chargers = service.daftarChargerStasiun(st.getId());
            long operasional = chargers.stream().filter(Charger::isTersedia).count();
            out.printf("  %d. [%s] %s%n     Lokasi: %s | Charger operasional: %d/%d%n",
                    i + 1, st.getId(), st.getNama(), st.getLokasi(), operasional, chargers.size());
        }
        int idx = input.bacaPilihan("Pilih nomor stasiun untuk lihat charger (0 = kembali): ", 0, stasiunList.size());
        if (idx == 0) {
            return;
        }
        StasiunSPKLU dipilih = stasiunList.get(idx - 1);
        tampilkanChargerStasiun(dipilih);
    }

    private List<Charger> tampilkanChargerStasiun(StasiunSPKLU stasiun) {
        List<Charger> chargers = service.daftarChargerStasiun(stasiun.getId());
        out.println("\n=== CHARGER DI " + stasiun.getNama().toUpperCase() + " ===");
        if (chargers.isEmpty()) {
            out.println("  Belum ada unit charger pada stasiun ini.");
            return chargers;
        }
        for (int i = 0; i < chargers.size(); i++) {
            Charger c = chargers.get(i);
            out.printf("  %d. [%s] %s | Tarif: %s/kWh | Status: %s%n",
                    i + 1, c.getId(), c.getJenis(), FormatUtils.rupiah(c.getTarifPerKwh()), c.getStatus().getLabel());
        }
        return chargers;
    }

    private Charger pilihStasiunDanCharger() {
        List<StasiunSPKLU> stasiunList = service.daftarStasiun("");
        if (stasiunList.isEmpty()) {
            throw new IllegalStateException("Belum ada stasiun SPKLU terdaftar.");
        }
        out.println("\nPilih Stasiun SPKLU:");
        for (int i = 0; i < stasiunList.size(); i++) {
            StasiunSPKLU st = stasiunList.get(i);
            out.printf("  %d. [%s] %s (%s)%n", i + 1, st.getId(), st.getNama(), st.getLokasi());
        }
        int idxSt = input.bacaPilihan("Nomor stasiun: ", 1, stasiunList.size());
        List<Charger> chargers = tampilkanChargerStasiun(stasiunList.get(idxSt - 1));
        if (chargers.isEmpty()) {
            throw new IllegalStateException("Stasiun belum memiliki charger.");
        }
        int idxCh = input.bacaPilihan("Pilih nomor charger: ", 1, chargers.size());
        return chargers.get(idxCh - 1);
    }

    private void alurCekKetersediaanDanEstimasi() {
        Charger charger = pilihStasiunDanCharger();
        List<Reservasi> jadwal = service.jadwalAktifCharger(charger.getId());
        if (!jadwal.isEmpty()) {
            out.println("\nJadwal Aktif Saat Ini pada " + charger.getId() + ":");
            for (Reservasi r : jadwal) {
                out.println("  - " + FormatUtils.rentangWaktu(r.getMulai(), r.getSelesai()) + " (" + r.getId() + ")");
            }
        }
        LocalDateTime[] rentang = input.bacaRentangWaktu();
        HasilKetersediaan hasil = service.cekKetersediaan(charger.getId(), rentang[0], rentang[1]);
        out.println("\n[STATUS KETERSEDIAAN] " + (hasil.tersedia() ? "TERSEDIA" : "TIDAK TERSEDIA"));
        out.println("  Keterangan: " + hasil.pesan());

        if (input.konfirmasi("Hitung Estimasi biaya berdasarkan target kWh?")) {
            BigDecimal targetKwh = input.bacaDesimalPositif("Target energi (kWh): ");
            BigDecimal estimasi = service.estimasiBiaya(charger.getId(), targetKwh);
            out.println("  [ESTIMASI] Target " + FormatUtils.kwh(targetKwh)
                    + " x " + FormatUtils.rupiah(charger.getTarifPerKwh()) + "/kWh"
                    + " = Estimasi " + FormatUtils.rupiah(estimasi) + " (pembulatan HALF_UP)");
        }
    }

    private void alurBuatReservasi() {
        List<Kendaraan> kendaraanList = service.daftarKendaraanPelanggan(pelangganAktif.getId());
        if (kendaraanList.isEmpty()) {
            out.println("  [!] Anda belum memiliki kendaraan. Tambahkan kendaraan terlebih dahulu di menu 7.");
            return;
        }
        out.println("\n=== BUAT RESERVASI SLOT ===");
        out.println("Pilih Kendaraan Anda:");
        for (int i = 0; i < kendaraanList.size(); i++) {
            Kendaraan k = kendaraanList.get(i);
            out.printf("  %d. [%s] %s%n", i + 1, k.getId(), k.getLabelRingkas());
        }
        Kendaraan kendaraan = kendaraanList.get(input.bacaPilihan("Nomor kendaraan: ", 1, kendaraanList.size()) - 1);
        Charger charger = pilihStasiunDanCharger();
        LocalDateTime[] rentang = input.bacaRentangWaktu();

        BigDecimal targetKwh = input.bacaDesimalPositif("Target pengisian untuk Estimasi (kWh): ");
        BigDecimal estimasi = service.estimasiBiaya(charger.getId(), targetKwh);
        out.println("\n--- Ringkasan Sebelum Konfirmasi ---");
        out.println("  Kendaraan : " + kendaraan.getLabelRingkas());
        out.println("  Charger   : " + charger.getId() + " (" + charger.getJenis() + ")");
        out.println("  Tarif     : " + FormatUtils.rupiah(charger.getTarifPerKwh()) + "/kWh");
        out.println("  Waktu     : " + FormatUtils.rentangWaktu(rentang[0], rentang[1]));
        out.println("  Estimasi  : " + FormatUtils.rupiah(estimasi) + " (perkiraan untuk " + FormatUtils.kwh(targetKwh) + ")");

        if (!input.konfirmasi("Simpan reservasi ini?")) {
            out.println("  Reservasi dibatalkan oleh pengguna.");
            return;
        }
        Reservasi r = service.buatReservasi(
                pelangganAktif.getId(),
                charger.getId(),
                kendaraan.getId(),
                rentang[0],
                rentang[1],
                targetKwh);
        out.println("  [BERHASIL] Reservasi " + r.getId() + " tersimpan dengan status " + r.getStatus().getLabel() + ".");
    }

    private void alurStatusReservasi() {
        List<RingkasanReservasi> daftar = service.daftarReservasiPelanggan(pelangganAktif.getId(), null);
        if (daftar.isEmpty()) {
            out.println("\n  Anda belum memiliki reservasi.");
            return;
        }
        out.println("\n=== STATUS RESERVASI SAYA ===");
        for (int i = 0; i < daftar.size(); i++) {
            RingkasanReservasi rr = daftar.get(i);
            Reservasi r = rr.reservasi();
            String namaSt = rr.stasiun() == null ? "-" : rr.stasiun().getNama();
            String jenisCh = rr.charger() == null ? r.getChargerId() : rr.charger().getJenis();
            out.printf("  %d. [%s] Status: %s | %s%n     %s — %s | Kendaraan: %s%n     Tarif terkunci: %s/kWh | Estimasi: %s%n",
                    i + 1,
                    r.getId(),
                    r.getStatus().getLabel(),
                    FormatUtils.rentangWaktu(r.getMulai(), r.getSelesai()),
                    namaSt,
                    jenisCh,
                    r.getKendaraanLabel(),
                    FormatUtils.rupiah(r.getTarifPerKwh()),
                    r.getEstimasiBiaya() == null ? "-" : FormatUtils.rupiah(r.getEstimasiBiaya()));
            if (rr.transaksi() != null && rr.pembayaran() != null) {
                out.printf("     Transaksi %s: Aktual %s -> %s (%s)%n",
                        rr.transaksi().getId(),
                        FormatUtils.kwh(rr.transaksi().getEnergiKwh()),
                        FormatUtils.rupiah(rr.transaksi().getTotal()),
                        rr.pembayaran().getStatus().getLabel());
            }
        }
        int idx = input.bacaPilihan("Pilih nomor reservasi untuk tindakan (0 = kembali): ", 0, daftar.size());
        if (idx == 0) {
            return;
        }
        RingkasanReservasi dipilih = daftar.get(idx - 1);
        Reservasi res = dipilih.reservasi();
        if (res.getStatus() == Reservasi.Status.AKTIF) {
            out.println("\nTindakan tersedia untuk reservasi AKTIF " + res.getId() + ":");
            out.println("  1. Catat Energi Aktual (kWh) & Selesaikan Pengisian");
            out.println("  2. Batalkan Reservasi");
            out.println("  0. Kembali");
            int aksi = input.bacaPilihan("Pilih tindakan: ", 0, 2);
            if (aksi == 1) {
                BigDecimal aktual = input.bacaDesimalPositif("Masukkan energi aktual terpakai (kWh): ");
                RingkasanTransaksi rt = service.selesaikanPengisian(pelangganAktif.getId(), res.getId(), aktual);
                Transaksi t = rt.transaksi();
                out.println("\n  [SELESAI] Pengisian selesai & transaksi " + t.getId() + " dibuat.");
                out.println("  Estimasi Awal : " + FormatUtils.rupiah(t.getEstimasiBiaya())
                        + " (" + FormatUtils.kwh(t.getTargetEstimasiKwh()) + ")");
                out.println("  Biaya Aktual  : " + FormatUtils.rupiah(t.getTotal())
                        + " (" + FormatUtils.kwh(t.getEnergiKwh()) + " x " + FormatUtils.rupiah(t.getTarifPerKwh()) + ")");
                out.println("  Status Bayar  : " + rt.pembayaran().getStatus().getLabel());
            } else if (aksi == 2) {
                if (input.konfirmasi("Yakin batalkan reservasi " + res.getId() + "? Slot akan langsung dibebaskan")) {
                    service.batalkanReservasi(pelangganAktif.getId(), res.getId());
                    out.println("  [BERHASIL] Reservasi " + res.getId() + " dibatalkan dan slot dibebaskan.");
                }
            }
        } else {
            out.println("  Reservasi berstatus " + res.getStatus().getLabel()
                    + ". Gunakan menu 5 untuk melihat riwayat transaksi atau melakukan pembayaran.");
        }
    }

    private void alurPembayaran() {
        List<RingkasanTransaksi> belumBayar = service.daftarRiwayatTransaksi(
                pelangganAktif.getId(), Pembayaran.Status.BELUM_DIBAYAR, "");
        out.println("\n=== MENU PEMBAYARAN (SIMULASI PEMBAYARAN) ===");
        if (belumBayar.isEmpty()) {
            out.println("  Tidak ada tagihan yang menunggu pembayaran. Semua transaksi sudah LUNAS.");
            return;
        }
        for (int i = 0; i < belumBayar.size(); i++) {
            RingkasanTransaksi rt = belumBayar.get(i);
            Transaksi t = rt.transaksi();
            out.printf("  %d. [%s] %s (%s) — Tagihan: %s%n",
                    i + 1, t.getId(), t.getNamaStasiun(),
                    FormatUtils.kwh(t.getEnergiKwh()), FormatUtils.rupiah(t.getTotal()));
        }
        int idx = input.bacaPilihan("Pilih nomor tagihan untuk dibayar (0 = kembali): ", 0, belumBayar.size());
        if (idx == 0) {
            return;
        }
        prosesBayarTransaksi(belumBayar.get(idx - 1));
    }

    private void prosesBayarTransaksi(RingkasanTransaksi dipilih) {
        out.println("\n=== SIMULASI PEMBAYARAN ===");
        if (dipilih.pembayaran().isLunas()) {
            out.println("  [INFO] Transaksi " + dipilih.transaksi().getId()
                    + " sudah LUNAS. Sistem mencegah pembayaran ganda.");
            return;
        }
        out.println("  Tagihan : " + FormatUtils.rupiah(dipilih.pembayaran().getJumlah()));
        Pembayaran.MetodePembayaran[] metodeList = Pembayaran.MetodePembayaran.values();
        for (int i = 0; i < metodeList.length; i++) {
            out.printf("  %d. %s%n", i + 1, metodeList[i].getLabel());
        }
        Pembayaran.MetodePembayaran metode =
                metodeList[input.bacaPilihan("Pilih metode Simulasi Pembayaran: ", 1, metodeList.length) - 1];
        if (!input.konfirmasi("Proses Simulasi Pembayaran sebesar "
                + FormatUtils.rupiah(dipilih.pembayaran().getJumlah()) + "?")) {
            return;
        }
        Pembayaran hasil = service.prosesSimulasiPembayaran(
                pelangganAktif.getId(), dipilih.transaksi().getId(), metode);
        out.println("  [BERHASIL] Simulasi Pembayaran selesai! ID: " + hasil.getIdPembayaran()
                + " | Status: " + hasil.getStatus().getLabel());
    }

    private void alurRiwayatDanPembayaran() {
        List<RingkasanTransaksi> riwayat = service.daftarRiwayatTransaksi(pelangganAktif.getId(), null, "");
        if (riwayat.isEmpty()) {
            out.println("\n  Belum ada riwayat transaksi.");
            return;
        }
        out.println("\n=== RIWAYAT TRANSAKSI ===");
        for (int i = 0; i < riwayat.size(); i++) {
            RingkasanTransaksi rt = riwayat.get(i);
            Transaksi t = rt.transaksi();
            Pembayaran p = rt.pembayaran();
            out.printf("  %d. [%s] %s | %s%n     Kendaraan: %s | Waktu: %s%n     Estimasi: %s (%s) | Aktual: %s (%s @ %s/kWh)%n     Status Pembayaran: %s%s%n",
                    i + 1,
                    t.getId(),
                    t.getNamaStasiun(),
                    t.getJenisCharger(),
                    t.getKendaraanLabel(),
                    FormatUtils.waktu(t.getDibuat()),
                    FormatUtils.rupiah(t.getEstimasiBiaya()),
                    FormatUtils.kwh(t.getTargetEstimasiKwh()),
                    FormatUtils.rupiah(t.getTotal()),
                    FormatUtils.kwh(t.getEnergiKwh()),
                    FormatUtils.rupiah(t.getTarifPerKwh()),
                    p.getStatus().getLabel(),
                    p.isLunas() ? " via " + p.getMetode().getLabel() + " pada " + FormatUtils.waktu(p.getWaktu()) : "");
        }
        int idx = input.bacaPilihan("Pilih nomor transaksi untuk Simulasi Pembayaran (0 = kembali): ", 0, riwayat.size());
        if (idx == 0) {
            return;
        }
        prosesBayarTransaksi(riwayat.get(idx - 1));
    }

    private void alurKelolaKendaraan() {
        boolean lanjut = true;
        while (lanjut) {
            List<Kendaraan> daftar = service.daftarKendaraanPelanggan(pelangganAktif.getId());
            out.println("\n=== DATA KENDARAAN SAYA ===");
            if (daftar.isEmpty()) {
                out.println("  Belum ada kendaraan aktif.");
            } else {
                for (int i = 0; i < daftar.size(); i++) {
                    Kendaraan k = daftar.get(i);
                    out.printf("  %d. [%s] %s — Plat: %s%n", i + 1, k.getId(), k.getMerek(), k.getPlat());
                }
            }
            out.println("  1. Tambah Kendaraan");
            out.println("  2. Ubah Kendaraan");
            out.println("  3. Hapus Kendaraan");
            out.println("  0. Kembali");
            int pilih = input.bacaPilihan("Pilihan [0-3]: ", 0, 3);
            try {
                switch (pilih) {
                    case 1 -> {
                        String merek = input.bacaWajib("Merek/model mobil listrik: ");
                        String plat = input.bacaWajib("Nomor polisi: ");
                        Kendaraan k = service.tambahKendaraan(pelangganAktif.getId(), merek, plat);
                        out.println("  [BERHASIL] Kendaraan ditambahkan: " + k.getLabelRingkas());
                    }
                    case 2 -> {
                        if (daftar.isEmpty()) {
                            out.println("  Tidak ada kendaraan untuk diubah.");
                            break;
                        }
                        int idx = input.bacaPilihan("Nomor kendaraan yang diubah: ", 1, daftar.size());
                        String merek = input.bacaWajib("Merek/model baru: ");
                        String plat = input.bacaWajib("Nomor polisi baru: ");
                        Kendaraan k = service.ubahKendaraan(pelangganAktif.getId(), daftar.get(idx - 1).getId(), merek, plat);
                        out.println("  [BERHASIL] Data kendaraan diperbarui: " + k.getLabelRingkas());
                    }
                    case 3 -> {
                        if (daftar.isEmpty()) {
                            out.println("  Tidak ada kendaraan untuk dihapus.");
                            break;
                        }
                        int idx = input.bacaPilihan("Nomor kendaraan yang dihapus: ", 1, daftar.size());
                        Kendaraan target = daftar.get(idx - 1);
                        if (input.konfirmasi("Hapus " + target.getLabelRingkas() + "? (Referensi riwayat tetap dijaga)")) {
                            service.hapusKendaraan(pelangganAktif.getId(), target.getId());
                            out.println("  [BERHASIL] Kendaraan dihapus dari daftar aktif.");
                        }
                    }
                    case 0 -> lanjut = false;
                }
            } catch (RuntimeException e) {
                out.println("  [GAGAL] " + e.getMessage());
            }
        }
    }

    // ==================== MENU ADMIN ====================

    private boolean menuAdmin() {
        out.println("\n------------------------------------------------------------");
        out.println("ADMIN AKTIF: " + adminAktif.getNama() + " (" + adminAktif.getId() + ")");
        out.println("  1. Daftar Stasiun & Charger");
        out.println("  2. Tambah Stasiun SPKLU");
        out.println("  3. Ubah Data Stasiun SPKLU");
        out.println("  4. Tambah Charger pada Stasiun");
        out.println("  5. Ubah Jenis / Tarif / Status Charger");
        out.println("  6. Ubah Status Operasional Charger (Cepat)");
        out.println("  7. Pantau Seluruh Reservasi & Transaksi");
        out.println("  8. Pulihkan Data Awal");
        out.println("  9. Beralih ke Mode Pelanggan");
        out.println("  0. Keluar");
        int pilih = input.bacaPilihan("Pilih menu [0-9]: ", 0, 9);
        try {
            switch (pilih) {
                case 1 -> adminLihatSemua();
                case 2 -> adminTambahStasiun();
                case 3 -> adminUbahStasiun();
                case 4 -> adminTambahCharger();
                case 5 -> adminUbahCharger();
                case 6 -> adminToggleStatusCharger();
                case 7 -> adminPantauOperasional();
                case 8 -> {
                    if (input.konfirmasi("Pulihkan seluruh data ke pengaturan awal?")) {
                        service.resetDataContoh(adminAktif.getId());
                        out.println("  [BERHASIL] Data awal dipulihkan.");
                    }
                }
                case 9 -> {
                    return pilihPeranAwal();
                }
                case 0 -> {
                    return false;
                }
            }
        } catch (RuntimeException e) {
            out.println("\n  [PERINGATAN] " + e.getMessage());
        }
        return true;
    }

    private void adminLihatSemua() {
        out.println("\n=== SEMUA STASIUN & CHARGER ===");
        for (StasiunSPKLU st : service.daftarStasiun("")) {
            out.printf("[%s] %s — %s%n", st.getId(), st.getNama(), st.getLokasi());
            for (Charger c : service.daftarChargerStasiun(st.getId())) {
                out.printf("   • [%s] %s | %s/kWh | %s%n",
                        c.getId(), c.getJenis(), FormatUtils.rupiah(c.getTarifPerKwh()), c.getStatus().getLabel());
            }
        }
    }

    private void adminTambahStasiun() {
        String nama = input.bacaWajib("Nama stasiun baru: ");
        String lokasi = input.bacaWajib("Lokasi/alamat stasiun: ");
        StasiunSPKLU st = service.tambahStasiun(adminAktif.getId(), nama, lokasi);
        out.println("  [BERHASIL] Stasiun ditambahkan: [" + st.getId() + "] " + st.getNama());
    }

    private void adminUbahStasiun() {
        List<StasiunSPKLU> daftar = service.daftarStasiun("");
        for (int i = 0; i < daftar.size(); i++) {
            out.printf("  %d. [%s] %s (%s)%n", i + 1, daftar.get(i).getId(), daftar.get(i).getNama(), daftar.get(i).getLokasi());
        }
        StasiunSPKLU st = daftar.get(input.bacaPilihan("Pilih stasiun: ", 1, daftar.size()) - 1);
        String namaBaru = input.bacaWajib("Nama baru: ");
        String lokasiBaru = input.bacaWajib("Lokasi baru: ");
        StasiunSPKLU hasil = service.ubahStasiun(adminAktif.getId(), st.getId(), namaBaru, lokasiBaru);
        out.println("  [BERHASIL] Stasiun diperbarui: " + hasil.getNama());
    }

    private void adminTambahCharger() {
        List<StasiunSPKLU> daftar = service.daftarStasiun("");
        for (int i = 0; i < daftar.size(); i++) {
            out.printf("  %d. [%s] %s%n", i + 1, daftar.get(i).getId(), daftar.get(i).getNama());
        }
        StasiunSPKLU st = daftar.get(input.bacaPilihan("Pilih stasiun tujuan: ", 1, daftar.size()) - 1);
        String jenis = input.bacaWajib("Jenis charger (contoh: DC Fast CCS2 60 kW): ");
        BigDecimal tarif = input.bacaDesimalPositif("Tarif per kWh (Rp): ");
        Charger c = service.tambahCharger(adminAktif.getId(), st.getId(), jenis, tarif, Charger.Status.OPERASIONAL);
        out.println("  [BERHASIL] Charger ditambahkan: [" + c.getId() + "] " + c.getJenis());
    }

    private void adminUbahCharger() {
        List<Charger> semua = service.daftarSemuaCharger("", null);
        for (int i = 0; i < semua.size(); i++) {
            Charger c = semua.get(i);
            out.printf("  %d. [%s] (%s) %s | %s/kWh | %s%n",
                    i + 1, c.getId(), c.getStasiunId(), c.getJenis(),
                    FormatUtils.rupiah(c.getTarifPerKwh()), c.getStatus().getLabel());
        }
        Charger target = semua.get(input.bacaPilihan("Pilih charger: ", 1, semua.size()) - 1);
        String jenisBaru = input.bacaWajib("Jenis baru: ");
        BigDecimal tarifBaru = input.bacaDesimalPositif("Tarif per kWh baru (Rp): ");
        out.println("  1. OPERASIONAL | 2. NONAKTIF");
        Charger.Status statusBaru = input.bacaPilihan("Status baru: ", 1, 2) == 1
                ? Charger.Status.OPERASIONAL
                : Charger.Status.NONAKTIF;
        Charger hasil = service.ubahCharger(adminAktif.getId(), target.getId(), jenisBaru, tarifBaru, statusBaru);
        out.println("  [BERHASIL] Charger diperbarui: " + hasil);
    }

    private void adminToggleStatusCharger() {
        List<Charger> semua = service.daftarSemuaCharger("", null);
        for (int i = 0; i < semua.size(); i++) {
            Charger c = semua.get(i);
            out.printf("  %d. [%s] %s — Status saat ini: %s%n",
                    i + 1, c.getId(), c.getJenis(), c.getStatus().getLabel());
        }
        Charger target = semua.get(input.bacaPilihan("Pilih charger: ", 1, semua.size()) - 1);
        Charger.Status baru = target.isTersedia() ? Charger.Status.NONAKTIF : Charger.Status.OPERASIONAL;
        Charger hasil = service.ubahStatusCharger(adminAktif.getId(), target.getId(), baru);
        out.println("  [BERHASIL] Status " + hasil.getId() + " diubah menjadi " + hasil.getStatus().getLabel());
    }

    private void adminPantauOperasional() {
        List<RingkasanReservasi> semuaRes = service.daftarSemuaReservasiAdmin(adminAktif.getId());
        List<RingkasanTransaksi> semuaTrx = service.daftarSemuaTransaksiAdmin(adminAktif.getId());
        out.println("\n=== MONITORING ADMIN ===");
        out.println("Total Reservasi: " + semuaRes.size() + " | Total Transaksi: " + semuaTrx.size());
        for (RingkasanReservasi rr : semuaRes) {
            Reservasi r = rr.reservasi();
            out.printf("  • [%s] %s | Charger %s | %s | %s%n",
                    r.getId(), r.getStatus().getLabel(), r.getChargerId(),
                    r.getKendaraanLabel(), FormatUtils.rentangWaktu(r.getMulai(), r.getSelesai()));
        }
    }
}
