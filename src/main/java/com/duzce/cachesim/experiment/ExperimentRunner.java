package com.duzce.cachesim.experiment;

import com.duzce.cachesim.core.CacheConfig;
import com.duzce.cachesim.core.HierarchyConfig;
import com.duzce.cachesim.core.MemoryHierarchy;
import com.duzce.cachesim.core.Simulator;
import com.duzce.cachesim.policy.AllocationPolicy;
import com.duzce.cachesim.policy.ReplacementPolicyType;
import com.duzce.cachesim.policy.WritePolicy;
import com.duzce.cachesim.prefetch.PrefetcherType;
import com.duzce.cachesim.trace.TraceSource;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * Deney süpürmelerini koşturan motor.
 *
 * <p>Tek bir parametreyi bir dizi değer boyunca değiştirir, her değer için
 * <b>aynı trace'i baştan</b> koşturur ve sonuçları toplar. Diğer tüm parametreler
 * sabit kalır — böylece grafikteki değişimin tek sebebi süpürülen değişkendir.
 *
 * <p>Aynı trace'in tekrar tekrar kullanılabilmesi, erişimlerin bellekte liste
 * hâlinde tutulması sayesinde bedavadır.
 *
 * <p>Uzun süren süpürmelerde arayüzün donmaması için {@link #setProgressListener}
 * ile ilerleme bildirilebilir; GUI bunu arka planda çalıştırıp ilerleme çubuğunu
 * günceller.
 */
public class ExperimentRunner {

    /** Associativity süpürmesinde denenecek değerler. */
    private static final int[] ASSOCIATIVITY_VALUES = {1, 2, 4, 8, 16};

    /**
     * Blok boyutu süpürmesinde denenecek değerler (bayt).
     *
     * <p>Aralık kasten 1024'e kadar uzatılmıştır: U eğrisinin yükselen kolu ancak
     * bloklar çok büyüyüp cache'teki blok sayısı azaldığında görünür.
     */
    private static final int[] BLOCK_SIZE_VALUES = {8, 16, 32, 64, 128, 256, 512, 1024};

    /** Cache boyutu süpürmesinde denenecek değerler (bayt). */
    private static final int[] CACHE_SIZE_VALUES = {
            1024, 2 * 1024, 4 * 1024, 8 * 1024, 16 * 1024,
            32 * 1024, 64 * 1024, 128 * 1024, 256 * 1024
    };

    private BiConsumer<Integer, Integer> progressListener;

    /**
     * İlerleme bildirimi ayarlar: {@code (tamamlanan, toplam)}.
     * Uzun süpürmelerde arayüzdeki ilerleme çubuğunu besler.
     */
    public void setProgressListener(BiConsumer<Integer, Integer> listener) {
        this.progressListener = listener;
    }

    /**
     * Bir süpürme koşturur.
     *
     * @param base  değiştirilmeyen parametreleri sağlayan temel yapılandırma
     * @param trace tüm koşumlarda kullanılacak erişim listesi
     * @param type  süpürülecek değişken
     * @return her nokta için bir özet, süpürme sırasına göre
     */
    public List<SimulationSummary> sweep(HierarchyConfig base, TraceSource trace, SweepType type) {
        Map<String, HierarchyConfig> points = buildSweepPoints(base, type);
        List<SimulationSummary> results = new ArrayList<>(points.size());

        int done = 0;
        int total = points.size();
        notifyProgress(done, total);

        for (Map.Entry<String, HierarchyConfig> entry : points.entrySet()) {
            MemoryHierarchy hierarchy = Simulator.runBatch(entry.getValue(), trace);
            results.add(SimulationSummary.from(entry.getKey(), hierarchy));
            notifyProgress(++done, total);
        }
        return results;
    }

    /**
     * Elle tanımlanmış birden çok yapılandırmayı aynı trace üzerinde koşturur.
     * Karşılaştırma sekmesi bunu kullanır.
     *
     * @param configs etiket → yapılandırma (sıra korunur)
     */
    public List<SimulationSummary> compare(Map<String, HierarchyConfig> configs, TraceSource trace) {
        List<SimulationSummary> results = new ArrayList<>(configs.size());

        int done = 0;
        int total = configs.size();
        notifyProgress(done, total);

        for (Map.Entry<String, HierarchyConfig> entry : configs.entrySet()) {
            MemoryHierarchy hierarchy = Simulator.runBatch(entry.getValue(), trace);
            results.add(SimulationSummary.from(entry.getKey(), hierarchy));
            notifyProgress(++done, total);
        }
        return results;
    }

    /**
     * Süpürmenin her noktası için etiket ve yapılandırma üretir.
     *
     * <p>Geçersiz kombinasyonlar (örneğin associativity'nin satır sayısını aşması)
     * sessizce atlanır — {@code CacheConfig} zaten doğrulama yapar, burada sadece
     * yakalayıp o noktayı listeye almayız.
     */
    private Map<String, HierarchyConfig> buildSweepPoints(HierarchyConfig base, SweepType type) {
        Map<String, HierarchyConfig> points = new LinkedHashMap<>();

        switch (type) {
            case ASSOCIATIVITY -> {
                for (int assoc : ASSOCIATIVITY_VALUES) {
                    String label = assoc == 1 ? "direct" : assoc + "-way";
                    addIfValid(points, label, () -> base.withBothL1(c -> c.withAssociativity(assoc)));
                }
            }
            case BLOCK_SIZE -> {
                for (int blockSize : BLOCK_SIZE_VALUES) {
                    addIfValid(points, blockSize + " B",
                            () -> base.withBothL1(c -> c.withBlockSize(blockSize)));
                }
            }
            case CACHE_SIZE -> {
                for (int size : CACHE_SIZE_VALUES) {
                    addIfValid(points, CacheConfig.formatBytes(size),
                            () -> base.withBothL1(c -> c.withSize(size)));
                }
            }
            case REPLACEMENT_POLICY -> {
                for (ReplacementPolicyType policy : ReplacementPolicyType.values()) {
                    addIfValid(points, policy.name(),
                            () -> base.withBothL1(c -> c.withReplacementType(policy)));
                }
            }
            case WRITE_POLICY -> {
                addIfValid(points, "WB + Alloc", () -> base.withBothL1(c -> c
                        .withWritePolicy(WritePolicy.WRITE_BACK)
                        .withAllocationPolicy(AllocationPolicy.WRITE_ALLOCATE)));
                addIfValid(points, "WB + NoAlloc", () -> base.withBothL1(c -> c
                        .withWritePolicy(WritePolicy.WRITE_BACK)
                        .withAllocationPolicy(AllocationPolicy.NO_WRITE_ALLOCATE)));
                addIfValid(points, "WT + Alloc", () -> base.withBothL1(c -> c
                        .withWritePolicy(WritePolicy.WRITE_THROUGH)
                        .withAllocationPolicy(AllocationPolicy.WRITE_ALLOCATE)));
                addIfValid(points, "WT + NoAlloc", () -> base.withBothL1(c -> c
                        .withWritePolicy(WritePolicy.WRITE_THROUGH)
                        .withAllocationPolicy(AllocationPolicy.NO_WRITE_ALLOCATE)));
            }
            case PREFETCHER -> {
                for (PrefetcherType prefetcher : PrefetcherType.values()) {
                    addIfValid(points, prefetcher.turkishName(),
                            () -> base.withPrefetcher(prefetcher));
                }
            }
        }
        return points;
    }

    /** Yapılandırma geçerliyse listeye ekler; değilse o noktayı atlar. */
    private void addIfValid(Map<String, HierarchyConfig> points, String label,
                            java.util.function.Supplier<HierarchyConfig> supplier) {
        try {
            points.put(label, supplier.get());
        } catch (IllegalArgumentException e) {
            // Geçersiz kombinasyon (örn. associativity > satır sayısı) — bu nokta atlanır.
        }
    }

    private void notifyProgress(int done, int total) {
        if (progressListener != null) {
            progressListener.accept(done, total);
        }
    }
}
