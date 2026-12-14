package voltexpress.app.ui.pages.peta;

import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.Rectangle;
import voltexpress.app.ui.components.AnimasiHalus;
import voltexpress.app.ui.components.NavigasiContext;
import voltexpress.app.ui.components.PanelPesan;
import voltexpress.app.ui.components.StatusBadge;
import voltexpress.model.Charger;
import voltexpress.model.StasiunSPKLU;
import voltexpress.service.FormatUtils;

import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Halaman Peta SPKLU pada JavaFX:
 * Menampilkan peta koordinat interaktif seluruh stasiun SPKLU, pencarian lokasi gratis
 * via OpenStreetMap Nominatim, perhitungan jarak terdekat, dan tautan OpenStreetMap.
 */
public final class HalamanPeta extends ScrollPane {
    private static final Pattern PAT_LAT = Pattern.compile("\"lat\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern PAT_LON = Pattern.compile("\"lon\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern PAT_NAME = Pattern.compile("\"display_name\"\\s*:\\s*\"([^\"]+)\"");

    private final NavigasiContext nav;
    private final VBox konten = new VBox(14);
    private final TextField fieldCari = new TextField();
    private final PanelPesan pesan = new PanelPesan();
    private final Pane kanvasPeta = new Pane();
    private final VBox kartuDetail = new VBox(8);
    private final VBox daftarStasiunBox = new VBox(10);
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    private String stasiunFokusId;
    private double refLat;
    private double refLon;
    private String refLabel;
    private boolean punyaRef = false;
    private double zoomLevel = 1.0;

    public HalamanPeta(NavigasiContext nav) {
        this.nav = nav;
        setFitToWidth(true);
        konten.getStyleClass().add("page-content");
        setContent(konten);
        bangunLayout();
        muatUlang();
    }

    private void bangunLayout() {
        VBox kartuCari = new VBox(10);
        kartuCari.getStyleClass().add("card");

        HBox rowCari = new HBox(8);
        rowCari.setAlignment(Pos.CENTER_LEFT);
        fieldCari.setPromptText("Cari area (mis. Monas, BSD, Bekasi)...");
        HBox.setHgrow(fieldCari, Priority.ALWAYS);

        Button btnCari = new Button("Cari OSM");
        btnCari.getStyleClass().add("btn-info");
        btnCari.setOnAction(e -> cariNominatim());

        Button btnReset = new Button("Reset");
        btnReset.getStyleClass().add("btn-secondary");
        btnReset.setOnAction(e -> {
            punyaRef = false;
            refLabel = null;
            zoomLevel = 1.0;
            pesan.sembunyikan();
            renderPetaDanDaftar();
        });
        rowCari.getChildren().addAll(fieldCari, btnCari, btnReset);

        // Peta interaktif dengan kontrol zoom
        StackPane wadahPeta = new StackPane();
        kanvasPeta.setPrefHeight(330);
        kanvasPeta.setMinHeight(260);
        kanvasPeta.getStyleClass().add("javafx-map-canvas");
        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(kanvasPeta.widthProperty());
        clip.heightProperty().bind(kanvasPeta.heightProperty());
        clip.setArcWidth(24);
        clip.setArcHeight(24);
        kanvasPeta.setClip(clip);
        kanvasPeta.widthProperty().addListener((o, a, b) -> gambarPeta());
        kanvasPeta.heightProperty().addListener((o, a, b) -> gambarPeta());

        VBox kontrolZoom = new VBox(6);
        kontrolZoom.setPickOnBounds(false);
        kontrolZoom.setAlignment(Pos.TOP_RIGHT);
        kontrolZoom.setStyle("-fx-padding: 12;");
        Button bIn = new Button("+");
        bIn.getStyleClass().add("btn-secondary");
        bIn.setStyle("-fx-min-width: 34; -fx-min-height: 34; -fx-padding: 4;");
        bIn.setOnAction(e -> {
            zoomLevel = Math.min(2.4, zoomLevel + 0.25);
            gambarPeta();
        });
        Button bOut = new Button("-");
        bOut.getStyleClass().add("btn-secondary");
        bOut.setStyle("-fx-min-width: 34; -fx-min-height: 34; -fx-padding: 4;");
        bOut.setOnAction(e -> {
            zoomLevel = Math.max(0.75, zoomLevel - 0.25);
            gambarPeta();
        });
        kontrolZoom.getChildren().addAll(bIn, bOut);

        wadahPeta.getChildren().addAll(kanvasPeta, kontrolZoom);
        kartuDetail.setStyle("-fx-padding: 10 12 10 12; -fx-background-radius: 10;");
        kartuDetail.getStyleClass().add("sub-card-box");

        kartuCari.getChildren().addAll(rowCari, pesan, wadahPeta, kartuDetail);

        VBox kartuList = new VBox(10);
        kartuList.getStyleClass().add("card");
        Label judulList = new Label("Daftar Stasiun SPKLU");
        judulList.getStyleClass().add("card-title");
        kartuList.getChildren().addAll(judulList, daftarStasiunBox);

        konten.getChildren().addAll(kartuCari, kartuList);
    }

    public void muatUlang() {
        pesan.sembunyikan();
        renderPetaDanDaftar();
    }

    private void renderPetaDanDaftar() {
        List<StasiunSPKLU> semua = new ArrayList<>(nav.getService().daftarStasiun(""));
        if (semua.isEmpty()) {
            return;
        }
        if (stasiunFokusId == null || semua.stream().noneMatch(s -> s.getId().equals(stasiunFokusId))) {
            stasiunFokusId = semua.getFirst().getId();
        }
        if (punyaRef) {
            semua.sort(Comparator.comparingDouble(s -> hitungJarakKm(refLat, refLon, s.getLatitude(), s.getLongitude())));
        }
        gambarPeta();
        renderDetail();
        renderDaftar(semua);
    }

    private void gambarPeta() {
        kanvasPeta.getChildren().clear();
        double w = kanvasPeta.getWidth() > 0 ? kanvasPeta.getWidth() : 720;
        double h = kanvasPeta.getHeight() > 0 ? kanvasPeta.getHeight() : 320;

        List<StasiunSPKLU> stasiunList = nav.getService().daftarStasiun("");
        if (stasiunList.isEmpty()) {
            return;
        }

        // Hitung bounding box koordinat
        double minLat = stasiunList.stream().mapToDouble(StasiunSPKLU::getLatitude).min().orElse(-6.4);
        double maxLat = stasiunList.stream().mapToDouble(StasiunSPKLU::getLatitude).max().orElse(-6.1);
        double minLon = stasiunList.stream().mapToDouble(StasiunSPKLU::getLongitude).min().orElse(106.6);
        double maxLon = stasiunList.stream().mapToDouble(StasiunSPKLU::getLongitude).max().orElse(107.1);
        if (punyaRef) {
            minLat = Math.min(minLat, refLat);
            maxLat = Math.max(maxLat, refLat);
            minLon = Math.min(minLon, refLon);
            maxLon = Math.max(maxLon, refLon);
        }

        double centerLat = (minLat + maxLat) / 2.0;
        double centerLon = (minLon + maxLon) / 2.0;
        double spanLat = Math.max(0.18, (maxLat - minLat) * 1.28) / zoomLevel;
        double spanLon = Math.max(0.28, (maxLon - minLon) * 1.28) / zoomLevel;

        // Grid koordinat halus sebagai latar peta
        for (int i = 1; i < 8; i++) {
            double gx = (w / 8.0) * i;
            Line vl = new Line(gx, 0, gx, h);
            vl.setStroke(Color.rgb(148, 163, 184, 0.2));
            kanvasPeta.getChildren().add(vl);
        }
        for (int j = 1; j < 5; j++) {
            double gy = (h / 5.0) * j;
            Line hl = new Line(0, gy, w, gy);
            hl.setStroke(Color.rgb(148, 163, 184, 0.2));
            kanvasPeta.getChildren().add(hl);
        }

        Label watermark = new Label("Peta Koordinat Jabodetabek & Jawa Barat • OpenStreetMap");
        watermark.setStyle("-fx-font-size: 10.5px; -fx-text-fill: #64748B; -fx-padding: 8 12 8 12;");
        watermark.setLayoutX(8);
        watermark.setLayoutY(h - 28);
        kanvasPeta.getChildren().add(watermark);

        // Pin titik acuan pencarian Nominatim
        if (punyaRef) {
            double rx = proyeksiX(refLon, centerLon, spanLon, w);
            double ry = proyeksiY(refLat, centerLat, spanLat, h);
            Circle halo = new Circle(rx, ry, 14, Color.rgb(2, 132, 199, 0.22));
            Circle pin = new Circle(rx, ry, 7, Color.web("#0284C7"));
            pin.setStroke(Color.WHITE);
            pin.setStrokeWidth(2.5);
            Label lRef = new Label(refLabel != null ? refLabel : "Titik Acuan");
            lRef.setStyle("-fx-background-color: #0284C7; -fx-text-fill: #FFFFFF; -fx-font-size: 10.5px; "
                    + "-fx-font-weight: 700; -fx-padding: 2 7 2 7; -fx-background-radius: 6;");
            lRef.setLayoutX(Math.max(8, Math.min(w - 130, rx + 10)));
            lRef.setLayoutY(Math.max(8, ry - 12));
            kanvasPeta.getChildren().addAll(halo, pin, lRef);
        }

        // Pin stasiun SPKLU
        for (StasiunSPKLU st : stasiunList) {
            double x = proyeksiX(st.getLongitude(), centerLon, spanLon, w);
            double y = proyeksiY(st.getLatitude(), centerLat, spanLat, h);
            if (x < -20 || x > w + 20 || y < -20 || y > h + 20) {
                continue;
            }
            List<Charger> ch = nav.getService().daftarChargerStasiun(st.getId());
            long siap = ch.stream().filter(Charger::isTersedia).count();
            boolean fokus = st.getId().equals(stasiunFokusId);

            Color warnaPin = siap > 0 ? Color.web("#10B981") : Color.web("#E11D48");
            if (fokus) {
                Circle ring = new Circle(x, y, 16, Color.rgb(16, 185, 129, 0.28));
                kanvasPeta.getChildren().add(ring);
            }
            Circle dot = new Circle(x, y, fokus ? 10 : 8, warnaPin);
            dot.setStroke(Color.WHITE);
            dot.setStrokeWidth(2.5);
            dot.setStyle("-fx-cursor: hand;");
            dot.setOnMouseClicked(e -> {
                stasiunFokusId = st.getId();
                gambarPeta();
                renderDetail();
            });

            Label lbl = new Label(st.getId());
            lbl.setStyle(fokus
                    ? "-fx-background-color: #0B1628; -fx-text-fill: #34D399; -fx-font-size: 10px; -fx-font-weight: 800; -fx-padding: 2 6 2 6; -fx-background-radius: 6;"
                    : "-fx-background-color: rgba(15,23,42,0.75); -fx-text-fill: #FFFFFF; -fx-font-size: 9.5px; -fx-font-weight: 700; -fx-padding: 1 5 1 5; -fx-background-radius: 5;");
            lbl.setLayoutX(Math.max(4, Math.min(w - 60, x - 18)));
            lbl.setLayoutY(Math.max(4, y + 11));
            lbl.setOnMouseClicked(e -> {
                stasiunFokusId = st.getId();
                gambarPeta();
                renderDetail();
            });

            kanvasPeta.getChildren().addAll(dot, lbl);
        }
    }

    private void renderDetail() {
        kartuDetail.getChildren().clear();
        if (stasiunFokusId == null) {
            return;
        }
        StasiunSPKLU st = nav.getService().cariStasiun(stasiunFokusId);
        List<Charger> chs = nav.getService().daftarChargerStasiun(st.getId());
        long siap = chs.stream().filter(Charger::isTersedia).count();
        BigDecimal minTarif = chs.stream()
                .map(Charger::getTarifPerKwh)
                .min(BigDecimal::compareTo)
                .orElse(null);

        HBox atas = new HBox(10);
        atas.setAlignment(Pos.CENTER_LEFT);
        Label nama = new Label(st.getNama());
        nama.setStyle("-fx-font-weight: 800; -fx-font-size: 14.5px;");
        HBox.setHgrow(nama, Priority.ALWAYS);
        nama.setMaxWidth(Double.MAX_VALUE);
        atas.getChildren().addAll(nama, new StatusBadge(
                siap + "/" + chs.size() + " Siap",
                siap > 0 ? StatusBadge.Nada.HIJAU : StatusBadge.Nada.MERAH));

        String jarakInfo = punyaRef
                ? String.format(" • %.2f km dari titik acuan", hitungJarakKm(refLat, refLon, st.getLatitude(), st.getLongitude()))
                : "";
        Label sub = new Label(st.getLokasi() + " (" + String.format("%.4f, %.4f", st.getLatitude(), st.getLongitude()) + ")"
                + (minTarif != null ? " • Mulai " + FormatUtils.rupiah(minTarif) + "/kWh" : "") + jarakInfo);
        sub.getStyleClass().add("muted-text");
        sub.setWrapText(true);

        HBox aksi = new HBox(8);
        Button btnPilih = new Button("Pilih & Pesan Slot");
        btnPilih.getStyleClass().add("btn-primary");
        btnPilih.setOnAction(e -> nav.bukaStasiunDenganPilihan(st.getId()));

        Button btnOsm = new Button("Buka di OpenStreetMap");
        btnOsm.getStyleClass().add("btn-secondary");
        String url = String.format("https://www.openstreetmap.org/?mlat=%.6f&mlon=%.6f#map=16/%.6f/%.6f",
                st.getLatitude(), st.getLongitude(), st.getLatitude(), st.getLongitude());
        btnOsm.setOnAction(e -> nav.bukaTautanEksternal(url));

        aksi.getChildren().addAll(btnPilih, btnOsm);
        kartuDetail.getChildren().addAll(atas, sub, aksi);
    }

    private void renderDaftar(List<StasiunSPKLU> list) {
        daftarStasiunBox.getChildren().clear();
        for (StasiunSPKLU st : list) {
            List<Charger> ch = nav.getService().daftarChargerStasiun(st.getId());
            long siap = ch.stream().filter(Charger::isTersedia).count();
            HBox row = new HBox(10);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("sub-card-box");
            row.setStyle("-fx-padding: 11 13 11 13; -fx-background-radius: 11;");

            VBox info = new VBox(3);
            HBox.setHgrow(info, Priority.ALWAYS);
            HBox head = new HBox(8);
            head.setAlignment(Pos.CENTER_LEFT);
            Label nama = new Label(st.getNama());
            nama.setStyle("-fx-font-weight: 700;");
            head.getChildren().addAll(nama, new StatusBadge(
                    siap + "/" + ch.size() + " Siap",
                    siap > 0 ? StatusBadge.Nada.HIJAU : StatusBadge.Nada.MERAH));

            String jarak = punyaRef
                    ? String.format(" • %.2f km", hitungJarakKm(refLat, refLon, st.getLatitude(), st.getLongitude()))
                    : "";
            Label sub = new Label(st.getLokasi() + jarak);
            sub.getStyleClass().add("muted-text");
            sub.setWrapText(true);
            info.getChildren().addAll(head, sub);

            Button btnFokus = new Button("Fokus");
            btnFokus.getStyleClass().add("btn-secondary");
            btnFokus.setOnAction(e -> {
                stasiunFokusId = st.getId();
                gambarPeta();
                renderDetail();
            });

            Button btnPilih = new Button("Pilih");
            btnPilih.getStyleClass().add("btn-primary");
            btnPilih.setOnAction(e -> nav.bukaStasiunDenganPilihan(st.getId()));

            row.getChildren().addAll(info, btnFokus, btnPilih);
            AnimasiHalus.pasangEfekTekan(row);
            daftarStasiunBox.getChildren().add(row);
        }
    }

    private void cariNominatim() {
        String q = fieldCari.getText().trim();
        if (q.isEmpty()) {
            pesan.tampilkanError("Kata kunci kosong", "Masukkan nama area atau alamat di Indonesia.");
            return;
        }
        pesan.tampilkanInfo("Mencari lokasi...", "Menghubungi OpenStreetMap Nominatim untuk \"" + q + "\".");
        CompletableFuture.runAsync(() -> {
            try {
                String url = "https://nominatim.openstreetmap.org/search?format=json&limit=1&countrycodes=id&q="
                        + URLEncoder.encode(q, StandardCharsets.UTF_8);
                HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                        .timeout(Duration.ofSeconds(6))
                        .header("User-Agent", "VoltExpress-SPKLU/1.0 (Kelompok 5 UNJ)")
                        .GET()
                        .build();
                HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                String body = res.body();
                Matcher mLat = PAT_LAT.matcher(body);
                Matcher mLon = PAT_LON.matcher(body);
                Matcher mName = PAT_NAME.matcher(body);
                if (res.statusCode() == 200 && mLat.find() && mLon.find()) {
                    double lat = Double.parseDouble(mLat.group(1));
                    double lon = Double.parseDouble(mLon.group(1));
                    String nama = mName.find() ? mName.group(1).split(",")[0] : q;
                    Platform.runLater(() -> {
                        refLat = lat;
                        refLon = lon;
                        refLabel = nama;
                        punyaRef = true;
                        pesan.tampilkanSukses("Lokasi Ditemukan", nama + " — stasiun diurutkan dari jarak terdekat.");
                        renderPetaDanDaftar();
                    });
                } else {
                    Platform.runLater(() -> pesan.tampilkanError("Tidak Ditemukan", "Area \"" + q + "\" tidak ditemukan di Nominatim."));
                }
            } catch (Exception ex) {
                Platform.runLater(() -> pesan.tampilkanError("Gagal Mencari", "Tidak dapat menghubungi OpenStreetMap: " + ex.getMessage()));
            }
        });
    }

    private static double proyeksiX(double lon, double centerLon, double spanLon, double w) {
        return (w / 2.0) + ((lon - centerLon) / spanLon) * (w * 0.85);
    }

    private static double proyeksiY(double lat, double centerLat, double spanLat, double h) {
        return (h / 2.0) - ((lat - centerLat) / spanLat) * (h * 0.85);
    }

    public static double hitungJarakKm(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 6371.0 * 2.0 * Math.atan2(Math.sqrt(a), Math.sqrt(1.0 - a));
    }
}
