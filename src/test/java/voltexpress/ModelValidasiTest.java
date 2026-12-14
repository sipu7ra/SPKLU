package voltexpress;

import org.junit.jupiter.api.Test;
import voltexpress.model.Admin;
import voltexpress.model.Charger;
import voltexpress.model.Kendaraan;
import voltexpress.model.Pelanggan;
import voltexpress.model.Pembayaran;
import voltexpress.model.Reservasi;
import voltexpress.model.StasiunSPKLU;
import voltexpress.model.Transaksi;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class ModelValidasiTest {

    @Test
    void modelValidasiAtributDanMethod() {
        Pelanggan p = new Pelanggan("PLG-1", "Farhan", "farhan@unj.ac.id");
        Admin a = new Admin("ADM-1", "Adi");
        StasiunSPKLU st = new StasiunSPKLU("ST-1", "Senayan", "Jakarta Pusat");
        Kendaraan k = new Kendaraan("KND-1", p.getId(), "Hyundai Ioniq 5", " b  1234  ev ");
        Charger c = new Charger("CHG-1", st.getId(), "DC Fast 50 kW", new BigDecimal("2500"), Charger.Status.OPERASIONAL);

        assertEquals("B 1234 EV", k.getNomorPolisi());
        assertEquals("Hyundai Ioniq 5", k.getModel());
        assertTrue(c.isTersedia());
        assertEquals(new BigDecimal("31250"), c.estimasiBiaya(new BigDecimal("12.5")));

        Charger nonaktif = c.setTersedia(false);
        assertFalse(nonaktif.isTersedia());
        assertEquals(Charger.Status.NONAKTIF, nonaktif.getStatus());
        assertEquals("Adi", a.getNama());
    }

    @Test
    void perhitunganBiayaBigDecimalPembulatanHalfUpKonsisten() {
        // 12.345 * 2501 = 30874.845 -> HALF_UP scale 0 = 30875
        BigDecimal total1 = Transaksi.hitungBiaya(new BigDecimal("12.345"), new BigDecimal("2501"));
        assertEquals(new BigDecimal("30875"), total1);

        // 10.5 * 2465 = 25882.5 -> HALF_UP scale 0 = 25883
        BigDecimal total2 = Transaksi.hitungBiaya(new BigDecimal("10.5"), new BigDecimal("2465"));
        assertEquals(new BigDecimal("25883"), total2);
    }

    @Test
    void validasiInputTidakValidDitolak() {
        assertThrows(IllegalArgumentException.class,
                () -> new Charger("CHG-1", "ST-1", "AC", BigDecimal.ZERO, Charger.Status.OPERASIONAL));
        assertThrows(IllegalArgumentException.class,
                () -> new Charger("CHG-1", "ST-1", "AC", new BigDecimal("-100"), Charger.Status.OPERASIONAL));
        assertThrows(IllegalArgumentException.class,
                () -> new Pelanggan("PLG-1", "Budi", "bukan-email"));
        assertThrows(IllegalArgumentException.class,
                () -> Transaksi.hitungBiaya(BigDecimal.ZERO, new BigDecimal("2500")));
        assertThrows(IllegalArgumentException.class,
                () -> Transaksi.hitungBiaya(new BigDecimal("-5"), new BigDecimal("2500")));
    }

    @Test
    void reservasiBentrokDanSlotBerurutanSertaPembayaranGanda() {
        LocalDateTime t10 = LocalDateTime.of(2026, 12, 10, 10, 0);
        LocalDateTime t11 = LocalDateTime.of(2026, 12, 10, 11, 0);
        LocalDateTime t12 = LocalDateTime.of(2026, 12, 10, 12, 0);
        LocalDateTime t1030 = LocalDateTime.of(2026, 12, 10, 10, 30);

        Reservasi r = new Reservasi("RSV-1", "PLG-1", "CHG-1", "KND-1", t10, t11,
                new BigDecimal("2500"), Reservasi.Status.AKTIF);

        assertTrue(r.bentrok(t1030, t12));
        assertFalse(r.bentrok(t11, t12)); // slot berurutan tepat di batas akhir diizinkan
        assertFalse(r.batalkan().bentrok(t10, t11));

        Pembayaran pay = new Pembayaran("TRX-1", new BigDecimal("25000"), Pembayaran.Status.BELUM_DIBAYAR, null);
        Pembayaran lunas = pay.lunasi(LocalDateTime.now(), Pembayaran.MetodePembayaran.QRIS);
        assertTrue(lunas.isLunas());
        assertThrows(IllegalStateException.class, () -> lunas.lunasi(LocalDateTime.now()));
    }
}
