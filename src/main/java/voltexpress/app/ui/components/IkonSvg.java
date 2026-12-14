package voltexpress.app.ui.components;

import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;

/**
 * Kumpulan ikon vektor SVG ringan untuk identitas visual EV VoltExpress.
 */
public final class IkonSvg {
    private IkonSvg() {
    }

    public static SVGPath buat(String pathData, Color warna, double skala) {
        SVGPath svg = new SVGPath();
        svg.setContent(pathData);
        svg.setFill(warna);
        svg.setScaleX(skala);
        svg.setScaleY(skala);
        return svg;
    }

    public static SVGPath petir(Color warna, double skala) {
        return buat("M13 2L4 14h6l-1 8 9-12h-6l1-8z", warna, skala);
    }

    public static SVGPath stasiun(Color warna, double skala) {
        return buat("M14 3H5a2 2 0 0 0-2 2v16h13V5a2 2 0 0 0-2-2zm-2 8H7V6h5v5zm7-4.5l-1.5-1.5-1.1 1.1 1.4 1.4V15a1 1 0 0 1-2 0V9a1 1 0 0 0-1-1h-1v2h.5v5a2.5 2.5 0 0 0 5 0V7.5z", warna, skala);
    }

    public static SVGPath mobil(Color warna, double skala) {
        return buat("M18.9 6c-.3-.9-1.1-1.5-2-1.5H7.1c-.9 0-1.7.6-2 1.5L3 12v7a1 1 0 0 0 1 1h1a1 1 0 0 0 1-1v-1h12v1a1 1 0 0 0 1 1h1a1 1 0 0 0 1-1v-7l-2.1-6zM6.8 6.5h10.4l1.1 3.5H5.7l1.1-3.5zM6.5 15a1.5 1.5 0 1 1 0-3 1.5 1.5 0 0 1 0 3zm11 0a1.5 1.5 0 1 1 0-3 1.5 1.5 0 0 1 0 3z", warna, skala);
    }

    public static SVGPath kalender(Color warna, double skala) {
        return buat("M7 2v2H5a2 2 0 0 0-2 2v13a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V6a2 2 0 0 0-2-2h-2V2h-2v2H9V2H7zm12 7H5v10h14V9z", warna, skala);
    }

    public static SVGPath struk(Color warna, double skala) {
        return buat("M5 3h14v18l-2.3-1.5L14.3 21 12 19.5 9.7 21l-2.4-1.5L5 21V3zm3 5v2h8V8H8zm0 4v2h8v-2H8zm0 4v2h5v-2H8z", warna, skala);
    }

    public static SVGPath beranda(Color warna, double skala) {
        return buat("M12 3l9 8h-3v9h-5v-6h-2v6H6v-9H3l9-8z", warna, skala);
    }

    public static SVGPath admin(Color warna, double skala) {
        return buat("M12 2L4 5v6.1c0 5 3.4 9.7 8 10.9 4.6-1.2 8-5.9 8-10.9V5l-8-3zm0 11a2.5 2.5 0 1 1 0-5 2.5 2.5 0 0 1 0 5z", warna, skala);
    }

    public static SVGPath peta(Color warna, double skala) {
        return buat("M12 2a7 7 0 0 0-7 7c0 5.2 7 13 7 13s7-7.8 7-13a7 7 0 0 0-7-7zm0 9.5A2.5 2.5 0 1 1 12 6a2.5 2.5 0 0 1 0 5.5z", warna, skala);
    }

    public static SVGPath bayar(Color warna, double skala) {
        return buat("M20 4H4a2 2 0 0 0-2 2v12a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2V6a2 2 0 0 0-2-2zm0 4H4V6h16v2zm0 10H4v-6h16v6z", warna, skala);
    }

    public static SVGPath menu(Color warna, double skala) {
        return buat("M4 6h16v2H4zm0 5h16v2H4zm0 5h16v2H4z", warna, skala);
    }
}
