package voltexpress.model;

import java.io.Serial;
import java.io.Serializable;

/**
 * Merepresentasikan pelanggan pemilik kendaraan listrik pada VoltExpress.
 */
public final class Pelanggan implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String nama;
    private final String email;

    public Pelanggan(String id, String nama, String email) {
        this.id = Validasi.wajibTeks(id, "ID pelanggan");
        this.nama = Validasi.wajibTeks(nama, "Nama pelanggan");
        this.email = Validasi.wajibEmail(email);
    }

    public String getId() { return id; }
    public String getIdPelanggan() { return id; }
    public String getNama() { return nama; }
    public String getEmail() { return email; }

    @Override
    public String toString() {
        return nama + " (" + email + ")";
    }
}
