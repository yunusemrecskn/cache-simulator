package com.duzce.cachesim.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.duzce.cachesim.experiment.SimulationSummary;
import com.duzce.cachesim.policy.AllocationPolicy;
import com.duzce.cachesim.policy.WritePolicy;
import com.duzce.cachesim.stats.AmatCalculator;
import com.duzce.cachesim.trace.BenchmarkCatalog;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Hiyerarşi düzeyindeki davranışlar: seviyeler arası trafik, AMAT ve
 * ders kitabından bilinen eğilimler.
 *
 * <p>Buradaki testler tek tek sayıları değil <b>ilişkileri</b> doğrular:
 * "tiled versiyon naive'den daha az miss üretmeli", "associativity artınca
 * miss oranı düşmeli" gibi. Bunlar simülatörün fiziğinin doğru olduğunun
 * kanıtıdır.
 */
class MemoryHierarchyTest {

    @Test
    @DisplayName("Write-through, write-back'ten kat kat fazla alt seviye trafiği üretmeli")
    void writeThroughGeneratesMoreTraffic() {
        HierarchyConfig writeBack = HierarchyConfig.defaultConfig()
                .withBothL1(c -> c.withWritePolicy(WritePolicy.WRITE_BACK)
                        .withAllocationPolicy(AllocationPolicy.WRITE_ALLOCATE));
        HierarchyConfig writeThrough = HierarchyConfig.defaultConfig()
                .withBothL1(c -> c.withWritePolicy(WritePolicy.WRITE_THROUGH)
                        .withAllocationPolicy(AllocationPolicy.WRITE_ALLOCATE));

        var trace = BenchmarkCatalog.WRITE_HEAVY.source();
        var wbSummary = SimulationSummary.from("WB", Simulator.runBatch(writeBack, trace));
        var wtSummary = SimulationSummary.from("WT", Simulator.runBatch(writeThrough, trace));

        assertTrue(wtSummary.l1TrafficDown() > wbSummary.l1TrafficDown() * 10,
                String.format("write-through (%d) write-back'ten (%d) çok daha fazla "
                                + "trafik üretmeli",
                        wtSummary.l1TrafficDown(), wbSummary.l1TrafficDown()));

        // Hit oranları ise birbirine çok yakın olmalı — fark trafikte, hit'te değil.
        assertEquals(wbSummary.l1HitRate(), wtSummary.l1HitRate(), 0.01,
                "yazma politikası hit oranını belirgin değiştirmemeli");
    }

    @Test
    @DisplayName("Tiled matris çarpımı naive'den belirgin az miss üretmeli")
    void tiledMatrixBeatsNaive() {
        HierarchyConfig config = HierarchyConfig.defaultConfig().withThreeC(false);

        var naive = SimulationSummary.from("naive",
                Simulator.runBatch(config, BenchmarkCatalog.MATRIX_NAIVE.source()));
        var tiled = SimulationSummary.from("tiled",
                Simulator.runBatch(config, BenchmarkCatalog.MATRIX_TILED.source()));

        assertEquals(naive.totalAccesses(), tiled.totalAccesses(),
                "iki versiyon aynı sayıda erişim yapmalı — sadece sıra farklı");
        assertTrue(tiled.l1MissRate() < naive.l1MissRate() / 10,
                String.format("tiled (%.4f) naive'den (%.4f) en az 10 kat iyi olmalı",
                        tiled.l1MissRate(), naive.l1MissRate()));
    }

    /**
     * 3C modelinin en önemli öngörüsü: <b>associativity yalnızca çakışma miss'lerini
     * düzeltir, kapasite miss'lerini düzeltmez.</b>
     *
     * <p>256 KB'lık bir dizide 4 KB'lık cache ile ikili arama yapıldığında çalışma
     * kümesi cache'ten kat kat büyüktür; miss'ler ezici çoğunlukla KAPASİTE kaynaklıdır.
     * Böyle bir iş yükünde associativity'yi 1'den 8'e çıkarmak hiçbir şey kazandırmaz —
     * hatta set sayısı azaldığı için blokların yeniden dağılımı yüzünden sonuç çok
     * hafif kötüleşebilir (ölçümde %78,93 → %79,22).
     *
     * <p>Bu test, simülatörün doğru <i>fiziği</i> ürettiğinin kanıtıdır: yanlış tasarım
     * kararının işe yaramadığını göstermek, doğru olanın işe yaradığını göstermek kadar
     * değerlidir. Sunumda "neden associativity artırmıyoruz?" sorusunun cevabı budur.
     *
     * @see #associativityEliminatesConflictMisses() çakışma sınırlı iş yükünde tam tersi
     */
    @Test
    @DisplayName("Kapasite sınırlı iş yükünde associativity artışı kazandırmamalı")
    void associativityDoesNotHelpCapacityBoundWorkload() {
        var trace = BenchmarkCatalog.BINARY_SEARCH.source();

        HierarchyConfig config = HierarchyConfig.defaultConfig()
                .withBothL1(c -> c.withSize(4 * 1024).withAssociativity(1));
        SimulationSummary summary = SimulationSummary.from(
                "direct", Simulator.runBatch(config, trace));

        // Önce miss'lerin gerçekten kapasite kaynaklı olduğunu doğrula.
        assertTrue(summary.capacityMisses() > summary.conflictMisses(),
                String.format("bu iş yükünde kapasite miss'i (%d) çakışmadan (%d) baskın olmalı",
                        summary.capacityMisses(), summary.conflictMisses()));

        // Sonra associativity artışının kayda değer bir fayda sağlamadığını göster.
        double directMapped = missRateWithAssociativity(trace, 1);
        double eightWay = missRateWithAssociativity(trace, 8);
        double relativeChange = Math.abs(eightWay - directMapped) / directMapped;

        assertTrue(relativeChange < 0.05,
                String.format("kapasite sınırlı iş yükünde associativity fark yaratmamalı; "
                                + "direct-mapped %.4f, 8-way %.4f (%%%.1f değişim)",
                        directMapped, eightWay, relativeChange * 100));
    }

    /**
     * Çakışma senaryosunda associativity artışı kesin ve büyük kazanç sağlamalı.
     *
     * <p>Genel eğilim testinin aksine burada sonuç nettir: diziler kasten aynı setlere
     * düşecek şekilde yerleştirildiği için associativity dizi sayısına ulaştığında
     * miss'ler tamamen kaybolur.
     */
    @Test
    @DisplayName("Çakışma senaryosunda associativity artışı miss'leri silmeli")
    void associativityEliminatesConflictMisses() {
        var trace = BenchmarkCatalog.CONFLICT_DEMO.source();

        double directMapped = missRateWithAssociativity(trace, 1);
        double fourWay = missRateWithAssociativity(trace, 4);

        assertTrue(directMapped > 0.9,
                String.format("direct-mapped'te neredeyse her erişim miss olmalı (%.4f)",
                        directMapped));
        assertTrue(fourWay < 0.01,
                String.format("4-way'de miss oranı çökmeli (%.4f)", fourWay));
    }

    private double missRateWithAssociativity(
            com.duzce.cachesim.trace.TraceSource trace, int associativity) {
        HierarchyConfig config = HierarchyConfig.defaultConfig()
                .withThreeC(false)
                .withBothL1(c -> c.withSize(4 * 1024).withAssociativity(associativity));
        return SimulationSummary.from("x", Simulator.runBatch(config, trace)).l1MissRate();
    }

    @Test
    @DisplayName("Formülle hesaplanan AMAT, ölçülen AMAT'a yakın çıkmalı")
    void calculatedAmatMatchesMeasured() {
        HierarchyConfig config = HierarchyConfig.defaultConfig().withThreeC(false);
        MemoryHierarchy hierarchy = Simulator.runBatch(
                config, BenchmarkCatalog.SEQUENTIAL_SCAN.source());

        double calculated = AmatCalculator.from(hierarchy).amat();
        double measured = hierarchy.measuredAmat();

        // İkisi bağımsız yollardan gelir: biri formül, diğeri simülasyonda biriken
        // gerçek gecikme. Yakın çıkmaları motorun tutarlı olduğunu gösterir.
        assertEquals(calculated, measured, 0.5,
                String.format("formül (%.2f) ile ölçüm (%.2f) yakın olmalı",
                        calculated, measured));
    }

    @Test
    @DisplayName("Komut erişimleri L1-I'ya, veri erişimleri L1-D'ye gitmeli")
    void instructionAndDataGoToSeparateCaches() {
        MemoryHierarchy hierarchy = new MemoryHierarchy(
                HierarchyConfig.defaultConfig().withThreeC(false));

        hierarchy.access(MemoryAccess.fetch(0x1000));
        hierarchy.access(MemoryAccess.read(0x2000));
        hierarchy.access(MemoryAccess.write(0x3000));

        assertEquals(1, hierarchy.l1Instruction().stats().accesses(),
                "yalnızca komut getirme L1-I'ya gitmeli");
        assertEquals(2, hierarchy.l1Data().stats().accesses(),
                "okuma ve yazma L1-D'ye gitmeli");
    }

    @Test
    @DisplayName("RAM okuma sayısı, dokunulan farklı blok sayısından az olmamalı")
    void ramReadsCoverAllDistinctBlocks() {
        // Her blok en az bir kez ana bellekten getirilmek zorundadır.
        // Bu test, prefetch ve geri yazma yollarındaki trafik muhasebesini korur.
        HierarchyConfig config = HierarchyConfig.defaultConfig().withThreeC(true);
        MemoryHierarchy hierarchy = Simulator.runBatch(
                config, BenchmarkCatalog.RANDOM_ACCESS.source());

        long compulsoryMisses = hierarchy.l1Data().stats().missTypeCount(MissType.COMPULSORY);
        long ramReads = hierarchy.mainMemory().reads();

        assertTrue(ramReads >= compulsoryMisses,
                String.format("RAM okuma (%d), ilk kez dokunulan blok sayısından (%d) "
                        + "az olamaz", ramReads, compulsoryMisses));
    }

    @Test
    @DisplayName("L2 kapatıldığında erişimler doğrudan RAM'e inmeli")
    void withoutL2AccessesGoStraightToRam() {
        HierarchyConfig config = new HierarchyConfig(
                CacheConfig.defaultL1Instruction(),
                CacheConfig.defaultL1Data(),
                null,
                200,
                com.duzce.cachesim.prefetch.PrefetcherType.NONE,
                false);

        MemoryHierarchy hierarchy = new MemoryHierarchy(config);
        AccessResult result = hierarchy.access(MemoryAccess.read(0x1000));

        assertEquals("RAM", result.servicedBy(), "L2 yokken istek RAM'e inmeli");
        assertEquals(1, result.levelResults().size(), "yalnızca L1 seviyesi işlenmeli");
        // Gecikme = L1 (4) + RAM (200)
        assertEquals(204, result.latencyCycles(), "gecikme L1 + RAM olmalı");
    }
}
