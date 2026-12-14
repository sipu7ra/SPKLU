package voltexpress.app.ui.pages.riwayat;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import voltexpress.app.ui.components.NavigasiContext;
import voltexpress.app.ui.components.PanelPesan;
import voltexpress.app.ui.components.StatusBadge;
import voltexpress.model.Pembayaran;
import voltexpress.model.Transaksi;
import voltexpress.service.FormatUtils;
import voltexpress.service.RingkasanTransaksi;

import java.util.List;
import java.util.Optional;

/**
 * Halaman Riwayat Transaksi & Simulasi Pembayaran:
 * Menampilkan rincian stasiun, charger, pemakaian energi aktual, perbandingan Estimasi vs Biaya Aktual,
 * serta proses Simulasi Pembayaran dengan pencegahan pembayaran ganda.
 */
public final class HalamanRiwayat extends ScrollPane {
    private final NavigasiContext nav;
    private final VBox konten = new VBox(16);
    private final TextField fieldCari = new TextField();
    private final ComboBox<String> filterStatus = new ComboBox<>();
    private final PanelPesan pesan = new PanelPesan();
    private final VBox daftarBox = new VBox(12);

    public HalamanRiwayat(NavigasiContext nav) {
        this.nav = nav;
        setFitToWidth(true);
        konten.getStyleClass().add("page-content");
        setContent(konten);

        HBox bar = new HBox(12);
        bar.setAlignment(Pos.CENTER_LEFT);
        Label judul = new Label("Riwayat Transaksi & Simulasi Pembayaran");
        judul.getStyleClass().add("card-title");
        HBox.setHgrow(judul, Priority.ALWAYS);
        judul.setMaxWidth(Double.MAX_VALUE);

        fieldCari.setPromptText("Cari ID transaksi, stasiun, charger, kendaraan...");
        fieldCari.setPrefWidth(280);
        fieldCari.textProperty().addListener((obs, o, n) -> renderDaftar());

        filterStatus.getItems().addAll("Semua Status", "BELUM_DIBAYAR", "LUNAS");
        filterStatus.setValue("Semua Status");
        filterStatus.setOnAction(e -> renderDaftar());

        bar.getChildren().addAll(judul, fieldCari, filterStatus);
        konten.getChildren().addAll(bar, pesan, daftarBox);
        muatUlang();
    }

    public void muatUlang() {
        pesan.sembunyikan();
        renderDaftar();
    }

    private void renderDaftar() {
        daftarBox.getChildren().clear();
        Pembayaran.Status status = switch (filterStatus.getValue()) {
            case "BELUM_DIBAYAR" -> Pembayaran.Status.BELUM_DIBAYAR;
            case "LUNAS" -> Pembayaran.Status.LUNAS;
            default -> null;
        };

        List<RingkasanTransaksi> daftar = nav.getService()
                .daftarRiwayatTransaksi(nav.getPelangganAktif().getId(), status, fieldCari.getText());
        if (daftar.isEmpty()) {
            VBox kosong = new VBox(6);
            kosong.getStyleClass().add("card");
            Label l = new Label("Belum ada transaksi yang sesuai filter.");
            l.getStyleClass().add("muted-text");
            kosong.getChildren().add(l);
            daftarBox.getChildren().add(kosong);
            return;
        }

        for (RingkasanTransaksi rt : daftar) {
            daftarBox.getChildren().add(buatKartuTransaksi(rt));
        }
    }

    private VBox buatKartuTransaksi(RingkasanTransaksi rt) {
        Transaksi t = rt.transaksi();
        Pembayaran p = rt.pembayaran();

        VBox card = new VBox(12);
        card.getStyleClass().add("card");

        HBox atas = new HBox(10);
        atas.setAlignment(Pos.CENTER_LEFT);
        Label judul = new Label(t.getId() + " • " + t.getNamaStasiun());
        judul.setStyle("-fx-font-weight: 800; -fx-font-size: 15px;");
        HBox.setHgrow(judul, Priority.ALWAYS);
        judul.setMaxWidth(Double.MAX_VALUE);
        atas.getChildren().addAll(judul, StatusBadge.untukPembayaran(p.getStatus()));

        Label meta = new Label(
                "Reservasi: " + t.getReservasiId()
                        + "   |   Charger: " + t.getJenisCharger()
                        + "   |   Kendaraan: " + t.getKendaraanLabel()
                        + "\nWaktu Transaksi: " + FormatUtils.waktu(t.getDibuat())
                        + "   |   Tarif Terkunci: " + FormatUtils.rupiah(t.getTarifPerKwh()) + "/kWh");
        meta.getStyleClass().add("muted-text");

        // Pemisahan jelas antara Estimasi Awal dan Biaya Aktual (Fitur 11 & 5)
        HBox perbandingan = new HBox(12);
        if (t.getEstimasiBiaya() != null) {
            VBox estBox = new VBox(3);
            estBox.getStyleClass().add("estimate-box");
            HBox.setHgrow(estBox, Priority.ALWAYS);
            Label l1 = new Label("ESTIMASI AWAL (SEBELUM PENGISIAN)");
            l1.setStyle("-fx-font-size: 10.5px; -fx-font-weight: 700; -fx-text-fill: #92400E;");
            Label l2 = new Label(FormatUtils.rupiah(t.getEstimasiBiaya()));
            l2.setStyle("-fx-font-size: 15px; -fx-font-weight: 800; -fx-text-fill: #B45309;");
            Label l3 = new Label("Target perkiraan: " + FormatUtils.kwh(t.getTargetEstimasiKwh()));
            l3.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #78350F;");
            estBox.getChildren().addAll(l1, l2, l3);
            perbandingan.getChildren().add(estBox);
        }

        VBox aktBox = new VBox(3);
        aktBox.getStyleClass().add("actual-box");
        HBox.setHgrow(aktBox, Priority.ALWAYS);
        Label a1 = new Label("BIAYA AKTUAL (TAGIHAN RESMI)");
        a1.setStyle("-fx-font-size: 10.5px; -fx-font-weight: 700; -fx-text-fill: #065F46;");
        Label a2 = new Label(FormatUtils.rupiah(t.getTotal()));
        a2.setStyle("-fx-font-size: 16px; -fx-font-weight: 800; -fx-text-fill: #047857;");
        Label a3 = new Label(
                "Energi aktual: " + FormatUtils.kwh(t.getEnergiKwh())
                        + " × " + FormatUtils.rupiah(t.getTarifPerKwh()) + "/kWh");
        a3.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #065F46;");
        aktBox.getChildren().addAll(a1, a2, a3);
        perbandingan.getChildren().add(aktBox);

        HBox bawah = new HBox(12);
        bawah.setAlignment(Pos.CENTER_LEFT);
        if (p.isLunas()) {
            Label infoBayar = new Label(
                    "Simulasi Pembayaran Selesai (" + p.getIdPembayaran() + ") • "
                            + p.getMetode().getLabel() + " • " + FormatUtils.waktu(p.getWaktu()));
            infoBayar.setStyle("-fx-font-weight: 600; -fx-text-fill: #047857;");
            HBox.setHgrow(infoBayar, Priority.ALWAYS);
            infoBayar.setMaxWidth(Double.MAX_VALUE);

            Button btnSudah = new Button("Sudah Lunas (Pembayaran Ganda Dicegah)");
            btnSudah.getStyleClass().add("btn-secondary");
            btnSudah.setDisable(true);
            bawah.getChildren().addAll(infoBayar, btnSudah);
        } else {
            Label infoTagihan = new Label("Menunggu proses Simulasi Pembayaran sebesar " + FormatUtils.rupiah(p.getJumlah()));
            infoTagihan.setStyle("-fx-font-weight: 600; -fx-text-fill: #B45309;");
            HBox.setHgrow(infoTagihan, Priority.ALWAYS);
            infoTagihan.setMaxWidth(Double.MAX_VALUE);

            Button btnBayar = new Button("Simulasi Pembayaran");
            btnBayar.getStyleClass().add("btn-primary");
            btnBayar.setOnAction(e -> dialogSimulasiPembayaran(t, p));
            bawah.getChildren().addAll(infoTagihan, btnBayar);
        }

        card.getChildren().addAll(atas, meta, perbandingan, bawah);
        return card;
    }

    private void dialogSimulasiPembayaran(Transaksi t, Pembayaran p) {
        ChoiceDialog<Pembayaran.MetodePembayaran> dialog = new ChoiceDialog<>(
                Pembayaran.MetodePembayaran.QRIS,
                Pembayaran.MetodePembayaran.values());
        dialog.setTitle("Simulasi Pembayaran VoltExpress");
        dialog.setHeaderText("Simulasi Pembayaran untuk Transaksi " + t.getId()
                + "\nTotal Tagihan: " + FormatUtils.rupiah(p.getJumlah()));
        dialog.setContentText("Pilih metode Simulasi Pembayaran:");

        Optional<Pembayaran.MetodePembayaran> pilihan = dialog.showAndWait();
        if (pilihan.isEmpty()) {
            return;
        }
        try {
            Pembayaran lunas = nav.getService().prosesSimulasiPembayaran(
                    nav.getPelangganAktif().getId(),
                    t.getId(),
                    pilihan.get());
            pesan.tampilkanSukses(
                    "Simulasi Pembayaran Berhasil (" + lunas.getIdPembayaran() + ")",
                    "Transaksi " + t.getId() + " lunas melalui " + lunas.getMetode().getLabel()
                            + ". Status kini LUNAS dan pembayaran ulang dicegah.");
            nav.tampilkanNotifikasi("Pembayaran " + t.getId() + " LUNAS.", true);
            renderDaftar();
        } catch (RuntimeException e) {
            pesan.tampilkanError("Simulasi Pembayaran Gagal", e.getMessage());
        }
    }
}
