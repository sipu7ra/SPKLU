package voltexpress.app.ui.components;

import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

/**
 * Panel pesan validasi, sukses, atau informasi yang membantu pengguna memahami langkah perbaikan.
 */
public final class PanelPesan extends VBox {
    private final Label judul = new Label();
    private final Label isi = new Label();

    public PanelPesan() {
        setSpacing(3);
        setVisible(false);
        setManaged(false);
        isi.setWrapText(true);
        getChildren().addAll(judul, isi);
    }

    public void sembunyikan() {
        setVisible(false);
        setManaged(false);
    }

    public void tampilkanSukses(String header, String detail) {
        tampilkan(header, detail, "#ECFDF5", "#6EE7B7", "#065F46");
    }

    public void tampilkanError(String header, String detail) {
        tampilkan(header, detail, "#FFE4E6", "#FDA4AF", "#9F1239");
    }

    public void tampilkanInfo(String header, String detail) {
        tampilkan(header, detail, "#E0F2FE", "#7DD3FC", "#075985");
    }

    private void tampilkan(String header, String detail, String bg, String border, String text) {
        setStyle(String.format(
                "-fx-background-color: %s; -fx-border-color: %s; -fx-border-radius: 10; "
                        + "-fx-background-radius: 10; -fx-padding: 11 14 11 14;",
                bg, border));
        judul.setText(header);
        judul.setStyle("-fx-font-weight: 800; -fx-font-size: 13px; -fx-text-fill: " + text + ";");
        isi.setText(detail);
        isi.setStyle("-fx-font-size: 12.5px; -fx-text-fill: " + text + ";");
        setVisible(true);
        setManaged(true);
    }
}
