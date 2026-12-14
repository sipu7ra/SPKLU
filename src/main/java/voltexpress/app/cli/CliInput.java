package voltexpress.app.cli;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * Pembantu pembacaan dan validasi masukan terminal untuk VoltExpress CLI.
 */
final class CliInput {
    private static final DateTimeFormatter FMT_TANGGAL = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter FMT_JAM = DateTimeFormatter.ofPattern("HH:mm");

    private final BufferedReader in;
    private final PrintStream out;

    CliInput(BufferedReader in, PrintStream out) {
        this.in = in;
        this.out = out;
    }

    String bacaTeks(String prompt) {
        out.print(prompt);
        try {
            String baris = in.readLine();
            return baris == null ? "" : baris.trim();
        } catch (IOException e) {
            throw new IllegalStateException("Gagal membaca masukan: " + e.getMessage(), e);
        }
    }

    String bacaWajib(String prompt) {
        while (true) {
            String v = bacaTeks(prompt);
            if (!v.isEmpty()) {
                return v;
            }
            out.println("  [!] Masukan tidak boleh kosong. Silakan ulangi.");
        }
    }

    int bacaPilihan(String prompt, int min, int max) {
        while (true) {
            String raw = bacaTeks(prompt);
            try {
                int angka = Integer.parseInt(raw);
                if (angka >= min && angka <= max) {
                    return angka;
                }
            } catch (NumberFormatException ignored) {
            }
            out.println("  [!] Pilih angka antara " + min + " sampai " + max + ".");
        }
    }

    BigDecimal bacaDesimalPositif(String prompt) {
        while (true) {
            String raw = bacaWajib(prompt).replace(',', '.');
            try {
                BigDecimal nilai = new BigDecimal(raw);
                if (nilai.signum() > 0) {
                    return nilai;
                }
            } catch (NumberFormatException ignored) {
            }
            out.println("  [!] Masukkan angka positif yang valid (contoh: 25 atau 18.5).");
        }
    }

    LocalDate bacaTanggal(String prompt) {
        while (true) {
            String raw = bacaTeks(prompt + " (YYYY-MM-DD, kosong = hari ini): ");
            if (raw.isEmpty()) {
                return LocalDate.now();
            }
            try {
                return LocalDate.parse(raw, FMT_TANGGAL);
            } catch (DateTimeParseException e) {
                out.println("  [!] Format tanggal salah. Gunakan YYYY-MM-DD, contoh: " + LocalDate.now());
            }
        }
    }

    LocalTime bacaJam(String prompt) {
        while (true) {
            String raw = bacaWajib(prompt + " (HH:mm, contoh 14:00): ");
            try {
                return LocalTime.parse(raw, FMT_JAM);
            } catch (DateTimeParseException e) {
                out.println("  [!] Format jam salah. Gunakan HH:mm, contoh: 09:30 atau 14:00.");
            }
        }
    }

    LocalDateTime[] bacaRentangWaktu() {
        LocalDate tanggal = bacaTanggal("Tanggal pengisian");
        LocalTime jamMulai = bacaJam("Jam mulai");
        LocalTime jamSelesai = bacaJam("Jam selesai");
        LocalDateTime mulai = LocalDateTime.of(tanggal, jamMulai);
        LocalDateTime selesai = LocalDateTime.of(tanggal, jamSelesai);
        return new LocalDateTime[]{mulai, selesai};
    }

    boolean konfirmasi(String prompt) {
        String raw = bacaTeks(prompt + " (y/n): ");
        return raw.equalsIgnoreCase("y") || raw.equalsIgnoreCase("ya");
    }
}
