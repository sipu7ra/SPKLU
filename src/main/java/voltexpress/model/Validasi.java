package voltexpress.model;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Utilitas validasi domain agar seluruh atribut model selalu terjaga integritasnya.
 */
public final class Validasi {
    private static final BigDecimal BATAS_TARIF_MAKS = new BigDecimal("10000000");
    private static final BigDecimal BATAS_KWH_MAKS = new BigDecimal("10000");

    private Validasi() {
    }

    public static String wajibTeks(String nilai, String namaField) {
        if (nilai == null || nilai.trim().isEmpty()) {
            throw new IllegalArgumentException(namaField + " wajib diisi dan tidak boleh kosong.");
        }
        return nilai.trim();
    }

    public static String wajibEmail(String email) {
        String bersih = wajibTeks(email, "Email");
        int at = bersih.indexOf('@');
        int dot = bersih.lastIndexOf('.');
        if (at <= 0 || dot <= at + 1 || dot >= bersih.length() - 1 || bersih.contains(" ")) {
            throw new IllegalArgumentException("Format email tidak valid: " + email);
        }
        return bersih;
    }

    public static String normalisasiPlat(String plat) {
        return wajibTeks(plat, "Nomor polisi").replaceAll("\\s+", " ").toUpperCase();
    }

    public static BigDecimal wajibPositif(BigDecimal nilai, String namaField) {
        if (nilai == null || nilai.signum() <= 0) {
            throw new IllegalArgumentException(namaField + " harus lebih dari nol.");
        }
        return nilai;
    }

    public static BigDecimal validasiTarif(BigDecimal tarif) {
        BigDecimal positif = wajibPositif(tarif, "Tarif per kWh");
        if (positif.compareTo(BATAS_TARIF_MAKS) > 0) {
            throw new IllegalArgumentException("Tarif per kWh melebihi batas wajar (maks Rp 10.000.000).");
        }
        return positif;
    }

    public static BigDecimal validasiEnergi(BigDecimal energi, String namaField) {
        BigDecimal positif = wajibPositif(energi, namaField);
        if (positif.compareTo(BATAS_KWH_MAKS) > 0) {
            throw new IllegalArgumentException(namaField + " melebihi batas wajar (maks 10.000 kWh).");
        }
        return positif;
    }

    public static <T> T wajibAda(T objek, String namaField) {
        return Objects.requireNonNull(objek, namaField + " wajib diisi.");
    }
}
