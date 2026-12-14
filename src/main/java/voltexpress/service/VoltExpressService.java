package voltexpress.service;

import voltexpress.model.Admin;
import voltexpress.model.Charger;
import voltexpress.model.Kendaraan;
import voltexpress.model.Pelanggan;
import voltexpress.model.Pembayaran;
import voltexpress.model.Reservasi;
import voltexpress.model.StasiunSPKLU;
import voltexpress.model.Transaksi;
import voltexpress.model.Validasi;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Layanan bisnis terpusat VoltExpress yang digunakan bersama oleh antarmuka JavaFX dan CLI.
 * Menjamin validasi input, aturan kepemilikan, pencegahan benturan slot konkuren,
 * isolasi tarif historis, dan persistensi lokal atomik.
 */
public final class VoltExpressService {
    private final PenyimpananLokal penyimpanan;
    private final Object kunci = new Object();
    private VoltExpressState state;

    public VoltExpressService() {
        this(PenyimpananLokal.lokasiDefault());
    }

    public VoltExpressService(Path fileData) {
        this.penyimpanan = new PenyimpananLokal(fileData);
        VoltExpressState dimuat = penyimpanan.muatAtauNull();
        if (dimuat == null) {
            this.state = DataContohSeeder.buatStateContoh();
            penyimpanan.simpan(this.state);
        } else {
            this.state = dimuat;
        }
    }

    public Path getLokasiPenyimpanan() {
        return penyimpanan.getFileData();
    }

    // ==================== PENGGUNA & HAK AKSES ====================

    public List<Pelanggan> daftarPelanggan() {
        synchronized (kunci) {
            return List.copyOf(state.pelangganMap.values());
        }
    }

    public List<Admin> daftarAdmin() {
        synchronized (kunci) {
            return List.copyOf(state.adminMap.values());
        }
    }

    public Pelanggan cariPelanggan(String pelangganId) {
        synchronized (kunci) {
            return wajibPelanggan(pelangganId);
        }
    }

    public Admin cariAdmin(String adminId) {
        synchronized (kunci) {
            return wajibAdmin(adminId);
        }
    }

    public Pelanggan daftarPelangganBaru(String nama, String email) {
        synchronized (kunci) {
            String emailBersih = Validasi.wajibEmail(email);
            boolean emailSudahAda = state.pelangganMap.values().stream()
                    .anyMatch(p -> p.getEmail().equalsIgnoreCase(emailBersih));
            if (emailSudahAda) {
                throw new IllegalArgumentException("Email sudah terdaftar: " + emailBersih);
            }
            String id = String.format("PLG-%03d", state.seqPelanggan++);
            Pelanggan baru = new Pelanggan(id, nama, emailBersih);
            state.pelangganMap.put(id, baru);
            penyimpanan.simpan(state);
            return baru;
        }
    }

    public void resetDataContoh(String adminId) {
        synchronized (kunci) {
            wajibAdmin(adminId);
            this.state = DataContohSeeder.buatStateContoh();
            penyimpanan.simpan(state);
        }
    }

    // ==================== STASIUN & CHARGER (FITUR 1 & 2) ====================

    public List<StasiunSPKLU> daftarStasiun(String kataKunci) {
        synchronized (kunci) {
            String q = kataKunci == null ? "" : kataKunci.trim().toLowerCase(Locale.ROOT);
            return state.stasiunMap.values().stream()
                    .filter(s -> q.isEmpty()
                            || s.getId().toLowerCase(Locale.ROOT).contains(q)
                            || s.getNama().toLowerCase(Locale.ROOT).contains(q)
                            || s.getLokasi().toLowerCase(Locale.ROOT).contains(q))
                    .toList();
        }
    }

    public StasiunSPKLU cariStasiun(String stasiunId) {
        synchronized (kunci) {
            return wajibStasiun(stasiunId);
        }
    }

    public List<Charger> daftarChargerStasiun(String stasiunId) {
        synchronized (kunci) {
            wajibStasiun(stasiunId);
            return state.chargerMap.values().stream()
                    .filter(c -> c.getStasiunId().equals(stasiunId))
                    .toList();
        }
    }

    public List<Charger> daftarSemuaCharger(String kataKunci, Charger.Status filterStatus) {
        synchronized (kunci) {
            String q = kataKunci == null ? "" : kataKunci.trim().toLowerCase(Locale.ROOT);
            return state.chargerMap.values().stream()
                    .filter(c -> filterStatus == null || c.getStatus() == filterStatus)
                    .filter(c -> {
                        if (q.isEmpty()) {
                            return true;
                        }
                        StasiunSPKLU st = state.stasiunMap.get(c.getStasiunId());
                        String infoSt = st == null ? "" : (st.getNama() + " " + st.getLokasi()).toLowerCase(Locale.ROOT);
                        return c.getId().toLowerCase(Locale.ROOT).contains(q)
                                || c.getJenis().toLowerCase(Locale.ROOT).contains(q)
                                || infoSt.contains(q);
                    })
                    .toList();
        }
    }

    public Charger cariCharger(String chargerId) {
        synchronized (kunci) {
            return wajibCharger(chargerId);
        }
    }

    public StasiunSPKLU tambahStasiun(String adminId, String nama, String lokasi) {
        return tambahStasiun(adminId, nama, lokasi, StasiunSPKLU.DEFAULT_LAT, StasiunSPKLU.DEFAULT_LON);
    }

    public StasiunSPKLU tambahStasiun(String adminId, String nama, String lokasi, double latitude, double longitude) {
        synchronized (kunci) {
            wajibAdmin(adminId);
            String id = String.format("ST-%02d", state.seqStasiun++);
            StasiunSPKLU stasiun = new StasiunSPKLU(id, nama, lokasi, latitude, longitude);
            state.stasiunMap.put(id, stasiun);
            penyimpanan.simpan(state);
            return stasiun;
        }
    }

    public StasiunSPKLU ubahStasiun(String adminId, String stasiunId, String namaBaru, String lokasiBaru) {
        synchronized (kunci) {
            wajibAdmin(adminId);
            StasiunSPKLU lama = wajibStasiun(stasiunId);
            StasiunSPKLU baru = lama.ubah(namaBaru, lokasiBaru);
            state.stasiunMap.put(stasiunId, baru);
            penyimpanan.simpan(state);
            return baru;
        }
    }

    public StasiunSPKLU ubahStasiun(
            String adminId,
            String stasiunId,
            String namaBaru,
            String lokasiBaru,
            double latitudeBaru,
            double longitudeBaru) {
        synchronized (kunci) {
            wajibAdmin(adminId);
            StasiunSPKLU lama = wajibStasiun(stasiunId);
            StasiunSPKLU baru = lama.ubah(namaBaru, lokasiBaru, latitudeBaru, longitudeBaru);
            state.stasiunMap.put(stasiunId, baru);
            penyimpanan.simpan(state);
            return baru;
        }
    }

    public Charger tambahCharger(
            String adminId,
            String stasiunId,
            String jenis,
            BigDecimal tarifPerKwh,
            Charger.Status status) {
        synchronized (kunci) {
            wajibAdmin(adminId);
            wajibStasiun(stasiunId);
            String id = String.format("CHG-%02d", state.seqCharger++);
            Charger charger = new Charger(id, stasiunId, jenis, tarifPerKwh, status);
            state.chargerMap.put(id, charger);
            penyimpanan.simpan(state);
            return charger;
        }
    }

    public Charger ubahCharger(
            String adminId,
            String chargerId,
            String jenisBaru,
            BigDecimal tarifBaru,
            Charger.Status statusBaru) {
        synchronized (kunci) {
            wajibAdmin(adminId);
            Charger lama = wajibCharger(chargerId);
            Charger baru = lama.ubah(jenisBaru, tarifBaru, statusBaru);
            state.chargerMap.put(chargerId, baru);
            penyimpanan.simpan(state);
            return baru;
        }
    }

    public Charger ubahStatusCharger(String adminId, String chargerId, Charger.Status statusBaru) {
        synchronized (kunci) {
            wajibAdmin(adminId);
            Charger lama = wajibCharger(chargerId);
            Charger baru = lama.ubahStatus(statusBaru);
            state.chargerMap.put(chargerId, baru);
            penyimpanan.simpan(state);
            return baru;
        }
    }

    // ==================== KETERSEDIAAN & ESTIMASI (FITUR 3 & 11) ====================

    public BigDecimal estimasiBiaya(String chargerId, BigDecimal targetKwh) {
        synchronized (kunci) {
            Charger charger = wajibCharger(chargerId);
            return charger.estimasiBiaya(targetKwh);
        }
    }

    public List<Reservasi> jadwalAktifCharger(String chargerId) {
        synchronized (kunci) {
            wajibCharger(chargerId);
            return state.reservasiMap.values().stream()
                    .filter(r -> r.getChargerId().equals(chargerId) && r.getStatus() == Reservasi.Status.AKTIF)
                    .sorted(Comparator.comparing(Reservasi::getMulai))
                    .toList();
        }
    }

    public HasilKetersediaan cekKetersediaan(String chargerId, LocalDateTime mulai, LocalDateTime selesai) {
        synchronized (kunci) {
            Charger charger = wajibCharger(chargerId);
            Reservasi.validasiRentangWaktu(mulai, selesai);
            return evaluasiKetersediaan(charger, mulai, selesai);
        }
    }

    private HasilKetersediaan evaluasiKetersediaan(Charger charger, LocalDateTime mulai, LocalDateTime selesai) {
        List<Reservasi> jadwalAktif = state.reservasiMap.values().stream()
                .filter(r -> r.getChargerId().equals(charger.getId()) && r.getStatus() == Reservasi.Status.AKTIF)
                .sorted(Comparator.comparing(Reservasi::getMulai))
                .toList();
        if (!charger.isTersedia()) {
            return new HasilKetersediaan(
                    false,
                    "Charger " + charger.getId() + " sedang berstatus NONAKTIF / Perawatan.",
                    charger,
                    List.of(),
                    jadwalAktif);
        }
        List<Reservasi> bentrok = jadwalAktif.stream()
                .filter(r -> r.bentrok(mulai, selesai))
                .toList();
        if (!bentrok.isEmpty()) {
            Reservasi r0 = bentrok.getFirst();
            return new HasilKetersediaan(
                    false,
                    "Slot waktu bentrok dengan reservasi aktif " + r0.getId()
                            + " (" + FormatUtils.rentangWaktu(r0.getMulai(), r0.getSelesai()) + ").",
                    charger,
                    bentrok,
                    jadwalAktif);
        }
        return new HasilKetersediaan(
                true,
                "Charger tersedia untuk rentang waktu " + FormatUtils.rentangWaktu(mulai, selesai) + ".",
                charger,
                List.of(),
                jadwalAktif);
    }

    // ==================== KENDARAAN (FITUR 10) ====================

    public List<Kendaraan> daftarKendaraanPelanggan(String pelangganId) {
        synchronized (kunci) {
            wajibPelanggan(pelangganId);
            return state.kendaraanMap.values().stream()
                    .filter(k -> k.getPelangganId().equals(pelangganId) && k.isAktif())
                    .toList();
        }
    }

    public Kendaraan tambahKendaraan(String pelangganId, String merek, String plat) {
        synchronized (kunci) {
            wajibPelanggan(pelangganId);
            String platNormal = Validasi.normalisasiPlat(plat);
            pastikanPlatUnik(platNormal, null);
            String id = String.format("KND-%03d", state.seqKendaraan++);
            Kendaraan kendaraan = new Kendaraan(id, pelangganId, merek, platNormal);
            state.kendaraanMap.put(id, kendaraan);
            penyimpanan.simpan(state);
            return kendaraan;
        }
    }

    public Kendaraan ubahKendaraan(String pelangganId, String kendaraanId, String merekBaru, String platBaru) {
        synchronized (kunci) {
            wajibPelanggan(pelangganId);
            Kendaraan lama = wajibKendaraanMilik(pelangganId, kendaraanId);
            String platNormal = Validasi.normalisasiPlat(platBaru);
            pastikanPlatUnik(platNormal, kendaraanId);
            Kendaraan baru = lama.ubah(merekBaru, platNormal);
            state.kendaraanMap.put(kendaraanId, baru);
            penyimpanan.simpan(state);
            return baru;
        }
    }

    public void hapusKendaraan(String pelangganId, String kendaraanId) {
        synchronized (kunci) {
            wajibPelanggan(pelangganId);
            Kendaraan lama = wajibKendaraanMilik(pelangganId, kendaraanId);
            boolean dipakaiReservasiAktif = state.reservasiMap.values().stream()
                    .anyMatch(r -> r.getKendaraanId().equals(kendaraanId)
                            && r.getStatus() == Reservasi.Status.AKTIF);
            if (dipakaiReservasiAktif) {
                throw new IllegalStateException(
                        "Kendaraan " + lama.getLabelRingkas()
                                + " masih dipakai pada reservasi AKTIF. Batalkan atau selesaikan reservasi terlebih dahulu.");
            }
            state.kendaraanMap.put(kendaraanId, lama.arsipkan());
            penyimpanan.simpan(state);
        }
    }

    private void pastikanPlatUnik(String platNormal, String kecualikanId) {
        boolean duplikat = state.kendaraanMap.values().stream()
                .filter(Kendaraan::isAktif)
                .filter(k -> kecualikanId == null || !k.getId().equals(kecualikanId))
                .anyMatch(k -> k.getPlat().equalsIgnoreCase(platNormal));
        if (duplikat) {
            throw new IllegalArgumentException("Nomor polisi " + platNormal + " sudah terdaftar pada kendaraan aktif.");
        }
    }

    // ==================== RESERVASI, PENYELESAIAN & PEMBATALAN (FITUR 4, 5, 8, 9) ====================

    public Reservasi buatReservasi(
            String pelangganId,
            String chargerId,
            String kendaraanId,
            LocalDateTime mulai,
            LocalDateTime selesai,
            BigDecimal targetKwh) {
        synchronized (kunci) {
            wajibPelanggan(pelangganId);
            Kendaraan kendaraan = wajibKendaraanMilik(pelangganId, kendaraanId);
            if (!kendaraan.isAktif()) {
                throw new IllegalStateException("Kendaraan sudah dihapus dan tidak bisa dipakai untuk reservasi baru.");
            }
            Charger charger = wajibCharger(chargerId);
            Reservasi.validasiRentangWaktu(mulai, selesai);

            HasilKetersediaan hasil = evaluasiKetersediaan(charger, mulai, selesai);
            if (!hasil.tersedia()) {
                throw new IllegalStateException(hasil.pesan());
            }

            String id = String.format("RSV-%03d", state.seqReservasi++);
            Reservasi reservasi = new Reservasi(
                    id,
                    pelangganId,
                    chargerId,
                    kendaraanId,
                    kendaraan.getLabelRingkas(),
                    mulai,
                    selesai,
                    charger.getTarifPerKwh(),
                    targetKwh,
                    Reservasi.Status.AKTIF);
            state.reservasiMap.put(id, reservasi);
            penyimpanan.simpan(state);
            return reservasi;
        }
    }

    public Reservasi batalkanReservasi(String pelangganId, String reservasiId) {
        synchronized (kunci) {
            wajibPelanggan(pelangganId);
            Reservasi lama = wajibReservasiMilik(pelangganId, reservasiId);
            Reservasi dibatalkan = lama.batalkan();
            state.reservasiMap.put(reservasiId, dibatalkan);
            penyimpanan.simpan(state);
            return dibatalkan;
        }
    }

    public RingkasanTransaksi selesaikanPengisian(
            String pelangganId,
            String reservasiId,
            BigDecimal energiAktualKwh) {
        synchronized (kunci) {
            wajibPelanggan(pelangganId);
            Reservasi lama = wajibReservasiMilik(pelangganId, reservasiId);
            if (lama.getStatus() != Reservasi.Status.AKTIF) {
                throw new IllegalStateException(
                        "Hanya reservasi berstatus AKTIF yang dapat diselesaikan (status saat ini: "
                                + lama.getStatus().getLabel() + ").");
            }
            BigDecimal energiValid = Validasi.validasiEnergi(energiAktualKwh, "Energi aktual (kWh)");
            Charger charger = wajibCharger(lama.getChargerId());
            StasiunSPKLU stasiun = wajibStasiun(charger.getStasiunId());

            Reservasi selesai = lama.selesaikan();
            String trxId = String.format("TRX-%03d", state.seqTransaksi++);
            Transaksi transaksi = new Transaksi(
                    trxId,
                    selesai.getId(),
                    pelangganId,
                    stasiun.getNama(),
                    charger.getJenis(),
                    selesai.getKendaraanLabel(),
                    selesai.getTargetKwh(),
                    energiValid,
                    selesai.getTarifPerKwh(),
                    LocalDateTime.now());

            String payId = String.format("PAY-%03d", state.seqPembayaran++);
            Pembayaran pembayaran = new Pembayaran(
                    payId,
                    trxId,
                    transaksi.getTotal(),
                    Pembayaran.Status.BELUM_DIBAYAR,
                    null,
                    null);

            state.reservasiMap.put(reservasiId, selesai);
            state.transaksiMap.put(trxId, transaksi);
            state.pembayaranMap.put(trxId, pembayaran);
            penyimpanan.simpan(state);
            return new RingkasanTransaksi(transaksi, pembayaran, selesai);
        }
    }

    public List<RingkasanReservasi> daftarReservasiPelanggan(String pelangganId, Reservasi.Status filterStatus) {
        synchronized (kunci) {
            wajibPelanggan(pelangganId);
            return state.reservasiMap.values().stream()
                    .filter(r -> r.getPelangganId().equals(pelangganId))
                    .filter(r -> filterStatus == null || r.getStatus() == filterStatus)
                    .sorted(Comparator.comparing(Reservasi::getMulai).reversed())
                    .map(this::bangunRingkasanReservasi)
                    .toList();
        }
    }

    public List<RingkasanReservasi> daftarSemuaReservasiAdmin(String adminId) {
        synchronized (kunci) {
            wajibAdmin(adminId);
            return state.reservasiMap.values().stream()
                    .sorted(Comparator.comparing(Reservasi::getMulai).reversed())
                    .map(this::bangunRingkasanReservasi)
                    .toList();
        }
    }

    private RingkasanReservasi bangunRingkasanReservasi(Reservasi r) {
        Charger charger = state.chargerMap.get(r.getChargerId());
        StasiunSPKLU stasiun = charger == null ? null : state.stasiunMap.get(charger.getStasiunId());
        Kendaraan kendaraan = state.kendaraanMap.get(r.getKendaraanId());
        Transaksi trx = state.transaksiMap.values().stream()
                .filter(t -> t.getReservasiId().equals(r.getId()))
                .findFirst()
                .orElse(null);
        Pembayaran pay = trx == null ? null : state.pembayaranMap.get(trx.getId());
        return new RingkasanReservasi(r, stasiun, charger, kendaraan, trx, pay);
    }

    // ==================== PEMBAYARAN & RIWAYAT (FITUR 6 & 7) ====================

    public Pembayaran prosesSimulasiPembayaran(
            String pelangganId,
            String transaksiId,
            Pembayaran.MetodePembayaran metode) {
        synchronized (kunci) {
            wajibPelanggan(pelangganId);
            Transaksi trx = wajibTransaksiMilik(pelangganId, transaksiId);
            Pembayaran lama = state.pembayaranMap.get(trx.getId());
            if (lama == null) {
                throw new IllegalStateException("Catatan pembayaran tidak ditemukan untuk transaksi " + transaksiId);
            }
            Pembayaran lunas = lama.lunasi(LocalDateTime.now(), metode);
            state.pembayaranMap.put(trx.getId(), lunas);
            penyimpanan.simpan(state);
            return lunas;
        }
    }

    public List<RingkasanTransaksi> daftarRiwayatTransaksi(
            String pelangganId,
            Pembayaran.Status filterStatus,
            String kataKunci) {
        synchronized (kunci) {
            wajibPelanggan(pelangganId);
            String q = kataKunci == null ? "" : kataKunci.trim().toLowerCase(Locale.ROOT);
            return state.transaksiMap.values().stream()
                    .filter(t -> t.getPelangganId().equals(pelangganId))
                    .map(t -> new RingkasanTransaksi(
                            t,
                            state.pembayaranMap.get(t.getId()),
                            state.reservasiMap.get(t.getReservasiId())))
                    .filter(rt -> filterStatus == null
                            || (rt.pembayaran() != null && rt.pembayaran().getStatus() == filterStatus))
                    .filter(rt -> q.isEmpty()
                            || rt.transaksi().getId().toLowerCase(Locale.ROOT).contains(q)
                            || rt.transaksi().getNamaStasiun().toLowerCase(Locale.ROOT).contains(q)
                            || rt.transaksi().getJenisCharger().toLowerCase(Locale.ROOT).contains(q)
                            || rt.transaksi().getKendaraanLabel().toLowerCase(Locale.ROOT).contains(q))
                    .sorted(Comparator.comparing((RingkasanTransaksi rt) -> rt.transaksi().getDibuat()).reversed())
                    .toList();
        }
    }

    public List<RingkasanTransaksi> daftarSemuaTransaksiAdmin(String adminId) {
        synchronized (kunci) {
            wajibAdmin(adminId);
            return state.transaksiMap.values().stream()
                    .map(t -> new RingkasanTransaksi(
                            t,
                            state.pembayaranMap.get(t.getId()),
                            state.reservasiMap.get(t.getReservasiId())))
                    .sorted(Comparator.comparing((RingkasanTransaksi rt) -> rt.transaksi().getDibuat()).reversed())
                    .toList();
        }
    }

    // ==================== HELPER VALIDASI ENTITAS & KEPEMILIKAN ====================

    private Pelanggan wajibPelanggan(String pelangganId) {
        Validasi.wajibTeks(pelangganId, "ID pelanggan");
        Pelanggan p = state.pelangganMap.get(pelangganId);
        if (p == null) {
            throw new IllegalArgumentException("Pelanggan tidak ditemukan: " + pelangganId);
        }
        return p;
    }

    private Admin wajibAdmin(String adminId) {
        Validasi.wajibTeks(adminId, "ID admin");
        Admin a = state.adminMap.get(adminId);
        if (a == null) {
            throw new SecurityException("Akses ditolak. Hanya Admin SPKLU yang berwenang melakukan tindakan ini.");
        }
        return a;
    }

    private StasiunSPKLU wajibStasiun(String stasiunId) {
        Validasi.wajibTeks(stasiunId, "ID stasiun");
        StasiunSPKLU s = state.stasiunMap.get(stasiunId);
        if (s == null) {
            throw new IllegalArgumentException("Stasiun SPKLU tidak ditemukan: " + stasiunId);
        }
        return s;
    }

    private Charger wajibCharger(String chargerId) {
        Validasi.wajibTeks(chargerId, "ID charger");
        Charger c = state.chargerMap.get(chargerId);
        if (c == null) {
            throw new IllegalArgumentException("Charger tidak ditemukan: " + chargerId);
        }
        return c;
    }

    private Kendaraan wajibKendaraanMilik(String pelangganId, String kendaraanId) {
        Validasi.wajibTeks(kendaraanId, "ID kendaraan");
        Kendaraan k = state.kendaraanMap.get(kendaraanId);
        if (k == null) {
            throw new IllegalArgumentException("Kendaraan tidak ditemukan: " + kendaraanId);
        }
        if (!k.getPelangganId().equals(pelangganId)) {
            throw new SecurityException("Akses ditolak. Kendaraan " + kendaraanId + " bukan milik Anda.");
        }
        return k;
    }

    private Reservasi wajibReservasiMilik(String pelangganId, String reservasiId) {
        Validasi.wajibTeks(reservasiId, "ID reservasi");
        Reservasi r = state.reservasiMap.get(reservasiId);
        if (r == null) {
            throw new IllegalArgumentException("Reservasi tidak ditemukan: " + reservasiId);
        }
        if (!r.getPelangganId().equals(pelangganId)) {
            throw new SecurityException("Akses ditolak. Reservasi " + reservasiId + " bukan milik Anda.");
        }
        return r;
    }

    private Transaksi wajibTransaksiMilik(String pelangganId, String transaksiId) {
        Validasi.wajibTeks(transaksiId, "ID transaksi");
        Transaksi t = state.transaksiMap.get(transaksiId);
        if (t == null) {
            throw new IllegalArgumentException("Transaksi tidak ditemukan: " + transaksiId);
        }
        if (!t.getPelangganId().equals(pelangganId)) {
            throw new SecurityException("Akses ditolak. Transaksi " + transaksiId + " bukan milik Anda.");
        }
        return t;
    }
}
