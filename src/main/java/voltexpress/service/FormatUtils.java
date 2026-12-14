package voltexpress.service;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Utilitas pemformatan angka Rupiah, energi kWh, dan tanggal Indonesia
 * agar tampilan JavaFX dan CLI konsisten.
 */
public final class FormatUtils {
    private static final Locale LOCALE_ID = Locale.forLanguageTag("id-ID");
    private static final DateTimeFormatter FORMAT_WAKTU =
            DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", LOCALE_ID);
    private static final DateTimeFormatter FORMAT_JAM =
            DateTimeFormatter.ofPattern("HH:mm", LOCALE_ID);

    private FormatUtils() {
    }

    public static String rupiah(BigDecimal nilai) {
        if (nilai == null) {
            return "-";
        }
        DecimalFormatSymbols simbol = new DecimalFormatSymbols(LOCALE_ID);
        simbol.setGroupingSeparator('.');
        simbol.setDecimalSeparator(',');
        DecimalFormat df = new DecimalFormat("#,##0", simbol);
        return "Rp " + df.format(nilai);
    }

    public static String kwh(BigDecimal nilai) {
        if (nilai == null) {
            return "-";
        }
        DecimalFormatSymbols simbol = new DecimalFormatSymbols(LOCALE_ID);
        simbol.setGroupingSeparator('.');
        simbol.setDecimalSeparator(',');
        DecimalFormat df = new DecimalFormat("#,##0.##", simbol);
        return df.format(nilai) + " kWh";
    }

    public static String waktu(LocalDateTime waktu) {
        return waktu == null ? "-" : waktu.format(FORMAT_WAKTU);
    }

    public static String rentangWaktu(LocalDateTime mulai, LocalDateTime selesai) {
        if (mulai == null || selesai == null) {
            return "-";
        }
        if (mulai.toLocalDate().equals(selesai.toLocalDate())) {
            return mulai.format(FORMAT_WAKTU) + " - " + selesai.format(FORMAT_JAM);
        }
        return mulai.format(FORMAT_WAKTU) + " - " + selesai.format(FORMAT_WAKTU);
    }
}
