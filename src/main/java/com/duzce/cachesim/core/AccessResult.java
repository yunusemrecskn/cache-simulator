package com.duzce.cachesim.core;

import java.util.List;
import java.util.Optional;

/**
 * Bir CPU erişiminin <b>tüm hiyerarşi boyunca</b> ne olduğunun raporu.
 *
 * <p>Tek bir erişim birden fazla seviyeye dokunabilir:
 * <pre>
 *   CPU → L1-D MISS → L2 MISS → RAM
 *
 *   levelResults = [ L1-D(miss), L2(miss) ]
 *   servicedBy   = "RAM"
 *   latencyCycles = 4 + 12 + 200 = 216
 * </pre>
 *
 * <p>Arayüz bu nesneyi dinler: ızgarayı boyar, günlüğe satır ekler, sayaçları
 * günceller. Motor ile GUI arasındaki <b>tek sözleşme</b> budur.
 *
 * @param access        işlenen CPU erişimi
 * @param levelResults  dokunulan her cache seviyesinin sonucu (üstten alta)
 * @param servicedBy    isteği nihayetinde karşılayan seviye adı
 * @param latencyCycles bu erişimin toplam maliyeti (çevrim)
 * @param prefetchCount bu erişim sırasında tetiklenen prefetch sayısı
 */
public record AccessResult(
        MemoryAccess access,
        List<CacheAccessResult> levelResults,
        String servicedBy,
        int latencyCycles,
        int prefetchCount) {

    public AccessResult {
        levelResults = List.copyOf(levelResults);
    }

    /** İlk seviyede (L1) isabet oldu mu? Genel hit oranı bununla ölçülür. */
    public boolean isL1Hit() {
        return !levelResults.isEmpty() && levelResults.get(0).hit();
    }

    /** İlk seviyedeki sonuç — arayüzün canlı görselleştirmede kullandığı kayıt. */
    public CacheAccessResult firstLevel() {
        return levelResults.isEmpty() ? null : levelResults.get(0);
    }

    /** İlk seviyedeki miss'in 3C sınıfı. */
    public MissType missType() {
        CacheAccessResult first = firstLevel();
        return first == null ? MissType.NONE : first.missType();
    }

    /** Adı verilen seviyenin sonucunu bulur. */
    public Optional<CacheAccessResult> forLevel(String cacheName) {
        return levelResults.stream()
                .filter(r -> r.cacheName().equals(cacheName))
                .findFirst();
    }

    /** Bu erişim ana belleğe kadar indi mi? */
    public boolean reachedMainMemory() {
        return "RAM".equals(servicedBy);
    }

    /** Arayüzdeki "şu anki erişim" kutusunda gösterilecek özet. */
    public String describe() {
        CacheAccessResult first = firstLevel();
        if (first == null) {
            return access.describe();
        }
        String outcome = first.hit()
                ? "L1 HIT"
                : "L1 MISS → " + servicedBy + " tarafından karşılandı";
        return String.format("%s  →  %s  |  %s  |  %d çevrim",
                access.describe(), first.decoded().describe(), outcome, latencyCycles);
    }

    @Override
    public String toString() {
        return describe();
    }
}
