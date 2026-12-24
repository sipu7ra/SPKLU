package voltexpress.app.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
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

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;

/**
 * Server web lokal VoltExpress di http://localhost:8080 yang terhubung langsung
 * ke VoltExpressService sehingga aturan bisnis identik dengan JavaFX dan CLI.
 */
public final class VoltExpressWebServer {
    private static final DateTimeFormatter FMT_ISO_MENIT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    private final VoltExpressService service;
    private final HttpServer server;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    public VoltExpressWebServer(VoltExpressService service, int port) throws IOException {
        this(service, defaultHost(), port);
    }

    public VoltExpressWebServer(VoltExpressService service, String host, int port) throws IOException {
        this.service = service;
        this.server = HttpServer.create(new InetSocketAddress(host, port), 0);
        this.server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        daftarkanRute();
    }

    private static String defaultHost() {
        String propHost = System.getProperty("voltexpress.host");
        if (propHost != null && !propHost.isBlank()) {
            return propHost.trim();
        }
        String envHost = System.getenv("HOST");
        if (envHost != null && !envHost.isBlank()) {
            return envHost.trim();
        }
        String envPort = System.getenv("PORT");
        if (envPort != null && !envPort.isBlank()) {
            return "0.0.0.0";
        }
        return "127.0.0.1";
    }

    public static void main(String[] args) throws IOException {
        int port = 8080;
        String propPort = System.getProperty("voltexpress.port");
        String envPort = System.getenv("PORT");
        if (propPort != null && !propPort.isBlank()) {
            port = Integer.parseInt(propPort.trim());
        } else if (args.length > 0) {
            port = Integer.parseInt(args[0]);
        } else if (envPort != null && !envPort.isBlank()) {
            port = Integer.parseInt(envPort.trim());
        }
        String host = defaultHost();
        VoltExpressWebServer web = new VoltExpressWebServer(new VoltExpressService(), host, port);
        web.mulai();
        System.out.println("VoltExpress Web berjalan di http://" + host + ":" + web.getPort());
        System.out.println("Tekan Ctrl+C untuk menghentikan server.");
    }

    public void mulai() {
        server.start();
    }

    public void berhenti() {
        server.stop(0);
    }

    public int getPort() {
        return server.getAddress().getPort();
    }

    private void daftarkanRute() {
        server.createContext("/", ex -> layaniAset(ex, "/voltexpress/web/index.html", "text/html; charset=utf-8"));
        server.createContext("/styles.css", ex -> layaniAset(ex, "/voltexpress/web/styles.css", "text/css; charset=utf-8"));
        server.createContext("/app.js", ex -> layaniAset(ex, "/voltexpress/web/app.js", "application/javascript; charset=utf-8"));

        server.createContext("/api/snapshot", this::apiSnapshot);
        server.createContext("/api/geocode", this::apiGeocode);
        server.createContext("/api/cek-ketersediaan", this::apiCekKetersediaan);
        server.createContext("/api/estimasi", this::apiEstimasi);
        server.createContext("/api/reservasi/buat", this::apiBuatReservasi);
        server.createContext("/api/reservasi/selesai", this::apiSelesaiReservasi);
        server.createContext("/api/reservasi/batal", this::apiBatalReservasi);
        server.createContext("/api/pembayaran", this::apiPembayaran);
        server.createContext("/api/kendaraan/tambah", this::apiTambahKendaraan);
        server.createContext("/api/kendaraan/ubah", this::apiUbahKendaraan);
        server.createContext("/api/kendaraan/hapus", this::apiHapusKendaraan);

        server.createContext("/api/admin/stasiun/tambah", this::apiAdminTambahStasiun);
        server.createContext("/api/admin/stasiun/ubah", this::apiAdminUbahStasiun);
        server.createContext("/api/admin/charger/tambah", this::apiAdminTambahCharger);
        server.createContext("/api/admin/charger/ubah", this::apiAdminUbahCharger);
        server.createContext("/api/admin/charger/status", this::apiAdminStatusCharger);
        server.createContext("/api/admin/reset", this::apiAdminReset);
    }

    private void apiSnapshot(HttpExchange ex) throws IOException {
        tangani(ex, "GET", () -> {
            Map<String, String> q = parseQuery(ex.getRequestURI().getRawQuery());
            String mode = q.getOrDefault("mode", "pelanggan");
            String pelangganId = q.getOrDefault("pelangganId", "PLG-001");
            String adminId = q.getOrDefault("adminId", "ADM-001");

            List<Pelanggan> pelangganList = service.daftarPelanggan();
            List<Admin> adminList = service.daftarAdmin();
            List<StasiunSPKLU> stasiunList = service.daftarStasiun("");
            List<Charger> chargerList = service.daftarSemuaCharger("", null);

            StringBuilder sb = new StringBuilder("{");
            sb.append("\"pelanggan\":[");
            for (int i = 0; i < pelangganList.size(); i++) {
                Pelanggan p = pelangganList.get(i);
                if (i > 0) sb.append(',');
                sb.append("{\"id\":").append(JsonLite.str(p.getId()))
                        .append(",\"nama\":").append(JsonLite.str(p.getNama()))
                        .append(",\"email\":").append(JsonLite.str(p.getEmail())).append('}');
            }
            sb.append("],\"admin\":[");
            for (int i = 0; i < adminList.size(); i++) {
                Admin a = adminList.get(i);
                if (i > 0) sb.append(',');
                sb.append("{\"id\":").append(JsonLite.str(a.getId()))
                        .append(",\"nama\":").append(JsonLite.str(a.getNama())).append('}');
            }
            sb.append("],\"stasiun\":[");
            for (int i = 0; i < stasiunList.size(); i++) {
                StasiunSPKLU st = stasiunList.get(i);
                if (i > 0) sb.append(',');
                sb.append("{\"id\":").append(JsonLite.str(st.getId()))
                        .append(",\"nama\":").append(JsonLite.str(st.getNama()))
                        .append(",\"lokasi\":").append(JsonLite.str(st.getLokasi()))
                        .append(",\"latitude\":").append(st.getLatitude())
                        .append(",\"longitude\":").append(st.getLongitude()).append('}');
            }
            sb.append("],\"charger\":[");
            for (int i = 0; i < chargerList.size(); i++) {
                Charger c = chargerList.get(i);
                if (i > 0) sb.append(',');
                List<Reservasi> jadwal = service.jadwalAktifCharger(c.getId());
                sb.append("{\"id\":").append(JsonLite.str(c.getId()))
                        .append(",\"stasiunId\":").append(JsonLite.str(c.getStasiunId()))
                        .append(",\"jenis\":").append(JsonLite.str(c.getJenis()))
                        .append(",\"tarifPerKwh\":").append(JsonLite.num(c.getTarifPerKwh()))
                        .append(",\"status\":").append(JsonLite.str(c.getStatus().name()))
                        .append(",\"statusLabel\":").append(JsonLite.str(c.getStatus().getLabel()))
                        .append(",\"jadwalAktif\":[");
                for (int j = 0; j < jadwal.size(); j++) {
                    Reservasi jr = jadwal.get(j);
                    if (j > 0) sb.append(',');
                    sb.append("{\"id\":").append(JsonLite.str(jr.getId()))
                            .append(",\"rentang\":").append(JsonLite.str(FormatUtils.rentangWaktu(jr.getMulai(), jr.getSelesai())))
                            .append('}');
                }
                sb.append("]}");
            }
            sb.append(']');

            if ("admin".equalsIgnoreCase(mode)) {
                List<RingkasanReservasi> semuaRes = service.daftarSemuaReservasiAdmin(adminId);
                List<RingkasanTransaksi> semuaTrx = service.daftarSemuaTransaksiAdmin(adminId);
                sb.append(",\"kendaraan\":[]");
                sb.append(",\"reservasi\":").append(jsonReservasiList(semuaRes));
                sb.append(",\"transaksi\":").append(jsonTransaksiList(semuaTrx));
            } else {
                List<Kendaraan> kendaraan = service.daftarKendaraanPelanggan(pelangganId);
                List<RingkasanReservasi> reservasi = service.daftarReservasiPelanggan(pelangganId, null);
                List<RingkasanTransaksi> transaksi = service.daftarRiwayatTransaksi(pelangganId, null, "");
                sb.append(",\"kendaraan\":[");
                for (int i = 0; i < kendaraan.size(); i++) {
                    Kendaraan k = kendaraan.get(i);
                    if (i > 0) sb.append(',');
                    sb.append("{\"id\":").append(JsonLite.str(k.getId()))
                            .append(",\"merek\":").append(JsonLite.str(k.getMerek()))
                            .append(",\"plat\":").append(JsonLite.str(k.getPlat()))
                            .append(",\"label\":").append(JsonLite.str(k.getLabelRingkas())).append('}');
                }
                sb.append("],\"reservasi\":").append(jsonReservasiList(reservasi));
                sb.append(",\"transaksi\":").append(jsonTransaksiList(transaksi));
            }

            sb.append('}');
            return sb.toString();
        });
    }

    private void apiCekKetersediaan(HttpExchange ex) throws IOException {
        tangani(ex, "POST", () -> {
            Map<String, String> p = bacaJsonBody(ex);
            HasilKetersediaan h = service.cekKetersediaan(
                    p.get("chargerId"),
                    parseWaktu(p.get("mulai")),
                    parseWaktu(p.get("selesai")));
            return "{\"tersedia\":" + h.tersedia() + ",\"pesan\":" + JsonLite.str(h.pesan()) + "}";
        });
    }

    private void apiEstimasi(HttpExchange ex) throws IOException {
        tangani(ex, "POST", () -> {
            Map<String, String> p = bacaJsonBody(ex);
            BigDecimal target = parseDesimal(p.get("targetKwh"), "Target kWh");
            BigDecimal est = service.estimasiBiaya(p.get("chargerId"), target);
            return "{\"estimasi\":" + JsonLite.num(est) + ",\"formatted\":" + JsonLite.str(FormatUtils.rupiah(est)) + "}";
        });
    }

    private void apiBuatReservasi(HttpExchange ex) throws IOException {
        tangani(ex, "POST", () -> {
            Map<String, String> p = bacaJsonBody(ex);
            BigDecimal target = parseDesimal(p.get("targetKwh"), "Target kWh");
            Reservasi r = service.buatReservasi(
                    p.get("pelangganId"),
                    p.get("chargerId"),
                    p.get("kendaraanId"),
                    parseWaktu(p.get("mulai")),
                    parseWaktu(p.get("selesai")),
                    target);
            return "{\"id\":" + JsonLite.str(r.getId()) + ",\"pesan\":"
                    + JsonLite.str("Reservasi " + r.getId() + " berhasil dibuat.") + "}";
        });
    }

    private void apiSelesaiReservasi(HttpExchange ex) throws IOException {
        tangani(ex, "POST", () -> {
            Map<String, String> p = bacaJsonBody(ex);
            BigDecimal aktual = parseDesimal(p.get("energiKwh"), "Energi aktual (kWh)");
            RingkasanTransaksi rt = service.selesaikanPengisian(
                    p.get("pelangganId"), p.get("reservasiId"), aktual);
            return "{\"transaksiId\":" + JsonLite.str(rt.transaksi().getId())
                    + ",\"total\":" + JsonLite.num(rt.transaksi().getTotal())
                    + ",\"pesan\":" + JsonLite.str("Pengisian selesai! Transaksi " + rt.transaksi().getId()
                    + " tercatat dengan biaya aktual " + FormatUtils.rupiah(rt.transaksi().getTotal()) + ".") + "}";
        });
    }

    private void apiBatalReservasi(HttpExchange ex) throws IOException {
        tangani(ex, "POST", () -> {
            Map<String, String> p = bacaJsonBody(ex);
            Reservasi r = service.batalkanReservasi(p.get("pelangganId"), p.get("reservasiId"));
            return "{\"id\":" + JsonLite.str(r.getId())
                    + ",\"pesan\":" + JsonLite.str("Reservasi " + r.getId() + " dibatalkan dan slot kembali tersedia.") + "}";
        });
    }

    private void apiPembayaran(HttpExchange ex) throws IOException {
        tangani(ex, "POST", () -> {
            Map<String, String> p = bacaJsonBody(ex);
            Pembayaran.MetodePembayaran metode = Pembayaran.MetodePembayaran.valueOf(p.get("metode"));
            Pembayaran bayar = service.prosesSimulasiPembayaran(
                    p.get("pelangganId"), p.get("transaksiId"), metode);
            return "{\"idPembayaran\":" + JsonLite.str(bayar.getIdPembayaran())
                    + ",\"pesan\":" + JsonLite.str("Simulasi Pembayaran berhasil (" + bayar.getIdPembayaran() + "). Status kini LUNAS.") + "}";
        });
    }

    private void apiTambahKendaraan(HttpExchange ex) throws IOException {
        tangani(ex, "POST", () -> {
            Map<String, String> p = bacaJsonBody(ex);
            Kendaraan k = service.tambahKendaraan(p.get("pelangganId"), p.get("merek"), p.get("plat"));
            return "{\"id\":" + JsonLite.str(k.getId())
                    + ",\"pesan\":" + JsonLite.str("Kendaraan " + k.getLabelRingkas() + " ditambahkan.") + "}";
        });
    }

    private void apiUbahKendaraan(HttpExchange ex) throws IOException {
        tangani(ex, "POST", () -> {
            Map<String, String> p = bacaJsonBody(ex);
            Kendaraan k = service.ubahKendaraan(p.get("pelangganId"), p.get("kendaraanId"), p.get("merek"), p.get("plat"));
            return "{\"id\":" + JsonLite.str(k.getId())
                    + ",\"pesan\":" + JsonLite.str("Kendaraan diperbarui menjadi " + k.getLabelRingkas() + ".") + "}";
        });
    }

    private void apiHapusKendaraan(HttpExchange ex) throws IOException {
        tangani(ex, "POST", () -> {
            Map<String, String> p = bacaJsonBody(ex);
            service.hapusKendaraan(p.get("pelangganId"), p.get("kendaraanId"));
            return "{\"pesan\":" + JsonLite.str("Kendaraan dihapus dari daftar aktif. Referensi riwayat tetap aman.") + "}";
        });
    }

    private void apiGeocode(HttpExchange ex) throws IOException {
        tangani(ex, "GET", () -> {
            Map<String, String> q = parseQuery(ex.getRequestURI().getRawQuery());
            String query = q.getOrDefault("q", "").trim();
            if (query.isEmpty()) {
                throw new IllegalArgumentException("Kata kunci pencarian lokasi wajib diisi.");
            }
            try {
                String url = "https://nominatim.openstreetmap.org/search?format=json&limit=3&countrycodes=id&q="
                        + URLEncoder.encode(query, StandardCharsets.UTF_8);
                HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                        .timeout(Duration.ofSeconds(6))
                        .header("User-Agent", "VoltExpress-SPKLU/1.0 (Proyek PBO Kelompok 5 UNJ)")
                        .header("Accept", "application/json")
                        .GET()
                        .build();
                HttpResponse<String> res = httpClient.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                if (res.statusCode() != 200) {
                    throw new IllegalStateException("Layanan geocoding OSM mengembalikan status " + res.statusCode());
                }
                return res.body();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Pencarian lokasi terhenti.");
            } catch (IOException e) {
                throw new IllegalStateException("Gagal menghubungi layanan OpenStreetMap Nominatim: " + e.getMessage());
            }
        });
    }

    private void apiAdminTambahStasiun(HttpExchange ex) throws IOException {
        tangani(ex, "POST", () -> {
            Map<String, String> p = bacaJsonBody(ex);
            double lat = parseKoordinatAtauDefault(p.get("latitude"), StasiunSPKLU.DEFAULT_LAT, "Latitude");
            double lon = parseKoordinatAtauDefault(p.get("longitude"), StasiunSPKLU.DEFAULT_LON, "Longitude");
            StasiunSPKLU st = service.tambahStasiun(p.get("adminId"), p.get("nama"), p.get("lokasi"), lat, lon);
            return "{\"id\":" + JsonLite.str(st.getId())
                    + ",\"pesan\":" + JsonLite.str("Stasiun " + st.getNama() + " ditambahkan.") + "}";
        });
    }

    private void apiAdminUbahStasiun(HttpExchange ex) throws IOException {
        tangani(ex, "POST", () -> {
            Map<String, String> p = bacaJsonBody(ex);
            StasiunSPKLU lama = service.cariStasiun(p.get("stasiunId"));
            double lat = parseKoordinatAtauDefault(p.get("latitude"), lama.getLatitude(), "Latitude");
            double lon = parseKoordinatAtauDefault(p.get("longitude"), lama.getLongitude(), "Longitude");
            StasiunSPKLU st = service.ubahStasiun(p.get("adminId"), p.get("stasiunId"), p.get("nama"), p.get("lokasi"), lat, lon);
            return "{\"id\":" + JsonLite.str(st.getId())
                    + ",\"pesan\":" + JsonLite.str("Stasiun " + st.getId() + " diperbarui.") + "}";
        });
    }

    private void apiAdminTambahCharger(HttpExchange ex) throws IOException {
        tangani(ex, "POST", () -> {
            Map<String, String> p = bacaJsonBody(ex);
            BigDecimal tarif = parseDesimal(p.get("tarifPerKwh"), "Tarif per kWh");
            Charger.Status status = Charger.Status.valueOf(p.getOrDefault("status", "OPERASIONAL"));
            Charger c = service.tambahCharger(p.get("adminId"), p.get("stasiunId"), p.get("jenis"), tarif, status);
            return "{\"id\":" + JsonLite.str(c.getId())
                    + ",\"pesan\":" + JsonLite.str("Charger " + c.getId() + " ditambahkan.") + "}";
        });
    }

    private void apiAdminUbahCharger(HttpExchange ex) throws IOException {
        tangani(ex, "POST", () -> {
            Map<String, String> p = bacaJsonBody(ex);
            BigDecimal tarif = parseDesimal(p.get("tarifPerKwh"), "Tarif per kWh");
            Charger.Status status = Charger.Status.valueOf(p.get("status"));
            Charger c = service.ubahCharger(p.get("adminId"), p.get("chargerId"), p.get("jenis"), tarif, status);
            return "{\"id\":" + JsonLite.str(c.getId())
                    + ",\"pesan\":" + JsonLite.str("Charger " + c.getId() + " diperbarui.") + "}";
        });
    }

    private void apiAdminStatusCharger(HttpExchange ex) throws IOException {
        tangani(ex, "POST", () -> {
            Map<String, String> p = bacaJsonBody(ex);
            Charger.Status status = Charger.Status.valueOf(p.get("status"));
            Charger c = service.ubahStatusCharger(p.get("adminId"), p.get("chargerId"), status);
            return "{\"id\":" + JsonLite.str(c.getId())
                    + ",\"pesan\":" + JsonLite.str("Status charger " + c.getId() + " diubah ke " + c.getStatus().getLabel() + ".") + "}";
        });
    }

    private void apiAdminReset(HttpExchange ex) throws IOException {
        tangani(ex, "POST", () -> {
            Map<String, String> p = bacaJsonBody(ex);
            service.resetDataContoh(p.get("adminId"));
            return "{\"pesan\":" + JsonLite.str("Seluruh data dipulihkan ke pengaturan awal.") + "}";
        });
    }

    private String jsonReservasiList(List<RingkasanReservasi> list) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            RingkasanReservasi rr = list.get(i);
            Reservasi r = rr.reservasi();
            if (i > 0) sb.append(',');
            sb.append("{\"id\":").append(JsonLite.str(r.getId()))
                    .append(",\"pelangganId\":").append(JsonLite.str(r.getPelangganId()))
                    .append(",\"chargerId\":").append(JsonLite.str(r.getChargerId()))
                    .append(",\"namaStasiun\":").append(JsonLite.str(rr.stasiun() == null ? "-" : rr.stasiun().getNama()))
                    .append(",\"jenisCharger\":").append(JsonLite.str(rr.charger() == null ? r.getChargerId() : rr.charger().getJenis()))
                    .append(",\"kendaraanLabel\":").append(JsonLite.str(r.getKendaraanLabel()))
                    .append(",\"rentangWaktu\":").append(JsonLite.str(FormatUtils.rentangWaktu(r.getMulai(), r.getSelesai())))
                    .append(",\"tarifPerKwh\":").append(JsonLite.num(r.getTarifPerKwh()))
                    .append(",\"targetKwh\":").append(JsonLite.num(r.getTargetKwh()))
                    .append(",\"estimasiBiaya\":").append(JsonLite.num(r.getEstimasiBiaya()))
                    .append(",\"status\":").append(JsonLite.str(r.getStatus().name()))
                    .append(",\"statusLabel\":").append(JsonLite.str(r.getStatus().getLabel()))
                    .append(",\"transaksiId\":").append(JsonLite.str(rr.transaksi() == null ? null : rr.transaksi().getId()))
                    .append(",\"totalAktual\":").append(JsonLite.num(rr.transaksi() == null ? null : rr.transaksi().getTotal()))
                    .append(",\"energiAktual\":").append(JsonLite.num(rr.transaksi() == null ? null : rr.transaksi().getEnergiKwh()))
                    .append(",\"statusBayar\":").append(JsonLite.str(rr.pembayaran() == null ? null : rr.pembayaran().getStatus().name()))
                    .append('}');
        }
        sb.append(']');
        return sb.toString();
    }

    private String jsonTransaksiList(List<RingkasanTransaksi> list) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            RingkasanTransaksi rt = list.get(i);
            Transaksi t = rt.transaksi();
            Pembayaran p = rt.pembayaran();
            if (i > 0) sb.append(',');
            sb.append("{\"id\":").append(JsonLite.str(t.getId()))
                    .append(",\"reservasiId\":").append(JsonLite.str(t.getReservasiId()))
                    .append(",\"namaStasiun\":").append(JsonLite.str(t.getNamaStasiun()))
                    .append(",\"jenisCharger\":").append(JsonLite.str(t.getJenisCharger()))
                    .append(",\"kendaraanLabel\":").append(JsonLite.str(t.getKendaraanLabel()))
                    .append(",\"targetEstimasiKwh\":").append(JsonLite.num(t.getTargetEstimasiKwh()))
                    .append(",\"estimasiBiaya\":").append(JsonLite.num(t.getEstimasiBiaya()))
                    .append(",\"energiKwh\":").append(JsonLite.num(t.getEnergiKwh()))
                    .append(",\"tarifPerKwh\":").append(JsonLite.num(t.getTarifPerKwh()))
                    .append(",\"total\":").append(JsonLite.num(t.getTotal()))
                    .append(",\"dibuat\":").append(JsonLite.str(FormatUtils.waktu(t.getDibuat())))
                    .append(",\"idPembayaran\":").append(JsonLite.str(p == null ? null : p.getIdPembayaran()))
                    .append(",\"statusBayar\":").append(JsonLite.str(p == null ? "BELUM_DIBAYAR" : p.getStatus().name()))
                    .append(",\"statusBayarLabel\":").append(JsonLite.str(p == null ? "Belum Dibayar" : p.getStatus().getLabel()))
                    .append(",\"metode\":").append(JsonLite.str(p != null && p.getMetode() != null ? p.getMetode().getLabel() : null))
                    .append(",\"waktuBayar\":").append(JsonLite.str(p != null && p.getWaktu() != null ? FormatUtils.waktu(p.getWaktu()) : null))
                    .append('}');
        }
        sb.append(']');
        return sb.toString();
    }

    @FunctionalInterface
    private interface HandlerJson {
        String jalankan() throws IOException;
    }

    private void tangani(HttpExchange ex, String methodWajib, HandlerJson handler) throws IOException {
        if (!ex.getRequestMethod().equalsIgnoreCase(methodWajib)) {
            kirimJson(ex, 405, "{\"error\":\"Metode tidak diizinkan\"}");
            return;
        }
        try {
            String json = handler.jalankan();
            kirimJson(ex, 200, json);
        } catch (SecurityException e) {
            kirimJson(ex, 403, "{\"error\":" + JsonLite.str(e.getMessage()) + "}");
        } catch (IllegalStateException e) {
            kirimJson(ex, 409, "{\"error\":" + JsonLite.str(e.getMessage()) + "}");
        } catch (IllegalArgumentException e) {
            kirimJson(ex, 400, "{\"error\":" + JsonLite.str(e.getMessage()) + "}");
        } catch (RuntimeException e) {
            kirimJson(ex, 500, "{\"error\":" + JsonLite.str(e.getMessage()) + "}");
        }
    }

    private void layaniAset(HttpExchange ex, String resourcePath, String contentType) throws IOException {
        try (InputStream is = getClass().getResourceAsStream(resourcePath)) {
            if (is == null) {
                kirimTeks(ex, 404, "text/plain; charset=utf-8", "Tidak ditemukan: " + resourcePath);
                return;
            }
            byte[] bytes = is.readAllBytes();
            ex.getResponseHeaders().set("Content-Type", contentType);
            ex.getResponseHeaders().set("Cache-Control", "no-store");
            ex.sendResponseHeaders(200, bytes.length);
            ex.getResponseBody().write(bytes);
            ex.close();
        }
    }

    private static Map<String, String> bacaJsonBody(HttpExchange ex) throws IOException {
        byte[] bytes = ex.getRequestBody().readAllBytes();
        return JsonLite.parseObjekDatar(new String(bytes, StandardCharsets.UTF_8));
    }

    private static Map<String, String> parseQuery(String raw) {
        Map<String, String> map = new LinkedHashMap<>();
        if (raw == null || raw.isBlank()) {
            return map;
        }
        for (String part : raw.split("&")) {
            int eq = part.indexOf('=');
            if (eq > 0) {
                String k = URLDecoder.decode(part.substring(0, eq), StandardCharsets.UTF_8);
                String v = URLDecoder.decode(part.substring(eq + 1), StandardCharsets.UTF_8);
                map.put(k, v);
            }
        }
        return map;
    }

    private static LocalDateTime parseWaktu(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Tanggal dan jam wajib diisi.");
        }
        return LocalDateTime.parse(raw.trim(), FMT_ISO_MENIT);
    }

    private static double parseKoordinatAtauDefault(String raw, double nilaiDefault, String field) {
        if (raw == null || raw.isBlank()) {
            return nilaiDefault;
        }
        try {
            return Double.parseDouble(raw.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(field + " harus berupa angka desimal valid (contoh: -6.2256).");
        }
    }

    private static BigDecimal parseDesimal(String raw, String field) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException(field + " wajib diisi.");
        }
        try {
            return new BigDecimal(raw.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(field + " harus berupa angka valid.");
        }
    }

    private static void kirimJson(HttpExchange ex, int status, String json) throws IOException {
        kirimTeks(ex, status, "application/json; charset=utf-8", json);
    }

    private static void kirimTeks(HttpExchange ex, int status, String contentType, String isi) throws IOException {
        byte[] bytes = isi.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", contentType);
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        ex.sendResponseHeaders(status, bytes.length);
        ex.getResponseBody().write(bytes);
        ex.close();
    }
}
