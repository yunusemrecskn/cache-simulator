package com.duzce.cachesim;

import com.duzce.cachesim.cli.ConsoleReport;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Uygulamanın giriş noktası.
 *
 * <p>Varsayılan olarak grafik arayüz açılır. {@code --cli} argümanıyla
 * çalıştırıldığında arayüz olmadan doğrulama raporu konsola basılır:
 *
 * <pre>
 *   java -jar CacheSimulator.jar          → grafik arayüz
 *   java -jar CacheSimulator.jar --cli    → konsol doğrulama raporu
 * </pre>
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        String mode = args.length > 0 ? args[0] : "";

        switch (mode) {
            case "--cli", "-c" -> ConsoleReport.runAll();
            case "--export-traces" -> exportTraces();
            case "--help", "-h" -> printUsage();
            default -> launchGui();
        }
    }

    private static void printUsage() {
        System.out.println("""
                Gelişmiş Cache Simülatörü

                Kullanım:
                  java -jar CacheSimulator.jar                  grafik arayüzü açar
                  java -jar CacheSimulator.jar --cli            konsol doğrulama raporu
                  java -jar CacheSimulator.jar --export-traces  örnek trace dosyaları üretir
                  java -jar CacheSimulator.jar --help           bu yardım metni
                """);
    }

    /**
     * Küçük örnek trace'leri {@code traces/} klasörüne yazar.
     *
     * <p>Trace'ler normalde bellekte üretilir; dosyaya yazmanın iki faydası var:
     * dosya biçimi somut olarak görülebilir ve arayüzden dosya yükleme yolu
     * denenebilir. Büyük benchmark'lar kasten dışarıda bırakılmıştır — milyonlarca
     * satırlık dosyalar gereksiz yer kaplar ve üretilmeleri zaten anlıktır.
     */
    private static void exportTraces() {
        java.nio.file.Path directory = java.nio.file.Path.of("traces");

        java.util.Map<String, com.duzce.cachesim.trace.TraceSource> samples =
                new java.util.LinkedHashMap<>();
        samples.put("cakisma-gosterimi",
                com.duzce.cachesim.trace.BenchmarkCatalog.CONFLICT_DEMO.source());
        samples.put("sirali-tarama",
                new com.duzce.cachesim.trace.benchmark.SequentialScan(0x10000, 512, 2));
        samples.put("ikili-arama",
                new com.duzce.cachesim.trace.benchmark.BinarySearch(0x10000, 4096, 40));
        samples.put("yazma-yogun",
                new com.duzce.cachesim.trace.benchmark.WriteHeavy(0x10000, 256, 4, true));

        samples.forEach((name, source) -> {
            java.nio.file.Path path = directory.resolve(name + ".trace");
            try {
                com.duzce.cachesim.trace.TraceFileWriter.write(source, path);
                System.out.printf("Yazıldı: %s (%,d erişim)%n", path, source.size());
            } catch (java.io.IOException e) {
                System.err.printf("Yazılamadı: %s — %s%n", path, e.getMessage());
            }
        });
    }

    private static void launchGui() {
        installLookAndFeel();

        SwingUtilities.invokeLater(() -> {
            com.duzce.cachesim.gui.MainFrame frame = new com.duzce.cachesim.gui.MainFrame();
            frame.setVisible(true);
        });
    }

    /**
     * Arayüz görünümünü kurar.
     *
     * <p>Üç kademeli geri düşme (fallback) zinciri vardır ve sırası önemlidir:
     *
     * <ol>
     *   <li><b>FlatLaf</b> — modern, düz, yuvarlak köşeli görünüm.</li>
     *   <li><b>Sistem görünümü</b> — FlatLaf jar'ı bulunamazsa (örneğin proje
     *       sınıfları jar'a paketlenmeden çalıştırılırsa) Windows'un kendi
     *       görünümü kullanılır.</li>
     *   <li><b>Swing varsayılanı</b> — o da olmazsa program yine açılır.</li>
     * </ol>
     *
     * <p>Buradaki hata yakalama {@code Throwable} seviyesindedir; çünkü eksik bir
     * sınıf {@code Exception} değil {@code NoClassDefFoundError} fırlatır ve
     * yalnızca {@code Exception} yakalamak programın sunum sırasında hiç
     * açılmamasına yol açardı. Görünüm bir süs; onun yüzünden proje çalışmaz
     * hâle gelmemeli.
     */
    private static void installLookAndFeel() {
        try {
            com.formdev.flatlaf.FlatLightLaf.setup();
        } catch (Throwable flatLafMissing) {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // Swing'in varsayılan görünümüyle devam edilir.
            }
        }

        // Palet ve yuvarlatma ayarları görünüm kurulduktan sonra uygulanır.
        try {
            com.duzce.cachesim.gui.UiTheme.installDefaults();
        } catch (Throwable ignored) {
            // Süsleme başarısız olsa bile arayüz açılmalı.
        }
    }
}
