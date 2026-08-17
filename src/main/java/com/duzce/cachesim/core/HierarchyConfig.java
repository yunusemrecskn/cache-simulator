package com.duzce.cachesim.core;

import com.duzce.cachesim.prefetch.PrefetcherType;

/**
 * Tüm bellek hiyerarşisinin yapılandırması.
 *
 * <pre>
 *   CPU ──┬── L1-I (komut) ──┐
 *         └── L1-D (veri)  ──┴── L2 (birleşik) ── RAM
 * </pre>
 *
 * <p><b>L1 neden ikiye ayrık?</b> İşlemci aynı çevrimde hem bir komut okumak hem
 * de o komutun ihtiyaç duyduğu veriye erişmek ister. Tek bir cache bu iki isteği
 * aynı anda karşılayamaz (yapısal tehlike). Ayrık L1'ler bunu çözer. L2'de böyle
 * bir baskı olmadığı için birleşiktir.
 *
 * @param l1Instruction     komut cache'i
 * @param l1Data            veri cache'i
 * @param l2                birleşik L2; {@code null} ise L1'den doğrudan RAM'e inilir
 * @param mainMemoryLatency RAM gecikmesi (çevrim)
 * @param prefetcherType    L1-D üzerinde çalışacak prefetcher
 * @param enableThreeC      3C miss sınıflandırması açık mı? (simülasyonu yavaşlatır)
 */
public record HierarchyConfig(
        CacheConfig l1Instruction,
        CacheConfig l1Data,
        CacheConfig l2,
        int mainMemoryLatency,
        PrefetcherType prefetcherType,
        boolean enableThreeC) {

    public HierarchyConfig {
        if (l1Instruction == null || l1Data == null) {
            throw new IllegalArgumentException("L1 cache'leri null olamaz");
        }
        if (mainMemoryLatency < 0) {
            throw new IllegalArgumentException("RAM gecikmesi negatif olamaz");
        }
        if (prefetcherType == null) {
            prefetcherType = PrefetcherType.NONE;
        }
    }

    /** L2 seviyesi etkin mi? */
    public boolean hasL2() {
        return l2 != null;
    }

    /** Varsayılan yapılandırma: 32 KB ayrık L1 + 256 KB L2 + 200 çevrim RAM. */
    public static HierarchyConfig defaultConfig() {
        return new HierarchyConfig(
                CacheConfig.defaultL1Instruction(),
                CacheConfig.defaultL1Data(),
                CacheConfig.defaultL2(),
                MainMemory.DEFAULT_LATENCY_CYCLES,
                PrefetcherType.NONE,
                true);
    }

    /** Tek seviyeli sade yapılandırma — ders anlatımı ve testler için. */
    public static HierarchyConfig singleLevel(CacheConfig l1) {
        return new HierarchyConfig(
                l1.withName("L1-I"),
                l1.withName("L1-D"),
                null,
                MainMemory.DEFAULT_LATENCY_CYCLES,
                PrefetcherType.NONE,
                true);
    }

    // --- Değiştirilmiş kopyalar (deney süpürmeleri için) --------------------

    public HierarchyConfig withL1Data(CacheConfig newL1Data) {
        return new HierarchyConfig(l1Instruction, newL1Data, l2,
                mainMemoryLatency, prefetcherType, enableThreeC);
    }

    public HierarchyConfig withL1Instruction(CacheConfig newL1Instruction) {
        return new HierarchyConfig(newL1Instruction, l1Data, l2,
                mainMemoryLatency, prefetcherType, enableThreeC);
    }

    public HierarchyConfig withL2(CacheConfig newL2) {
        return new HierarchyConfig(l1Instruction, l1Data, newL2,
                mainMemoryLatency, prefetcherType, enableThreeC);
    }

    public HierarchyConfig withPrefetcher(PrefetcherType newType) {
        return new HierarchyConfig(l1Instruction, l1Data, l2,
                mainMemoryLatency, newType, enableThreeC);
    }

    public HierarchyConfig withThreeC(boolean enabled) {
        return new HierarchyConfig(l1Instruction, l1Data, l2,
                mainMemoryLatency, prefetcherType, enabled);
    }

    public HierarchyConfig withMainMemoryLatency(int cycles) {
        return new HierarchyConfig(l1Instruction, l1Data, l2,
                cycles, prefetcherType, enableThreeC);
    }

    /**
     * Aynı değişikliği hem L1-I hem L1-D üzerinde uygular —
     * deney süpürmelerinde iki seviyeyi birlikte değiştirmek için.
     */
    public HierarchyConfig withBothL1(java.util.function.UnaryOperator<CacheConfig> change) {
        return new HierarchyConfig(
                change.apply(l1Instruction).withName("L1-I"),
                change.apply(l1Data).withName("L1-D"),
                l2, mainMemoryLatency, prefetcherType, enableThreeC);
    }

    /** Arayüzde ve raporda gösterilecek tek satırlık özet. */
    public String shortDescription() {
        StringBuilder sb = new StringBuilder();
        sb.append("L1: ").append(l1Data.shortDescription());
        if (hasL2()) {
            sb.append("  |  L2: ").append(l2.shortDescription());
        } else {
            sb.append("  |  L2 yok");
        }
        sb.append("  |  RAM: ").append(mainMemoryLatency).append(" çevrim");
        if (prefetcherType != PrefetcherType.NONE) {
            sb.append("  |  Prefetch: ").append(prefetcherType.turkishName());
        }
        return sb.toString();
    }
}
