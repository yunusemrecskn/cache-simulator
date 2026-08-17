package com.duzce.cachesim.stats;

import com.duzce.cachesim.core.MemoryHierarchy;

/**
 * AMAT — Ortalama Bellek Erişim Süresi (Average Memory Access Time).
 *
 * <p>Simülatörün ürettiği <b>tek sayılık özet</b>. Hit oranı bir orandır; AMAT ise
 * "bu tasarım programı ne kadar hızlandırıyor?" sorusunun doğrudan cevabıdır.
 *
 * <h2>Formül</h2>
 * <pre>
 *   AMAT = L1_süresi + L1_miss_oranı × ( L2_süresi + L2_miss_oranı × RAM_süresi )
 * </pre>
 *
 * <p>Okunuşu: <i>"Her erişim en az L1 süresi kadar sürer. L1'de kaçırılan erişimler
 * ek olarak L2 süresini öder. L2'de de kaçırılanlar ayrıca RAM süresini öder."</i>
 *
 * <p>Dikkat: L2'nin miss oranı <b>yerel</b> oranıdır — yani L2'ye <i>gelen</i>
 * isteklerin ne kadarını kaçırdığıdır, toplam CPU erişimlerinin değil. Bu ayrım
 * ("local miss rate" ile "global miss rate") sınav sorusu olmaya çok müsaittir.
 *
 * <h2>Örnek</h2>
 * <pre>
 *   L1 = 4 çevrim,  L1 miss = %5
 *   L2 = 12 çevrim, L2 miss = %30
 *   RAM = 200 çevrim
 *
 *   AMAT = 4 + 0,05 × (12 + 0,30 × 200)
 *        = 4 + 0,05 × 72
 *        = 7,6 çevrim
 *
 *   Cache olmasaydı: 200 çevrim  →  HIZLANMA = 26 kat
 * </pre>
 *
 * <p>Bu sınıf hem sayıyı hem de <b>adım adım açılmış formül metnini</b> üretir;
 * arayüzdeki AMAT kutusu doğrudan bunu gösterir, böylece hocanın "bu sayı nereden
 * geliyor?" sorusunun cevabı ekranda durur.
 *
 * @param l1LatencyCycles  L1 hit süresi
 * @param l1MissRate       L1 miss oranı [0,1]
 * @param l2LatencyCycles  L2 hit süresi (L2 yoksa 0)
 * @param l2MissRate       L2 yerel miss oranı [0,1] (L2 yoksa 1)
 * @param memoryLatency    RAM süresi
 * @param hasL2            hiyerarşide L2 var mı?
 */
public record AmatCalculator(
        int l1LatencyCycles,
        double l1MissRate,
        int l2LatencyCycles,
        double l2MissRate,
        int memoryLatency,
        boolean hasL2) {

    /** Çalıştırılmış bir hiyerarşiden AMAT hesaplayıcısı üretir. */
    public static AmatCalculator from(MemoryHierarchy hierarchy) {
        // L1-I ve L1-D birleştirilir: CPU açısından ikisi de "birinci seviye"dir.
        long l1Accesses = hierarchy.l1Instruction().stats().accesses()
                + hierarchy.l1Data().stats().accesses();
        long l1Misses = hierarchy.l1Instruction().stats().misses()
                + hierarchy.l1Data().stats().misses();
        double l1MissRate = l1Accesses == 0 ? 0.0 : (double) l1Misses / l1Accesses;

        boolean hasL2 = hierarchy.l2() != null;
        int l2Latency = hasL2 ? hierarchy.l2().config().latencyCycles() : 0;
        double l2MissRate = hasL2 ? hierarchy.l2().stats().missRate() : 1.0;

        return new AmatCalculator(
                hierarchy.l1Data().config().latencyCycles(),
                l1MissRate,
                l2Latency,
                l2MissRate,
                hierarchy.mainMemory().latencyCycles(),
                hasL2);
    }

    /** Formülle hesaplanan AMAT (çevrim). */
    public double amat() {
        double missPenalty = hasL2
                ? l2LatencyCycles + l2MissRate * memoryLatency
                : memoryLatency;
        return l1LatencyCycles + l1MissRate * missPenalty;
    }

    /** Cache hiç olmasaydı her erişim kaç çevrim sürerdi? */
    public int amatWithoutCache() {
        return memoryLatency;
    }

    /** Cache sayesinde kaç kat hızlanma elde edildi? */
    public double speedup() {
        double amat = amat();
        return amat <= 0 ? 0.0 : memoryLatency / amat;
    }

    /** L1 miss'lerinin ortalama cezası (çevrim). */
    public double missPenalty() {
        return hasL2
                ? l2LatencyCycles + l2MissRate * memoryLatency
                : memoryLatency;
    }

    /**
     * Formülün sembolik hâli — arayüzde ilk satır olarak gösterilir.
     */
    public String formulaTemplate() {
        return hasL2
                ? "AMAT = L1 + L1_miss × ( L2 + L2_miss × RAM )"
                : "AMAT = L1 + L1_miss × RAM";
    }

    /**
     * Formülün sayılar yerine konmuş hâli — hocanın "bu sayı nereden geliyor?"
     * sorusunun ekrandaki cevabı.
     */
    public String formulaWithNumbers() {
        if (hasL2) {
            return String.format("AMAT = %d + %.4f × ( %d + %.4f × %d )",
                    l1LatencyCycles, l1MissRate, l2LatencyCycles, l2MissRate, memoryLatency);
        }
        return String.format("AMAT = %d + %.4f × %d",
                l1LatencyCycles, l1MissRate, memoryLatency);
    }

    /** Ara adım: parantez içi sadeleştirilmiş hâl. */
    public String formulaSimplified() {
        return String.format("     = %d + %.4f × %.2f", l1LatencyCycles, l1MissRate, missPenalty());
    }

    /** Son satır: sonuç. */
    public String formulaResult() {
        return String.format("     = %.2f çevrim", amat());
    }

    /** Arayüzdeki AMAT kutusunun tamamı — dört satır hâlinde. */
    public String fullExplanation() {
        return String.join(System.lineSeparator(),
                formulaTemplate(),
                formulaWithNumbers(),
                formulaSimplified(),
                formulaResult(),
                "",
                String.format("Cache'siz olsaydı : %d çevrim", amatWithoutCache()),
                String.format("HIZLANMA         : %.1f kat", speedup()));
    }

    @Override
    public String toString() {
        return String.format("AMAT = %.2f çevrim (%.1f kat hızlanma)", amat(), speedup());
    }
}
