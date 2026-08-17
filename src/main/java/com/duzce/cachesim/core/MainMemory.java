package com.duzce.cachesim.core;

/**
 * Ana bellek (RAM) — hiyerarşinin sonu.
 *
 * <p>Cache değildir: kapasitesi sınırsız kabul edilir, her istek "hit" olur.
 * Tek işi <b>maliyeti</b> temsil etmektir. Bir erişim buraya kadar indiyse,
 * program yaklaşık 200 çevrim beklemiş demektir — cache'in var olma sebebi budur.
 *
 * <p>Sayaçları, hiyerarşinin ürettiği toplam bellek trafiğini ölçer. Write-back
 * ile write-through farkı en net burada görünür: aynı programda write-through
 * kat kat fazla yazma üretir.
 */
public class MainMemory {

    /** Tipik DRAM gecikmesi (çevrim). */
    public static final int DEFAULT_LATENCY_CYCLES = 200;

    private final int latencyCycles;

    private long reads;
    private long writes;

    public MainMemory() {
        this(DEFAULT_LATENCY_CYCLES);
    }

    public MainMemory(int latencyCycles) {
        if (latencyCycles < 0) {
            throw new IllegalArgumentException("Bellek gecikmesi negatif olamaz: " + latencyCycles);
        }
        this.latencyCycles = latencyCycles;
    }

    /** Üst seviyeden bir blok getirme isteği geldi. */
    public void recordRead() {
        reads++;
    }

    /** Üst seviyeden bir geri yazma veya doğrudan yazma geldi. */
    public void recordWrite() {
        writes++;
    }

    public void reset() {
        reads = 0;
        writes = 0;
    }

    public int latencyCycles() {
        return latencyCycles;
    }

    public long reads() {
        return reads;
    }

    public long writes() {
        return writes;
    }

    /** Toplam bellek trafiği (blok sayısı). */
    public long totalAccesses() {
        return reads + writes;
    }

    @Override
    public String toString() {
        return String.format("RAM (%d çevrim): %d okuma, %d yazma", latencyCycles, reads, writes);
    }
}
