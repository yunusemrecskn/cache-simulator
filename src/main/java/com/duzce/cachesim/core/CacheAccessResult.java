package com.duzce.cachesim.core;

import java.util.List;

/**
 * Tek bir cache seviyesinde bir erişime ne olduğunun raporu.
 *
 * <p>Arayüz ile motor arasındaki sözleşmenin yarısıdır: GUI bu nesneye bakıp
 * hangi hücreyi hangi renge boyayacağına karar verir, istatistik toplayıcı da
 * sayaçlarını buradan günceller. Motorun içini kimsenin bilmesi gerekmez.
 *
 * @param cacheName  hangi seviye ("L1-D", "L2", ...)
 * @param access     işlenen erişim
 * @param decoded    adresin bu seviyedeki ayrıştırması
 * @param hit        blok bu seviyede bulundu mu?
 * @param wayIndex   isabet eden ya da yerleştirilen way (-1 = hiçbiri)
 * @param installed  bu seviyeye yeni blok yerleştirildi mi?
 * @param eviction   yer açmak için atılan satır; atma olmadıysa {@code null}
 * @param prefetches bu erişimin tetiklediği prefetch'ler (alt seviyeye trafik doğurur)
 * @param missType   miss'in 3C sınıfı; hit ise {@link MissType#NONE}
 */
public record CacheAccessResult(
        String cacheName,
        MemoryAccess access,
        DecodedAddress decoded,
        boolean hit,
        int wayIndex,
        boolean installed,
        Eviction eviction,
        List<PrefetchEvent> prefetches,
        MissType missType) {

    public CacheAccessResult {
        prefetches = prefetches == null ? List.of() : List.copyOf(prefetches);
    }

    /** Miss oldu mu? */
    public boolean isMiss() {
        return !hit;
    }

    /** Yer açmak için bir satır atıldı mı? */
    public boolean evicted() {
        return eviction != null;
    }

    /** Atılan satır kirli miydi de alt seviyeye geri yazıldı mı? */
    public boolean writeBack() {
        return eviction != null && eviction.dirty();
    }

    /** Bu erişimde kaç blok önceden getirildi? */
    public int prefetchCount() {
        return prefetches.size();
    }

    /**
     * 3C sınıfı erişimden sonra hesaplandığı için, sınıflandırıcı sonucu bu
     * metotla iliştirir (record'lar değişmez olduğundan yeni kopya döner).
     */
    public CacheAccessResult withMissType(MissType newType) {
        return new CacheAccessResult(cacheName, access, decoded, hit, wayIndex,
                installed, eviction, prefetches, newType);
    }

    /** Prefetch'ler erişimden sonra çalıştığı için sonradan iliştirilir. */
    public CacheAccessResult withPrefetches(List<PrefetchEvent> newPrefetches) {
        return new CacheAccessResult(cacheName, access, decoded, hit, wayIndex,
                installed, eviction, newPrefetches, missType);
    }

    /** Hit sonucu üretmek için kolaylık metodu. */
    public static CacheAccessResult hit(String cacheName, MemoryAccess access,
                                        DecodedAddress decoded, int wayIndex) {
        return new CacheAccessResult(cacheName, access, decoded, true, wayIndex,
                false, null, List.of(), MissType.NONE);
    }

    /** Arayüzdeki erişim günlüğünde gösterilecek satır. */
    public String describe() {
        StringBuilder sb = new StringBuilder();
        sb.append(cacheName).append(": ").append(hit ? "HIT" : "MISS");
        if (!hit && missType.isMiss()) {
            sb.append(" (").append(missType.turkishName()).append(')');
        }
        if (evicted()) {
            sb.append(" | atıldı: set").append(decoded.setIndex()).append('/').append(eviction);
        }
        if (!prefetches.isEmpty()) {
            sb.append(" | prefetch: ").append(prefetches.size());
        }
        return sb.toString();
    }

    @Override
    public String toString() {
        return describe();
    }
}
