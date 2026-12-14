package voltexpress.app.ui.components;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import voltexpress.model.Charger;
import voltexpress.model.Pembayaran;
import voltexpress.model.Reservasi;

/**
 * Badge status berwarna dengan titik indikator dan label teks bahasa Indonesia yang jelas.
 */
public final class StatusBadge extends HBox {

    public enum Nada {
        HIJAU("#ECFDF5", "#A7F3D0", "#047857", "#10B981"),
        BIRU("#E0F2FE", "#BAE6FD", "#0369A1", "#0284C7"),
        KUNING("#FEF3C7", "#FDE68A", "#B45309", "#D97706"),
        MERAH("#FFE4E6", "#FECDD3", "#BE123C", "#E11D48"),
        ABU("#F1F5F9", "#CBD5E1", "#475569", "#64748B");

        final String bg;
        final String border;
        final String text;
        final String dot;

        Nada(String bg, String border, String text, String dot) {
            this.bg = bg;
            this.border = border;
            this.text = text;
            this.dot = dot;
        }
    }

    public StatusBadge(String teks, Nada nada) {
        setAlignment(Pos.CENTER_LEFT);
        setSpacing(6);
        setStyle(String.format(
                "-fx-background-color: %s; -fx-border-color: %s; -fx-border-radius: 999; "
                        + "-fx-background-radius: 999; -fx-padding: 3 10 3 9;",
                nada.bg, nada.border));

        Circle titik = new Circle(3.5, Color.web(nada.dot));
        Label lbl = new Label(teks);
        lbl.setStyle(String.format("-fx-text-fill: %s; -fx-font-size: 11.5px; -fx-font-weight: 700;", nada.text));
        getChildren().addAll(titik, lbl);
    }

    public static StatusBadge untukCharger(Charger.Status status) {
        return status == Charger.Status.OPERASIONAL
                ? new StatusBadge("OPERASIONAL", Nada.HIJAU)
                : new StatusBadge("NONAKTIF", Nada.MERAH);
    }

    public static StatusBadge untukReservasi(Reservasi.Status status) {
        return switch (status) {
            case AKTIF -> new StatusBadge("AKTIF", Nada.BIRU);
            case SELESAI -> new StatusBadge("SELESAI", Nada.HIJAU);
            case DIBATALKAN -> new StatusBadge("DIBATALKAN", Nada.MERAH);
        };
    }

    public static StatusBadge untukPembayaran(Pembayaran.Status status) {
        return status == Pembayaran.Status.LUNAS
                ? new StatusBadge("LUNAS", Nada.HIJAU)
                : new StatusBadge("BELUM DIBAYAR", Nada.KUNING);
    }
}
