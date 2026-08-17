package com.duzce.cachesim.policy;

import java.util.function.Supplier;

/**
 * Seçilebilir replacement politikaları — arayüzdeki açılır listeyi bu enum besler.
 *
 * <p>Yapılandırma nesnesi ({@code CacheConfig}) politikanın <b>türünü</b> tutar,
 * nesnesini değil. Böylece aynı yapılandırma birden çok cache kurmakta
 * kullanılabilir ve her cache kendi politika nesnesini (kendi iç durumuyla)
 * {@link #create()} ile üretir. Aksi hâlde iki cache aynı PLRU bitlerini
 * paylaşır ve sonuçlar bozulurdu.
 */
public enum ReplacementPolicyType {

    LRU(LruPolicy::new),
    FIFO(FifoPolicy::new),
    RANDOM(RandomPolicy::new),
    LFU(LfuPolicy::new),
    PLRU(PlruPolicy::new);

    private final Supplier<ReplacementPolicy> factory;

    ReplacementPolicyType(Supplier<ReplacementPolicy> factory) {
        this.factory = factory;
    }

    /** Bu türden yeni ve bağımsız bir politika nesnesi üretir. */
    public ReplacementPolicy create() {
        return factory.get();
    }

    /** Arayüzde gösterilecek Türkçe ad. */
    public String turkishName() {
        return create().turkishName();
    }

    @Override
    public String toString() {
        return turkishName();
    }
}
