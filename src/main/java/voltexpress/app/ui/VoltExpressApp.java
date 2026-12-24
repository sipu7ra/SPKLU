package voltexpress.app.ui;

import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.TranslateTransition;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.util.Duration;
import voltexpress.app.ui.components.AnimasiHalus;
import voltexpress.app.ui.components.IkonSvg;
import voltexpress.app.ui.components.NavigasiContext;
import voltexpress.app.ui.pages.admin.HalamanAdmin;
import voltexpress.app.ui.pages.beranda.HalamanBeranda;
import voltexpress.app.ui.pages.kendaraan.HalamanKendaraan;
import voltexpress.app.ui.pages.pembayaran.HalamanPembayaran;
import voltexpress.app.ui.pages.peta.HalamanPeta;
import voltexpress.app.ui.pages.reservasi.HalamanReservasi;
import voltexpress.app.ui.pages.riwayat.HalamanRiwayat;
import voltexpress.app.ui.pages.stasiun.HalamanStasiun;
import voltexpress.model.Admin;
import voltexpress.model.Pelanggan;
import voltexpress.model.Pembayaran;
import voltexpress.service.VoltExpressService;

import java.net.URL;
import java.util.EnumMap;
import java.util.Map;

/**
 * Aplikasi Desktop & Responsif Android JavaFX VoltExpress.
 * Menghubungkan navigasi desktop/mobile, mode Gelap & Terang, animasi halus, dan seluruh halaman modular.
 */
public final class VoltExpressApp extends Application implements NavigasiContext {
    private VoltExpressService service;
    private Pelanggan pelangganAktif;
    private Admin adminAktif;
    private boolean modeAdmin;
    private boolean modeGelap;
    private boolean modeAndroidAktif;

    private final StackPane shellStack = new StackPane();
    private final BorderPane root = new BorderPane();
    private final StackPane wadahHalaman = new StackPane();
    private final VBox sidebar = new VBox(10);
    private final HBox topbarDesktop = new HBox(12);
    private final HBox mobileAppBar = new HBox(10);
    private final HBox bottomNav = new HBox();

    private final Label labelJudulHalaman = new Label("Beranda");
    private final Label labelSubjudulHalaman = new Label();
    private final Label labelMobileJudul = new Label("Beranda");
    private final Label labelMobileAkun = new Label();
    private final Label labelNotifikasi = new Label();
    private final Label badgeBayarMobile = new Label();

    private final ComboBox<String> comboPeran = new ComboBox<>();
    private final ComboBox<Pelanggan> comboPelanggan = new ComboBox<>();
    private final ComboBox<String> comboPeranMobile = new ComboBox<>();
    private final ComboBox<Pelanggan> comboPelangganMobile = new ComboBox<>();
    private final Map<Halaman, Button> tombolNav = new EnumMap<>(Halaman.class);
    private final Map<Halaman, Button> tombolBottom = new EnumMap<>(Halaman.class);
    private final VBox menuPelangganBox = new VBox(4);
    private final VBox menuAdminBox = new VBox(4);

    private final StackPane sheetOverlay = new StackPane();
    private final VBox sheetPanel = new VBox(12);
    private final GridPane sheetLinks = new GridPane();

    private final Button btnTema = new Button("Mode Gelap");
    private final Button btnTemaMobile = new Button("Gelap");

    private HalamanBeranda halamanBeranda;
    private HalamanStasiun halamanStasiun;
    private HalamanPeta halamanPeta;
    private HalamanReservasi halamanReservasi;
    private HalamanPembayaran halamanPembayaran;
    private HalamanKendaraan halamanKendaraan;
    private HalamanRiwayat halamanRiwayat;
    private HalamanAdmin halamanAdmin;
    private Halaman halamanAktif = Halaman.BERANDA;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        this.service = new VoltExpressService();
        this.pelangganAktif = service.daftarPelanggan().getFirst();
        this.adminAktif = service.daftarAdmin().getFirst();

        this.halamanBeranda = new HalamanBeranda(this);
        this.halamanStasiun = new HalamanStasiun(this);
        this.halamanPeta = new HalamanPeta(this);
        this.halamanReservasi = new HalamanReservasi(this);
        this.halamanPembayaran = new HalamanPembayaran(this);
        this.halamanKendaraan = new HalamanKendaraan(this);
        this.halamanRiwayat = new HalamanRiwayat(this);
        this.halamanAdmin = new HalamanAdmin(this);

        bangunSidebar();
        bangunMobileAppBar();
        bangunBottomNav();
        bangunBottomSheet();

        root.setLeft(sidebar);
        root.setCenter(bangunAreaUtama());
        shellStack.getChildren().addAll(root, sheetOverlay);

        Scene scene = new Scene(shellStack, 1260, 780);
        URL css = getClass().getResource("/voltexpress/ui/voltexpress.css");
        if (css != null) {
            scene.getStylesheets().add(css.toExternalForm());
        }

        scene.widthProperty().addListener((obs, o, n) -> perbaruiModeResponsif(n.doubleValue()));

        stage.setTitle("VoltExpress — Layanan SPKLU");
        stage.setMinWidth(380);
        stage.setMinHeight(640);
        stage.setScene(scene);

        perbaruiModeResponsif(scene.getWidth());
        bukaHalaman(Halaman.BERANDA);
        stage.show();
    }

    private void bangunSidebar() {
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefWidth(248);
        sidebar.setMinWidth(240);

        HBox brand = new HBox(10);
        brand.setAlignment(Pos.CENTER_LEFT);
        brand.setPadding(new Insets(0, 6, 8, 6));
        HBox badgeBolt = new HBox(IkonSvg.petir(Color.WHITE, 0.85));
        badgeBolt.setAlignment(Pos.CENTER);
        badgeBolt.setMinSize(36, 36);
        badgeBolt.setMaxSize(36, 36);
        badgeBolt.getStyleClass().add("brand-bolt");
        VBox brandText = new VBox(1);
        Label judul = new Label("VoltExpress");
        judul.getStyleClass().add("brand-title");
        Label sub = new Label("Layanan SPKLU");
        sub.getStyleClass().add("brand-subtitle");
        brandText.getChildren().addAll(judul, sub);
        brand.getChildren().addAll(badgeBolt, brandText);

        VBox akunBox = new VBox(6);
        akunBox.getStyleClass().add("account-box");
        Label lblMode = new Label("PERAN");
        lblMode.getStyleClass().add("sidebar-section-label");
        lblMode.setStyle("-fx-padding: 0;");

        comboPeran.getItems().addAll("Pelanggan", "Admin SPKLU");
        comboPeran.setValue("Pelanggan");
        comboPeran.setMaxWidth(Double.MAX_VALUE);
        comboPeran.setOnAction(e -> pilihPeran(comboPeran.getSelectionModel().getSelectedIndex() == 1));

        Label lblAkun = new Label("AKUN");
        lblAkun.getStyleClass().add("sidebar-section-label");
        lblAkun.setStyle("-fx-padding: 4 0 0 0;");
        comboPelanggan.getItems().setAll(service.daftarPelanggan());
        comboPelanggan.setValue(pelangganAktif);
        comboPelanggan.setMaxWidth(Double.MAX_VALUE);
        comboPelanggan.setOnAction(e -> pilihAkun(comboPelanggan.getValue()));
        akunBox.getChildren().addAll(lblMode, comboPeran, lblAkun, comboPelanggan);

        Label secPlg = new Label("MENU UTAMA");
        secPlg.getStyleClass().add("sidebar-section-label");
        menuPelangganBox.getChildren().addAll(
                secPlg,
                buatTombolNav(Halaman.BERANDA, "Beranda", IkonSvg.beranda(Color.web("#64748B"), 0.8)),
                buatTombolNav(Halaman.STASIUN, "Pesan Charger", IkonSvg.stasiun(Color.web("#64748B"), 0.8)),
                buatTombolNav(Halaman.PETA, "Peta SPKLU", IkonSvg.peta(Color.web("#64748B"), 0.8)),
                buatTombolNav(Halaman.RESERVASI, "Jadwal Saya", IkonSvg.kalender(Color.web("#64748B"), 0.8)),
                buatTombolNav(Halaman.PEMBAYARAN, "Pembayaran", IkonSvg.bayar(Color.web("#64748B"), 0.8)),
                buatTombolNav(Halaman.RIWAYAT, "Riwayat", IkonSvg.struk(Color.web("#64748B"), 0.8)),
                buatTombolNav(Halaman.KENDARAAN, "Mobil Saya", IkonSvg.mobil(Color.web("#64748B"), 0.8))
        );

        Label secAdm = new Label("PENGELOLA");
        secAdm.getStyleClass().add("sidebar-section-label");
        menuAdminBox.getChildren().addAll(
                secAdm,
                buatTombolNav(Halaman.ADMIN, "Kelola SPKLU", IkonSvg.admin(Color.web("#64748B"), 0.8))
        );

        VBox spacer = new VBox();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Label footer = new Label("VoltExpress • Kelompok 5 PTIK UNJ");
        footer.getStyleClass().add("muted-text");
        footer.setStyle("-fx-padding: 6; -fx-font-size: 11px;");

        sidebar.getChildren().addAll(brand, akunBox, new Separator(), menuPelangganBox, menuAdminBox, spacer, footer);
        perbaruiMenuSidebar();
    }

    private void bangunMobileAppBar() {
        mobileAppBar.getStyleClass().add("mobile-appbar");
        mobileAppBar.setAlignment(Pos.CENTER_LEFT);

        HBox bolt = new HBox(IkonSvg.petir(Color.WHITE, 0.78));
        bolt.setAlignment(Pos.CENTER);
        bolt.setMinSize(32, 32);
        bolt.setMaxSize(32, 32);
        bolt.getStyleClass().add("brand-bolt");

        VBox info = new VBox(1);
        HBox.setHgrow(info, Priority.ALWAYS);
        labelMobileJudul.getStyleClass().add("mobile-title");
        labelMobileAkun.getStyleClass().add("mobile-sub");
        labelMobileAkun.setText(pelangganAktif.getNama());
        info.getChildren().addAll(labelMobileJudul, labelMobileAkun);

        btnTemaMobile.getStyleClass().add("mobile-chip-btn");
        btnTemaMobile.setOnAction(e -> toggleTema());

        Button btnMenu = new Button("Menu");
        btnMenu.getStyleClass().add("mobile-chip-btn");
        btnMenu.setOnAction(e -> bukaSheet());

        mobileAppBar.getChildren().addAll(bolt, info, btnTemaMobile, btnMenu);
    }

    private void bangunBottomNav() {
        bottomNav.getStyleClass().add("bottom-nav");
        bottomNav.setAlignment(Pos.CENTER);

        Button b1 = buatTombolBottom(Halaman.BERANDA, "Beranda", IkonSvg.beranda(Color.web("#64748B"), 0.8));
        Button b2 = buatTombolBottom(Halaman.STASIUN, "Stasiun", IkonSvg.stasiun(Color.web("#64748B"), 0.8));
        Button b3 = buatTombolBottom(Halaman.PETA, "Peta", IkonSvg.peta(Color.web("#64748B"), 0.8));
        Button b4 = buatTombolBottom(Halaman.PEMBAYARAN, "Bayar", IkonSvg.bayar(Color.web("#64748B"), 0.8));

        badgeBayarMobile.getStyleClass().add("bnav-badge");
        badgeBayarMobile.setMouseTransparent(true);
        StackPane bayarStack = new StackPane(b4, badgeBayarMobile);
        StackPane.setAlignment(badgeBayarMobile, Pos.TOP_RIGHT);
        HBox.setHgrow(bayarStack, Priority.ALWAYS);
        b4.setMaxWidth(Double.MAX_VALUE);

        Button b5 = new Button("Lainnya", IkonSvg.menu(Color.web("#64748B"), 0.8));
        b5.getStyleClass().add("bnav-btn");
        b5.setContentDisplay(javafx.scene.control.ContentDisplay.TOP);
        b5.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(b5, Priority.ALWAYS);
        b5.setOnAction(e -> bukaSheet());

        bottomNav.getChildren().addAll(b1, b2, b3, bayarStack, b5);
    }

    private Button buatTombolBottom(Halaman halaman, String teks, Node ikon) {
        Button btn = new Button(teks, ikon);
        btn.getStyleClass().add("bnav-btn");
        btn.setContentDisplay(javafx.scene.control.ContentDisplay.TOP);
        btn.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(btn, Priority.ALWAYS);
        btn.setOnAction(e -> bukaHalaman(halaman));
        AnimasiHalus.pasangEfekTekan(btn);
        tombolBottom.put(halaman, btn);
        return btn;
    }

    private void bangunBottomSheet() {
        sheetOverlay.setStyle("-fx-background-color: rgba(15, 23, 42, 0.45);");
        sheetOverlay.setVisible(false);
        sheetOverlay.setManaged(false);
        sheetOverlay.setAlignment(Pos.BOTTOM_CENTER);
        sheetOverlay.setOnMouseClicked(e -> {
            if (e.getTarget() == sheetOverlay) {
                tutupSheet();
            }
        });

        sheetPanel.getStyleClass().add("bottom-sheet");
        sheetPanel.setMaxWidth(480);

        HBox head = new HBox(10);
        head.setAlignment(Pos.CENTER_LEFT);
        Label judul = new Label("Menu & Akun");
        judul.getStyleClass().add("card-title");
        HBox.setHgrow(judul, Priority.ALWAYS);
        judul.setMaxWidth(Double.MAX_VALUE);
        Button btnTutup = new Button("Tutup");
        btnTutup.getStyleClass().add("btn-secondary");
        btnTutup.setOnAction(e -> tutupSheet());
        head.getChildren().addAll(judul, btnTutup);

        VBox akunSheet = new VBox(6);
        akunSheet.getStyleClass().add("account-box");
        comboPeranMobile.getItems().addAll("Pelanggan", "Admin SPKLU");
        comboPeranMobile.setValue("Pelanggan");
        comboPeranMobile.setMaxWidth(Double.MAX_VALUE);
        comboPeranMobile.setOnAction(e -> {
            tutupSheet();
            pilihPeran(comboPeranMobile.getSelectionModel().getSelectedIndex() == 1);
        });
        comboPelangganMobile.getItems().setAll(service.daftarPelanggan());
        comboPelangganMobile.setValue(pelangganAktif);
        comboPelangganMobile.setMaxWidth(Double.MAX_VALUE);
        comboPelangganMobile.setOnAction(e -> {
            tutupSheet();
            pilihAkun(comboPelangganMobile.getValue());
        });
        akunSheet.getChildren().addAll(new Label("Peran"), comboPeranMobile, new Label("Akun"), comboPelangganMobile);

        sheetLinks.setHgap(8);
        sheetLinks.setVgap(8);
        ColumnConstraints c = new ColumnConstraints();
        c.setPercentWidth(50);
        sheetLinks.getColumnConstraints().addAll(c, c);

        sheetPanel.getChildren().addAll(head, akunSheet, sheetLinks);
        sheetOverlay.getChildren().add(sheetPanel);
    }

    private void bukaSheet() {
        sheetLinks.getChildren().clear();
        Halaman[] daftar = modeAdmin
                ? new Halaman[]{Halaman.ADMIN}
                : new Halaman[]{Halaman.BERANDA, Halaman.STASIUN, Halaman.PETA, Halaman.RESERVASI,
                Halaman.PEMBAYARAN, Halaman.RIWAYAT, Halaman.KENDARAAN};
        for (int i = 0; i < daftar.length; i++) {
            Halaman h = daftar[i];
            Button b = new Button(labelRingkas(h));
            b.setMaxWidth(Double.MAX_VALUE);
            b.getStyleClass().add(h == halamanAktif ? "pay-tile-active" : "pay-tile");
            b.setOnAction(e -> {
                tutupSheet();
                bukaHalaman(h);
            });
            sheetLinks.add(b, i % 2, i / 2);
        }

        sheetOverlay.setVisible(true);
        sheetOverlay.setManaged(true);
        sheetOverlay.setOpacity(0);
        sheetPanel.setTranslateY(40);
        FadeTransition ft = new FadeTransition(Duration.millis(180), sheetOverlay);
        ft.setToValue(1);
        TranslateTransition tt = new TranslateTransition(Duration.millis(210), sheetPanel);
        tt.setFromY(40);
        tt.setToY(0);
        tt.setInterpolator(Interpolator.SPLINE(0.22, 1, 0.36, 1));
        new ParallelTransition(ft, tt).play();
    }

    private void tutupSheet() {
        sheetOverlay.setVisible(false);
        sheetOverlay.setManaged(false);
    }

    private String labelRingkas(Halaman h) {
        return switch (h) {
            case BERANDA -> "Beranda";
            case STASIUN -> "Stasiun & Charger";
            case PETA -> "Peta SPKLU";
            case RESERVASI -> "Reservasi";
            case PEMBAYARAN -> "Pembayaran";
            case RIWAYAT -> "Riwayat";
            case KENDARAAN -> "Kendaraan";
            case ADMIN -> "Panel Admin";
        };
    }

    private void pilihPeran(boolean jadiAdmin) {
        this.modeAdmin = jadiAdmin;
        comboPeran.getSelectionModel().select(jadiAdmin ? 1 : 0);
        comboPeranMobile.getSelectionModel().select(jadiAdmin ? 1 : 0);
        comboPelanggan.setDisable(modeAdmin);
        comboPelangganMobile.setDisable(modeAdmin);
        labelMobileAkun.setText(modeAdmin ? "Admin: " + adminAktif.getNama() : pelangganAktif.getNama());
        perbaruiMenuSidebar();
        BorderPane areaTengah = (BorderPane) root.getCenter();
        if (areaTengah != null) {
            areaTengah.setBottom((modeAndroidAktif && !modeAdmin) ? bottomNav : null);
        }
        bukaHalaman(modeAdmin ? Halaman.ADMIN : Halaman.BERANDA);
    }

    private void pilihAkun(Pelanggan dipilih) {
        if (dipilih != null && !dipilih.getId().equals(pelangganAktif.getId())) {
            pelangganAktif = dipilih;
            comboPelanggan.setValue(dipilih);
            comboPelangganMobile.setValue(dipilih);
            labelMobileAkun.setText(dipilih.getNama());
            bukaHalaman(halamanAktif);
            tampilkanNotifikasi("Akun: " + dipilih.getNama(), true);
        }
    }

    private Button buatTombolNav(Halaman halaman, String teks, Node ikon) {
        Button btn = new Button(teks, ikon);
        btn.setGraphicTextGap(10);
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.getStyleClass().add("nav-button");
        btn.setOnAction(e -> bukaHalaman(halaman));
        AnimasiHalus.pasangEfekTekan(btn);
        tombolNav.put(halaman, btn);
        return btn;
    }

    private void perbaruiMenuSidebar() {
        menuPelangganBox.setVisible(!modeAdmin);
        menuPelangganBox.setManaged(!modeAdmin);
        menuAdminBox.setVisible(modeAdmin);
        menuAdminBox.setManaged(modeAdmin);
    }

    private BorderPane bangunAreaUtama() {
        BorderPane area = new BorderPane();

        topbarDesktop.getStyleClass().add("topbar");
        topbarDesktop.setAlignment(Pos.CENTER_LEFT);

        VBox judulBox = new VBox(2);
        HBox.setHgrow(judulBox, Priority.ALWAYS);
        labelJudulHalaman.getStyleClass().add("page-title");
        labelSubjudulHalaman.getStyleClass().add("page-subtitle");
        judulBox.getChildren().addAll(labelJudulHalaman, labelSubjudulHalaman);

        labelNotifikasi.setVisible(false);
        labelNotifikasi.setManaged(false);

        btnTema.getStyleClass().add("btn-secondary");
        btnTema.setOnAction(e -> toggleTema());

        topbarDesktop.getChildren().addAll(judulBox, labelNotifikasi, btnTema);

        area.setCenter(wadahHalaman);
        return area;
    }

    private void toggleTema() {
        modeGelap = !modeGelap;
        if (modeGelap) {
            if (!shellStack.getStyleClass().contains("theme-dark")) {
                shellStack.getStyleClass().add("theme-dark");
            }
            btnTema.setText("Mode Terang");
            btnTemaMobile.setText("Terang");
        } else {
            shellStack.getStyleClass().remove("theme-dark");
            btnTema.setText("Mode Gelap");
            btnTemaMobile.setText("Gelap");
        }
    }

    private void perbaruiModeResponsif(double lebar) {
        boolean android = lebar <= 780;
        if (android == modeAndroidAktif && root.getTop() != null) {
            return;
        }
        modeAndroidAktif = android;
        BorderPane areaTengah = (BorderPane) root.getCenter();
        if (android) {
            if (!shellStack.getStyleClass().contains("android-mode")) {
                shellStack.getStyleClass().add("android-mode");
            }
            root.setLeft(null);
            areaTengah.setTop(mobileAppBar);
            areaTengah.setBottom(modeAdmin ? null : bottomNav);
        } else {
            shellStack.getStyleClass().remove("android-mode");
            root.setLeft(sidebar);
            areaTengah.setTop(topbarDesktop);
            areaTengah.setBottom(null);
        }
        if (halamanBeranda != null) {
            bukaHalaman(halamanAktif);
        }
    }

    private void perbaruiBadgeTagihan() {
        long belum = modeAdmin ? 0 : service.daftarRiwayatTransaksi(
                pelangganAktif.getId(), Pembayaran.Status.BELUM_DIBAYAR, "").size();
        badgeBayarMobile.setText(String.valueOf(belum));
        badgeBayarMobile.setVisible(belum > 0);
        badgeBayarMobile.setManaged(belum > 0);
    }

    @Override
    public VoltExpressService getService() {
        return service;
    }

    @Override
    public Pelanggan getPelangganAktif() {
        return pelangganAktif;
    }

    @Override
    public Admin getAdminAktif() {
        return adminAktif;
    }

    @Override
    public boolean isModeAdmin() {
        return modeAdmin;
    }

    @Override
    public boolean isModeAndroid() {
        return modeAndroidAktif;
    }

    @Override
    public void bukaHalaman(Halaman halaman) {
        this.halamanAktif = halaman;
        for (Map.Entry<Halaman, Button> entry : tombolNav.entrySet()) {
            entry.getValue().getStyleClass().remove("nav-button-active");
            if (entry.getKey() == halaman) {
                entry.getValue().getStyleClass().add("nav-button-active");
            }
        }
        for (Map.Entry<Halaman, Button> entry : tombolBottom.entrySet()) {
            entry.getValue().getStyleClass().remove("bnav-btn-active");
            if (entry.getKey() == halaman) {
                entry.getValue().getStyleClass().add("bnav-btn-active");
            }
        }
        perbaruiBadgeTagihan();

        Node kontenHalaman;
        switch (halaman) {
            case BERANDA -> {
                labelJudulHalaman.setText("Beranda");
                labelSubjudulHalaman.setText("Pilih layanan SPKLU");
                halamanBeranda.muatUlang();
                kontenHalaman = halamanBeranda;
            }
            case STASIUN -> {
                labelJudulHalaman.setText("Pesan Charger");
                labelSubjudulHalaman.setText("1. Pilih SPKLU → 2. Pilih Charger → 3. Pesan");
                halamanStasiun.muatUlang();
                kontenHalaman = halamanStasiun;
            }
            case PETA -> {
                labelJudulHalaman.setText("Peta SPKLU");
                labelSubjudulHalaman.setText("Lokasi stasiun & jarak terdekat");
                halamanPeta.muatUlang();
                kontenHalaman = halamanPeta;
            }
            case RESERVASI -> {
                labelJudulHalaman.setText("Jadwal Saya");
                labelSubjudulHalaman.setText("Status reservasi & input energi aktual");
                halamanReservasi.muatUlang();
                kontenHalaman = halamanReservasi;
            }
            case PEMBAYARAN -> {
                labelJudulHalaman.setText("Pembayaran");
                labelSubjudulHalaman.setText("Simulasi Pembayaran & bukti lunas");
                halamanPembayaran.muatUlang();
                kontenHalaman = halamanPembayaran;
            }
            case KENDARAAN -> {
                labelJudulHalaman.setText("Mobil Saya");
                labelSubjudulHalaman.setText("Daftar kendaraan listrik");
                halamanKendaraan.muatUlang();
                kontenHalaman = halamanKendaraan;
            }
            case RIWAYAT -> {
                labelJudulHalaman.setText("Riwayat Transaksi");
                labelSubjudulHalaman.setText("Catatan pemakaian energi dan tagihan");
                halamanRiwayat.muatUlang();
                kontenHalaman = halamanRiwayat;
            }
            case ADMIN -> {
                labelJudulHalaman.setText("Panel Admin");
                labelSubjudulHalaman.setText("Kelola stasiun, charger, tarif, dan status");
                halamanAdmin.muatUlang();
                kontenHalaman = halamanAdmin;
            }
            default -> throw new IllegalStateException("Halaman tidak dikenal: " + halaman);
        }
        labelMobileJudul.setText(labelJudulHalaman.getText());
        wadahHalaman.getChildren().setAll(kontenHalaman);
        AnimasiHalus.transisiHalaman(kontenHalaman);
    }

    @Override
    public void bukaStasiunDenganPilihan(String stasiunId) {
        halamanStasiun.pilihStasiun(stasiunId);
        bukaHalaman(Halaman.STASIUN);
    }

    @Override
    public void bukaTautanEksternal(String url) {
        try {
            getHostServices().showDocument(url);
        } catch (RuntimeException ex) {
            tampilkanNotifikasi("Salin URL: " + url, false);
        }
    }

    @Override
    public void tampilkanNotifikasi(String pesan, boolean sukses) {
        perbaruiBadgeTagihan();
        labelNotifikasi.setText(pesan);
        if (sukses) {
            labelNotifikasi.setStyle(
                    "-fx-background-color: #ECFDF5; -fx-text-fill: #047857; -fx-border-color: #A7F3D0; "
                            + "-fx-border-radius: 999; -fx-background-radius: 999; -fx-padding: 6 14 6 14; -fx-font-weight: 700;");
        } else {
            labelNotifikasi.setStyle(
                    "-fx-background-color: #FFE4E6; -fx-text-fill: #BE123C; -fx-border-color: #FECDD3; "
                            + "-fx-border-radius: 999; -fx-background-radius: 999; -fx-padding: 6 14 6 14; -fx-font-weight: 700;");
        }
        labelNotifikasi.setVisible(true);
        labelNotifikasi.setManaged(true);
        AnimasiHalus.notifikasiMasuk(labelNotifikasi);
    }
}
