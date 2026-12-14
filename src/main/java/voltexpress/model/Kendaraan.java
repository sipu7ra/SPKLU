package voltexpress.model;

import java.io.Serial;
import java.io.Serializable;

/**
 * Merepresentasikan kendaraan listrik milik pelanggan.
 */
public final class Kendaraan implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String pelangganId;
    private final String merek;
    private final String plat;
    private final boolean aktif;

    public Kendaraan(String id, String pelangganId, String merek, String plat) {
        this(id, pelangganId, merek, plat, true);
    }

    public Kendaraan(String id, String pelangganId, String merek, String plat, boolean aktif) {
        this.id = Validasi.wajibTeks(id, "ID kendaraan");
        this.pelangganId = Validasi.wajibTeks(pelangganId, "ID pelanggan");
        this.merek = Validasi.wajibTeks(merek, "Merek/model kendaraan");
        this.plat = Validasi.normalisasiPlat(plat);
        this.aktif = aktif;
    }

    public String getId() { return id; }
    public String getIdKendaraan() { return id; }
    public String getPelangganId() { return pelangganId; }
    public String getMerek() { return merek; }
    public String getModel() { return merek; }
    public String getPlat() { return plat; }
    public String getNomorPolisi() { return plat; }
    public boolean isAktif() { return aktif; }

    public String getLabelRingkas() {
        return merek + " (" + plat + ")";
    }

    public Kendaraan ubah(String merekBaru, String platBaru) {
        if (!aktif) {
            throw new IllegalStateException("Kendaraan yang sudah dihapus tidak dapat diubah.");
        }
        return new Kendaraan(id, pelangganId, merekBaru, platBaru, true);
    }

    public Kendaraan arsipkan() {
        if (!aktif) {
            throw new IllegalStateException("Kendaraan sudah dihapus sebelumnya.");
        }
        return new Kendaraan(id, pelangganId, merek, plat, false);
    }

    @Override
    public String toString() {
        return getLabelRingkas();
    }
}
