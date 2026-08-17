package com.duzce.cachesim.trace;

import com.duzce.cachesim.core.AccessType;
import com.duzce.cachesim.core.MemoryAccess;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Bir metin dosyasından erişim listesi okur.
 *
 * <h2>Dosya biçimi</h2>
 * Her satır bir erişimdir:
 * <pre>
 *   &lt;tür&gt; &lt;adres&gt; [boyut]
 *
 *   R 0x00400000 4        # okuma
 *   W 0x7FFF1234 8        # yazma
 *   F 0x00400010          # komut getirme (boyut verilmezse 4 varsayılır)
 *   # bu bir yorum satırı
 * </pre>
 *
 * <p>Tür kodları: {@code R}/{@code L} okuma, {@code W}/{@code S} yazma,
 * {@code F}/{@code I} komut getirme. Adres onaltılık ({@code 0x...}) veya
 * onluk yazılabilir. Boş satırlar ve {@code #} ile başlayan satırlar atlanır.
 *
 * <p>Bu biçim, akademide yaygın olan Dinero trace formatına kasten yakın tutulmuştur;
 * dışarıdan bulunan trace'ler küçük düzenlemelerle kullanılabilir.
 */
public class TraceFileSource implements TraceSource {

    private static final int DEFAULT_SIZE = 4;

    private final Path path;
    private final List<MemoryAccess> accesses;

    /**
     * Dosyayı okur ve erişimleri belleğe alır.
     *
     * @throws IOException dosya okunamazsa
     */
    public TraceFileSource(Path path) throws IOException {
        this.path = path;
        this.accesses = readAll(path);
    }

    private static List<MemoryAccess> readAll(Path path) throws IOException {
        List<MemoryAccess> result = new ArrayList<>();

        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String line;
            int lineNumber = 0;

            while ((line = reader.readLine()) != null) {
                lineNumber++;
                String trimmed = stripComment(line).trim();
                if (trimmed.isEmpty()) {
                    continue;
                }
                try {
                    result.add(parseLine(trimmed));
                } catch (RuntimeException e) {
                    throw new IOException(String.format(
                            "%s dosyasının %d. satırı okunamadı: \"%s\" — %s",
                            path.getFileName(), lineNumber, line, e.getMessage()), e);
                }
            }
        }
        return result;
    }

    private static String stripComment(String line) {
        int hash = line.indexOf('#');
        return hash < 0 ? line : line.substring(0, hash);
    }

    /** Tek bir satırı erişime çevirir. */
    static MemoryAccess parseLine(String line) {
        String[] parts = line.split("\\s+");
        if (parts.length < 2) {
            throw new IllegalArgumentException("En az tür ve adres gerekli");
        }

        AccessType type = AccessType.fromCode(parts[0].charAt(0));
        long address = parseAddress(parts[1]);
        int size = parts.length >= 3 ? Integer.parseInt(parts[2]) : DEFAULT_SIZE;

        return new MemoryAccess(address, type, size);
    }

    private static long parseAddress(String text) {
        String value = text.toLowerCase();
        if (value.startsWith("0x")) {
            return Long.parseLong(value.substring(2), 16);
        }
        return Long.parseLong(value);
    }

    @Override
    public String turkishName() {
        return path.getFileName().toString();
    }

    @Override
    public String description() {
        return String.format("Dosyadan okunan erişim listesi: %s (%d erişim)",
                path, accesses.size());
    }

    @Override
    public List<MemoryAccess> accesses() {
        return accesses;
    }

    /** Okunan dosyanın yolu. */
    public Path path() {
        return path;
    }
}
