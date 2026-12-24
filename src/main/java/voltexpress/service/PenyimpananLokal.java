package voltexpress.service;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Penyimpanan lokal sederhana berbasis berkas ter-serialisasi dengan penulisan atomik.
 */
public final class PenyimpananLokal {
    private final Path fileData;

    public PenyimpananLokal(Path fileData) {
        this.fileData = fileData;
    }

    public static Path lokasiDefault() {
        String custom = System.getProperty("voltexpress.data.file");
        if (custom != null && !custom.isBlank()) {
            return Path.of(custom);
        }
        String envPath = System.getenv("VOLTEXPRESS_DATA_FILE");
        if (envPath != null && !envPath.isBlank()) {
            return Path.of(envPath.trim());
        }
        return Path.of(".voltexpress", "voltexpress-data.ser");
    }

    public Path getFileData() {
        return fileData;
    }

    public VoltExpressState muatAtauNull() {
        if (!Files.exists(fileData)) {
            return null;
        }
        try (ObjectInputStream in = new ObjectInputStream(Files.newInputStream(fileData))) {
            Object obj = in.readObject();
            if (obj instanceof VoltExpressState state) {
                return state;
            }
            throw new IllegalStateException("Format berkas data VoltExpress tidak dikenali.");
        } catch (IOException | ClassNotFoundException e) {
            throw new IllegalStateException("Gagal membaca data lokal dari " + fileData + ": " + e.getMessage(), e);
        }
    }

    public void simpan(VoltExpressState state) {
        try {
            Path parent = fileData.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Path sementara = parent != null
                    ? parent.resolve(fileData.getFileName().toString() + ".tmp")
                    : Path.of(fileData + ".tmp");
            try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(sementara))) {
                out.writeObject(state);
            }
            try {
                Files.move(sementara, fileData, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(sementara, fileData, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Gagal menyimpan data lokal ke " + fileData + ": " + e.getMessage(), e);
        }
    }
}
