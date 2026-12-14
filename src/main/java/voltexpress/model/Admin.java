package voltexpress.model;

import java.io.Serial;
import java.io.Serializable;

/**
 * Merepresentasikan admin penyedia layanan SPKLU VoltExpress.
 */
public final class Admin implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String nama;

    public Admin(String id, String nama) {
        this.id = Validasi.wajibTeks(id, "ID admin");
        this.nama = Validasi.wajibTeks(nama, "Nama admin");
    }

    public String getId() { return id; }
    public String getIdAdmin() { return id; }
    public String getNama() { return nama; }

    @Override
    public String toString() {
        return nama + " (" + id + ")";
    }
}
