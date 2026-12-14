package voltexpress.service;

import voltexpress.model.Admin;
import voltexpress.model.Charger;
import voltexpress.model.Kendaraan;
import voltexpress.model.Pelanggan;
import voltexpress.model.Pembayaran;
import voltexpress.model.Reservasi;
import voltexpress.model.StasiunSPKLU;
import voltexpress.model.Transaksi;

import java.io.Serial;
import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Snapshot serializable seluruh data aplikasi VoltExpress.
 */
final class VoltExpressState implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    final Map<String, Pelanggan> pelangganMap = new LinkedHashMap<>();
    final Map<String, Admin> adminMap = new LinkedHashMap<>();
    final Map<String, StasiunSPKLU> stasiunMap = new LinkedHashMap<>();
    final Map<String, Charger> chargerMap = new LinkedHashMap<>();
    final Map<String, Kendaraan> kendaraanMap = new LinkedHashMap<>();
    final Map<String, Reservasi> reservasiMap = new LinkedHashMap<>();
    final Map<String, Transaksi> transaksiMap = new LinkedHashMap<>();
    final Map<String, Pembayaran> pembayaranMap = new LinkedHashMap<>();

    int seqPelanggan = 1;
    int seqStasiun = 1;
    int seqCharger = 1;
    int seqKendaraan = 1;
    int seqReservasi = 1;
    int seqTransaksi = 1;
    int seqPembayaran = 1;
}
