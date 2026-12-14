package voltexpress.model;

import java.io.Serial;
import java.io.Serializable;

/**
 * Merepresentasikan Stasiun Pengisian Kendaraan Listrik Umum (SPKLU)
 * beserta koordinat geografis untuk pemetaan OpenStreetMap/Leaflet.
 */
public final class StasiunSPKLU implements Serializable {
    @Serial
    private static final long serialVersionUID = 2L;

    public static final double DEFAULT_LAT = -6.2088;
    public static final double DEFAULT_LON = 106.8456;

    private final String id;
    private final String nama;
    private final String lokasi;
    private final double latitude;
    private final double longitude;

    public StasiunSPKLU(String id, String nama, String lokasi) {
        this(id, nama, lokasi, DEFAULT_LAT, DEFAULT_LON);
    }

    public StasiunSPKLU(String id, String nama, String lokasi, double latitude, double longitude) {
        this.id = Validasi.wajibTeks(id, "ID stasiun");
        this.nama = Validasi.wajibTeks(nama, "Nama stasiun");
        this.lokasi = Validasi.wajibTeks(lokasi, "Lokasi stasiun");
        if (Double.isNaN(latitude) || latitude < -90.0 || latitude > 90.0) {
            throw new IllegalArgumentException("Latitude harus berada di antara -90 sampai 90.");
        }
        if (Double.isNaN(longitude) || longitude < -180.0 || longitude > 180.0) {
            throw new IllegalArgumentException("Longitude harus berada di antara -180 sampai 180.");
        }
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public String getId() { return id; }
    public String getIdStasiun() { return id; }
    public String getNama() { return nama; }
    public String getLokasi() { return lokasi; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }

    public StasiunSPKLU ubah(String namaBaru, String lokasiBaru) {
        return new StasiunSPKLU(id, namaBaru, lokasiBaru, latitude, longitude);
    }

    public StasiunSPKLU ubah(String namaBaru, String lokasiBaru, double latBaru, double lonBaru) {
        return new StasiunSPKLU(id, namaBaru, lokasiBaru, latBaru, lonBaru);
    }

    @Override
    public String toString() {
        return nama + " — " + lokasi;
    }
}
