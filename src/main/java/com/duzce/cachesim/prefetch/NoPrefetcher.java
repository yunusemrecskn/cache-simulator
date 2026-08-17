package com.duzce.cachesim.prefetch;

/**
 * Prefetching kapalı — karşılaştırma için temel (baseline) durum.
 *
 * <p>"Prefetcher açık/kapalı" demosunda bu sınıf kapalı tarafı temsil eder.
 */
public class NoPrefetcher implements Prefetcher {

    @Override
    public String turkishName() {
        return "Kapalı";
    }

    @Override
    public long[] onAccess(long blockAddress, boolean wasMiss) {
        return NONE;
    }

    @Override
    public String explanation() {
        return "Prefetching devre dışı. Bloklar yalnızca istendiklerinde getirilir.";
    }
}
