package com.duzce.cachesim.experiment;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

/**
 * Deney sonuçlarını CSV dosyasına yazar.
 *
 * <p>Rapor yazarken sonuçları elle kopyalamak yerine dosyayı doğrudan Excel'de
 * açıp tablo ve grafik üretmek için kullanılır.
 *
 * <p><b>Ondalık ayracı notu:</b> Türkçe Windows yerel ayarında Excel virgülü
 * ondalık ayracı olarak bekler, ama CSV'de virgül aynı zamanda sütun ayracıdır.
 * Bu çakışmayı önlemek için sütunlar <b>noktalı virgülle</b> ayrılır ve ondalıklar
 * virgülle yazılır — Türkçe Excel dosyayı doğrudan doğru okur.
 */
public final class CsvExporter {

    private static final String SEPARATOR = ";";

    /**
     * UTF-8 bayt sırası işareti (BOM).
     *
     * <p>Excel, kodlama bilgisi taşımayan bir CSV'yi Türkçe Windows'ta ANSI
     * (Windows-1254) varsayar ve UTF-8 yazılmış Türkçe harfleri bozar —
     * "Kapalı" yerine "KapalÄ±" görünür. Dosyanın başına bu işaret konursa
     * Excel kodlamayı doğru tanır. Not defteri ve LibreOffice de işareti
     * anlar, dolayısıyla yan etkisi yoktur.
     */
    private static final String UTF8_BOM = "\uFEFF";

    private CsvExporter() {
    }

    /**
     * Süpürme veya karşılaştırma sonuçlarını CSV olarak kaydeder.
     *
     * @param results kaydedilecek özetler
     * @param path    hedef dosya (üst dizin yoksa oluşturulur)
     * @throws IOException yazma başarısız olursa
     */
    public static void export(List<SimulationSummary> results, Path path) throws IOException {
        Path parent = path.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        try (BufferedWriter writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
            writer.write(UTF8_BOM);
            writeHeader(writer);
            for (SimulationSummary result : results) {
                writeRow(writer, result);
            }
        }
    }

    private static void writeHeader(BufferedWriter writer) throws IOException {
        writer.write(String.join(SEPARATOR,
                "Yapilandirma",
                "Erisim Sayisi",
                "L1 Hit Orani (%)",
                "L1 Miss Orani (%)",
                "L2 Hit Orani (%)",
                "AMAT (cevrim)",
                "Olculen AMAT (cevrim)",
                "Hizlanma (kat)",
                "Zorunlu Miss",
                "Kapasite Miss",
                "Cakisma Miss",
                "L1 Alt Seviye Trafigi",
                "RAM Okuma",
                "RAM Yazma",
                "Toplam RAM Trafigi"));
        writer.newLine();
    }

    private static void writeRow(BufferedWriter writer, SimulationSummary r) throws IOException {
        writer.write(String.join(SEPARATOR,
                r.label(),
                Long.toString(r.totalAccesses()),
                decimal(r.l1HitPercent()),
                decimal(r.l1MissPercent()),
                decimal(r.l2HitRate() * 100.0),
                decimal(r.amat()),
                decimal(r.measuredAmat()),
                decimal(r.speedup()),
                Long.toString(r.compulsoryMisses()),
                Long.toString(r.capacityMisses()),
                Long.toString(r.conflictMisses()),
                Long.toString(r.l1TrafficDown()),
                Long.toString(r.memoryReads()),
                Long.toString(r.memoryWrites()),
                Long.toString(r.totalMemoryTraffic())));
        writer.newLine();
    }

    /** Ondalık sayıyı Türkçe biçimde (virgüllü) yazar. */
    private static String decimal(double value) {
        return String.format(Locale.forLanguageTag("tr-TR"), "%.4f", value);
    }
}
