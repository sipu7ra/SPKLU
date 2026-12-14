package voltexpress.app.ui.pages.kendaraan;

import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import voltexpress.app.ui.components.AnimasiHalus;
import voltexpress.app.ui.components.IkonSvg;
import voltexpress.app.ui.components.NavigasiContext;
import voltexpress.app.ui.components.PanelPesan;
import voltexpress.model.Kendaraan;

import java.util.List;
import java.util.Optional;

/**
 * Halaman Data Kendaraan Saya: Tambah, Lihat, Ubah, dan Hapus kendaraan pelanggan
 * dengan tetap menjaga referensi pada reservasi dan riwayat transaksi.
 */
public final class HalamanKendaraan extends ScrollPane {
    private final NavigasiContext nav;
    private final VBox wadahRoot = new VBox();
    private final VBox kolomKiri = new VBox(14);
    private final VBox kolomKanan = new VBox(12);
    private final VBox daftarBox = new VBox(12);
    private final PanelPesan pesan = new PanelPesan();

    private final Label judulForm = new Label("Tambah Kendaraan");
    private final TextField fieldMerek = new TextField();
    private final TextField fieldPlat = new TextField();
    private final Button btnSimpan = new Button("Tambah");
    private final Button btnBatalEdit = new Button("Batal");

    private String kendaraanEditId;

    public HalamanKendaraan(NavigasiContext nav) {
        this.nav = nav;
        setFitToWidth(true);
        wadahRoot.getStyleClass().add("page-content");
        setContent(wadahRoot);
        bangunLayout();
        muatUlang();
    }

    private void bangunLayout() {
        HBox.setHgrow(kolomKiri, Priority.ALWAYS);
        VBox kartuDaftar = new VBox(12);
        kartuDaftar.getStyleClass().add("card");
        Label judul = new Label("Kendaraan Terdaftar");
        judul.getStyleClass().add("card-title");
        kartuDaftar.getChildren().addAll(judul, pesan, daftarBox);
        kolomKiri.getChildren().add(kartuDaftar);

        kolomKanan.getStyleClass().add("card");
        kolomKanan.setPrefWidth(340);
        kolomKanan.setMinWidth(300);

        judulForm.getStyleClass().add("card-title");
        fieldMerek.setPromptText("Hyundai Ioniq 5");
        fieldPlat.setPromptText("B 1512 EV");

        btnSimpan.getStyleClass().add("btn-primary");
        btnSimpan.setMaxWidth(Double.MAX_VALUE);
        btnSimpan.setOnAction(e -> aksiSimpan());

        btnBatalEdit.getStyleClass().add("btn-secondary");
        btnBatalEdit.setMaxWidth(Double.MAX_VALUE);
        btnBatalEdit.setVisible(false);
        btnBatalEdit.setManaged(false);
        btnBatalEdit.setOnAction(e -> resetForm());

        kolomKanan.getChildren().addAll(
                judulForm,
                new Label("Merek / Model"),
                fieldMerek,
                new Label("Nomor Polisi"),
                fieldPlat,
                btnSimpan,
                btnBatalEdit);

        susunResponsif();
    }

    private void susunResponsif() {
        wadahRoot.getChildren().clear();
        if (nav.isModeAndroid()) {
            kolomKanan.setPrefWidth(Region.USE_COMPUTED_SIZE);
            kolomKanan.setMinWidth(0);
            kolomKanan.setMaxWidth(Double.MAX_VALUE);
            wadahRoot.getChildren().add(new VBox(14, kolomKiri, kolomKanan));
        } else {
            kolomKanan.setPrefWidth(340);
            kolomKanan.setMinWidth(300);
            wadahRoot.getChildren().add(new HBox(16, kolomKiri, kolomKanan));
        }
    }

    public void muatUlang() {
        susunResponsif();
        pesan.sembunyikan();
        resetForm();
        renderDaftar();
    }

    private void renderDaftar() {
        daftarBox.getChildren().clear();
        List<Kendaraan> daftar = nav.getService().daftarKendaraanPelanggan(nav.getPelangganAktif().getId());
        if (daftar.isEmpty()) {
            Label kosong = new Label("Belum ada kendaraan aktif. Tambahkan kendaraan di formulir sebelah kanan.");
            kosong.getStyleClass().add("muted-text");
            kosong.setWrapText(true);
            daftarBox.getChildren().add(kosong);
            return;
        }
        for (Kendaraan k : daftar) {
            HBox card = new HBox(12);
            card.setAlignment(Pos.CENTER_LEFT);
            card.setStyle(
                    "-fx-background-color: #F8FAFC; -fx-border-color: #E2E8F0; "
                            + "-fx-border-radius: 12; -fx-background-radius: 12; -fx-padding: 14;");

            HBox ikonBox = new HBox(IkonSvg.mobil(Color.web("#059669"), 0.9));
            ikonBox.setAlignment(Pos.CENTER);
            ikonBox.setMinSize(38, 38);
            ikonBox.setStyle("-fx-background-color: #ECFDF5; -fx-background-radius: 10;");

            VBox info = new VBox(4);
            HBox.setHgrow(info, Priority.ALWAYS);
            Label merek = new Label(k.getMerek());
            merek.setStyle("-fx-font-weight: 800; -fx-font-size: 14.5px;");
            HBox meta = new HBox(8);
            meta.setAlignment(Pos.CENTER_LEFT);
            Label plat = new Label(k.getPlat());
            plat.getStyleClass().add("plate-tag");
            Label idLbl = new Label("ID: " + k.getId());
            idLbl.getStyleClass().add("muted-text");
            meta.getChildren().addAll(plat, idLbl);
            info.getChildren().addAll(merek, meta);

            Button btnUbah = new Button("Ubah");
            btnUbah.getStyleClass().add("btn-secondary");
            btnUbah.setOnAction(e -> mulaiEdit(k));

            Button btnHapus = new Button("Hapus");
            btnHapus.getStyleClass().add("btn-danger");
            btnHapus.setOnAction(e -> konfirmasiHapus(k));

            card.getChildren().addAll(ikonBox, info, btnUbah, btnHapus);
            AnimasiHalus.pasangEfekTekan(card);
            daftarBox.getChildren().add(card);
        }
    }

    private void mulaiEdit(Kendaraan k) {
        kendaraanEditId = k.getId();
        judulForm.setText("Ubah Kendaraan (" + k.getId() + ")");
        fieldMerek.setText(k.getMerek());
        fieldPlat.setText(k.getPlat());
        btnSimpan.setText("Simpan Perubahan");
        btnBatalEdit.setVisible(true);
        btnBatalEdit.setManaged(true);
        pesan.sembunyikan();
    }

    private void resetForm() {
        kendaraanEditId = null;
        judulForm.setText("Tambah Kendaraan Baru");
        fieldMerek.clear();
        fieldPlat.clear();
        btnSimpan.setText("Tambah Kendaraan");
        btnBatalEdit.setVisible(false);
        btnBatalEdit.setManaged(false);
    }

    private void aksiSimpan() {
        try {
            String pid = nav.getPelangganAktif().getId();
            if (kendaraanEditId == null) {
                Kendaraan k = nav.getService().tambahKendaraan(pid, fieldMerek.getText(), fieldPlat.getText());
                pesan.tampilkanSukses("Kendaraan Ditambahkan",
                        k.getLabelRingkas() + " siap digunakan untuk reservasi.");
                nav.tampilkanNotifikasi("Kendaraan " + k.getPlat() + " ditambahkan.", true);
            } else {
                Kendaraan k = nav.getService().ubahKendaraan(pid, kendaraanEditId, fieldMerek.getText(), fieldPlat.getText());
                pesan.tampilkanSukses("Data Kendaraan Diperbarui",
                        "Data kendaraan " + k.getId() + " diperbarui menjadi " + k.getLabelRingkas() + ".");
                nav.tampilkanNotifikasi("Kendaraan " + k.getId() + " diperbarui.", true);
            }
            resetForm();
            renderDaftar();
        } catch (RuntimeException e) {
            pesan.tampilkanError("Validasi Data Kendaraan", e.getMessage());
        }
    }

    private void konfirmasiHapus(Kendaraan k) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Konfirmasi Hapus Kendaraan");
        alert.setHeaderText("Hapus " + k.getLabelRingkas() + " dari daftar aktif?");
        alert.setContentText("Referensi kendaraan pada riwayat reservasi dan transaksi yang sudah ada akan tetap dipertahankan.");
        Optional<ButtonType> hasil = alert.showAndWait();
        if (hasil.isPresent() && hasil.get() == ButtonType.OK) {
            try {
                nav.getService().hapusKendaraan(nav.getPelangganAktif().getId(), k.getId());
                pesan.tampilkanSukses("Kendaraan Dihapus",
                        k.getLabelRingkas() + " dihapus dari daftar aktif. Referensi riwayat tetap aman.");
                nav.tampilkanNotifikasi("Kendaraan " + k.getId() + " dihapus.", true);
                resetForm();
                renderDaftar();
            } catch (RuntimeException e) {
                pesan.tampilkanError("Tidak Dapat Menghapus Kendaraan", e.getMessage());
            }
        }
    }
}
