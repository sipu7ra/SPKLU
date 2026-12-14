package voltexpress.service;

import voltexpress.model.Charger;
import voltexpress.model.Kendaraan;
import voltexpress.model.Pembayaran;
import voltexpress.model.Reservasi;
import voltexpress.model.StasiunSPKLU;
import voltexpress.model.Transaksi;

/**
 * Gabungan data reservasi dan entitas terkait untuk ditampilkan pada UI dan CLI.
 */
public record RingkasanReservasi(
        Reservasi reservasi,
        StasiunSPKLU stasiun,
        Charger charger,
        Kendaraan kendaraan,
        Transaksi transaksi,
        Pembayaran pembayaran) {
}
