package voltexpress.app.ui.components;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Kartu ringkasan metrik KPI dengan aksen gradasi atas untuk beranda, pembayaran, dan panel admin.
 */
public final class StatCard extends VBox {
    public StatCard(String judul, String nilai, String catatan, Node ikon, String warnaAksen) {
        this(judul, nilai, catatan, ikon, warnaAksen, "kpi-accent-emerald");
    }

    public StatCard(String judul, String nilai, String catatan, Node ikon, String warnaAksen, String kelasAksen) {
        getStyleClass().addAll("card", "kpi-card");
        setSpacing(7);
        setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(this, Priority.ALWAYS);

        Region strip = new Region();
        strip.setPrefHeight(3.5);
        strip.setMaxWidth(Double.MAX_VALUE);
        strip.getStyleClass().add(kelasAksen);

        HBox atas = new HBox(10);
        atas.setAlignment(Pos.CENTER_LEFT);
        Label lblJudul = new Label(judul);
        lblJudul.getStyleClass().add("kpi-label");
        HBox.setHgrow(lblJudul, Priority.ALWAYS);
        lblJudul.setMaxWidth(Double.MAX_VALUE);

        HBox wadahIkon = new HBox(ikon);
        wadahIkon.setAlignment(Pos.CENTER);
        wadahIkon.setMinSize(30, 30);
        wadahIkon.setMaxSize(30, 30);
        wadahIkon.setStyle("-fx-background-color: " + warnaAksen + "; -fx-background-radius: 8;");

        atas.getChildren().addAll(lblJudul, wadahIkon);

        Label lblNilai = new Label(nilai);
        lblNilai.getStyleClass().add("kpi-value");

        getChildren().addAll(strip, atas, lblNilai);
        if (catatan != null && !catatan.isBlank()) {
            Label lblCatatan = new Label(catatan);
            lblCatatan.getStyleClass().add("muted-text");
            lblCatatan.setWrapText(true);
            getChildren().add(lblCatatan);
        }
    }
}
