package voltexpress.app.ui.pages.admin;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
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
import voltexpress.model.Charger;
import voltexpress.model.Pembayaran;
import voltexpress.model.StasiunSPKLU;
import voltexpress.service.FormatUtils;
import voltexpress.service.RingkasanReservasi;
import voltexpress.service.RingkasanTransaksi;
import voltexpress.service.VoltExpressService;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Halaman Panel Admin SPKLU:
 * Memprioritaskan daftar stasiun dan charger yang mudah dipindai,
 * kontrol status operasional 1-klik, manajemen tarif/jenis, serta pemantauan reservasi & transaksi.
 */
public final class HalamanAdmin extends ScrollPane {
    private final NavigasiContext nav;
    private final VBox konten = new VBox(16);
    private final PanelPesan pesan = new PanelPesan();
    private final VBox kpiWadah = new VBox();
    private final VBox daftarStasiunBox = new VBox(10);
    private final VBox daftarChargerBox = new VBox(10);
    private final VBox daftarMonitoringBox = new VBox(8);

    private final TextField fieldCariCharger = new TextField();
    private final ComboBox<String> filterStatusCharger = new ComboBox<>();

    public HalamanAdmin(NavigasiContext nav) {
        this.nav = nav;
        setFitToWidth(true);
        konten.getStyleClass().add("page-content");
        setContent(konten);

        filterStatusCharger.getItems().addAll("Semua Status", "OPERASIONAL", "NONAKTIF");
        filterStatusCharger.setValue("Semua Status");
        filterStatusCharger.setOnAction(e -> renderCharger());

        fieldCariCharger.setPromptText("Filter ID charger, jenis, nama stasiun...");
        fieldCariCharger.setPrefWidth(260);
        fieldCariCharger.textProperty().addListener((obs, o, n) -> renderCharger());

        muatUlang();
    }

    public void muatUlang() {
        pesan.sembunyikan();
        konten.getChildren().clear();
        if (!nav.isModeAdmin()) {
            VBox blok = new VBox(8);
            blok.getStyleClass().add("card");
            Label l = new Label("Halaman ini hanya tersedia pada Mode Admin SPKLU.");
            l.getStyleClass().add("card-title");
            blok.getChildren().add(l);
            konten.getChildren().add(blok);
            return;
        }

        renderKpi();

        // Bagian Manajemen Stasiun
        VBox kartuStasiun = new VBox(12);
        kartuStasiun.getStyleClass().add("card");
        HBox headSt = new HBox(10);
        headSt.setAlignment(Pos.CENTER_LEFT);
        Label judulSt = new Label("Kelola Data Stasiun SPKLU");
        judulSt.getStyleClass().add("card-title");
        HBox.setHgrow(judulSt, Priority.ALWAYS);
        judulSt.setMaxWidth(Double.MAX_VALUE);

        Button btnTambahSt = new Button("+ Tambah Stasiun");
        btnTambahSt.getStyleClass().add("btn-primary");
        btnTambahSt.setOnAction(e -> dialogStasiun(null));

        Button btnReset = new Button("Pulihkan Data Awal");
        btnReset.getStyleClass().add("btn-danger");
        btnReset.setOnAction(e -> aksiResetData());

        headSt.getChildren().addAll(judulSt, btnReset, btnTambahSt);
        kartuStasiun.getChildren().addAll(headSt, daftarStasiunBox);

        // Bagian Manajemen Charger
        VBox kartuCharger = new VBox(12);
        kartuCharger.getStyleClass().add("card");
        HBox headCh = new HBox(10);
        headCh.setAlignment(Pos.CENTER_LEFT);
        Label judulCh = new Label("Kontrol Unit Charger & Tarif per kWh");
        judulCh.getStyleClass().add("card-title");
        HBox.setHgrow(judulCh, Priority.ALWAYS);
        judulCh.setMaxWidth(Double.MAX_VALUE);

        Button btnTambahCh = new Button("+ Tambah Charger");
        btnTambahCh.getStyleClass().add("btn-primary");
        btnTambahCh.setOnAction(e -> dialogTambahCharger());

        headCh.getChildren().addAll(judulCh, fieldCariCharger, filterStatusCharger, btnTambahCh);
        kartuCharger.getChildren().addAll(headCh, daftarChargerBox);

        // Bagian Monitoring Reservasi & Transaksi
        VBox kartuMon = new VBox(10);
        kartuMon.getStyleClass().add("card");
        Label judulMon = new Label("Ringkasan Aktivitas Reservasi & Transaksi Seluruh Pelanggan");
        judulMon.getStyleClass().add("card-title");
        kartuMon.getChildren().addAll(judulMon, daftarMonitoringBox);

        konten.getChildren().addAll(pesan, kpiWadah, kartuStasiun, kartuCharger, kartuMon);
        renderStasiun();
        renderCharger();
        renderMonitoring();
    }

    private void renderKpi() {
        kpiWadah.getChildren().clear();
        VoltExpressService svc = nav.getService();
        String adminId = nav.getAdminAktif().getId();

        List<StasiunSPKLU> stasiun = svc.daftarStasiun("");
        List<Charger> semuaCh = svc.daftarSemuaCharger("", null);
        long operasional = semuaCh.stream().filter(Charger::isTersedia).count();
        long nonaktif = semuaCh.size() - operasional;
        List<RingkasanReservasi> reservasi = svc.daftarSemuaReservasiAdmin(adminId);
        List<RingkasanTransaksi> transaksi = svc.daftarSemuaTransaksiAdmin(adminId);
        BigDecimal omzetLunas = transaksi.stream()
                .filter(rt -> rt.pembayaran() != null && rt.pembayaran().getStatus() == Pembayaran.Status.LUNAS)
                .map(rt -> rt.transaksi().getTotal())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        StatCard c1 = new StatCard("Stasiun", String.valueOf(stasiun.size()),
                null, IkonSvg.stasiun(Color.web("#059669"), 0.8), "#ECFDF5", "kpi-accent-emerald");
        StatCard c2 = new StatCard("Charger Siap", operasional + " / " + semuaCh.size(),
                nonaktif + " nonaktif", IkonSvg.petir(Color.web("#0284C7"), 0.8), "#E0F2FE", "kpi-accent-blue");
        StatCard c3 = new StatCard("Reservasi", String.valueOf(reservasi.size()),
                null, IkonSvg.kalender(Color.web("#4F46E5"), 0.8), "#EEF2FF", "kpi-accent-indigo");
        StatCard c4 = new StatCard("Pendapatan Lunas", FormatUtils.rupiah(omzetLunas),
                transaksi.size() + " transaksi", IkonSvg.struk(Color.web("#B45309"), 0.8), "#FEF3C7", "kpi-accent-amber");

        kpiWadah.getChildren().add(HalamanBeranda.susunGridKpi(nav.isModeAndroid(), c1, c2, c3, c4));
        AnimasiHalus.munculBerurutan(List.of(c1, c2, c3, c4));
    }

    private void renderStasiun() {
        daftarStasiunBox.getChildren().clear();
        List<StasiunSPKLU> daftar = nav.getService().daftarStasiun("");
        for (StasiunSPKLU st : daftar) {
            List<Charger> ch = nav.getService().daftarChargerStasiun(st.getId());
            long siap = ch.stream().filter(Charger::isTersedia).count();

            HBox baris = new HBox(12);
            baris.setAlignment(Pos.CENTER_LEFT);
            baris.setStyle("-fx-background-color: #F8FAFC; -fx-border-color: #E2E8F0; "
                    + "-fx-border-radius: 10; -fx-background-radius: 10; -fx-padding: 12 14 12 14;");

            VBox info = new VBox(2);
            HBox.setHgrow(info, Priority.ALWAYS);
            Label nama = new Label(st.getId() + " • " + st.getNama());
            nama.setStyle("-fx-font-weight: 800;");
            Label lok = new Label(st.getLokasi() + " • " + siap + "/" + ch.size() + " charger operasional");
            lok.getStyleClass().add("muted-text");
            info.getChildren().addAll(nama, lok);

            Button btnUbah = new Button("Ubah Stasiun");
            btnUbah.getStyleClass().add("btn-secondary");
            btnUbah.setOnAction(e -> dialogStasiun(st));
            baris.getChildren().addAll(info, btnUbah);
            daftarStasiunBox.getChildren().add(baris);
        }
    }

    private void renderCharger() {
        daftarChargerBox.getChildren().clear();
        Charger.Status filter = switch (filterStatusCharger.getValue()) {
            case "OPERASIONAL" -> Charger.Status.OPERASIONAL;
            case "NONAKTIF" -> Charger.Status.NONAKTIF;
            default -> null;
        };
        List<Charger> daftar = nav.getService().daftarSemuaCharger(fieldCariCharger.getText(), filter);
        if (daftar.isEmpty()) {
            Label kosong = new Label("Tidak ada charger yang sesuai filter.");
            kosong.getStyleClass().add("muted-text");
            daftarChargerBox.getChildren().add(kosong);
            return;
        }
        for (Charger c : daftar) {
            StasiunSPKLU st = nav.getService().cariStasiun(c.getStasiunId());
            HBox baris = new HBox(12);
            baris.setAlignment(Pos.CENTER_LEFT);
            baris.setStyle("-fx-background-color: #F8FAFC; -fx-border-color: #E2E8F0; "
                    + "-fx-border-radius: 10; -fx-background-radius: 10; -fx-padding: 12 14 12 14;");

            VBox info = new VBox(4);
            HBox.setHgrow(info, Priority.ALWAYS);
            HBox judul = new HBox(8);
            judul.setAlignment(Pos.CENTER_LEFT);
            Label lNama = new Label(c.getId() + " • " + c.getJenis());
            lNama.setStyle("-fx-font-weight: 800;");
            judul.getChildren().addAll(lNama, StatusBadge.untukCharger(c.getStatus()));

            Label sub = new Label(st.getNama() + " (" + st.getId() + ") • Tarif: " + FormatUtils.rupiah(c.getTarifPerKwh()) + "/kWh");
            sub.getStyleClass().add("muted-text");
            info.getChildren().addAll(judul, sub);

            Button btnToggle = new Button(c.isTersedia() ? "Nonaktifkan" : "Aktifkan");
            btnToggle.getStyleClass().add(c.isTersedia() ? "btn-danger" : "btn-primary");
            btnToggle.setOnAction(e -> aksiToggleCharger(c));

            Button btnUbah = new Button("Ubah Tarif / Jenis");
            btnUbah.getStyleClass().add("btn-secondary");
            btnUbah.setOnAction(e -> dialogUbahCharger(c));

            baris.getChildren().addAll(info, btnUbah, btnToggle);
            daftarChargerBox.getChildren().add(baris);
        }
    }

    private void renderMonitoring() {
        daftarMonitoringBox.getChildren().clear();
        String adminId = nav.getAdminAktif().getId();
        List<RingkasanReservasi> semuaRes = nav.getService().daftarSemuaReservasiAdmin(adminId);
        for (RingkasanReservasi rr : semuaRes) {
            HBox row = new HBox(10);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setStyle("-fx-padding: 8 10 8 10; -fx-background-color: #F8FAFC; -fx-background-radius: 8;");
            Label info = new Label(
                    rr.reservasi().getId()
                            + " • " + (rr.stasiun() == null ? "-" : rr.stasiun().getNama())
                            + " (" + rr.reservasi().getChargerId() + ")"
                            + " • " + rr.reservasi().getKendaraanLabel()
                            + " • " + FormatUtils.rentangWaktu(rr.reservasi().getMulai(), rr.reservasi().getSelesai()));
            info.setWrapText(true);
            HBox.setHgrow(info, Priority.ALWAYS);
            info.setMaxWidth(Double.MAX_VALUE);
            row.getChildren().add(info);
            row.getChildren().add(StatusBadge.untukReservasi(rr.reservasi().getStatus()));
            if (rr.pembayaran() != null) {
                row.getChildren().add(StatusBadge.untukPembayaran(rr.pembayaran().getStatus()));
            }
            daftarMonitoringBox.getChildren().add(row);
        }
    }

    private void dialogStasiun(StasiunSPKLU existing) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(existing == null ? "Tambah Stasiun SPKLU" : "Ubah Stasiun " + existing.getId());
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));

        TextField fNama = new TextField(existing == null ? "" : existing.getNama());
        TextField fLokasi = new TextField(existing == null ? "" : existing.getLokasi());
        TextField fLat = new TextField(existing == null ? String.valueOf(StasiunSPKLU.DEFAULT_LAT) : String.valueOf(existing.getLatitude()));
        TextField fLon = new TextField(existing == null ? String.valueOf(StasiunSPKLU.DEFAULT_LON) : String.valueOf(existing.getLongitude()));
        fNama.setPrefWidth(280);
        grid.addRow(0, new Label("Nama Stasiun:"), fNama);
        grid.addRow(1, new Label("Lokasi:"), fLokasi);
        grid.addRow(2, new Label("Latitude:"), fLat);
        grid.addRow(3, new Label("Longitude:"), fLon);
        dialog.getDialogPane().setContent(grid);

        Optional<ButtonType> res = dialog.showAndWait();
        if (res.isPresent() && res.get() == ButtonType.OK) {
            try {
                double lat = Double.parseDouble(fLat.getText().trim().replace(',', '.'));
                double lon = Double.parseDouble(fLon.getText().trim().replace(',', '.'));
                if (existing == null) {
                    StasiunSPKLU baru = nav.getService().tambahStasiun(
                            nav.getAdminAktif().getId(), fNama.getText(), fLokasi.getText(), lat, lon);
                    pesan.tampilkanSukses("Stasiun Ditambahkan", "[" + baru.getId() + "] " + baru.getNama());
                } else {
                    StasiunSPKLU ubah = nav.getService().ubahStasiun(
                            nav.getAdminAktif().getId(), existing.getId(), fNama.getText(), fLokasi.getText(), lat, lon);
                    pesan.tampilkanSukses("Stasiun Diperbarui", "[" + ubah.getId() + "] " + ubah.getNama());
                }
                muatUlang();
            } catch (NumberFormatException e) {
                pesan.tampilkanError("Koordinat Tidak Valid", "Masukkan angka desimal untuk latitude dan longitude.");
            } catch (RuntimeException e) {
                pesan.tampilkanError("Gagal Menyimpan Stasiun", e.getMessage());
            }
        }
    }

    private void dialogTambahCharger() {
        List<StasiunSPKLU> stasiunList = nav.getService().daftarStasiun("");
        if (stasiunList.isEmpty()) {
            pesan.tampilkanError("Belum ada stasiun", "Tambahkan stasiun SPKLU terlebih dahulu.");
            return;
        }
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Tambah Unit Charger");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));

        ComboBox<StasiunSPKLU> cbStasiun = new ComboBox<>();
        cbStasiun.getItems().setAll(stasiunList);
        cbStasiun.setValue(stasiunList.getFirst());

        TextField fJenis = new TextField();
        fJenis.setPromptText("Contoh: DC Fast CCS2 (60 kW)");
        TextField fTarif = new TextField("2800");
        ComboBox<Charger.Status> cbStatus = new ComboBox<>();
        cbStatus.getItems().setAll(Charger.Status.values());
        cbStatus.setValue(Charger.Status.OPERASIONAL);

        grid.addRow(0, new Label("Stasiun SPKLU:"), cbStasiun);
        grid.addRow(1, new Label("Jenis Charger:"), fJenis);
        grid.addRow(2, new Label("Tarif per kWh (Rp):"), fTarif);
        grid.addRow(3, new Label("Status Awal:"), cbStatus);
        dialog.getDialogPane().setContent(grid);

        Optional<ButtonType> res = dialog.showAndWait();
        if (res.isPresent() && res.get() == ButtonType.OK) {
            try {
                BigDecimal tarif = new BigDecimal(fTarif.getText().trim().replace(',', '.'));
                Charger baru = nav.getService().tambahCharger(
                        nav.getAdminAktif().getId(),
                        cbStasiun.getValue().getId(),
                        fJenis.getText(),
                        tarif,
                        cbStatus.getValue());
                muatUlang();
                pesan.tampilkanSukses("Charger Ditambahkan",
                        "[" + baru.getId() + "] " + baru.getJenis() + " berhasil ditambahkan.");
            } catch (NumberFormatException e) {
                pesan.tampilkanError("Tarif Tidak Valid", "Masukkan angka tarif positif, contoh: 2800.");
            } catch (RuntimeException e) {
                pesan.tampilkanError("Gagal Menambah Charger", e.getMessage());
            }
        }
    }

    private void dialogUbahCharger(Charger c) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Ubah Charger " + c.getId());
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));

        TextField fJenis = new TextField(c.getJenis());
        TextField fTarif = new TextField(c.getTarifPerKwh().toPlainString());
        ComboBox<Charger.Status> cbStatus = new ComboBox<>();
        cbStatus.getItems().setAll(Charger.Status.values());
        cbStatus.setValue(c.getStatus());

        Label catatan = new Label("Catatan: Perubahan tarif tidak mengubah tarif & total transaksi lama.");
        catatan.getStyleClass().add("muted-text");

        grid.addRow(0, new Label("Jenis Charger:"), fJenis);
        grid.addRow(1, new Label("Tarif per kWh (Rp):"), fTarif);
        grid.addRow(2, new Label("Status:"), cbStatus);
        grid.add(catatan, 0, 3, 2, 1);
        dialog.getDialogPane().setContent(grid);

        Optional<ButtonType> res = dialog.showAndWait();
        if (res.isPresent() && res.get() == ButtonType.OK) {
            try {
                BigDecimal tarif = new BigDecimal(fTarif.getText().trim().replace(',', '.'));
                Charger hasil = nav.getService().ubahCharger(
                        nav.getAdminAktif().getId(), c.getId(), fJenis.getText(), tarif, cbStatus.getValue());
                muatUlang();
                pesan.tampilkanSukses("Charger Diperbarui",
                        hasil.getId() + " kini bertarif " + FormatUtils.rupiah(hasil.getTarifPerKwh()) + "/kWh.");
            } catch (NumberFormatException e) {
                pesan.tampilkanError("Tarif Tidak Valid", "Masukkan angka positif untuk tarif per kWh.");
            } catch (RuntimeException e) {
                pesan.tampilkanError("Gagal Mengubah Charger", e.getMessage());
            }
        }
    }

    private void aksiToggleCharger(Charger c) {
        Charger.Status baru = c.isTersedia() ? Charger.Status.NONAKTIF : Charger.Status.OPERASIONAL;
        try {
            Charger hasil = nav.getService().ubahStatusCharger(nav.getAdminAktif().getId(), c.getId(), baru);
            muatUlang();
            pesan.tampilkanSukses("Status Charger Diperbarui",
                    hasil.getId() + " kini berstatus " + hasil.getStatus().getLabel() + ".");
            nav.tampilkanNotifikasi("Charger " + hasil.getId() + " -> " + hasil.getStatus().getLabel(), true);
        } catch (RuntimeException e) {
            pesan.tampilkanError("Gagal Mengubah Status", e.getMessage());
        }
    }

    private void aksiResetData() {
        Alert konf = new Alert(Alert.AlertType.CONFIRMATION);
        konf.setTitle("Pulihkan Data Awal");
        konf.setHeaderText("Kembalikan seluruh data ke pengaturan awal?");
        konf.setContentText("Seluruh perubahan stasiun, reservasi, transaksi, dan pembayaran akan dikembalikan.");
        Optional<ButtonType> pilih = konf.showAndWait();
        if (pilih.isPresent() && pilih.get() == ButtonType.OK) {
            nav.getService().resetDataContoh(nav.getAdminAktif().getId());
            muatUlang();
            pesan.tampilkanInfo("Data Dipulihkan", "Seluruh data telah dikembalikan ke pengaturan awal.");
        }
    }
}
