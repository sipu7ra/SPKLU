package voltexpress.app.ui;

/**
 * Titik masuk alternatif untuk menjalankan antarmuka desktop JavaFX VoltExpress
 * dari IDE atau classpath non-modular.
 */
public final class Launcher {
    private Launcher() {
    }

    public static void main(String[] args) {
        VoltExpressApp.main(args);
    }
}
