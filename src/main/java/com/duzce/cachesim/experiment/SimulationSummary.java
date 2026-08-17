package com.duzce.cachesim.experiment;

import com.duzce.cachesim.core.MemoryHierarchy;
import com.duzce.cachesim.core.MissType;
import com.duzce.cachesim.stats.AmatCalculator;
import com.duzce.cachesim.stats.CacheStats;

/**
 * Tamamlanmış bir simülasyonun özeti — grafiklerin ve tabloların girdisi.
 *
 * <p>Bir koşum bittikten sonra hiyerarşinin içindeki bütün sayaçları taşımak yerine,
 * karşılaştırmada işe yarayan değerler bu değişmez kayda çıkarılır. Karşılaştırma
 * sekmesi bir liste dolusu {@code SimulationSummary} alır ve doğrudan çubuk grafiğe
 * çevirir; deney sekmesi ise süpürme sonuçlarını çizgi grafiğe döker.
 *
 * @param label            bu koşumu tanımlayan etiket — grafik ekseninde görünür
 * @param totalAccesses    işlenen CPU erişimi sayısı
 * @param l1HitRate        L1 (I+D birleşik) hit oranı [0,1]
 * @param l2HitRate        L2 yerel hit oranı [0,1]; L2 yoksa 0
 * @param amat             formülle hesaplanan ortalama erişim süresi (çevrim)
 * @param measuredAmat     simülasyonda gerçekten biriken ortalama süre (çevrim)
 * @param speedup          cache'siz duruma göre hızlanma katsayısı
 * @param compulsoryMisses zorunlu miss sayısı (L1 toplamı)
 * @param capacityMisses   kapasite miss sayısı (L1 toplamı)
 * @param conflictMisses   çakışma miss sayısı (L1 toplamı)
 * @param memoryReads      RAM'den getirilen blok sayısı
 * @param memoryWrites     RAM'e yazılan blok sayısı
 * @param l1TrafficDown    L1'in bir alt seviyeye gönderdiği toplam istek sayısı —
 *                         miss'ler, geri yazmalar, write-through iletimleri ve
 *                         prefetch getirmeleri dahil
 */
public record SimulationSummary(
        String label,
        long totalAccesses,
        double l1HitRate,
        double l2HitRate,
        double amat,
        double measuredAmat,
        double speedup,
        long compulsoryMisses,
        long capacityMisses,
        long conflictMisses,
        long memoryReads,
        long memoryWrites,
        long l1TrafficDown) {

    /** Koşumu tamamlamış bir hiyerarşiden özet çıkarır. */
    public static SimulationSummary from(String label, MemoryHierarchy hierarchy) {
        CacheStats l1i = hierarchy.l1Instruction().stats();
        CacheStats l1d = hierarchy.l1Data().stats();

        AmatCalculator amatCalc = AmatCalculator.from(hierarchy);

        double l2HitRate = hierarchy.l2() == null ? 0.0 : hierarchy.l2().stats().hitRate();

        return new SimulationSummary(
                label,
                hierarchy.totalAccesses(),
                hierarchy.combinedL1HitRate(),
                l2HitRate,
                amatCalc.amat(),
                hierarchy.measuredAmat(),
                amatCalc.speedup(),
                l1i.missTypeCount(MissType.COMPULSORY) + l1d.missTypeCount(MissType.COMPULSORY),
                l1i.missTypeCount(MissType.CAPACITY) + l1d.missTypeCount(MissType.CAPACITY),
                l1i.missTypeCount(MissType.CONFLICT) + l1d.missTypeCount(MissType.CONFLICT),
                hierarchy.mainMemory().reads(),
                hierarchy.mainMemory().writes(),
                measureL1TrafficDown(hierarchy));
    }

    /**
     * L1'in bir alt seviyeye gönderdiği toplam istek sayısı.
     *
     * <p>Bunu L1'in kendi sayaçlarından toplamak <b>yetersizdir</b>: write-through
     * iletimleri L1'de bir miss ya da geri yazma olarak görünmez, ama alt seviyeye
     * gerçek bir istek olarak gider. Doğru ölçü, bir alt seviyenin <i>aldığı</i>
     * istek sayısıdır — kaynağı ne olursa olsun hepsi oraya ulaşmıştır.
     *
     * <p>Write-back ile write-through arasındaki asıl fark bu sayıda ortaya çıkar.
     */
    private static long measureL1TrafficDown(MemoryHierarchy hierarchy) {
        if (hierarchy.l2() != null) {
            return hierarchy.l2().stats().accesses();
        }
        return hierarchy.mainMemory().totalAccesses();
    }

    /** L1 miss oranı [0,1] — grafiklerde en sık kullanılan değer. */
    public double l1MissRate() {
        return 1.0 - l1HitRate;
    }

    /** Yüzde olarak L1 miss oranı. */
    public double l1MissPercent() {
        return l1MissRate() * 100.0;
    }

    /** Yüzde olarak L1 hit oranı. */
    public double l1HitPercent() {
        return l1HitRate * 100.0;
    }

    /** Sınıflandırılmış toplam miss sayısı. */
    public long classifiedMisses() {
        return compulsoryMisses + capacityMisses + conflictMisses;
    }

    /** Toplam RAM trafiği (blok sayısı) — write-back/through farkının ölçüsü. */
    public long totalMemoryTraffic() {
        return memoryReads + memoryWrites;
    }

    /** Baskın miss türü — otomatik yorum satırı için. */
    public MissType dominantMissType() {
        if (classifiedMisses() == 0) {
            return MissType.NONE;
        }
        if (conflictMisses >= capacityMisses && conflictMisses >= compulsoryMisses) {
            return MissType.CONFLICT;
        }
        if (capacityMisses >= compulsoryMisses) {
            return MissType.CAPACITY;
        }
        return MissType.COMPULSORY;
    }

    /**
     * Simülatörün kendi sonucu hakkındaki otomatik yorumu.
     *
     * <p>Sunumda çok işe yarar: hoca "peki bu sonuç ne anlama geliyor?" diye
     * sorduğunda cevap zaten ekranda yazmaktadır.
     */
    public String automaticComment() {
        if (classifiedMisses() == 0) {
            return "Miss sınıflandırması kapalı veya hiç miss oluşmadı.";
        }
        long total = classifiedMisses();
        MissType dominant = dominantMissType();
        long count = switch (dominant) {
            case COMPULSORY -> compulsoryMisses;
            case CAPACITY -> capacityMisses;
            case CONFLICT -> conflictMisses;
            case NONE -> 0;
        };
        double percent = 100.0 * count / total;

        String advice = switch (dominant) {
            // Dikkat: "associativity artır" tek başına yazılamaz. İkinin kuvveti
            // adımlı erişimde way sayısını artırmak set sayısını azaltır, erişimler
            // yine aynı birkaç sete yığılır ve miss oranı düşmez — "2ⁿ Adım Tuzağı"
            // senaryosu tam olarak bunu gösterir. Bu yüzden veri düzeni de anılır.
            case CONFLICT -> "Associativity artırmak veya victim cache eklemek genelde "
                    + "işe yarar; erişim adımı ikinin kuvvetiyse asıl çözüm veri "
                    + "düzenini değiştirmektir (dizi padding'i).";
            case CAPACITY -> "Cache kapasitesini büyütmek gerekir; associativity artırmak işe yaramaz.";
            case COMPULSORY -> "Blok boyutunu büyütmek veya prefetcher açmak faydalı olur.";
            case NONE -> "";
        };
        return String.format("Miss'lerin %%%.0f'i %s türünde. %s",
                percent, dominant.turkishName().toUpperCase(), advice);
    }

    @Override
    public String toString() {
        return String.format("%s: hit %%%.2f, AMAT %.2f çevrim, %.1f× hızlanma",
                label, l1HitPercent(), amat, speedup);
    }
}
