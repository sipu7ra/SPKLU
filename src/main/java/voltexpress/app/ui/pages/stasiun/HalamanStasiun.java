package voltexpress.app.ui.pages.stasiun;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import voltexpress.app.ui.components.AnimasiHalus;
import voltexpress.app.ui.components.NavigasiContext;
import voltexpress.app.ui.components.PanelPesan;
import voltexpress.app.ui.components.StatusBadge;
import voltexpress.model.Charger;
import voltexpress.model.Kendaraan;
import voltexpress.model.Reservasi;
import voltexpress.model.StasiunSPKLU;
import voltexpress.service.FormatUtils;
import voltexpress.service.HasilKetersediaan;
import voltexpress.service.VoltExpressService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * Halaman Stasiun, Charger, Cek Ketersediaan, Estimasi Biaya, dan Reservasi Slot.
 * Memprioritaskan ketersediaan, tarif per kWh, dan alur reservasi yang jelas.
 */
public final class HalamanStasiun extends ScrollPane {
    private static final DateTimeFormatter FMT_JAM = DateTimeFormatter.ofPattern("HH:mm");

    private final NavigasiContext nav;
    private final VBox wadahRoot = new VBox();
    private final VBox kolomKiri = new VBox(14);
    private final VBox kolomKanan = new VBox(12);

    private final TextField fieldCari = new TextField();
    private final VBox daftarStasiunBox = new VBox(10);
    private final VBox daftarChargerBox = new VBox(10);
    private final Label judulCharger = new Label("Pilih stasiun untuk melihat daftar charger");

    // Panel Kanan: Cek Ketersediaan, Estimasi & Reservasi
    private final Label infoChargerTerpilih = new Label("Belum ada charger dipilih");
    private final Label tarifChargerTerpilih = new Label("-");
    private final VBox jadwalTerisiBox = new VBox(4);
    private final ComboBox<Kendaraan> comboKendaraan = new ComboBox<>();
    private final DatePicker pickerTanggal = new DatePicker(LocalDate.now());
    private final TextField fieldJamMulai = new TextField("10:00");
    private final TextField fieldJamSelesai = new TextField("11:00");
    private final TextField fieldTargetKwh = new TextField("25");
    private final Label labelEstimasi = new Label("Estimasi: -");
    private final Label labelFormulaEstimasi = new Label("Pilih charger dan masukkan target kWh untuk melihat perkiraan biaya.");
    private final PanelPesan panelFeedback = new PanelPesan();
    private final Button btnReservasi = new Button("Buat Reservasi Slot");

    private String stasiunTerpilihId;
    private String chargerTerpilihId;

    public HalamanStasiun(NavigasiContext nav) {
        this.nav = nav;
        setFitToWidth(true);
        wadahRoot.getStyleClass().add("page-content");
        setContent(wadahRoot);
        bangunTataLetak();
        muatUlang();
    }

    public void pilihStasiun(String stasiunId) {
        this.stasiunTerpilihId = stasiunId;
        this.chargerTerpilihId = null;
        muatUlang();
    }

    private void bangunTataLetak() {
        HBox.setHgrow(kolomKiri, Priority.ALWAYS);

        VBox kartuStasiun = new VBox(12);
        kartuStasiun.getStyleClass().add("card");
        HBox headSt = new HBox(8);
        headSt.setAlignment(Pos.CENTER_LEFT);
        Label judulSt = new Label("1. Stasiun SPKLU");
        judulSt.getStyleClass().add("card-title");
        HBox.setHgrow(judulSt, Priority.ALWAYS);
        judulSt.setMaxWidth(Double.MAX_VALUE);
        Button btnPeta = new Button("Buka Peta");
        btnPeta.getStyleClass().add("btn-secondary");
        btnPeta.setOnAction(e -> nav.bukaHalaman(NavigasiContext.Halaman.PETA));
        headSt.getChildren().addAll(judulSt, btnPeta);

        fieldCari.setPromptText("Cari stasiun atau lokasi...");
        fieldCari.textProperty().addListener((obs, o, n) -> renderStasiun());

        ScrollPane scrollSt = new ScrollPane(daftarStasiunBox);
        scrollSt.setFitToWidth(true);
        scrollSt.setPrefViewportHeight(260);
        scrollSt.setMaxHeight(280);
        kartuStasiun.getChildren().addAll(headSt, fieldCari, scrollSt);

        VBox kartuCharger = new VBox(12);
        kartuCharger.getStyleClass().add("card");
        judulCharger.getStyleClass().add("card-title");
        kartuCharger.getChildren().addAll(judulCharger, daftarChargerBox);

        kolomKiri.getChildren().addAll(kartuStasiun, kartuCharger);

        kolomKanan.getStyleClass().add("card");
        kolomKanan.setPrefWidth(395);
        kolomKanan.setMinWidth(320);

        Label judulForm = new Label("3. Cek Slot, Estimasi & Reservasi");
        judulForm.getStyleClass().add("card-title");

        VBox ringkasCharger = new VBox(4);
        ringkasCharger.getStyleClass().add("sub-card-box");
        ringkasCharger.setStyle("-fx-padding: 12; -fx-background-radius: 10;");
        infoChargerTerpilih.setStyle("-fx-font-weight: 700;");
        infoChargerTerpilih.setWrapText(true);
        tarifChargerTerpilih.getStyleClass().add("price-highlight");
        jadwalTerisiBox.setStyle("-fx-padding: 6 0 0 0;");
        ringkasCharger.getChildren().addAll(infoChargerTerpilih, tarifChargerTerpilih, jadwalTerisiBox);

        Label lblKendaraan = new Label("Kendaraan Listrik Anda");
        lblKendaraan.setStyle("-fx-font-weight: 600;");
        comboKendaraan.setMaxWidth(Double.MAX_VALUE);

        HBox rowWaktu = new HBox(10);
        VBox vTanggal = new VBox(4);
        vTanggal.getChildren().addAll(new Label("Tanggal"), pickerTanggal);
        HBox.setHgrow(vTanggal, Priority.ALWAYS);
        pickerTanggal.setMaxWidth(Double.MAX_VALUE);

        VBox vMulai = new VBox(4);
        fieldJamMulai.setPrefWidth(82);
        vMulai.getChildren().addAll(new Label("Mulai"), fieldJamMulai);

        VBox vSelesai = new VBox(4);
        fieldJamSelesai.setPrefWidth(82);
        vSelesai.getChildren().addAll(new Label("Selesai"), fieldJamSelesai);
        rowWaktu.getChildren().addAll(vTanggal, vMulai, vSelesai);

        // Tombol cepat durasi
        HBox rowDurasi = new HBox(8);
        rowDurasi.setAlignment(Pos.CENTER_LEFT);
        Label lblDurasi = new Label("Durasi cepat:");
        lblDurasi.getStyleClass().add("muted-text");
        Button b30 = tombolDurasi("+30 mnt", 30);
        Button b60 = tombolDurasi("+1 jam", 60);
        Button b120 = tombolDurasi("+2 jam", 120);
        rowDurasi.getChildren().addAll(lblDurasi, b30, b60, b120);

        Button btnCekSlot = new Button("Cek Ketersediaan Charger & Slot");
        btnCekSlot.getStyleClass().add("btn-info");
        btnCekSlot.setMaxWidth(Double.MAX_VALUE);
        btnCekSlot.setOnAction(e -> aksiCekKetersediaan());

        // Estimasi Box (Fitur 11)
        VBox boxEstimasi = new VBox(6);
        boxEstimasi.getStyleClass().add("estimate-box");
        Label lblJudulEst = new Label("Estimasi Biaya Pengisian (Perkiraan)");
        lblJudulEst.setStyle("-fx-font-weight: 700; -fx-text-fill: #92400E;");
        HBox rowKwh = new HBox(8);
        rowKwh.setAlignment(Pos.CENTER_LEFT);
        fieldTargetKwh.setPromptText("Target kWh, mis. 25");
        HBox.setHgrow(fieldTargetKwh, Priority.ALWAYS);
        Button btnHitungEst = new Button("Hitung Estimasi");
        btnHitungEst.getStyleClass().add("btn-warning");
        btnHitungEst.setOnAction(e -> hitungEstimasiLive());
        rowKwh.getChildren().addAll(fieldTargetKwh, btnHitungEst);
        fieldTargetKwh.textProperty().addListener((obs, o, n) -> hitungEstimasiLive());

        labelEstimasi.setStyle("-fx-font-size: 16px; -fx-font-weight: 800; -fx-text-fill: #B45309;");
        labelFormulaEstimasi.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #78350F;");
        labelFormulaEstimasi.setWrapText(true);
        boxEstimasi.getChildren().addAll(lblJudulEst, rowKwh, labelEstimasi, labelFormulaEstimasi);

        btnReservasi.getStyleClass().add("btn-primary");
        btnReservasi.setMaxWidth(Double.MAX_VALUE);
        btnReservasi.setOnAction(e -> aksiBuatReservasi());

        kolomKanan.getChildren().addAll(
                judulForm,
                ringkasCharger,
                lblKendaraan,
                comboKendaraan,
                rowWaktu,
                rowDurasi,
                btnCekSlot,
                boxEstimasi,
                panelFeedback,
                btnReservasi);
        susunResponsif();
    }

    private void susunResponsif() {
        wadahRoot.getChildren().clear();
        if (nav.isModeAndroid()) {
            kolomKanan.setPrefWidth(Region.USE_COMPUTED_SIZE);
            kolomKanan.setMinWidth(0);
            kolomKanan.setMaxWidth(Double.MAX_VALUE);
            VBox stack = new VBox(14, kolomKiri, kolomKanan);
            wadahRoot.getChildren().add(stack);
        } else {
            kolomKanan.setPrefWidth(395);
            kolomKanan.setMinWidth(340);
            HBox split = new HBox(16, kolomKiri, kolomKanan);
            wadahRoot.getChildren().add(split);
        }
    }

    private Button tombolDurasi(String label, int menit) {
        Button b = new Button(label);
        b.getStyleClass().add("btn-secondary");
        b.setStyle("-fx-padding: 4 10 4 10; -fx-font-size: 11.5px;");
        b.setOnAction(e -> {
            try {
                LocalTime mulai = LocalTime.parse(fieldJamMulai.getText().trim(), FMT_JAM);
                fieldJamSelesai.setText(mulai.plusMinutes(menit).format(FMT_JAM));
                panelFeedback.sembunyikan();
            } catch (DateTimeParseException ex) {
                panelFeedback.tampilkanError("Format jam mulai tidak valid", "Gunakan format HH:mm, contoh 10:00.");
            }
        });
        return b;
    }

    public void muatUlang() {
        susunResponsif();
        List<Kendaraan> kendaraan = nav.getService().daftarKendaraanPelanggan(nav.getPelangganAktif().getId());
        Kendaraan sebelumnya = comboKendaraan.getValue();
        comboKendaraan.getItems().setAll(kendaraan);
        if (kendaraan.isEmpty()) {
            comboKendaraan.setValue(null);
            comboKendaraan.setPromptText("Belum ada kendaraan — tambahkan di menu Kendaraan");
        } else {
            Kendaraan cocok = sebelumnya == null ? null : kendaraan.stream()
                    .filter(k -> k.getId().equals(sebelumnya.getId()))
                    .findFirst()
                    .orElse(null);
            comboKendaraan.setValue(cocok != null ? cocok : kendaraan.getFirst());
        }
        renderStasiun();
    }

    private void renderStasiun() {
        daftarStasiunBox.getChildren().clear();
        List<StasiunSPKLU> daftar = nav.getService().daftarStasiun(fieldCari.getText());
        if (daftar.isEmpty()) {
            Label kosong = new Label("Tidak ada stasiun yang cocok dengan pencarian.");
            kosong.getStyleClass().add("muted-text");
            daftarStasiunBox.getChildren().add(kosong);
            daftarChargerBox.getChildren().clear();
            return;
        }
        if (stasiunTerpilihId == null || daftar.stream().noneMatch(s -> s.getId().equals(stasiunTerpilihId))) {
            stasiunTerpilihId = daftar.getFirst().getId();
        }
        for (StasiunSPKLU st : daftar) {
            List<Charger> chargers = nav.getService().daftarChargerStasiun(st.getId());
            long operasional = chargers.stream().filter(Charger::isTersedia).count();
            boolean dipilih = st.getId().equals(stasiunTerpilihId);

            VBox card = new VBox(6);
            card.getStyleClass().add(dipilih ? "card-selected" : "card-interactive");
            card.setOnMouseClicked(e -> {
                stasiunTerpilihId = st.getId();
                chargerTerpilihId = null;
                panelFeedback.sembunyikan();
                renderStasiun();
            });

            HBox atas = new HBox(10);
            atas.setAlignment(Pos.CENTER_LEFT);
            Label nama = new Label(st.getNama());
            nama.setStyle("-fx-font-weight: 800; -fx-font-size: 14.5px;");
            HBox.setHgrow(nama, Priority.ALWAYS);
            nama.setMaxWidth(Double.MAX_VALUE);
            StatusBadge badge = new StatusBadge(
                    operasional + "/" + chargers.size() + " Operasional",
                    operasional > 0 ? StatusBadge.Nada.HIJAU : StatusBadge.Nada.MERAH);
            atas.getChildren().addAll(nama, badge);

            Label lokasi = new Label(st.getId() + " • " + st.getLokasi());
            lokasi.getStyleClass().add("muted-text");
            card.getChildren().addAll(atas, lokasi);
            AnimasiHalus.pasangEfekTekan(card);
            daftarStasiunBox.getChildren().add(card);
        }
        renderCharger();
    }

    private void renderCharger() {
        daftarChargerBox.getChildren().clear();
        if (stasiunTerpilihId == null) {
            return;
        }
        StasiunSPKLU st = nav.getService().cariStasiun(stasiunTerpilihId);
        judulCharger.setText("2. Daftar Charger di " + st.getNama());
        List<Charger> chargers = nav.getService().daftarChargerStasiun(stasiunTerpilihId);
        if (chargers.isEmpty()) {
            Label kosong = new Label("Belum ada unit charger di stasiun ini.");
            kosong.getStyleClass().add("muted-text");
            daftarChargerBox.getChildren().add(kosong);
            perbaruiPanelKanan(null);
            return;
        }
        if (chargerTerpilihId == null || chargers.stream().noneMatch(c -> c.getId().equals(chargerTerpilihId))) {
            chargerTerpilihId = chargers.stream()
                    .filter(Charger::isTersedia)
                    .findFirst()
                    .orElse(chargers.getFirst())
                    .getId();
        }
        Charger terpilihObj = null;
        for (Charger c : chargers) {
            boolean dipilih = c.getId().equals(chargerTerpilihId);
            if (dipilih) {
                terpilihObj = c;
            }
            HBox card = new HBox(12);
            card.setAlignment(Pos.CENTER_LEFT);
            card.getStyleClass().add(dipilih ? "card-selected" : "card-interactive");
            card.setOnMouseClicked(e -> {
                chargerTerpilihId = c.getId();
                panelFeedback.sembunyikan();
                renderCharger();
            });

            VBox kiri = new VBox(4);
            HBox.setHgrow(kiri, Priority.ALWAYS);
            HBox judulRow = new HBox(8);
            judulRow.setAlignment(Pos.CENTER_LEFT);
            Label lblJenis = new Label(c.getId() + " — " + c.getJenis());
            lblJenis.setStyle("-fx-font-weight: 700; -fx-font-size: 14px;");
            judulRow.getChildren().addAll(lblJenis, StatusBadge.untukCharger(c.getStatus()));

            List<Reservasi> jadwal = nav.getService().jadwalAktifCharger(c.getId());
            Label infoJadwal = new Label(jadwal.isEmpty()
                    ? "Belum ada slot terpesan saat ini."
                    : "Slot terpesan aktif: " + jadwal.size() + " reservasi");
            infoJadwal.getStyleClass().add("muted-text");
            kiri.getChildren().addAll(judulRow, infoJadwal);

            VBox kanan = new VBox(2);
            kanan.setAlignment(Pos.CENTER_RIGHT);
            Label harga = new Label(FormatUtils.rupiah(c.getTarifPerKwh()));
            harga.getStyleClass().add("price-highlight");
            Label per = new Label("per kWh");
            per.getStyleClass().add("muted-text");
            kanan.getChildren().addAll(harga, per);

            card.getChildren().addAll(kiri, kanan);
            AnimasiHalus.pasangEfekTekan(card);
            daftarChargerBox.getChildren().add(card);
        }
        perbaruiPanelKanan(terpilihObj);
    }

    private void perbaruiPanelKanan(Charger charger) {
        jadwalTerisiBox.getChildren().clear();
        if (charger == null) {
            infoChargerTerpilih.setText("Belum ada charger dipilih");
            tarifChargerTerpilih.setText("-");
            btnReservasi.setDisable(true);
            return;
        }
        infoChargerTerpilih.setText(charger.getId() + " • " + charger.getJenis()
                + " (" + charger.getStatus().getLabel() + ")");
        tarifChargerTerpilih.setText(FormatUtils.rupiah(charger.getTarifPerKwh()) + " / kWh");
        btnReservasi.setDisable(!charger.isTersedia());

        List<Reservasi> jadwal = nav.getService().jadwalAktifCharger(charger.getId());
        if (jadwal.isEmpty()) {
            Label l = new Label("Jadwal aktif: Semua slot masih terbuka.");
            l.getStyleClass().add("muted-text");
            jadwalTerisiBox.getChildren().add(l);
        } else {
            Label header = new Label("Jadwal aktif terpesan:");
            header.setStyle("-fx-font-size: 11.5px; -fx-font-weight: 700; -fx-text-fill: #475569;");
            jadwalTerisiBox.getChildren().add(header);
            for (Reservasi r : jadwal) {
                Label item = new Label("• " + FormatUtils.rentangWaktu(r.getMulai(), r.getSelesai()) + " (" + r.getId() + ")");
                item.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #B45309;");
                jadwalTerisiBox.getChildren().add(item);
            }
        }
        hitungEstimasiLive();
    }

    private void hitungEstimasiLive() {
        if (chargerTerpilihId == null) {
            labelEstimasi.setText("Estimasi: -");
            return;
        }
        String raw = fieldTargetKwh.getText().trim().replace(',', '.');
        try {
            BigDecimal target = new BigDecimal(raw);
            Charger c = nav.getService().cariCharger(chargerTerpilihId);
            BigDecimal estimasi = nav.getService().estimasiBiaya(chargerTerpilihId, target);
            labelEstimasi.setText("Estimasi: " + FormatUtils.rupiah(estimasi));
            labelFormulaEstimasi.setText(
                    "Perkiraan: " + FormatUtils.kwh(target) + " × "
                            + FormatUtils.rupiah(c.getTarifPerKwh())
                            + "/kWh (pembulatan HALF_UP). Biaya aktual dihitung setelah pengisian selesai.");
        } catch (RuntimeException e) {
            labelEstimasi.setText("Estimasi: -");
            labelFormulaEstimasi.setText("Masukkan target kWh positif yang valid (contoh: 25 atau 18.5).");
        }
    }

    private LocalDateTime[] bacaRentangWaktu() {
        LocalDate tgl = pickerTanggal.getValue();
        if (tgl == null) {
            throw new IllegalArgumentException("Pilih tanggal pengisian terlebih dahulu.");
        }
        LocalTime mulai;
        LocalTime selesai;
        try {
            mulai = LocalTime.parse(fieldJamMulai.getText().trim(), FMT_JAM);
            selesai = LocalTime.parse(fieldJamSelesai.getText().trim(), FMT_JAM);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Format jam harus HH:mm, contoh 10:00 dan 11:00.");
        }
        return new LocalDateTime[]{LocalDateTime.of(tgl, mulai), LocalDateTime.of(tgl, selesai)};
    }

    private void aksiCekKetersediaan() {
        if (chargerTerpilihId == null) {
            panelFeedback.tampilkanError("Charger belum dipilih", "Silakan pilih salah satu charger di sebelah kiri.");
            return;
        }
        try {
            LocalDateTime[] rentang = bacaRentangWaktu();
            HasilKetersediaan hasil = nav.getService().cekKetersediaan(chargerTerpilihId, rentang[0], rentang[1]);
            if (hasil.tersedia()) {
                panelFeedback.tampilkanSukses("Slot Tersedia", hasil.pesan());
            } else {
                panelFeedback.tampilkanError("Slot Tidak Tersedia", hasil.pesan());
            }
        } catch (RuntimeException e) {
            panelFeedback.tampilkanError("Masukan Waktu Tidak Valid", e.getMessage());
        }
    }

    private void aksiBuatReservasi() {
        if (chargerTerpilihId == null) {
            panelFeedback.tampilkanError("Charger belum dipilih", "Pilih charger operasional terlebih dahulu.");
            return;
        }
        Kendaraan kendaraan = comboKendaraan.getValue();
        if (kendaraan == null) {
            panelFeedback.tampilkanError("Kendaraan belum dipilih",
                    "Tambahkan kendaraan di halaman Kendaraan Saya sebelum melakukan reservasi.");
            return;
        }
        try {
            LocalDateTime[] rentang = bacaRentangWaktu();
            BigDecimal targetKwh = new BigDecimal(fieldTargetKwh.getText().trim().replace(',', '.'));
            Reservasi r = nav.getService().buatReservasi(
                    nav.getPelangganAktif().getId(),
                    chargerTerpilihId,
                    kendaraan.getId(),
                    rentang[0],
                    rentang[1],
                    targetKwh);
            panelFeedback.tampilkanSukses(
                    "Reservasi Berhasil Disimpan (" + r.getId() + ")",
                    "Slot " + FormatUtils.rentangWaktu(r.getMulai(), r.getSelesai())
                            + " terkunci dengan tarif " + FormatUtils.rupiah(r.getTarifPerKwh()) + "/kWh.");
            nav.tampilkanNotifikasi("Reservasi " + r.getId() + " berhasil dibuat.", true);
            renderCharger();
        } catch (NumberFormatException e) {
            panelFeedback.tampilkanError("Target kWh tidak valid", "Masukkan angka positif untuk target pengisian (kWh).");
        } catch (RuntimeException e) {
            panelFeedback.tampilkanError("Reservasi Gagal", e.getMessage());
        }
    }
}
