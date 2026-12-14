package voltexpress;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import voltexpress.model.Charger;
import voltexpress.model.Kendaraan;
import voltexpress.model.Pembayaran;
import voltexpress.model.Reservasi;
import voltexpress.model.StasiunSPKLU;
import voltexpress.service.HasilKetersediaan;
import voltexpress.service.RingkasanReservasi;
import voltexpress.service.RingkasanTransaksi;
import voltexpress.service.VoltExpressService;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.*;

class VoltExpressServiceTest {

    @TempDir
    Path tempDir;

    private VoltExpressService buatServiceBaru() {
        return new VoltExpressService(tempDir.resolve("voltexpress-test.ser"));
    }

    @Test
    void alurLengkapPelangganDariStasiunHinggaRiwayatDanPersistensi() {
        Path db = tempDir.resolve("persist.ser");
        VoltExpressService svc = new VoltExpressService(db);

        // 1. Daftar stasiun & charger
        List<StasiunSPKLU> hasilCari = svc.daftarStasiun("Senayan");
        assertEquals(1, hasilCari.size());
        StasiunSPKLU st = hasilCari.getFirst();
        List<Charger> chargers = svc.daftarChargerStasiun(st.getId());
        assertTrue(chargers.size() >= 3);

        // 11. Estimasi biaya sebelum reservasi
        BigDecimal estimasi = svc.estimasiBiaya("CHG-01", new BigDecimal("20"));
        assertEquals(new BigDecimal("56000"), estimasi); // 20 * 2800

        // 3 & 4. Cek ketersediaan & reservasi slot
        LocalDate lusa = LocalDate.now().plusDays(2);
        LocalDateTime mulai = lusa.atTime(13, 0);
        LocalDateTime selesai = lusa.atTime(14, 0);
        HasilKetersediaan cek = svc.cekKetersediaan("CHG-01", mulai, selesai);
        assertTrue(cek.tersedia());

        Reservasi res = svc.buatReservasi("PLG-001", "CHG-01", "KND-001", mulai, selesai, new BigDecimal("20"));
        assertEquals(Reservasi.Status.AKTIF, res.getStatus());
        assertEquals(new BigDecimal("56000"), res.getEstimasiBiaya());

        // 5. Selesaikan dengan energi aktual 18.5 kWh
        RingkasanTransaksi rt = svc.selesaikanPengisian("PLG-001", res.getId(), new BigDecimal("18.5"));
        assertEquals(new BigDecimal("51800"), rt.transaksi().getTotal()); // 18.5 * 2800
        assertEquals(new BigDecimal("56000"), rt.transaksi().getEstimasiBiaya());
        assertEquals(Pembayaran.Status.BELUM_DIBAYAR, rt.pembayaran().getStatus());

        // 6. Simulasi Pembayaran + cegah bayar ganda
        Pembayaran lunas = svc.prosesSimulasiPembayaran("PLG-001", rt.transaksi().getId(), Pembayaran.MetodePembayaran.VIRTUAL_ACCOUNT);
        assertEquals(Pembayaran.Status.LUNAS, lunas.getStatus());
        assertThrows(IllegalStateException.class, () ->
                svc.prosesSimulasiPembayaran("PLG-001", rt.transaksi().getId(), Pembayaran.MetodePembayaran.QRIS));

        // 7 & Persistensi setelah restart (buka ulang service dari file yang sama)
        VoltExpressService svcRestart = new VoltExpressService(db);
        List<RingkasanTransaksi> riwayat = svcRestart.daftarRiwayatTransaksi("PLG-001", Pembayaran.Status.LUNAS, rt.transaksi().getId());
        assertEquals(1, riwayat.size());
        assertEquals(new BigDecimal("51800"), riwayat.getFirst().transaksi().getTotal());
        assertEquals(Pembayaran.MetodePembayaran.VIRTUAL_ACCOUNT, riwayat.getFirst().pembayaran().getMetode());
    }

    @Test
    void bentrokSlotBerurutanChargerNonaktifDanPembatalanBebaskanSlot() {
        VoltExpressService svc = buatServiceBaru();
        LocalDate tgl = LocalDate.now().plusDays(3);

        // Reservasi 10:00 - 11:00
        Reservasi r1 = svc.buatReservasi("PLG-001", "CHG-02", "KND-001",
                tgl.atTime(10, 0), tgl.atTime(11, 0), new BigDecimal("15"));

        // Bentrok 10:30 - 11:30 ditolak
        assertFalse(svc.cekKetersediaan("CHG-02", tgl.atTime(10, 30), tgl.atTime(11, 30)).tersedia());
        assertThrows(IllegalStateException.class, () ->
                svc.buatReservasi("PLG-002", "CHG-02", "KND-003",
                        tgl.atTime(10, 30), tgl.atTime(11, 30), new BigDecimal("10")));

        // Slot berurutan 11:00 - 12:00 dan 09:00 - 10:00 diizinkan!
        Reservasi rSetelah = svc.buatReservasi("PLG-002", "CHG-02", "KND-003",
                tgl.atTime(11, 0), tgl.atTime(12, 0), new BigDecimal("10"));
        Reservasi rSebelum = svc.buatReservasi("PLG-001", "CHG-02", "KND-002",
                tgl.atTime(9, 0), tgl.atTime(10, 0), new BigDecimal("10"));
        assertEquals(Reservasi.Status.AKTIF, rSetelah.getStatus());
        assertEquals(Reservasi.Status.AKTIF, rSebelum.getStatus());

        // Charger NONAKTIF (CHG-03 pada data contoh) tidak boleh dipesan
        assertFalse(svc.cekKetersediaan("CHG-03", tgl.atTime(14, 0), tgl.atTime(15, 0)).tersedia());
        assertThrows(IllegalStateException.class, () ->
                svc.buatReservasi("PLG-001", "CHG-03", "KND-001",
                        tgl.atTime(14, 0), tgl.atTime(15, 0), new BigDecimal("10")));

        // Batalkan r1 -> slot 10:00 - 11:00 kembali tersedia; batal ulang ditolak
        Reservasi batal = svc.batalkanReservasi("PLG-001", r1.getId());
        assertEquals(Reservasi.Status.DIBATALKAN, batal.getStatus());
        assertThrows(IllegalStateException.class, () -> svc.batalkanReservasi("PLG-001", r1.getId()));
        assertTrue(svc.cekKetersediaan("CHG-02", tgl.atTime(10, 0), tgl.atTime(11, 0)).tersedia());

        Reservasi rPengganti = svc.buatReservasi("PLG-002", "CHG-02", "KND-003",
                tgl.atTime(10, 0), tgl.atTime(11, 0), new BigDecimal("12"));
        assertEquals(Reservasi.Status.AKTIF, rPengganti.getStatus());
    }

    @Test
    void reservasiKonkurenPadaChargerSamaHanyaSatuBerhasil() throws Exception {
        VoltExpressService svc = buatServiceBaru();
        LocalDate tgl = LocalDate.now().plusDays(4);
        LocalDateTime mulai = tgl.atTime(15, 0);
        LocalDateTime selesai = tgl.atTime(16, 0);

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch siap = new CountDownLatch(2);
        CountDownLatch tembak = new CountDownLatch(1);

        Callable<Boolean> task1 = () -> {
            siap.countDown();
            tembak.await();
            try {
                svc.buatReservasi("PLG-001", "CHG-04", "KND-001", mulai, selesai, new BigDecimal("20"));
                return true;
            } catch (IllegalStateException e) {
                return false;
            }
        };
        Callable<Boolean> task2 = () -> {
            siap.countDown();
            tembak.await();
            try {
                svc.buatReservasi("PLG-002", "CHG-04", "KND-003", mulai, selesai, new BigDecimal("20"));
                return true;
            } catch (IllegalStateException e) {
                return false;
            }
        };

        List<Future<Boolean>> futures = new ArrayList<>();
        futures.add(pool.submit(task1));
        futures.add(pool.submit(task2));
        siap.await();
        tembak.countDown();

        int sukses = 0;
        for (Future<Boolean> f : futures) {
            if (f.get()) {
                sukses++;
            }
        }
        pool.shutdown();
        assertEquals(1, sukses, "Tepat satu reservasi konkuren yang boleh berhasil pada slot tumpang tindih.");
    }

    @Test
    void perubahanTarifAdminTidakMengubahTarifDanTotalTransaksiLama() {
        VoltExpressService svc = buatServiceBaru();

        // Transaksi lama TRX-001 memakai tarif 2800 dan total 68600
        BigDecimal totalLamaSebelum = svc.daftarRiwayatTransaksi("PLG-001", null, "TRX-001")
                .getFirst().transaksi().getTotal();
        assertEquals(new BigDecimal("68600"), totalLamaSebelum);

        // Admin mengubah tarif CHG-01 menjadi 4000
        svc.ubahCharger("ADM-001", "CHG-01", "DC Fast CCS2 (50 kW)", new BigDecimal("4000"), Charger.Status.OPERASIONAL);

        // Transaksi lama TRX-001 tetap 2800/kWh dan total 68600
        RingkasanTransaksi trxLamaSetelah = svc.daftarRiwayatTransaksi("PLG-001", null, "TRX-001").getFirst();
        assertEquals(new BigDecimal("2800"), trxLamaSetelah.transaksi().getTarifPerKwh());
        assertEquals(new BigDecimal("68600"), trxLamaSetelah.transaksi().getTotal());

        // Reservasi RSV-003 yang sudah dibuat sebelum perubahan tarif tetap mempertahankan tarif terkunci 2800
        RingkasanTransaksi hasilRsvLama = svc.selesaikanPengisian("PLG-002", "RSV-003", new BigDecimal("10"));
        assertEquals(new BigDecimal("2800"), hasilRsvLama.transaksi().getTarifPerKwh());
        assertEquals(new BigDecimal("28000"), hasilRsvLama.transaksi().getTotal());
    }

    @Test
    void hakAksesKepemilikanDanCrudKendaraanJagaReferensi() {
        VoltExpressService svc = buatServiceBaru();

        // Kepemilikan lintas pelanggan ditolak
        assertThrows(SecurityException.class, () ->
                svc.ubahKendaraan("PLG-001", "KND-003", "BYD Dolphin", "B 9999 XX"));
        assertThrows(SecurityException.class, () ->
                svc.hapusKendaraan("PLG-001", "KND-003"));
        assertThrows(SecurityException.class, () ->
                svc.buatReservasi("PLG-001", "CHG-02", "KND-003",
                        LocalDate.now().plusDays(5).atTime(10, 0),
                        LocalDate.now().plusDays(5).atTime(11, 0),
                        new BigDecimal("15")));
        assertThrows(SecurityException.class, () ->
                svc.batalkanReservasi("PLG-001", "RSV-003"));
        assertThrows(SecurityException.class, () ->
                svc.prosesSimulasiPembayaran("PLG-002", "TRX-002", Pembayaran.MetodePembayaran.QRIS));

        // Pelanggan tidak bisa menjalankan aksi Admin
        assertThrows(SecurityException.class, () ->
                svc.tambahStasiun("PLG-001", "Stasiun Liar", "Jakarta"));
        assertThrows(SecurityException.class, () ->
                svc.ubahStatusCharger("PLG-001", "CHG-01", Charger.Status.NONAKTIF));

        // Kendaraan dengan reservasi AKTIF tidak bisa dihapus sebelum selesai/batal
        assertThrows(IllegalStateException.class, () -> svc.hapusKendaraan("PLG-002", "KND-003"));

        // Tambah -> ubah -> pakai -> selesaikan -> hapus -> referensi pada reservasi & riwayat tetap terjaga!
        Kendaraan baru = svc.tambahKendaraan("PLG-001", "Chery Omoda E5", "B 7777 EV");
        Kendaraan diubah = svc.ubahKendaraan("PLG-001", baru.getId(), "Chery Omoda E5 AWD", "B 7778 EV");
        LocalDate tgl = LocalDate.now().plusDays(6);
        Reservasi res = svc.buatReservasi("PLG-001", "CHG-05", diubah.getId(),
                tgl.atTime(9, 0), tgl.atTime(10, 0), new BigDecimal("20"));
        RingkasanTransaksi trx = svc.selesaikanPengisian("PLG-001", res.getId(), new BigDecimal("20"));

        svc.hapusKendaraan("PLG-001", diubah.getId());
        assertTrue(svc.daftarKendaraanPelanggan("PLG-001").stream()
                .noneMatch(k -> k.getId().equals(diubah.getId())));

        RingkasanReservasi resRiwayat = svc.daftarReservasiPelanggan("PLG-001", Reservasi.Status.SELESAI).stream()
                .filter(r -> r.reservasi().getId().equals(res.getId()))
                .findFirst().orElseThrow();
        assertEquals("Chery Omoda E5 AWD (B 7778 EV)", resRiwayat.reservasi().getKendaraanLabel());
        assertEquals("Chery Omoda E5 AWD (B 7778 EV)", trx.transaksi().getKendaraanLabel());
    }

    @Test
    void adminKelolaStasiunDanChargerSertaValidasiInput() {
        VoltExpressService svc = buatServiceBaru();
        StasiunSPKLU baru = svc.tambahStasiun("ADM-001", "SPKLU VoltExpress Bekasi", "Jl. Ahmad Yani, Bekasi");
        StasiunSPKLU ubah = svc.ubahStasiun("ADM-001", baru.getId(), "SPKLU VoltExpress Bekasi Hub", "Summarecon Bekasi");
        assertEquals("SPKLU VoltExpress Bekasi Hub", ubah.getNama());

        Charger ch = svc.tambahCharger("ADM-001", ubah.getId(), "DC Fast 80 kW", new BigDecimal("3100"), Charger.Status.OPERASIONAL);
        Charger nonaktif = svc.ubahStatusCharger("ADM-001", ch.getId(), Charger.Status.NONAKTIF);
        assertEquals(Charger.Status.NONAKTIF, nonaktif.getStatus());

        assertThrows(IllegalArgumentException.class, () ->
                svc.tambahCharger("ADM-001", ubah.getId(), "AC", BigDecimal.ZERO, Charger.Status.OPERASIONAL));
        assertThrows(IllegalArgumentException.class, () ->
                svc.estimasiBiaya(ch.getId(), new BigDecimal("-3")));
    }
}
