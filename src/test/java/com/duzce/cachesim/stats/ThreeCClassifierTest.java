package com.duzce.cachesim.stats;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.duzce.cachesim.core.HierarchyConfig;
import com.duzce.cachesim.core.MemoryHierarchy;
import com.duzce.cachesim.core.MissType;
import com.duzce.cachesim.core.Simulator;
import com.duzce.cachesim.experiment.SimulationSummary;
import com.duzce.cachesim.trace.BenchmarkCatalog;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 3C miss sınıflandırıcısının doğrulaması.
 *
 * <p>En kritik test {@link #fullyAssociativeHasNoConflictMisses()}: fully-associative
 * bir cache'te çakışma miss'i <b>tanım gereği</b> olamaz. Sıfırdan farklı bir sayı
 * çıkıyorsa sınıflandırıcı hatalıdır. Bu, sınıflandırmayı doğrulamanın en güvenilir
 * yoludur çünkü beklenen değeri simülasyona bakmadan biliyoruz.
 */
class ThreeCClassifierTest {

    @Test
    @DisplayName("Fully-associative cache'te çakışma miss'i SIFIR olmalı")
    void fullyAssociativeHasNoConflictMisses() {
        // 8 KB, 64 B blok → 128 satır. associativity = 128 → tek set = fully-associative
        HierarchyConfig config = HierarchyConfig.defaultConfig()
                .withBothL1(c -> c.withSize(8 * 1024).withAssociativity(128));

        MemoryHierarchy hierarchy = Simulator.runBatch(
                config, BenchmarkCatalog.CONFLICT_DEMO.source());
        SimulationSummary summary = SimulationSummary.from("fully-assoc", hierarchy);

        assertEquals(0, summary.conflictMisses(),
                "fully-associative cache'te çakışma miss'i olamaz — "
                        + "blok her yere girebildiği için 'yer vardı ama eşleme engelledi' "
                        + "durumu oluşamaz");
    }

    @Test
    @DisplayName("Çakışma senaryosu direct-mapped'te ağırlıklı ÇAKIŞMA üretmeli")
    void conflictDemoProducesConflictMisses() {
        HierarchyConfig config = HierarchyConfig.defaultConfig()
                .withBothL1(c -> c.withAssociativity(1));

        MemoryHierarchy hierarchy = Simulator.runBatch(
                config, BenchmarkCatalog.CONFLICT_DEMO.source());
        SimulationSummary summary = SimulationSummary.from("direct", hierarchy);

        assertEquals(MissType.CONFLICT, summary.dominantMissType(),
                "çakışma senaryosunda baskın miss türü ÇAKIŞMA olmalı");
        assertTrue(summary.conflictMisses() > summary.capacityMisses(),
                "çalışma kümesi 1 KB olduğu için kapasite sorunu olmamalı");
    }

    @Test
    @DisplayName("İlk kez dokunulan her blok ZORUNLU miss üretmeli")
    void firstTouchesAreCompulsory() {
        // Sıralı tarama: tek turda her blok bir kez getirilir.
        HierarchyConfig config = HierarchyConfig.defaultConfig();

        MemoryHierarchy hierarchy = Simulator.runBatch(
                config, BenchmarkCatalog.SEQUENTIAL_SCAN.source());
        SimulationSummary summary = SimulationSummary.from("sıralı", hierarchy);

        assertTrue(summary.compulsoryMisses() > 0, "zorunlu miss oluşmalı");
        assertEquals(summary.compulsoryMisses(), summary.classifiedMisses(),
                "cache'e sığan sıralı taramada tüm miss'ler zorunlu olmalı");
    }

    @Test
    @DisplayName("Associativity artırmak çakışma miss'lerini azaltmalı")
    void higherAssociativityReducesConflicts() {
        long conflictsAtOne = conflictsFor(1);
        long conflictsAtFour = conflictsFor(4);

        assertTrue(conflictsAtFour < conflictsAtOne,
                String.format("4-way (%d) direct-mapped'ten (%d) az çakışma üretmeli",
                        conflictsAtFour, conflictsAtOne));
        assertEquals(0, conflictsAtFour,
                "4 dizi 4-way'e sığdığı için çakışma tamamen kaybolmalı");
    }

    private long conflictsFor(int associativity) {
        HierarchyConfig config = HierarchyConfig.defaultConfig()
                .withBothL1(c -> c.withAssociativity(associativity));
        MemoryHierarchy hierarchy = Simulator.runBatch(
                config, BenchmarkCatalog.CONFLICT_DEMO.source());
        return SimulationSummary.from("x", hierarchy).conflictMisses();
    }
}
