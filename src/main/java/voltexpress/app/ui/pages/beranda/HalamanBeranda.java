package voltexpress.app.ui.pages.beranda;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Slider;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import voltexpress.app.ui.components.AnimasiHalus;
import voltexpress.app.ui.components.NavigasiContext;
import voltexpress.app.ui.components.StatusBadge;
import voltexpress.model.Charger;
import voltexpress.model.Kendaraan;
import voltexpress.model.Pembayaran;
import voltexpress.model.Reservasi;
import voltexpress.model.StasiunSPKLU;
import voltexpress.service.FormatUtils;
import voltexpress.service.RingkasanReservasi;
import voltexpress.service.RingkasanTransaksi;
import voltexpress.service.VoltExpressService;

import java.math.BigDecimal;
import java.util.List;

/**
 * Halaman Beranda yang langsung menonjolkan fitur utama (aksi cepat, kalkulator estimasi,
 * tagihan aktif, dan daftar SPKLU siap pakai) dengan teks ringkas dan mudah dipahami.
 */
public final class HalamanBeranda extends ScrollPane {
    private final NavigasiContext nav;
    private final VBox konten = new VBox(14);
    private double homeKwh = 25;
    private String homeChargerId;

    public HalamanBeranda(NavigasiContext nav) {
        this.nav = nav;
        setFitToWidth(true);
        konten.getStyleClass().add("page-content");
        setContent(konten);
        muatUlang();
    }

    public void muatUlang() {
        konten.getChildren().clear();
        VoltExpressService svc = nav.getService();
        String pid = nav.getPelangganAktif().getId();
        boolean sempit = nav.isModeAndroid();

        List<StasiunSPKLU> stasiunList = svc.daftarStasiun("");
        List<Charger> chargerOp = svc.daftarSemuaCharger("", Charger.Status.OPERASIONAL);
        List<Kendaraan> kendaraanList = svc.daftarKendaraanPelanggan(pid);
        List<RingkasanReservasi> reservasiAktif = svc.daftarReservasiPelanggan(pid, Reservasi.Status.AKTIF);
        List<RingkasanTransaksi> belumBayar = svc.daftarRiwayatTransaksi(pid, Pembayaran.Status.BELUM_DIBAYAR, "");
        BigDecimal totalTagihan = belumBayar.stream()
                .map(rt -> rt.pembayaran().getJumlah())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Baris sapaan + pil status ringkas
        HBox greeting = new HBox(10);
        greeting.setAlignment(Pos.CENTER_LEFT);
        Label sapa = new Label("Halo, " + nav.getPelangganAktif().getNama());
        sapa.setStyle("-fx-font-size: 20px; -fx-font-weight: 800;");
        HBox.setHgrow(sapa, Priority.ALWAYS);
        sapa.setMaxWidth(Double.MAX_VALUE);

        HBox pills = new HBox(8,
                buatPill(stasiunList.size() + " SPKLU"),
                buatPill(chargerOp.size() + " Charger Siap"),
                buatPill(kendaraanList.size() + " Mobil"));
        greeting.getChildren().addAll(sapa, pills);

        // 4 Kartu Aksi Utama (langsung fitur)
        VBox t1 = buatTileAksi("Pesan Charger", chargerOp.size() + " siap dipakai", "action-tile-emerald",
                () -> nav.bukaHalaman(NavigasiContext.Halaman.STASIUN));
        VBox t2 = buatTileAksi("Peta SPKLU", stasiunList.size() + " lokasi", "action-tile-sky",
                () -> nav.bukaHalaman(NavigasiContext.Halaman.PETA));
        VBox t3 = buatTileAksi("Bayar Tagihan",
                belumBayar.isEmpty() ? "Semua lunas" : belumBayar.size() + " belum dibayar",
                "action-tile-amber", () -> nav.bukaHalaman(NavigasiContext.Halaman.PEMBAYARAN));
        VBox t4 = buatTileAksi("Mobil Saya", kendaraanList.size() + " terdaftar", "action-tile-indigo",
                () -> nav.bukaHalaman(NavigasiContext.Halaman.KENDARAAN));

        Pane aksiGrid = susunGridKpi(sempit, t1, t2, t3, t4);
        AnimasiHalus.munculBerurutan(List.of(t1, t2, t3, t4));

        // 2 Fitur Langsung: Kalkulator Estimasi Cepat + Tagihan/Jadwal Aktif
        VBox cardEstimasi = buatKartuEstimasiCepat(svc, chargerOp);
        VBox cardStatus = buatKartuStatusLangsung(belumBayar, totalTagihan, reservasiAktif);
        Pane fiturRow;
        if (sempit) {
            fiturRow = new VBox(14, cardEstimasi, cardStatus);
        } else {
            HBox row = new HBox(14, cardEstimasi, cardStatus);
            HBox.setHgrow(cardEstimasi, Priority.ALWAYS);
            HBox.setHgrow(cardStatus, Priority.ALWAYS);
            fiturRow = row;
        }

        // Daftar horizontal SPKLU siap pakai
        VBox kartuJelajah = new VBox(10);
        kartuJelajah.getStyleClass().add("card");
        HBox headJelajah = new HBox(10);
        headJelajah.setAlignment(Pos.CENTER_LEFT);
        Label judulJelajah = new Label("SPKLU Siap Pakai (" + stasiunList.size() + ")");
        judulJelajah.getStyleClass().add("card-title");
        HBox.setHgrow(judulJelajah, Priority.ALWAYS);
        judulJelajah.setMaxWidth(Double.MAX_VALUE);
        Button btnSemua = new Button("Semua");
        btnSemua.getStyleClass().add("btn-secondary");
        btnSemua.setOnAction(e -> nav.bukaHalaman(NavigasiContext.Halaman.STASIUN));
        headJelajah.getChildren().addAll(judulJelajah, btnSemua);

        HBox stripStasiun = new HBox(12);
        stripStasiun.setStyle("-fx-padding: 2 2 6 2;");
        for (StasiunSPKLU st : stasiunList) {
            List<Charger> chargers = svc.daftarChargerStasiun(st.getId());
            long siap = chargers.stream().filter(Charger::isTersedia).count();
            BigDecimal minTarif = chargers.stream()
                    .map(Charger::getTarifPerKwh)
                    .min(BigDecimal::compareTo)
                    .orElse(BigDecimal.ZERO);

            VBox tile = new VBox(7);
            tile.getStyleClass().add("sub-card-box");
            tile.setPrefWidth(218);
            tile.setMinWidth(218);
            tile.setStyle("-fx-padding: 13; -fx-background-radius: 14;");

            Region strip = new Region();
            strip.setPrefHeight(3);
            strip.setMaxWidth(Double.MAX_VALUE);
            strip.getStyleClass().add("kpi-accent-emerald");

            StatusBadge badge = new StatusBadge(
                    siap + "/" + chargers.size() + " Siap",
                    siap > 0 ? StatusBadge.Nada.HIJAU : StatusBadge.Nada.MERAH);
            Label nama = new Label(st.getNama().replace("SPKLU VoltExpress ", ""));
            nama.setStyle("-fx-font-weight: 800; -fx-font-size: 14px;");
            nama.setWrapText(true);
            Label lok = new Label(st.getLokasi());
            lok.getStyleClass().add("muted-text");
            lok.setWrapText(true);
            Label harga = new Label("Mulai " + FormatUtils.rupiah(minTarif) + "/kWh");
            harga.getStyleClass().add("price-highlight");
            harga.setStyle("-fx-font-size: 13.5px;");

            Button btnPilih = new Button("Pilih");
            btnPilih.getStyleClass().add("btn-primary");
            btnPilih.setMaxWidth(Double.MAX_VALUE);
            btnPilih.setOnAction(e -> nav.bukaStasiunDenganPilihan(st.getId()));

            tile.getChildren().addAll(strip, badge, nama, lok, harga, btnPilih);
            AnimasiHalus.pasangEfekTekan(tile);
            stripStasiun.getChildren().add(tile);
        }

        ScrollPane hScroll = new ScrollPane(stripStasiun);
        hScroll.setFitToHeight(true);
        hScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        hScroll.setHbarPolicy(sempit ? ScrollPane.ScrollBarPolicy.NEVER : ScrollPane.ScrollBarPolicy.AS_NEEDED);
        hScroll.getStyleClass().add("horizontal-scroll");

        kartuJelajah.getChildren().addAll(headJelajah, hScroll);
        konten.getChildren().addAll(greeting, aksiGrid, fiturRow, kartuJelajah);
    }

    private VBox buatKartuEstimasiCepat(VoltExpressService svc, List<Charger> chargerOp) {
        VBox card = new VBox(10);
        card.getStyleClass().add("card");
        card.setMaxWidth(Double.MAX_VALUE);
        Label judul = new Label("Hitung Estimasi Biaya");
        judul.getStyleClass().add("card-title");

        if (chargerOp.isEmpty()) {
            card.getChildren().addAll(judul, new Label("Belum ada charger operasional."));
            return card;
        }
        Charger terpilih = chargerOp.stream()
                .filter(c -> c.getId().equals(homeChargerId))
                .findFirst()
                .orElse(chargerOp.getFirst());
        homeChargerId = terpilih.getId();

        ComboBox<Charger> combo = new ComboBox<>();
        combo.getItems().setAll(chargerOp);
        combo.setValue(terpilih);
        combo.setMaxWidth(Double.MAX_VALUE);

        HBox rowTarget = new HBox(8);
        rowTarget.setAlignment(Pos.CENTER_LEFT);
        Label lTarget = new Label("Target pengisian");
        lTarget.getStyleClass().add("muted-text");
        HBox.setHgrow(lTarget, Priority.ALWAYS);
        lTarget.setMaxWidth(Double.MAX_VALUE);
        Label lKwh = new Label(Math.round(homeKwh) + " kWh");
        lKwh.setStyle("-fx-font-weight: 800;");
        rowTarget.getChildren().addAll(lTarget, lKwh);

        Slider slider = new Slider(5, 100, homeKwh);
        slider.setBlockIncrement(5);

        VBox estBox = new VBox(4);
        estBox.getStyleClass().add("estimate-box");
        HBox estRow = new HBox(8);
        estRow.setAlignment(Pos.CENTER_LEFT);
        Label lEst = new Label("Estimasi Biaya");
        HBox.setHgrow(lEst, Priority.ALWAYS);
        lEst.setMaxWidth(Double.MAX_VALUE);
        Label vEst = new Label(FormatUtils.rupiah(svc.estimasiBiaya(terpilih.getId(), BigDecimal.valueOf(homeKwh))));
        vEst.setStyle("-fx-font-size: 17px; -fx-font-weight: 800; -fx-text-fill: #B45309;");
        estRow.getChildren().addAll(lEst, vEst);
        estBox.getChildren().add(estRow);

        Runnable perbarui = () -> {
            Charger c = combo.getValue();
            if (c == null) {
                return;
            }
            homeChargerId = c.getId();
            long k = Math.max(5, Math.round(slider.getValue()));
            homeKwh = k;
            lKwh.setText(k + " kWh");
            vEst.setText(FormatUtils.rupiah(svc.estimasiBiaya(c.getId(), BigDecimal.valueOf(k))));
        };
        combo.setOnAction(e -> perbarui.run());
        slider.valueProperty().addListener((o, a, b) -> perbarui.run());

        Button btnPesan = new Button("Pesan Charger Ini");
        btnPesan.getStyleClass().add("btn-primary");
        btnPesan.setMaxWidth(Double.MAX_VALUE);
        btnPesan.setOnAction(e -> {
            Charger c = combo.getValue();
            if (c != null) {
                nav.bukaStasiunDenganPilihan(c.getStasiunId());
            }
        });

        card.getChildren().addAll(judul, combo, rowTarget, slider, estBox, btnPesan);
        return card;
    }

    private VBox buatKartuStatusLangsung(
            List<RingkasanTransaksi> belumBayar,
            BigDecimal totalTagihan,
            List<RingkasanReservasi> reservasiAktif) {
        VBox card = new VBox(10);
        card.getStyleClass().add("card");
        card.setMaxWidth(Double.MAX_VALUE);

        if (!belumBayar.isEmpty()) {
            Label judul = new Label("Tagihan Menunggu Bayar");
            judul.getStyleClass().add("card-title");
            card.getChildren().add(judul);
            int limit = Math.min(2, belumBayar.size());
            for (int i = 0; i < limit; i++) {
                RingkasanTransaksi rt = belumBayar.get(i);
                HBox row = new HBox(10);
                row.setAlignment(Pos.CENTER_LEFT);
                row.getStyleClass().add("sub-card-box");
                row.setStyle("-fx-padding: 10 12 10 12; -fx-background-radius: 10;");
                VBox info = new VBox(2);
                HBox.setHgrow(info, Priority.ALWAYS);
                Label st = new Label(rt.transaksi().getNamaStasiun().replace("SPKLU VoltExpress ", ""));
                st.setStyle("-fx-font-weight: 700;");
                Label sub = new Label(FormatUtils.kwh(rt.transaksi().getEnergiKwh())
                        + " • " + rt.transaksi().getKendaraanLabel());
                sub.getStyleClass().add("muted-text");
                info.getChildren().addAll(st, sub);
                Label nom = new Label(FormatUtils.rupiah(rt.pembayaran().getJumlah()));
                nom.setStyle("-fx-font-weight: 800; -fx-text-fill: #B45309;");
                row.getChildren().addAll(info, nom);
                card.getChildren().add(row);
            }
            Button btnBayar = new Button("Bayar Sekarang (" + FormatUtils.rupiah(totalTagihan) + ")");
            btnBayar.getStyleClass().add("btn-warning");
            btnBayar.setMaxWidth(Double.MAX_VALUE);
            btnBayar.setOnAction(e -> nav.bukaHalaman(NavigasiContext.Halaman.PEMBAYARAN));
            card.getChildren().add(btnBayar);
        } else if (!reservasiAktif.isEmpty()) {
            Label judul = new Label("Jadwal Aktif");
            judul.getStyleClass().add("card-title");
            RingkasanReservasi rr = reservasiAktif.getFirst();
            VBox box = new VBox(4);
            box.getStyleClass().add("sub-card-box");
            box.setStyle("-fx-padding: 12; -fx-background-radius: 10;");
            Label st = new Label(rr.stasiun() == null ? "-" : rr.stasiun().getNama());
            st.setStyle("-fx-font-weight: 700;");
            Label sub = new Label(FormatUtils.rentangWaktu(rr.reservasi().getMulai(), rr.reservasi().getSelesai()));
            sub.getStyleClass().add("muted-text");
            box.getChildren().addAll(st, sub);
            Button btnJadwal = new Button("Buka Jadwal Saya");
            btnJadwal.getStyleClass().add("btn-info");
            btnJadwal.setMaxWidth(Double.MAX_VALUE);
            btnJadwal.setOnAction(e -> nav.bukaHalaman(NavigasiContext.Halaman.RESERVASI));
            card.getChildren().addAll(judul, box, btnJadwal);
        } else {
            Label judul = new Label("Status Tagihan");
            judul.getStyleClass().add("card-title");
            Label ok = new Label("Semua tagihan sudah lunas.");
            ok.getStyleClass().add("muted-text");
            Button btnRiw = new Button("Lihat Riwayat");
            btnRiw.getStyleClass().add("btn-secondary");
            btnRiw.setMaxWidth(Double.MAX_VALUE);
            btnRiw.setOnAction(e -> nav.bukaHalaman(NavigasiContext.Halaman.RIWAYAT));
            card.getChildren().addAll(judul, ok, btnRiw);
        }
        return card;
    }

    private Label buatPill(String teks) {
        Label l = new Label(teks);
        l.getStyleClass().add("stat-pill-chip");
        return l;
    }

    private VBox buatTileAksi(String judul, String sub, String kelasWarna, Runnable aksi) {
        VBox tile = new VBox(4);
        tile.getStyleClass().add(kelasWarna);
        tile.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(tile, Priority.ALWAYS);
        Label lJudul = new Label(judul);
        lJudul.setStyle("-fx-text-fill: #FFFFFF; -fx-font-size: 14.5px; -fx-font-weight: 800;");
        Label lSub = new Label(sub);
        lSub.setStyle("-fx-text-fill: rgba(255,255,255,0.9); -fx-font-size: 12px; -fx-font-weight: 600;");
        tile.getChildren().addAll(lJudul, lSub);
        tile.setOnMouseClicked(e -> aksi.run());
        AnimasiHalus.pasangEfekTekan(tile);
        return tile;
    }

    public static Pane susunGridKpi(boolean duaKolom, Node... cards) {
        if (!duaKolom) {
            HBox row = new HBox(12);
            row.getChildren().addAll(cards);
            return row;
        }
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        ColumnConstraints col = new ColumnConstraints();
        col.setPercentWidth(50);
        grid.getColumnConstraints().addAll(col, col);
        for (int i = 0; i < cards.length; i++) {
            grid.add(cards[i], i % 2, i / 2);
        }
        return grid;
    }
}
