package voltexpress.model;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * Merepresentasikan unit charger pada sebuah stasiun SPKLU.
 */
public final class Charger implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String stasiunId;
    private final String jenis;
    private final BigDecimal tarifPerKwh;
    private final Status status;

    public enum Status {
        OPERASIONAL("Operasional"),
        NONAKTIF("Nonaktif / Perawatan");

        private final String label;

        Status(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    public Charger(String id, String stasiunId, String jenis, BigDecimal tarifPerKwh, Status status) {
        this.id = Validasi.wajibTeks(id, "ID charger");
        this.stasiunId = Validasi.wajibTeks(stasiunId, "ID stasiun");
        this.jenis = Validasi.wajibTeks(jenis, "Jenis charger");
        this.tarifPerKwh = Validasi.validasiTarif(tarifPerKwh);
        this.status = Validasi.wajibAda(status, "Status charger");
    }

    public String getId() { return id; }
    public String getIdCharger() { return id; }
    public String getStasiunId() { return stasiunId; }
    public String getJenis() { return jenis; }
    public BigDecimal getTarifPerKwh() { return tarifPerKwh; }
    public Status getStatus() { return status; }
    public boolean isTersedia() { return status == Status.OPERASIONAL; }

    public BigDecimal estimasiBiaya(BigDecimal energiKwh) {
        BigDecimal energiValid = Validasi.validasiEnergi(energiKwh, "Target energi (kWh)");
        return Transaksi.hitungBiaya(energiValid, tarifPerKwh);
    }

    public Charger ubah(String jenisBaru, BigDecimal tarifBaru, Status statusBaru) {
        return new Charger(id, stasiunId, jenisBaru, tarifBaru, statusBaru);
    }

    public Charger ubahTarif(BigDecimal tarifBaru) {
        return new Charger(id, stasiunId, jenis, tarifBaru, status);
    }

    public Charger ubahStatus(Status statusBaru) {
        return new Charger(id, stasiunId, jenis, tarifPerKwh, statusBaru);
    }

    public Charger setTersedia(boolean tersedia) {
        return ubahStatus(tersedia ? Status.OPERASIONAL : Status.NONAKTIF);
    }

    @Override
    public String toString() {
        return id + " • " + jenis + " (" + status.getLabel() + ")";
    }
}
