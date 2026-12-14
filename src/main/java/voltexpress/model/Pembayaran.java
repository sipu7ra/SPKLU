package voltexpress.model;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Merepresentasikan catatan pembayaran untuk suatu transaksi pengisian daya.
 */
public final class Pembayaran implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private final String idPembayaran;
    private final String transaksiId;
    private final BigDecimal jumlah;
    private final Status status;
    private final MetodePembayaran metode;
    private final LocalDateTime waktu;

    public enum Status {
        BELUM_DIBAYAR("Belum Dibayar"),
        LUNAS("Lunas");

        private final String label;

        Status(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    public enum MetodePembayaran {
        QRIS("QRIS (Simulasi)"),
        VIRTUAL_ACCOUNT("Virtual Account (Simulasi)"),
        EWALLET("E-Wallet (Simulasi)"),
        KARTU_DEBIT("Kartu Debit (Simulasi)");

        private final String label;

        MetodePembayaran(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    public Pembayaran(String transaksiId, BigDecimal jumlah, Status status, LocalDateTime waktu) {
        this("PAY-" + transaksiId, transaksiId, jumlah, status, null, waktu);
    }

    public Pembayaran(
            String idPembayaran,
            String transaksiId,
            BigDecimal jumlah,
            Status status,
            MetodePembayaran metode,
            LocalDateTime waktu) {
        this.idPembayaran = Validasi.wajibTeks(idPembayaran, "ID pembayaran");
        this.transaksiId = Validasi.wajibTeks(transaksiId, "ID transaksi");
        this.jumlah = Validasi.wajibPositif(jumlah, "Jumlah pembayaran");
        this.status = Validasi.wajibAda(status, "Status pembayaran");
        this.metode = metode;
        this.waktu = waktu;
    }

    public String getIdPembayaran() { return idPembayaran; }
    public String getTransaksiId() { return transaksiId; }
    public BigDecimal getJumlah() { return jumlah; }
    public Status getStatus() { return status; }
    public MetodePembayaran getMetode() { return metode; }
    public LocalDateTime getWaktu() { return waktu; }

    public boolean isLunas() {
        return status == Status.LUNAS;
    }

    public Pembayaran lunasi(LocalDateTime waktuBayar) {
        return lunasi(waktuBayar, MetodePembayaran.QRIS);
    }

    public Pembayaran lunasi(LocalDateTime waktuBayar, MetodePembayaran metodeDipilih) {
        if (status != Status.BELUM_DIBAYAR) {
            throw new IllegalStateException("Transaksi sudah lunas dan tidak dapat dibayar dua kali.");
        }
        Validasi.wajibAda(waktuBayar, "Waktu pembayaran");
        Validasi.wajibAda(metodeDipilih, "Metode pembayaran");
        return new Pembayaran(idPembayaran, transaksiId, jumlah, Status.LUNAS, metodeDipilih, waktuBayar);
    }
}
