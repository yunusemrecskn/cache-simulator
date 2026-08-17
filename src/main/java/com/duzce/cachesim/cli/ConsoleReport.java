package com.duzce.cachesim.cli;

import com.duzce.cachesim.core.HierarchyConfig;
import com.duzce.cachesim.core.MemoryHierarchy;
import com.duzce.cachesim.core.Simulator;
import com.duzce.cachesim.experiment.ExperimentRunner;
import com.duzce.cachesim.experiment.SimulationSummary;
import com.duzce.cachesim.experiment.SweepType;
import com.duzce.cachesim.policy.AllocationPolicy;
import com.duzce.cachesim.policy.WritePolicy;
import com.duzce.cachesim.stats.AmatCalculator;
import com.duzce.cachesim.trace.BenchmarkCatalog;
import com.duzce.cachesim.trace.TraceSource;
import java.util.List;

/**
 * Konsol modu — simülatörü arayüz olmadan çalıştırıp sonuçları metin olarak basar.
 *
 * <p>İki işe yarar:
 * <ul>
 *   <li><b>Doğrulama:</b> Motorun ürettiği sayıların ders kitabındaki beklenen
 *       davranışa uyup uymadığı hızlıca kontrol edilir</li>
 *   <li><b>Rapor:</b> Rapora girecek sayılar tek komutla üretilir</li>
 * </ul>
 *
 * <p>{@code java -jar CacheSimulator.jar --cli} ile çalışır.
 */
public final class ConsoleReport {

    private ConsoleReport() {
    }

    /** Tüm doğrulama senaryolarını sırayla koşturur. */
    public static void runAll() {
        System.out.println("=".repeat(78));
        System.out.println("  GELİŞMİŞ CACHE SİMÜLATÖRÜ — DOĞRULAMA RAPORU");
        System.out.println("=".repeat(78));

        singleRun();
        conflictScenario();
        matrixScenario();
        blockSizeScenario();
        writePolicyScenario();
        prefetcherScenario();
        fullyAssociativeCheck();

        System.out.println();
        System.out.println("=".repeat(78));
        System.out.println("  Tüm senaryolar tamamlandı.");
        System.out.println("=".repeat(78));
    }

    /** Varsayılan yapılandırmayla tek bir koşum ve AMAT dökümü. */
    private static void singleRun() {
        header("1. VARSAYILAN YAPILANDIRMA — TEK KOŞUM");

        HierarchyConfig config = HierarchyConfig.defaultConfig();
        TraceSource trace = BenchmarkCatalog.MATRIX_NAIVE.source();

        System.out.println("Yapılandırma : " + config.shortDescription());
        System.out.println("Trace        : " + trace.turkishName()
                + " (" + trace.size() + " erişim)");
        System.out.println();

        MemoryHierarchy hierarchy = Simulator.runBatch(config, trace);

        System.out.printf("  %-8s %10s %10s %10s %9s %10s%n",
                "Seviye", "Erişim", "Hit", "Miss", "Hit %", "Writeback");
        System.out.println("  " + "-".repeat(62));
        hierarchy.caches().forEach(cache -> {
            var s = cache.stats();
            System.out.printf("  %-8s %10d %10d %10d %8.2f%% %10d%n",
                    s.cacheName(), s.accesses(), s.hits(), s.misses(),
                    s.hitRate() * 100, s.writeBacks());
        });
        System.out.printf("  %-8s %10d %10s %10s %9s %10d%n",
                "RAM", hierarchy.mainMemory().totalAccesses(), "-", "-", "-",
                hierarchy.mainMemory().writes());

        System.out.println();
        System.out.println(AmatCalculator.from(hierarchy).fullExplanation().indent(2));

        var summary = SimulationSummary.from("varsayılan", hierarchy);
        System.out.println("  3C: zorunlu=" + summary.compulsoryMisses()
                + "  kapasite=" + summary.capacityMisses()
                + "  çakışma=" + summary.conflictMisses());
        System.out.println("  Yorum: " + summary.automaticComment());
    }

    /**
     * Çakışma senaryosu — associativity artınca miss oranının çökmesi beklenir.
     * BEKLENEN: direct-mapped ve 2-way felaket, 4-way'de miss'ler kaybolur.
     */
    private static void conflictScenario() {
        header("2. ÇAKIŞMA GÖSTERİMİ — associativity süpürmesi");
        System.out.println("BEKLENEN: 4 dizi aynı sete düşüyor. 4-way'de miss oranı çökmeli.");
        System.out.println();

        sweepAndPrint(HierarchyConfig.defaultConfig(),
                BenchmarkCatalog.CONFLICT_DEMO.source(), SweepType.ASSOCIATIVITY);
    }

    /**
     * Matris çarpımı — naive ve tiled aynı işi yapar, tiled çok daha az miss üretmeli.
     */
    private static void matrixScenario() {
        header("3. MATRİS ÇARPIMI — naive vs tiled");
        System.out.println("BEKLENEN: Aynı erişim sayısı, tiled belirgin daha düşük miss oranı.");
        System.out.println();

        HierarchyConfig config = HierarchyConfig.defaultConfig();

        var naive = SimulationSummary.from("naive",
                Simulator.runBatch(config, BenchmarkCatalog.MATRIX_NAIVE.source()));
        var tiled = SimulationSummary.from("tiled",
                Simulator.runBatch(config, BenchmarkCatalog.MATRIX_TILED.source()));

        printSummaryTable(List.of(naive, tiled));

        double improvement = naive.l1MissPercent() == 0 ? 0
                : naive.l1MissPercent() / Math.max(tiled.l1MissPercent(), 1e-9);
        System.out.printf("%n  → Tiled versiyon miss oranını %.1f kat düşürdü.%n", improvement);
        System.out.printf("  → Erişim sayıları: naive=%d, tiled=%d (aynı olmalı)%n",
                naive.totalAccesses(), tiled.totalAccesses());
        System.out.printf("  → RAM trafiği: naive=%d blok, tiled=%d blok%n",
                naive.totalMemoryTraffic(), tiled.totalMemoryTraffic());
    }

    /** Blok boyutu süpürmesi — iki farklı erişim deseninde davranış. */
    private static void blockSizeScenario() {
        header("4. BLOK BOYUTU — uzamsal yerelliğe bağımlılık");

        System.out.println("BEKLENEN (sıralı tarama): uzamsal yerellik mükemmel olduğu için");
        System.out.println("  blok büyüdükçe miss oranı sürekli düşer.");
        System.out.println();
        sweepAndPrint(HierarchyConfig.defaultConfig(),
                BenchmarkCatalog.SEQUENTIAL_SCAN.source(), SweepType.BLOCK_SIZE);

        System.out.println();
        System.out.println("BEKLENEN (yerelliksiz adımlı erişim): adım 1024 bayt, yani denenen en");
        System.out.println("  büyük bloğa eşit. Hiçbir blok boyutu iki erişimi aynı bloğa denk");
        System.out.println("  getiremez; blok büyüdükçe sadece satır sayısı azalır → miss oranı ARTAR.");
        System.out.println("  Yukarıdaki tabloyla birlikte U eğrisinin iki kolu görülmüş olur.");
        System.out.println();
        sweepAndPrint(HierarchyConfig.defaultConfig(),
                BenchmarkCatalog.STRIDE_NO_LOCALITY.source(), SweepType.BLOCK_SIZE);

        System.out.println();
        System.out.println("EK BULGU — ikinin kuvveti adım patolojisi:");
        System.out.println("  Adım tam 1024 bayt (ikinin kuvveti) olursa index bitleri hep aynı");
        System.out.println("  birkaç değeri alır; cache'in büyük kısmı boş dururken tüm erişimler");
        System.out.println("  bir avuç sete yığılır. Miss'lerin 3C sınıfı ÇAKIŞMA çıkar — yani sorun");
        System.out.println("  kapasite değildir. Buna rağmen aşağıdaki tabloda way sayısını");
        System.out.println("  artırmak İŞE YARAMIYOR: way sayısı artınca set sayısı azalır ve");
        System.out.println("  erişimler yine aynı birkaç sete düşer. Bu tuzağın çözümü donanım");
        System.out.println("  değil, veri düzenidir — gerçek programlarda dizi padding'i");
        System.out.println("  yapılmasının sebebi tam olarak budur.");
        System.out.println();
        sweepAndPrint(HierarchyConfig.defaultConfig(),
                BenchmarkCatalog.STRIDE_POWER_OF_TWO.source(), SweepType.ASSOCIATIVITY);
    }

    /** Yazma politikası — hit oranı benzer, RAM trafiği çok farklı olmalı. */
    private static void writePolicyScenario() {
        header("5. YAZMA POLİTİKASI — write-back vs write-through");
        System.out.println("BEKLENEN: Hit oranları neredeyse aynı, write-through'un L1→L2 trafiği kat kat fazla.");
        System.out.println("NOT: Fark L1→L2 sütununda görünür; RAM sütununda değil, çünkü 256 KB'lık");
        System.out.println("     L2 bu yazmaların tamamını emer ve ana belleğe ulaştırmaz.");
        System.out.println();

        HierarchyConfig base = HierarchyConfig.defaultConfig()
                .withBothL1(c -> c.withWritePolicy(WritePolicy.WRITE_BACK)
                        .withAllocationPolicy(AllocationPolicy.WRITE_ALLOCATE));

        sweepAndPrint(base, BenchmarkCatalog.WRITE_HEAVY.source(), SweepType.WRITE_POLICY);
    }

    /** Prefetcher — sıralı taramada kazanç, rastgele erişimde kazanç yok. */
    private static void prefetcherScenario() {
        header("6. PREFETCHER — sıralı vs rastgele erişim");
        System.out.println("BEKLENEN: Sıralı taramada büyük kazanç, rastgele erişimde kazanç yok.");

        System.out.println();
        System.out.println("  --- Sıralı tarama ---");
        sweepAndPrint(HierarchyConfig.defaultConfig(),
                BenchmarkCatalog.SEQUENTIAL_SCAN.source(), SweepType.PREFETCHER);

        System.out.println();
        System.out.println("  --- Rastgele erişim ---");
        sweepAndPrint(HierarchyConfig.defaultConfig(),
                BenchmarkCatalog.RANDOM_ACCESS.source(), SweepType.PREFETCHER);
    }

    /**
     * 3C sınıflandırıcısının doğruluk kanıtı: fully-associative bir cache'te
     * çakışma miss'i kavramı yoktur, dolayısıyla sayaç SIFIR çıkmalıdır.
     */
    private static void fullyAssociativeCheck() {
        header("7. DOĞRULAMA — fully-associative cache'te çakışma miss'i sıfır olmalı");

        // 8 KB, 64 B blok → 128 satır; associativity = 128 → tek set (fully-associative)
        HierarchyConfig config = HierarchyConfig.defaultConfig()
                .withBothL1(c -> c.withSize(8 * 1024).withAssociativity(128));

        var summary = SimulationSummary.from("fully-assoc",
                Simulator.runBatch(config, BenchmarkCatalog.CONFLICT_DEMO.source()));

        System.out.println("  Zorunlu miss  : " + summary.compulsoryMisses());
        System.out.println("  Kapasite miss : " + summary.capacityMisses());
        System.out.println("  Çakışma miss  : " + summary.conflictMisses());
        System.out.println();
        System.out.println(summary.conflictMisses() == 0
                ? "  ✓ GEÇTİ — çakışma miss'i sıfır, sınıflandırıcı doğru çalışıyor."
                : "  ✗ KALDI — çakışma miss'i sıfır değil, sınıflandırıcıda hata var!");
    }

    // --- Yardımcılar --------------------------------------------------------

    private static void sweepAndPrint(HierarchyConfig base, TraceSource trace, SweepType type) {
        System.out.println("  Trace: " + trace.turkishName() + " (" + trace.size() + " erişim)");
        List<SimulationSummary> results = new ExperimentRunner().sweep(base, trace, type);
        printSummaryTable(results);
    }

    private static void printSummaryTable(List<SimulationSummary> results) {
        System.out.printf("  %-16s %9s %9s %11s %9s %10s %11s %11s%n",
                "Yapılandırma", "Hit %", "Miss %", "AMAT", "Hızlanma",
                "Çakışma", "L1→L2", "RAM");
        System.out.println("  " + "-".repeat(94));

        for (SimulationSummary r : results) {
            System.out.printf("  %-16s %8.2f%% %8.2f%% %8.2f çv %8.1f× %10d %11d %11d%n",
                    truncate(r.label(), 16), r.l1HitPercent(), r.l1MissPercent(), r.amat(),
                    r.speedup(), r.conflictMisses(), r.l1TrafficDown(), r.totalMemoryTraffic());
        }
    }

    private static String truncate(String text, int maxLength) {
        return text.length() <= maxLength ? text : text.substring(0, maxLength - 1) + "…";
    }

    private static void header(String title) {
        System.out.println();
        System.out.println("-".repeat(78));
        System.out.println("  " + title);
        System.out.println("-".repeat(78));
    }
}
