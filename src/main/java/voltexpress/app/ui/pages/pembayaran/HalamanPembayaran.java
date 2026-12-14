package voltexpress.app.ui.pages.pembayaran;

import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import voltexpress.app.ui.components.AnimasiHalus;
import voltexpress.app.ui.components.IkonSvg;
import voltexpress.app.ui.components.NavigasiContext;
import voltexpress.app.ui.components.PanelPesan;
import voltexpress.app.ui.components.StatCard;
import voltexpress.app.ui.components.StatusBadge;
import voltexpress.app.ui.pages.beranda.HalamanBeranda;
import voltexpress.model.Pembayaran;
import voltexpress.model.Transaksi;
import voltexpress.service.FormatUtils;
import voltexpress.service.RingkasanTransaksi;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Halaman Pembayaran (Simulasi Pembayaran) dengan pilihan metode visual
 * dan responsif untuk Desktop maupun Mode Android.
 */
public final class HalamanPembayaran extends ScrollPane {
    private final NavigasiContext nav;
    private final VBox konten = new VBox(14);
    private final PanelPesan pesan = new PanelPesan();
    private final VBox kpiWadah = new VBox();
    private final VBox tagihanBox = new VBox(12);
    private final VBox lunasBox = new VBox(10);
    private final Map<String, Pembayaran.MetodePembayaran> metodeTerpilih = new HashMap<>();

    public HalamanPembayaran(NavigasiContext nav) {
        this.nav = nav;
        setFitToWidth(true);
        konten.getStyleClass().add("page-content");
        setContent(konten);

        VBox kartuTagihan = new VBox(12);
        kartuTagihan.getStyleClass().add("card");
        Label judulTagihan = new Label("Tagihan Menunggu (Simulasi Pembayaran)");
        judulTagihan.getStyleClass().add("card-title");
        kartuTagihan.getChildren().addAll(judulTagihan, tagihanBox);

        VBox kartuLunas = new VBox(10);
        kartuLunas.getStyleClass().add("card");
        Label judulLunas = new Label("Pembayaran Lunas");
        judulLunas.getStyleClass().add("card-title");
        kartuLunas.getChildren().addAll(judulLunas, lunasBox);

        konten.getChildren().addAll(pesan, kpiWadah, kartuTagihan, kartuLunas);
        muatUlang();
    }

    public void muatUlang() {
        pesan.sembunyikan();
        kpiWadah.getChildren().clear();
        tagihanBox.getChildren().clear();
        lunasBox.getChildren().clear();

        String pid = nav.getPelangganAktif().getId();
        List<RingkasanTransaksi> semua = nav.getService().daftarRiwayatTransaksi(pid, null, "");
        List<RingkasanTransaksi> belumBayar = semua.stream()
                .filter(rt -> rt.pembayaran() != null && !rt.pembayaran().isLunas())
                .toList();
        List<RingkasanTransaksi> sudahLunas = semua.stream()
                .filter(rt -> rt.pembayaran() != null && rt.pembayaran().isLunas())
                .toList();

        BigDecimal totalTagihan = belumBayar.stream()
                .map(rt -> rt.pembayaran().getJumlah())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalLunas = sudahLunas.stream()
                .map(rt -> rt.pembayaran().getJumlah())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        StatCard s1 = new StatCard("Belum Dibayar", FormatUtils.rupiah(totalTagihan),
                belumBayar.size() + " tagihan", IkonSvg.struk(Color.web("#B45309"), 0.8), "#FEF3C7", "kpi-accent-amber");
        StatCard s2 = new StatCard("Total Lunas", FormatUtils.rupiah(totalLunas),
                sudahLunas.size() + " transaksi", IkonSvg.petir(Color.web("#059669"), 0.8), "#ECFDF5", "kpi-accent-emerald");

        Pane kpiPane = HalamanBeranda.susunGridKpi(nav.isModeAndroid(), s1, s2);
        kpiWadah.getChildren().add(kpiPane);
        AnimasiHalus.munculBerurutan(List.of(s1, s2));

        if (belumBayar.isEmpty()) {
            Label l = new Label("Semua tagihan sudah lunas.");
            l.getStyleClass().add("muted-text");
            tagihanBox.getChildren().add(l);
        } else {
            for (RingkasanTransaksi rt : belumBayar) {
                tagihanBox.getChildren().add(buatKartuTagihan(rt));
            }
        }

        if (sudahLunas.isEmpty()) {
            Label l = new Label("Belum ada pembayaran lunas.");
            l.getStyleClass().add("muted-text");
            lunasBox.getChildren().add(l);
        } else {
            for (RingkasanTransaksi rt : sudahLunas) {
                lunasBox.getChildren().add(buatKartuLunas(rt));
            }
        }
    }

    private VBox buatKartuTagihan(RingkasanTransaksi rt) {
        Transaksi t = rt.transaksi();
        Pembayaran p = rt.pembayaran();
        Pembayaran.MetodePembayaran aktif = metodeTerpilih.getOrDefault(t.getId(), Pembayaran.MetodePembayaran.QRIS);

        VBox box = new VBox(10);
        box.getStyleClass().add("sub-card-box");
        box.setStyle("-fx-padding: 14; -fx-background-radius: 13;");

        HBox atas = new HBox(10);
        atas.setAlignment(Pos.CENTER_LEFT);
        Label judul = new Label(t.getId() + " • " + t.getNamaStasiun());
        judul.setStyle("-fx-font-weight: 800; -fx-font-size: 14px;");
        HBox.setHgrow(judul, Priority.ALWAYS);
        judul.setMaxWidth(Double.MAX_VALUE);
        atas.getChildren().addAll(judul, StatusBadge.untukPembayaran(p.getStatus()));

        Label detail = new Label(t.getJenisCharger() + " • " + t.getKendaraanLabel()
                + " • " + FormatUtils.kwh(t.getEnergiKwh()));
        detail.getStyleClass().add("muted-text");
        detail.setWrapText(true);

        // Grid 2x2 pilihan metode Simulasi Pembayaran
        GridPane gridMetode = new GridPane();
        gridMetode.setHgap(8);
        gridMetode.setVgap(8);
        ColumnConstraints col = new ColumnConstraints();
        col.setPercentWidth(50);
        gridMetode.getColumnConstraints().addAll(col, col);

        Map<Pembayaran.MetodePembayaran, String> kodeMap = new EnumMap<>(Pembayaran.MetodePembayaran.class);
        kodeMap.put(Pembayaran.MetodePembayaran.QRIS, "QR-VE-9824-005");
        kodeMap.put(Pembayaran.MetodePembayaran.VIRTUAL_ACCOUNT, "8801-0812-2026-005");
        kodeMap.put(Pembayaran.MetodePembayaran.EWALLET, "EW-VE-0812-005");
        kodeMap.put(Pembayaran.MetodePembayaran.KARTU_DEBIT, "4111-XXXX-2026");

        Label lblKode = new Label("Kode " + aktif.getLabel() + ":   " + kodeMap.get(aktif));
        lblKode.setStyle("-fx-text-fill: #E2E8F0; -fx-font-family: Consolas, monospace; -fx-font-weight: 700; -fx-font-size: 12px;");
        HBox kodeBox = new HBox(lblKode);
        kodeBox.getStyleClass().add("sim-code-box");

        Pembayaran.MetodePembayaran[] semuaMetode = Pembayaran.MetodePembayaran.values();
        for (int i = 0; i < semuaMetode.length; i++) {
            Pembayaran.MetodePembayaran m = semuaMetode[i];
            Button tile = new Button(m.getLabel());
            tile.setMaxWidth(Double.MAX_VALUE);
            tile.getStyleClass().add(m == aktif ? "pay-tile-active" : "pay-tile");
            tile.setOnAction(e -> {
                metodeTerpilih.put(t.getId(), m);
                muatUlang();
            });
            AnimasiHalus.pasangEfekTekan(tile);
            gridMetode.add(tile, i % 2, i / 2);
        }

        HBox bawah = new HBox(10);
        bawah.setAlignment(Pos.CENTER_LEFT);
        Label nominal = new Label(FormatUtils.rupiah(p.getJumlah()));
        nominal.setStyle("-fx-font-size: 16px; -fx-font-weight: 800; -fx-text-fill: #B45309;");
        HBox.setHgrow(nominal, Priority.ALWAYS);
        nominal.setMaxWidth(Double.MAX_VALUE);

        Button btnBayar = new Button("Simulasi Pembayaran");
        btnBayar.getStyleClass().add("btn-primary");
        btnBayar.setOnAction(e -> konfirmasiBayar(t, p, metodeTerpilih.getOrDefault(t.getId(), Pembayaran.MetodePembayaran.QRIS)));

        bawah.getChildren().addAll(nominal, btnBayar);
        box.getChildren().addAll(atas, detail, gridMetode, kodeBox, bawah);
        return box;
    }

    private HBox buatKartuLunas(RingkasanTransaksi rt) {
        Transaksi t = rt.transaksi();
        Pembayaran p = rt.pembayaran();

        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("sub-card-box");
        row.setStyle("-fx-padding: 12 14 12 14; -fx-background-radius: 11;");

        VBox info = new VBox(3);
        HBox.setHgrow(info, Priority.ALWAYS);
        Label judul = new Label(p.getIdPembayaran() + " (" + t.getId() + ") • " + t.getNamaStasiun());
        judul.setStyle("-fx-font-weight: 700;");
        Label meta = new Label(
                p.getMetode().getLabel() + " • " + FormatUtils.waktu(p.getWaktu())
                        + " • " + FormatUtils.rupiah(p.getJumlah()));
        meta.getStyleClass().add("muted-text");
        info.getChildren().addAll(judul, meta);

        row.getChildren().addAll(info, StatusBadge.untukPembayaran(p.getStatus()));
        return row;
    }

    private void konfirmasiBayar(Transaksi t, Pembayaran p, Pembayaran.MetodePembayaran metode) {
        Alert konf = new Alert(Alert.AlertType.CONFIRMATION);
        konf.setTitle("Konfirmasi Simulasi Pembayaran");
        konf.setHeaderText("Simulasi Pembayaran " + t.getId());
        konf.setContentText("Metode: " + metode.getLabel()
                + "\nTotal: " + FormatUtils.rupiah(p.getJumlah()));
        Optional<ButtonType> pilih = konf.showAndWait();
        if (pilih.isEmpty() || pilih.get() != ButtonType.OK) {
            return;
        }
        try {
            Pembayaran lunas = nav.getService().prosesSimulasiPembayaran(
                    nav.getPelangganAktif().getId(), t.getId(), metode);
            muatUlang();
            pesan.tampilkanSukses("Simulasi Pembayaran Berhasil",
                    lunas.getIdPembayaran() + " lunas via " + lunas.getMetode().getLabel() + ".");
            nav.tampilkanNotifikasi("Pembayaran " + t.getId() + " LUNAS.", true);
        } catch (RuntimeException e) {
            pesan.tampilkanError("Simulasi Pembayaran Gagal", e.getMessage());
        }
    }
}
