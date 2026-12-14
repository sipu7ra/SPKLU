package voltexpress;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import voltexpress.app.cli.VoltExpressCli;
import voltexpress.model.Pembayaran;
import voltexpress.service.RingkasanTransaksi;
import voltexpress.service.VoltExpressService;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class VoltExpressCliTest {

    @TempDir
    Path tempDir;

    @Test
    void demoCliPelangganDanAdminTerhubungKeServiceYangSama() {
        Path db = tempDir.resolve("cli-test.ser");
        VoltExpressService svc = new VoltExpressService(db);

        // Skrip CLI:
        // 1 (Pelanggan) -> 1 (PLG-001)
        // -> 5 (Menu Pembayaran) -> pilih tagihan 1 (TRX-002) -> 1 (QRIS) -> y (konfirmasi)
        // -> 8 (Ganti ke Admin) -> 2 (Admin)
        // -> 2 (Tambah Stasiun) -> "SPKLU VoltExpress Depok" -> "Jl. Margonda Raya"
        // -> 0 (Keluar)
        String skrip = String.join("\n",
                "1", "1",
                "5", "1", "1", "y",
                "8", "2",
                "2", "SPKLU VoltExpress Bandung", "Jl. Pasteur No. 18",
                "0"
        ) + "\n";

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(baos, true, StandardCharsets.UTF_8);
        BufferedReader reader = new BufferedReader(new StringReader(skrip));

        new VoltExpressCli(svc, reader, out).jalankan();
        String output = baos.toString(StandardCharsets.UTF_8);

        assertTrue(output.contains("SIMULASI PEMBAYARAN"));
        assertTrue(output.contains("Status: Lunas"));
        assertTrue(output.contains("SPKLU VoltExpress Bandung"));

        // Verifikasi lewat instance service baru (konsistensi antar antarmuka + persistensi)
        VoltExpressService svcUlang = new VoltExpressService(db);
        List<RingkasanTransaksi> trx2 = svcUlang.daftarRiwayatTransaksi("PLG-001", Pembayaran.Status.LUNAS, "TRX-002");
        assertEquals(1, trx2.size());
        assertEquals(1, svcUlang.daftarStasiun("Bandung").size());
    }
}
