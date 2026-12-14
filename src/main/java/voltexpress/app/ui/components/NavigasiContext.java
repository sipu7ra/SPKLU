package voltexpress.app.ui.components;

import voltexpress.model.Admin;
import voltexpress.model.Pelanggan;
import voltexpress.service.VoltExpressService;

/**
 * Konteks navigasi bersama agar tiap halaman berada di direktorinya sendiri
 * dan tetap terhubung ke sesi aktif, service, serta perpindahan halaman.
 */
public interface NavigasiContext {
    enum Halaman {
        BERANDA,
        STASIUN,
        PETA,
        RESERVASI,
        PEMBAYARAN,
        KENDARAAN,
        RIWAYAT,
        ADMIN
    }

    VoltExpressService getService();

    Pelanggan getPelangganAktif();

    Admin getAdminAktif();

    boolean isModeAdmin();

    boolean isModeAndroid();

    void bukaHalaman(Halaman halaman);

    void bukaStasiunDenganPilihan(String stasiunId);

    void bukaTautanEksternal(String url);

    void tampilkanNotifikasi(String pesan, boolean sukses);
}
