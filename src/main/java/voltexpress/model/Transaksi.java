package voltexpress.model;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

/**
 * Merepresentasikan transaksi pengisian daya hasil penyelesaian reservasi.
 * Menyimpan snapshot tarif, nama stasiun, jenis charger, serta pemakaian energi aktual.
 */
public final class Transaksi implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String reservasiId;
    private final String pelangganId;
    private final String namaStasiun;
    private final String jenisCharger;
    private final String kendaraanLabel;
    private final BigDecimal targetEstimasiKwh;
    private final BigDecimal energiKwh;
    private final BigDecimal tarifPerKwh;
    private final LocalDateTime dibuat;

    public Transaksi(
            String id,
            String reservasiId,
            String namaStasiun,
            String jenisCharger,
            BigDecimal energiKwh,
            BigDecimal tarifPerKwh,
            LocalDateTime dibuat) {
        this(id, reservasiId, "-", namaStasiun, jenisCharger, "-", null, energiKwh, tarifPerKwh, dibuat);
    }

    public Transaksi(
            String id,
            String reservasiId,
            String pelangganId,
            String namaStasiun,
            String jenisCharger,
            String kendaraanLabel,
            BigDecimal targetEstimasiKwh,
            BigDecimal energiKwh,
            BigDecimal tarifPerKwh,
            LocalDateTime dibuat) {
        this.id = Validasi.wajibTeks(id, "ID transaksi");
        this.reservasiId = Validasi.wajibTeks(reservasiId, "ID reservasi");
        this.pelangganId = Validasi.wajibTeks(pelangganId, "ID pelanggan");
        this.namaStasiun = Validasi.wajibTeks(namaStasiun, "Nama stasiun");
        this.jenisCharger = Validasi.wajibTeks(jenisCharger, "Jenis charger");
        this.kendaraanLabel = Validasi.wajibTeks(kendaraanLabel, "Label kendaraan");
        this.targetEstimasiKwh = targetEstimasiKwh == null ? null : Validasi.validasiEnergi(targetEstimasiKwh, "Target estimasi (kWh)");
        this.energiKwh = Validasi.validasiEnergi(energiKwh, "Energi aktual (kWh)");
        this.tarifPerKwh = Validasi.validasiTarif(tarifPerKwh);
        this.dibuat = Validasi.wajibAda(dibuat, "Waktu transaksi");
    }

    public String getId() { return id; }
    public String getIdTransaksi() { return id; }
    public String getReservasiId() { return reservasiId; }
    public String getPelangganId() { return pelangganId; }
    public String getNamaStasiun() { return namaStasiun; }
    public String getJenisCharger() { return jenisCharger; }
    public String getKendaraanLabel() { return kendaraanLabel; }
    public BigDecimal getTargetEstimasiKwh() { return targetEstimasiKwh; }
    public BigDecimal getEnergiKwh() { return energiKwh; }
    public BigDecimal getTarifPerKwh() { return tarifPerKwh; }
    public LocalDateTime getDibuat() { return dibuat; }

    public BigDecimal getEstimasiBiaya() {
        if (targetEstimasiKwh == null) {
            return null;
        }
        return hitungBiaya(targetEstimasiKwh, tarifPerKwh);
    }

    public BigDecimal getTotal() { return hitungBiaya(energiKwh, tarifPerKwh); }
    public BigDecimal getTotalBiaya() { return getTotal(); }

    /**
     * Kebijakan pembulatan konsisten: rupiah bulat terdekat (RoundingMode.HALF_UP, skala 0).
     */
    public static BigDecimal hitungBiaya(BigDecimal energi, BigDecimal tarif) {
        BigDecimal energiValid = Validasi.validasiEnergi(energi, "Energi (kWh)");
        BigDecimal tarifValid = Validasi.validasiTarif(tarif);
        return energiValid.multiply(tarifValid).setScale(0, RoundingMode.HALF_UP);
    }
}
