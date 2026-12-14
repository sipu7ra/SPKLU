package voltexpress.service;

import voltexpress.model.Admin;
import voltexpress.model.Charger;
import voltexpress.model.Kendaraan;
import voltexpress.model.Pelanggan;
import voltexpress.model.Pembayaran;
import voltexpress.model.Reservasi;
import voltexpress.model.StasiunSPKLU;
import voltexpress.model.Transaksi;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Mengisi data awal stasiun SPKLU, charger, akun, kendaraan, dan transaksi VoltExpress.
 */
final class DataContohSeeder {
    private DataContohSeeder() {
    }

    static VoltExpressState buatStateContoh() {
        VoltExpressState s = new VoltExpressState();

        Pelanggan p1 = new Pelanggan("PLG-001", "Farhan Aditya", "farhan@voltexpress.id");
        Pelanggan p2 = new Pelanggan("PLG-002", "Zaidan Pratama", "zaidan@voltexpress.id");
        s.pelangganMap.put(p1.getId(), p1);
        s.pelangganMap.put(p2.getId(), p2);
        s.seqPelanggan = 3;

        Admin a1 = new Admin("ADM-001", "Adi Syahputra");
        s.adminMap.put(a1.getId(), a1);

        // 16 Stasiun SPKLU tersebar di Jabodetabek & koridor Jawa Barat
        StasiunSPKLU[] stasiunList = {
                new StasiunSPKLU("ST-01", "SPKLU VoltExpress Senayan", "Jl. Asia Afrika No. 8, Jakarta Pusat", -6.2256, 106.8019),
                new StasiunSPKLU("ST-02", "SPKLU VoltExpress Sudirman Hub", "Jl. Jend. Sudirman Kav. 52, Jakarta Selatan", -6.2244, 106.8095),
                new StasiunSPKLU("ST-03", "SPKLU VoltExpress Rawamangun", "Jl. Pemuda No. 10, Jakarta Timur", -6.1924, 106.8832),
                new StasiunSPKLU("ST-04", "SPKLU VoltExpress Menteng Park", "Jl. Cikini Raya No. 79, Jakarta Pusat", -6.1945, 106.8396),
                new StasiunSPKLU("ST-05", "SPKLU VoltExpress Kemang Village", "Jl. Pangeran Antasari No. 36, Jakarta Selatan", -6.2607, 106.8129),
                new StasiunSPKLU("ST-06", "SPKLU VoltExpress PIK Avenue", "Jl. Pantai Indah Kapuk Boulevard, Jakarta Utara", -6.1088, 106.7405),
                new StasiunSPKLU("ST-07", "SPKLU VoltExpress Puri Indah Hub", "Jl. Puri Agung No. 1, Jakarta Barat", -6.1872, 106.7336),
                new StasiunSPKLU("ST-08", "SPKLU VoltExpress Kelapa Gading", "Jl. Boulevard Raya, Jakarta Utara", -6.1578, 106.9082),
                new StasiunSPKLU("ST-09", "SPKLU VoltExpress BSD Green Office", "BSD City, Tangerang Selatan", -6.3016, 106.6524),
                new StasiunSPKLU("ST-10", "SPKLU VoltExpress Margonda Depok", "Jl. Margonda Raya No. 358, Depok", -6.3728, 106.8321),
                new StasiunSPKLU("ST-11", "SPKLU VoltExpress Summarecon Bekasi", "Jl. Boulevard Ahmad Yani, Bekasi", -6.2269, 107.0014),
                new StasiunSPKLU("ST-12", "SPKLU VoltExpress Bandara Soetta T3", "Terminal 3 Soekarno-Hatta, Tangerang", -6.1185, 106.6606),
                new StasiunSPKLU("ST-13", "SPKLU VoltExpress Bintaro Xchange", "CBD Bintaro Jaya, Tangerang Selatan", -6.2852, 106.7279),
                new StasiunSPKLU("ST-14", "SPKLU VoltExpress Cibubur Junction", "Jl. Jambore No. 1, Cibubur", -6.3722, 106.8962),
                new StasiunSPKLU("ST-15", "SPKLU VoltExpress Botani Bogor", "Jl. Raya Pajajaran No. 40, Bogor", -6.6012, 106.8072),
                new StasiunSPKLU("ST-16", "SPKLU VoltExpress Cikarang Hub", "Jl. MH Thamrin Kav. 1, Cikarang", -6.3324, 107.1526)
        };
        for (StasiunSPKLU st : stasiunList) {
            s.stasiunMap.put(st.getId(), st);
        }
        s.seqStasiun = 17;

        // 34 Unit Charger (AC, DC Fast, DC Ultra-Fast)
        Charger[] chargerList = {
                new Charger("CHG-01", "ST-01", "DC Fast CCS2 (50 kW)", new BigDecimal("2800"), Charger.Status.OPERASIONAL),
                new Charger("CHG-02", "ST-01", "DC Ultra-Fast CCS2 (150 kW)", new BigDecimal("3500"), Charger.Status.OPERASIONAL),
                new Charger("CHG-03", "ST-01", "AC Type 2 (22 kW)", new BigDecimal("2200"), Charger.Status.NONAKTIF),

                new Charger("CHG-04", "ST-02", "DC Fast CCS2 (60 kW)", new BigDecimal("2900"), Charger.Status.OPERASIONAL),
                new Charger("CHG-05", "ST-02", "AC Type 2 (22 kW)", new BigDecimal("2150"), Charger.Status.OPERASIONAL),

                new Charger("CHG-06", "ST-03", "DC Fast CHAdeMO/CCS2 (50 kW)", new BigDecimal("2750"), Charger.Status.OPERASIONAL),
                new Charger("CHG-07", "ST-03", "AC Type 2 (11 kW)", new BigDecimal("2000"), Charger.Status.OPERASIONAL),

                new Charger("CHG-08", "ST-04", "DC Fast CCS2 (60 kW)", new BigDecimal("2850"), Charger.Status.OPERASIONAL),
                new Charger("CHG-09", "ST-04", "AC Type 2 (22 kW)", new BigDecimal("2200"), Charger.Status.OPERASIONAL),

                new Charger("CHG-10", "ST-05", "DC Ultra-Fast CCS2 (120 kW)", new BigDecimal("3300"), Charger.Status.OPERASIONAL),
                new Charger("CHG-11", "ST-05", "AC Type 2 (22 kW)", new BigDecimal("2250"), Charger.Status.OPERASIONAL),

                new Charger("CHG-12", "ST-06", "DC Ultra-Fast CCS2 (180 kW)", new BigDecimal("3650"), Charger.Status.OPERASIONAL),
                new Charger("CHG-13", "ST-06", "DC Fast CCS2 (50 kW)", new BigDecimal("2800"), Charger.Status.OPERASIONAL),

                new Charger("CHG-14", "ST-07", "DC Fast CCS2 (60 kW)", new BigDecimal("2850"), Charger.Status.OPERASIONAL),
                new Charger("CHG-15", "ST-07", "AC Type 2 (22 kW)", new BigDecimal("2100"), Charger.Status.NONAKTIF),

                new Charger("CHG-16", "ST-08", "DC Fast CCS2 (80 kW)", new BigDecimal("3050"), Charger.Status.OPERASIONAL),
                new Charger("CHG-17", "ST-08", "AC Type 2 (22 kW)", new BigDecimal("2150"), Charger.Status.OPERASIONAL),

                new Charger("CHG-18", "ST-09", "DC Ultra-Fast CCS2 (150 kW)", new BigDecimal("3400"), Charger.Status.OPERASIONAL),
                new Charger("CHG-19", "ST-09", "AC Type 2 (22 kW)", new BigDecimal("2050"), Charger.Status.OPERASIONAL),

                new Charger("CHG-20", "ST-10", "DC Fast CCS2 (50 kW)", new BigDecimal("2700"), Charger.Status.OPERASIONAL),
                new Charger("CHG-21", "ST-10", "DC Fast CHAdeMO (50 kW)", new BigDecimal("2750"), Charger.Status.OPERASIONAL),
                new Charger("CHG-22", "ST-10", "AC Type 2 (11 kW)", new BigDecimal("1950"), Charger.Status.OPERASIONAL),

                new Charger("CHG-23", "ST-11", "DC Ultra-Fast CCS2 (120 kW)", new BigDecimal("3250"), Charger.Status.OPERASIONAL),
                new Charger("CHG-24", "ST-11", "AC Type 2 (22 kW)", new BigDecimal("2100"), Charger.Status.OPERASIONAL),

                new Charger("CHG-25", "ST-12", "DC Ultra-Fast CCS2 (180 kW)", new BigDecimal("3700"), Charger.Status.OPERASIONAL),
                new Charger("CHG-26", "ST-12", "DC Fast CCS2 (60 kW)", new BigDecimal("2950"), Charger.Status.OPERASIONAL),

                new Charger("CHG-27", "ST-13", "DC Fast CCS2 (60 kW)", new BigDecimal("2850"), Charger.Status.OPERASIONAL),
                new Charger("CHG-28", "ST-13", "AC Type 2 (22 kW)", new BigDecimal("2150"), Charger.Status.OPERASIONAL),

                new Charger("CHG-29", "ST-14", "DC Fast CCS2 (50 kW)", new BigDecimal("2750"), Charger.Status.OPERASIONAL),
                new Charger("CHG-30", "ST-14", "AC Type 2 (11 kW)", new BigDecimal("2000"), Charger.Status.NONAKTIF),

                new Charger("CHG-31", "ST-15", "DC Fast CCS2 (60 kW)", new BigDecimal("2800"), Charger.Status.OPERASIONAL),
                new Charger("CHG-32", "ST-15", "AC Type 2 (22 kW)", new BigDecimal("2100"), Charger.Status.OPERASIONAL),

                new Charger("CHG-33", "ST-16", "DC Ultra-Fast CCS2 (150 kW)", new BigDecimal("3450"), Charger.Status.OPERASIONAL),
                new Charger("CHG-34", "ST-16", "AC Type 2 (22 kW)", new BigDecimal("2100"), Charger.Status.OPERASIONAL)
        };
        for (Charger c : chargerList) {
            s.chargerMap.put(c.getId(), c);
        }
        s.seqCharger = 35;

        Kendaraan k1 = new Kendaraan("KND-001", "PLG-001", "Hyundai Ioniq 5", "B 1512 EV");
        Kendaraan k2 = new Kendaraan("KND-002", "PLG-001", "Wuling Air EV", "B 2401 VE");
        Kendaraan k3 = new Kendaraan("KND-003", "PLG-002", "BYD Atto 3", "B 8824 BYD");
        s.kendaraanMap.put(k1.getId(), k1);
        s.kendaraanMap.put(k2.getId(), k2);
        s.kendaraanMap.put(k3.getId(), k3);
        s.seqKendaraan = 4;

        LocalDate hariIni = LocalDate.now();
        LocalDate kemarin = hariIni.minusDays(1);
        LocalDate besok = hariIni.plusDays(1);

        Reservasi r1 = new Reservasi(
                "RSV-001", "PLG-001", "CHG-01", "KND-001", k1.getLabelRingkas(),
                kemarin.atTime(9, 0), kemarin.atTime(10, 0),
                chargerList[0].getTarifPerKwh(), new BigDecimal("25"), Reservasi.Status.SELESAI);
        Transaksi t1 = new Transaksi(
                "TRX-001", r1.getId(), p1.getId(), stasiunList[0].getNama(), chargerList[0].getJenis(),
                k1.getLabelRingkas(), new BigDecimal("25"), new BigDecimal("24.50"),
                r1.getTarifPerKwh(), kemarin.atTime(10, 5));
        Pembayaran pay1 = new Pembayaran(
                "PAY-001", t1.getId(), t1.getTotal(),
                Pembayaran.Status.LUNAS, Pembayaran.MetodePembayaran.QRIS, kemarin.atTime(10, 7));

        Reservasi r4 = new Reservasi(
                "RSV-004", "PLG-001", "CHG-10", "KND-001", k1.getLabelRingkas(),
                kemarin.atTime(16, 0), kemarin.atTime(17, 0),
                chargerList[9].getTarifPerKwh(), new BigDecimal("30"), Reservasi.Status.SELESAI);
        Transaksi t3 = new Transaksi(
                "TRX-003", r4.getId(), p1.getId(), stasiunList[4].getNama(), chargerList[9].getJenis(),
                k1.getLabelRingkas(), new BigDecimal("30"), new BigDecimal("28.40"),
                r4.getTarifPerKwh(), kemarin.atTime(17, 5));
        Pembayaran pay3 = new Pembayaran(
                "PAY-003", t3.getId(), t3.getTotal(),
                Pembayaran.Status.BELUM_DIBAYAR, null, null);

        Reservasi r2 = new Reservasi(
                "RSV-002", "PLG-001", "CHG-04", "KND-002", k2.getLabelRingkas(),
                hariIni.atTime(8, 0), hariIni.atTime(9, 0),
                chargerList[3].getTarifPerKwh(), new BigDecimal("15"), Reservasi.Status.SELESAI);
        Transaksi t2 = new Transaksi(
                "TRX-002", r2.getId(), p1.getId(), stasiunList[1].getNama(), chargerList[3].getJenis(),
                k2.getLabelRingkas(), new BigDecimal("15"), new BigDecimal("14.20"),
                r2.getTarifPerKwh(), hariIni.atTime(9, 3));
        Pembayaran pay2 = new Pembayaran(
                "PAY-002", t2.getId(), t2.getTotal(),
                Pembayaran.Status.BELUM_DIBAYAR, null, null);

        Reservasi r3 = new Reservasi(
                "RSV-003", "PLG-002", "CHG-01", "KND-003", k3.getLabelRingkas(),
                besok.atTime(10, 0), besok.atTime(11, 0),
                chargerList[0].getTarifPerKwh(), new BigDecimal("30"), Reservasi.Status.AKTIF);

        s.reservasiMap.put(r1.getId(), r1);
        s.reservasiMap.put(r2.getId(), r2);
        s.reservasiMap.put(r3.getId(), r3);
        s.reservasiMap.put(r4.getId(), r4);
        s.seqReservasi = 5;

        s.transaksiMap.put(t1.getId(), t1);
        s.transaksiMap.put(t2.getId(), t2);
        s.transaksiMap.put(t3.getId(), t3);
        s.seqTransaksi = 4;

        s.pembayaranMap.put(pay1.getTransaksiId(), pay1);
        s.pembayaranMap.put(pay2.getTransaksiId(), pay2);
        s.pembayaranMap.put(pay3.getTransaksiId(), pay3);
        s.seqPembayaran = 4;

        if (LocalDateTime.now().isBefore(kemarin.atStartOfDay())) {
            throw new IllegalStateException("Jam sistem tidak valid.");
        }
        return s;
    }
}
