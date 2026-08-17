package com.duzce.cachesim.trace;

import com.duzce.cachesim.core.MemoryAccess;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Üretilen bir erişim listesini dosyaya yazar.
 *
 * <p>Üreteçlerin ürettiği trace'ler böylece {@code traces/} klasörüne kaydedilip
 * daha sonra {@link TraceFileSource} ile geri okunabilir. İki faydası var:
 * <ul>
 *   <li>Rapor için kullanılan trace'ler dosya olarak teslim edilebilir</li>
 *   <li>Sunumda büyük trace'lerin yeniden üretilmesini beklemek gerekmez</li>
 * </ul>
 */
public final class TraceFileWriter {

    private TraceFileWriter() {
    }

    /**
     * Bir trace kaynağını dosyaya yazar. Üst dizin yoksa oluşturulur.
     *
     * @throws IOException yazma başarısız olursa
     */
    public static void write(TraceSource source, Path path) throws IOException {
        Path parent = path.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        try (BufferedWriter writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
            writer.write("# " + source.turkishName());
            writer.newLine();
            writer.write("# " + source.description());
            writer.newLine();
            writer.write("# Biçim: <R|W|F> <adres> <boyut>");
            writer.newLine();

            for (MemoryAccess access : source.accesses()) {
                writer.write(String.format("%c 0x%X %d",
                        access.type().code(), access.address(), access.size()));
                writer.newLine();
            }
        }
    }
}
