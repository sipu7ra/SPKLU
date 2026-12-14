package voltexpress.app.ui.pages.reservasi;

import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import voltexpress.app.ui.components.NavigasiContext;
import voltexpress.app.ui.components.PanelPesan;
import voltexpress.app.ui.components.StatusBadge;
import voltexpress.model.Reservasi;
import voltexpress.model.Transaksi;
import voltexpress.service.FormatUtils;
import voltexpress.service.RingkasanReservasi;
import voltexpress.service.RingkasanTransaksi;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Halaman Status Reservasi & Tindakan:
 * Menampilkan daftar reservasi pelanggan dan tindakan kontekstual sesuai statusnya
 * (Selesaikan & Catat Energi Aktual kWh, Batalkan dengan konfirmasi, atau Lihat Transaksi).
 */
public final class HalamanReservasi extends ScrollPane {
    private final NavigasiContext nav;
    private final VBox konten = new VBox(16);
    private final ComboBox<String> filterStatus = new ComboBox<>();
    private final PanelPesan pesan = new PanelPesan();
    private final VBox daftarBox = new VBox(12);

    public HalamanReservasi(NavigasiContext nav) {
        this.nav = nav;
        setFitToWidth(true);
        konten.getStyleClass().add("page-content");
        setContent(konten);

        HBox header = new HBox(12);
        header.setAlignment(Pos.CENTER_LEFT);
        Label judul = new Label("Daftar & Status Reservasi Saya");
        judul.getStyleClass().add("card-title");
        HBox.setHgrow(judul, Priority.ALWAYS);
        judul.setMaxWidth(Double.MAX_VALUE);

        filterStatus.getItems().addAll("Semua Status", "AKTIF", "SELESAI", "DIBATALKAN");
        filterStatus.setValue("Semua Status");
        filterStatus.setOnAction(e -> renderDaftar());

        Button btnBaru = new Button("+ Buat Reservasi Baru");
        btnBaru.getStyleClass().add("btn-primary");
        btnBaru.setOnAction(e -> nav.bukaHalaman(NavigasiContext.Halaman.STASIUN));

        header.getChildren().addAll(judul, filterStatus, btnBaru);
        konten.getChildren().addAll(header, pesan, daftarBox);
        muatUlang();
    }

    public void muatUlang() {
        pesan.sembunyikan();
        renderDaftar();
    }

    private void renderDaftar() {
        daftarBox.getChildren().clear();
        Reservasi.Status statusDipilih = switch (filterStatus.getValue()) {
            case "AKTIF" -> Reservasi.Status.AKTIF;
            case "SELESAI" -> Reservasi.Status.SELESAI;
            case "DIBATALKAN" -> Reservasi.Status.DIBATALKAN;
            default -> null;
        };

        List<RingkasanReservasi> daftar = nav.getService()
                .daftarReservasiPelanggan(nav.getPelangganAktif().getId(), statusDipilih);
        if (daftar.isEmpty()) {
            VBox kosong = new VBox(8);
            kosong.getStyleClass().add("card");
            Label l = new Label("Belum ada reservasi pada filter ini.");
            l.getStyleClass().add("muted-text");
            kosong.getChildren().add(l);
            daftarBox.getChildren().add(kosong);
            return;
        }

        for (RingkasanReservasi rr : daftar) {
            daftarBox.getChildren().add(buatKartuReservasi(rr));
        }
    }

    private VBox buatKartuReservasi(RingkasanReservasi rr) {
        Reservasi r = rr.reservasi();
        VBox card = new VBox(10);
        card.getStyleClass().add("card");

        HBox atas = new HBox(10);
        atas.setAlignment(Pos.CENTER_LEFT);
        Label judul = new Label(r.getId() + " • " + (rr.stasiun() == null ? "-" : rr.stasiun().getNama()));
        judul.setStyle("-fx-font-weight: 800; -fx-font-size: 15px;");
        HBox.setHgrow(judul, Priority.ALWAYS);
        judul.setMaxWidth(Double.MAX_VALUE);
        atas.getChildren().addAll(judul, StatusBadge.untukReservasi(r.getStatus()));

        String jenisCharger = rr.charger() == null ? r.getChargerId() : rr.charger().getId() + " (" + rr.charger().getJenis() + ")";
        Label detail = new Label(
                "Charger: " + jenisCharger
                        + "   |   Kendaraan: " + r.getKendaraanLabel()
                        + "\nJadwal: " + FormatUtils.rentangWaktu(r.getMulai(), r.getSelesai())
                        + "   |   Tarif Terkunci: " + FormatUtils.rupiah(r.getTarifPerKwh()) + "/kWh");
        detail.getStyleClass().add("muted-text");

        HBox infoBiaya = new HBox(12);
        if (r.getEstimasiBiaya() != null) {
            VBox estBox = new VBox(2);
            estBox.getStyleClass().add("estimate-box");
            Label l = new Label("Estimasi (" + FormatUtils.kwh(r.getTargetKwh()) + ")");
            l.setStyle("-fx-font-size: 11px; -fx-font-weight: 700; -fx-text-fill: #92400E;");
            Label v = new Label(FormatUtils.rupiah(r.getEstimasiBiaya()));
            v.setStyle("-fx-font-size: 14px; -fx-font-weight: 800; -fx-text-fill: #B45309;");
            estBox.getChildren().addAll(l, v);
            infoBiaya.getChildren().add(estBox);
        }
        if (rr.transaksi() != null) {
            Transaksi t = rr.transaksi();
            VBox aktBox = new VBox(2);
            aktBox.getStyleClass().add("actual-box");
            Label l = new Label("Biaya Aktual (" + FormatUtils.kwh(t.getEnergiKwh()) + ")");
            l.setStyle("-fx-font-size: 11px; -fx-font-weight: 700; -fx-text-fill: #065F46;");
            Label v = new Label(FormatUtils.rupiah(t.getTotal())
                    + (rr.pembayaran() != null ? " — " + rr.pembayaran().getStatus().getLabel() : ""));
            v.setStyle("-fx-font-size: 14px; -fx-font-weight: 800; -fx-text-fill: #047857;");
            aktBox.getChildren().addAll(l, v);
            infoBiaya.getChildren().add(aktBox);
        }

        HBox aksiRow = new HBox(10);
        aksiRow.setAlignment(Pos.CENTER_LEFT);
        if (r.getStatus() == Reservasi.Status.AKTIF) {
            Button btnSelesai = new Button("Catat Energi Aktual & Selesaikan");
            btnSelesai.getStyleClass().add("btn-primary");
            btnSelesai.setOnAction(e -> dialogSelesaikan(r));

            Button btnBatal = new Button("Batalkan Reservasi");
            btnBatal.getStyleClass().add("btn-danger");
            btnBatal.setOnAction(e -> dialogBatalkan(r));
            aksiRow.getChildren().addAll(btnSelesai, btnBatal);
        } else if (r.getStatus() == Reservasi.Status.SELESAI) {
            Button btnLihatTrx = new Button("Buka Riwayat & Pembayaran");
            btnLihatTrx.getStyleClass().add("btn-info");
            btnLihatTrx.setOnAction(e -> nav.bukaHalaman(NavigasiContext.Halaman.RIWAYAT));
            aksiRow.getChildren().add(btnLihatTrx);
        } else {
            Label catatan = new Label("Reservasi telah dibatalkan. Slot waktu kembali tersedia bagi pengguna lain.");
            catatan.getStyleClass().add("muted-text");
            aksiRow.getChildren().add(catatan);
        }

        card.getChildren().addAll(atas, detail);
        if (!infoBiaya.getChildren().isEmpty()) {
            card.getChildren().add(infoBiaya);
        }
        card.getChildren().add(aksiRow);
        return card;
    }

    private void dialogSelesaikan(Reservasi r) {
        String defaultKwh = r.getTargetKwh() != null ? r.getTargetKwh().toPlainString() : "20";
        TextInputDialog dialog = new TextInputDialog(defaultKwh);
        dialog.setTitle("Catat Energi Aktual (kWh)");
        dialog.setHeaderText("Selesaikan Pengisian untuk Reservasi " + r.getId());
        dialog.setContentText(
                "Tarif terkunci: " + FormatUtils.rupiah(r.getTarifPerKwh()) + "/kWh\n"
                        + "Masukkan energi aktual terpakai (kWh):");

        Optional<String> hasil = dialog.showAndWait();
        if (hasil.isEmpty()) {
            return;
        }
        try {
            BigDecimal aktual = new BigDecimal(hasil.get().trim().replace(',', '.'));
            RingkasanTransaksi rt = nav.getService()
                    .selesaikanPengisian(nav.getPelangganAktif().getId(), r.getId(), aktual);
            pesan.tampilkanSukses(
                    "Pengisian Selesai — Transaksi " + rt.transaksi().getId(),
                    "Energi aktual " + FormatUtils.kwh(rt.transaksi().getEnergiKwh())
                            + " → Biaya Aktual " + FormatUtils.rupiah(rt.transaksi().getTotal())
                            + ". Lanjutkan ke Riwayat & Pembayaran untuk Simulasi Pembayaran.");
            nav.tampilkanNotifikasi("Transaksi " + rt.transaksi().getId() + " berhasil dibuat.", true);
            renderDaftar();
        } catch (NumberFormatException e) {
            pesan.tampilkanError("Input kWh Tidak Valid", "Masukkan angka desimal positif (contoh: 18.5 atau 24).");
        } catch (RuntimeException e) {
            pesan.tampilkanError("Gagal Menyelesaikan Pengisian", e.getMessage());
        }
    }

    private void dialogBatalkan(Reservasi r) {
        Alert konfirmasi = new Alert(Alert.AlertType.CONFIRMATION);
        konfirmasi.setTitle("Konfirmasi Pembatalan Reservasi");
        konfirmasi.setHeaderText("Batalkan reservasi " + r.getId() + "?");
        konfirmasi.setContentText(
                "Slot " + FormatUtils.rentangWaktu(r.getMulai(), r.getSelesai())
                        + " akan langsung dibebaskan kembali.\nTindakan ini tidak dapat dibatalkan.");
        Optional<ButtonType> pilihan = konfirmasi.showAndWait();
        if (pilihan.isPresent() && pilihan.get() == ButtonType.OK) {
            try {
                nav.getService().batalkanReservasi(nav.getPelangganAktif().getId(), r.getId());
                pesan.tampilkanSukses("Reservasi Dibatalkan",
                        "Reservasi " + r.getId() + " dibatalkan dan slot charger kembali tersedia.");
                nav.tampilkanNotifikasi("Reservasi " + r.getId() + " dibatalkan.", true);
                renderDaftar();
            } catch (RuntimeException e) {
                pesan.tampilkanError("Pembatalan Gagal", e.getMessage());
            }
        }
    }
}
