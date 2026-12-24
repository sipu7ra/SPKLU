package voltexpress.app.ui.pages.peta;

import javafx.application.Platform;
import javafx.scene.Group;
import javafx.scene.control.Button;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Ubin OpenStreetMap untuk area yang sedang terlihat saja. */
final class LapisanPeta extends Group {
    static final int UKURAN = 256;
    private static final Path CACHE = Path.of(System.getProperty("java.io.tmpdir"), "voltexpress-peta");
    private static final Duration MASA_CACHE = Duration.ofDays(7);
    private static final ExecutorService PEKERJA = Executors.newFixedThreadPool(4,
            Thread.ofPlatform().daemon().name("peta-", 0).factory());

    private record Ubin(int zoom, int x, int y) {}

    private final HttpClient http;
    private final Button status;
    private final Map<Ubin, ImageView> terlihat = new HashMap<>();
    private final Set<Ubin> memuat = new HashSet<>();

    LapisanPeta(HttpClient http, Button status) {
        this.http = http;
        this.status = status;
        setMouseTransparent(true);
        status.setVisible(false);
        status.setOnAction(e -> muatYangKosong());
    }

    void tampilkan(int zoom, double kiri, double atas, double lebar, double tinggi) {
        int jumlah = 1 << zoom;
        Map<Ubin, ImageView> berikutnya = new HashMap<>();
        int xAwal = Math.max(0, (int) Math.floor(kiri / UKURAN));
        int yAwal = Math.max(0, (int) Math.floor(atas / UKURAN));
        int xAkhir = Math.min(jumlah, (int) Math.ceil((kiri + lebar) / UKURAN));
        int yAkhir = Math.min(jumlah, (int) Math.ceil((atas + tinggi) / UKURAN));
        for (int x = xAwal; x < xAkhir; x++) {
            for (int y = yAwal; y < yAkhir; y++) {
                Ubin ubin = new Ubin(zoom, x, y);
                ImageView gambar = terlihat.computeIfAbsent(ubin, k -> new ImageView());
                gambar.setX(x * UKURAN - kiri);
                gambar.setY(y * UKURAN - atas);
                berikutnya.put(ubin, gambar);
            }
        }
        terlihat.clear();
        terlihat.putAll(berikutnya);
        getChildren().setAll(terlihat.values());
        muatYangKosong();
    }

    private void muatYangKosong() {
        terlihat.forEach((ubin, gambar) -> {
            if (gambar.getImage() != null || !memuat.add(ubin)) {
                return;
            }
            CompletableFuture.supplyAsync(() -> bacaUbin(ubin), PEKERJA)
                    .whenComplete((hasil, error) -> Platform.runLater(() -> {
                        memuat.remove(ubin);
                        ImageView tujuan = terlihat.get(ubin);
                        if (tujuan != null) {
                            tujuan.setImage(hasil);
                            perbaruiStatus();
                        }
                    }));
        });
        perbaruiStatus();
    }

    private void perbaruiStatus() {
        boolean memproses = terlihat.keySet().stream().anyMatch(memuat::contains);
        boolean kosong = terlihat.values().stream().anyMatch(g -> g.getImage() == null);
        status.setVisible(kosong);
        status.setDisable(memproses);
        status.setText(memproses ? "Memuat peta…" : "Peta belum lengkap. Coba lagi");
    }

    private Image bacaUbin(Ubin ubin) {
        Path file = CACHE.resolve(ubin.zoom + "-" + ubin.x + "-" + ubin.y + ".png");
        Image lama = null;
        try {
            if (Files.isRegularFile(file)) {
                lama = dekode(Files.readAllBytes(file));
                if (Files.getLastModifiedTime(file).toInstant().plus(MASA_CACHE).isAfter(Instant.now())) {
                    return lama;
                }
            }
        } catch (IOException ignored) {
            // Berkas rusak atau tidak dapat dibaca, ambil ulang dari server.
        }

        URI alamat = URI.create("https://tile.openstreetmap.org/" + ubin.zoom + "/" + ubin.x + "/" + ubin.y + ".png");
        HttpRequest permintaan = HttpRequest.newBuilder(alamat)
                .header("User-Agent", "VoltExpress-SPKLU/1.0 (JavaFX; Kelompok 5 PTIK UNJ)")
                .timeout(Duration.ofSeconds(9)).build();
        try {
            HttpResponse<byte[]> respons = http.send(permintaan, HttpResponse.BodyHandlers.ofByteArray());
            if (respons.statusCode() != 200) {
                throw new IOException("HTTP " + respons.statusCode());
            }
            Image gambar = dekode(respons.body());
            simpan(file, respons.body());
            return gambar;
        } catch (IOException ex) {
            System.err.println("Peta " + alamat + ": " + ex.getMessage());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
        return lama;
    }

    private static Image dekode(byte[] data) throws IOException {
        Image gambar = new Image(new ByteArrayInputStream(data));
        if (gambar.isError() || gambar.getWidth() != UKURAN || gambar.getHeight() != UKURAN) {
            throw new IOException("Gambar peta tidak valid.");
        }
        return gambar;
    }

    private static void simpan(Path file, byte[] data) {
        try {
            Files.createDirectories(CACHE);
            Path sementara = Files.createTempFile(CACHE, "ubin-", ".tmp");
            try {
                Files.write(sementara, data);
                Files.move(sementara, file, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(sementara);
            }
        } catch (IOException ex) {
            System.err.println("Gagal menyimpan cache peta: " + ex);
        }
    }
}
