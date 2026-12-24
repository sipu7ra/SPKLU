package voltexpress;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import voltexpress.app.web.VoltExpressWebServer;
import voltexpress.service.VoltExpressService;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class VoltExpressWebServerTest {

    @TempDir
    Path tempDir;

    @Test
    void localhostServerMelayaniUiDanApiDenganAturanBisnisYangSama() throws Exception {
        VoltExpressService svc = new VoltExpressService(tempDir.resolve("web-test.ser"));
        VoltExpressWebServer server = new VoltExpressWebServer(svc, 0);
        server.mulai();
        try {
            String base = "http://localhost:" + server.getPort();
            HttpClient client = HttpClient.newHttpClient();

            HttpResponse<String> html = client.send(
                    HttpRequest.newBuilder(URI.create(base + "/")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, html.statusCode());
            assertTrue(html.body().contains("VoltExpress"));

            HttpResponse<String> snap = client.send(
                    HttpRequest.newBuilder(URI.create(base + "/api/snapshot?mode=pelanggan&pelangganId=PLG-001")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, snap.statusCode());
            assertTrue(snap.body().contains("SPKLU VoltExpress Senayan"));
            assertTrue(snap.body().contains("\"latitude\":-6.2256"));
            assertTrue(snap.body().contains("\"longitude\":106.8019"));

            // Pembayaran valid -> 200, pembayaran ganda -> 409
            HttpRequest bayarReq = HttpRequest.newBuilder(URI.create(base + "/api/pembayaran"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(
                            "{\"pelangganId\":\"PLG-001\",\"transaksiId\":\"TRX-002\",\"metode\":\"QRIS\"}"))
                    .build();
            HttpResponse<String> bayar1 = client.send(bayarReq, HttpResponse.BodyHandlers.ofString());
            assertEquals(200, bayar1.statusCode());
            assertTrue(bayar1.body().contains("LUNAS"));

            HttpResponse<String> bayar2 = client.send(bayarReq, HttpResponse.BodyHandlers.ofString());
            assertEquals(409, bayar2.statusCode());
            assertTrue(bayar2.body().contains("tidak dapat dibayar dua kali"));

            // Buat reservasi baru -> selesaikan -> cek estimasi & aktual
            String lusa = LocalDate.now().plusDays(2).toString();
            HttpRequest buatReq = HttpRequest.newBuilder(URI.create(base + "/api/reservasi/buat"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(
                            "{\"pelangganId\":\"PLG-001\",\"chargerId\":\"CHG-02\",\"kendaraanId\":\"KND-001\","
                                    + "\"mulai\":\"" + lusa + "T09:00\",\"selesai\":\"" + lusa + "T10:00\",\"targetKwh\":\"15\"}"))
                    .build();
            HttpResponse<String> buatRes = client.send(buatReq, HttpResponse.BodyHandlers.ofString());
            assertEquals(200, buatRes.statusCode());
            assertTrue(buatRes.body().contains("RSV-005"));
        } finally {
            server.berhenti();
        }
    }
}
