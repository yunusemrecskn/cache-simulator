package com.duzce.cachesim.prefetch;

import java.util.function.Supplier;

/**
 * Seçilebilir prefetcher türleri — arayüzdeki açılır listeyi bu enum besler.
 *
 * <p>{@code ReplacementPolicyType} ile aynı gerekçe: yapılandırma türü tutar,
 * her cache kendi bağımsız nesnesini {@link #create()} ile üretir. Aksi hâlde
 * iki cache aynı stride durumunu paylaşır ve tahminler bozulurdu.
 */
public enum PrefetcherType {

    NONE(NoPrefetcher::new),
    NEXT_LINE(NextLinePrefetcher::new),
    STRIDE(StridePrefetcher::new);

    private final Supplier<Prefetcher> factory;

    PrefetcherType(Supplier<Prefetcher> factory) {
        this.factory = factory;
    }

    /** Bu türden yeni ve bağımsız bir prefetcher nesnesi üretir. */
    public Prefetcher create() {
        return factory.get();
    }

    public String turkishName() {
        return create().turkishName();
    }

    @Override
    public String toString() {
        return turkishName();
    }
}
