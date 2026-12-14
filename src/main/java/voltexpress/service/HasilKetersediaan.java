package voltexpress.service;

import voltexpress.model.Charger;
import voltexpress.model.Reservasi;

import java.util.List;

/**
 * Hasil pengecekan ketersediaan charger dan rentang waktu reservasi.
 */
public record HasilKetersediaan(
        boolean tersedia,
        String pesan,
        Charger charger,
        List<Reservasi> jadwalBentrok,
        List<Reservasi> jadwalAktifCharger) {
}
