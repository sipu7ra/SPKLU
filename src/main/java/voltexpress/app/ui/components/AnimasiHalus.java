package voltexpress.app.ui.components;

import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.TranslateTransition;
import javafx.scene.Node;
import javafx.util.Duration;

import java.util.List;

/**
 * Utilitas animasi JavaFX agar perpindahan halaman, kartu, dan interaksi tombol terasa halus.
 */
public final class AnimasiHalus {
    private static final Interpolator EASE = Interpolator.SPLINE(0.22, 1.0, 0.36, 1.0);

    private AnimasiHalus() {
    }

    public static void transisiHalaman(Node node) {
        if (node == null) {
            return;
        }
        node.setOpacity(0);
        node.setTranslateY(10);

        FadeTransition fade = new FadeTransition(Duration.millis(220), node);
        fade.setFromValue(0);
        fade.setToValue(1);
        fade.setInterpolator(EASE);

        TranslateTransition slide = new TranslateTransition(Duration.millis(220), node);
        slide.setFromY(10);
        slide.setToY(0);
        slide.setInterpolator(EASE);

        new ParallelTransition(fade, slide).play();
    }

    public static void munculBerurutan(List<? extends Node> nodes) {
        int batas = Math.min(nodes.size(), 8);
        for (int i = 0; i < batas; i++) {
            Node n = nodes.get(i);
            n.setOpacity(0);
            n.setTranslateY(8);

            Duration delay = Duration.millis(i * 35.0);
            FadeTransition fade = new FadeTransition(Duration.millis(200), n);
            fade.setFromValue(0);
            fade.setToValue(1);
            fade.setDelay(delay);
            fade.setInterpolator(EASE);

            TranslateTransition slide = new TranslateTransition(Duration.millis(200), n);
            slide.setFromY(8);
            slide.setToY(0);
            slide.setDelay(delay);
            slide.setInterpolator(EASE);

            new ParallelTransition(fade, slide).play();
        }
    }

    public static void pasangEfekTekan(Node node) {
        if (node == null) {
            return;
        }
        node.setOnMousePressed(e -> animasiSkala(node, 0.975, 95));
        node.setOnMouseReleased(e -> animasiSkala(node, 1.0, 120));
        node.setOnMouseExited(e -> animasiSkala(node, 1.0, 120));
    }

    public static void notifikasiMasuk(Node node) {
        if (node == null) {
            return;
        }
        node.setOpacity(0);
        node.setTranslateX(14);

        FadeTransition fade = new FadeTransition(Duration.millis(180), node);
        fade.setFromValue(0);
        fade.setToValue(1);

        TranslateTransition slide = new TranslateTransition(Duration.millis(180), node);
        slide.setFromX(14);
        slide.setToX(0);
        slide.setInterpolator(EASE);

        new ParallelTransition(fade, slide).play();
    }

    private static void animasiSkala(Node node, double target, double ms) {
        ScaleTransition st = new ScaleTransition(Duration.millis(ms), node);
        st.setToX(target);
        st.setToY(target);
        st.setInterpolator(EASE);
        st.play();
    }
}
