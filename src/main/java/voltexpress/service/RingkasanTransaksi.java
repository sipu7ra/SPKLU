package voltexpress.service;

import voltexpress.model.Pembayaran;
import voltexpress.model.Reservasi;
import voltexpress.model.Transaksi;

/**
 * Gabungan data transaksi, status pembayaran, dan reservasi sumbernya.
 */
public record RingkasanTransaksi(
        Transaksi transaksi,
        Pembayaran pembayaran,
        Reservasi reservasi) {
}
