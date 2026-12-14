package voltexpress.model;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Merepresentasikan reservasi slot pengisian daya pada charger tertentu.
 */
public final class Reservasi implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final long DURASI_MINIMAL_MENIT = 15;
    public static final long DURASI_MAKSIMAL_JAM = 12;

    private final String id;
    private final String pelangganId;
    private final String chargerId;
    private final String kendaraanId;
    private final String kendaraanLabel;
    private final LocalDateTime mulai;
    private final LocalDateTime selesai;
    private final BigDecimal tarifPerKwh;
    private final BigDecimal targetKwh;
    private final Status status;

    public enum Status {
        AKTIF("Aktif"),
        DIBATALKAN("Dibatalkan"),
        SELESAI("Selesai");

        private final String label;

        Status(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    public Reservasi(
            String id,
            String pelangganId,
            String chargerId,
            String kendaraanId,
            LocalDateTime mulai,
            LocalDateTime selesai,
            BigDecimal tarifPerKwh,
            Status status) {
        this(id, pelangganId, chargerId, kendaraanId, kendaraanId, mulai, selesai, tarifPerKwh, null, status);
    }

    public Reservasi(
            String id,
            String pelangganId,
            String chargerId,
            String kendaraanId,
            String kendaraanLabel,
            LocalDateTime mulai,
            LocalDateTime selesai,
            BigDecimal tarifPerKwh,
            BigDecimal targetKwh,
            Status status) {
        this.id = Validasi.wajibTeks(id, "ID reservasi");
        this.pelangganId = Validasi.wajibTeks(pelangganId, "ID pelanggan");
        this.chargerId = Validasi.wajibTeks(chargerId, "ID charger");
        this.kendaraanId = Validasi.wajibTeks(kendaraanId, "ID kendaraan");
        this.kendaraanLabel = Validasi.wajibTeks(kendaraanLabel, "Label kendaraan");
        this.mulai = Validasi.wajibAda(mulai, "Waktu mulai");
        this.selesai = Validasi.wajibAda(selesai, "Waktu selesai");
        validasiRentangWaktu(this.mulai, this.selesai);
        this.tarifPerKwh = Validasi.validasiTarif(tarifPerKwh);
        this.targetKwh = targetKwh == null ? null : Validasi.validasiEnergi(targetKwh, "Target energi (kWh)");
        this.status = Validasi.wajibAda(status, "Status reservasi");
    }

    public static void validasiRentangWaktu(LocalDateTime mulai, LocalDateTime selesai) {
        Validasi.wajibAda(mulai, "Waktu mulai");
        Validasi.wajibAda(selesai, "Waktu selesai");
        if (!mulai.isBefore(selesai)) {
            throw new IllegalArgumentException("Waktu selesai harus setelah waktu mulai.");
        }
        long menit = Duration.between(mulai, selesai).toMinutes();
        if (menit < DURASI_MINIMAL_MENIT) {
            throw new IllegalArgumentException(
                    "Durasi reservasi minimal " + DURASI_MINIMAL_MENIT + " menit.");
        }
        if (menit > DURASI_MAKSIMAL_JAM * 60) {
            throw new IllegalArgumentException(
                    "Durasi reservasi maksimal " + DURASI_MAKSIMAL_JAM + " jam.");
        }
    }

    public String getId() { return id; }
    public String getIdReservasi() { return id; }
    public String getPelangganId() { return pelangganId; }
    public String getChargerId() { return chargerId; }
    public String getKendaraanId() { return kendaraanId; }
    public String getKendaraanLabel() { return kendaraanLabel; }
    public LocalDateTime getMulai() { return mulai; }
    public LocalDateTime getSelesai() { return selesai; }
    public BigDecimal getTarifPerKwh() { return tarifPerKwh; }
    public BigDecimal getTargetKwh() { return targetKwh; }
    public Status getStatus() { return status; }

    public BigDecimal getEstimasiBiaya() {
        if (targetKwh == null) {
            return null;
        }
        return Transaksi.hitungBiaya(targetKwh, tarifPerKwh);
    }

    /**
     * Memeriksa benturan waktu pada reservasi aktif.
     * Slot berurutan (selesai == awal atau mulai == akhir) tidak dianggap bentrok.
     */
    public boolean bentrok(LocalDateTime awal, LocalDateTime akhir) {
        return status == Status.AKTIF && mulai.isBefore(akhir) && selesai.isAfter(awal);
    }

    public Reservasi ubahStatus(Status berikutnya) {
        if (status != Status.AKTIF || (berikutnya != Status.DIBATALKAN && berikutnya != Status.SELESAI)) {
            throw new IllegalStateException("Perubahan status reservasi tidak diizinkan dari " + status.getLabel() + ".");
        }
        return new Reservasi(id, pelangganId, chargerId, kendaraanId, kendaraanLabel, mulai, selesai, tarifPerKwh, targetKwh, berikutnya);
    }

    public Reservasi batalkan() {
        return ubahStatus(Status.DIBATALKAN);
    }

    public Reservasi selesaikan() {
        return ubahStatus(Status.SELESAI);
    }
}
