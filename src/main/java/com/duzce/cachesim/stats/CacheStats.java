package com.duzce.cachesim.stats;

import com.duzce.cachesim.core.AccessType;
import com.duzce.cachesim.core.CacheAccessResult;
import com.duzce.cachesim.core.MissType;
import java.util.EnumMap;
import java.util.Map;

/**
 * Tek bir cache seviyesinin sayaçları.
 *
 * <p>Simülatörün ürettiği bütün sayılar buradan gelir. Her cache kendi
 * {@code CacheStats} nesnesini tutar; hiyerarşi de bunları birleştirip
 * arayüzdeki tabloyu ve AMAT hesabını besler.
 */
public class CacheStats {

    private final String cacheName;

    private long accesses;
    private long hits;

    private long readAccesses;
    private long readHits;
    private long writeAccesses;
    private long writeHits;

    private long evictions;
    private long writeBacks;

    /** Alt seviyeye giden blok getirme isteği sayısı (miss + allocate). */
    private long fetchesFromBelow;

    private long prefetchesIssued;
    private long prefetchesUseful;

    private final Map<MissType, Long> missTypeCounts = new EnumMap<>(MissType.class);

    public CacheStats(String cacheName) {
        this.cacheName = cacheName;
        reset();
    }

    /** Bir erişim sonucunu sayaçlara işler. */
    public void record(CacheAccessResult result) {
        accesses++;

        AccessType type = result.access().type();
        boolean isWrite = type.isWrite();

        if (isWrite) {
            writeAccesses++;
        } else {
            readAccesses++;
        }

        if (result.hit()) {
            hits++;
            if (isWrite) {
                writeHits++;
            } else {
                readHits++;
            }
        } else {
            MissType missType = result.missType();
            if (missType.isMiss()) {
                missTypeCounts.merge(missType, 1L, Long::sum);
            }
        }

        if (result.installed()) {
            fetchesFromBelow++;
        }
        if (result.evicted()) {
            evictions++;
        }
        if (result.writeBack()) {
            writeBacks++;
        }
    }

    /**
     * Prefetcher bir bloğu önceden getirdi.
     *
     * <p>Prefetch bedava değildir: getirilen blok alt seviyeden trafik doğurur ve
     * set doluysa mevcut bir satırı kovar. Bu maliyetler burada sayaçlara işlenir
     * ki "prefetcher açık/kapalı" karşılaştırması dürüst olsun.
     *
     * @param evicted        yer açmak için bir satır atıldı mı?
     * @param dirtyWriteBack atılan satır kirli miydi?
     */
    public void recordPrefetchInstall(boolean evicted, boolean dirtyWriteBack) {
        prefetchesIssued++;
        fetchesFromBelow++;
        if (evicted) {
            evictions++;
        }
        if (dirtyWriteBack) {
            writeBacks++;
        }
    }

    /** Prefetch ile gelen bir bloğa gerçekten erişildi — isabetli prefetch. */
    public void recordPrefetchUseful() {
        prefetchesUseful++;
    }

    /** Tüm sayaçları sıfırlar. */
    public final void reset() {
        accesses = 0;
        hits = 0;
        readAccesses = 0;
        readHits = 0;
        writeAccesses = 0;
        writeHits = 0;
        evictions = 0;
        writeBacks = 0;
        fetchesFromBelow = 0;
        prefetchesIssued = 0;
        prefetchesUseful = 0;
        missTypeCounts.clear();
        for (MissType type : MissType.values()) {
            missTypeCounts.put(type, 0L);
        }
    }

    // --- Türetilmiş oranlar -------------------------------------------------

    public long misses() {
        return accesses - hits;
    }

    /** Hit oranı [0,1]. Hiç erişim yoksa 0. */
    public double hitRate() {
        return accesses == 0 ? 0.0 : (double) hits / accesses;
    }

    /** Miss oranı [0,1]. AMAT hesabının girdisi. */
    public double missRate() {
        return accesses == 0 ? 0.0 : (double) misses() / accesses;
    }

    public double readHitRate() {
        return readAccesses == 0 ? 0.0 : (double) readHits / readAccesses;
    }

    public double writeHitRate() {
        return writeAccesses == 0 ? 0.0 : (double) writeHits / writeAccesses;
    }

    /** Prefetch'lerin ne kadarı işe yaradı? Faydasız prefetch cache'i kirletir. */
    public double prefetchAccuracy() {
        return prefetchesIssued == 0 ? 0.0 : (double) prefetchesUseful / prefetchesIssued;
    }

    public long missTypeCount(MissType type) {
        return missTypeCounts.getOrDefault(type, 0L);
    }

    /** 3C sınıflandırması yapılmış toplam miss sayısı. */
    public long classifiedMisses() {
        return missTypeCount(MissType.COMPULSORY)
                + missTypeCount(MissType.CAPACITY)
                + missTypeCount(MissType.CONFLICT);
    }

    /**
     * Miss'ler içinde en baskın 3C türü — arayüzdeki otomatik yorum satırı bunu kullanır
     * ("Çakışma baskın → associativity artırılmalı").
     */
    public MissType dominantMissType() {
        MissType dominant = MissType.NONE;
        long best = 0;
        for (MissType type : new MissType[]{MissType.COMPULSORY, MissType.CAPACITY, MissType.CONFLICT}) {
            long count = missTypeCount(type);
            if (count > best) {
                best = count;
                dominant = type;
            }
        }
        return dominant;
    }

    // --- Erişimciler --------------------------------------------------------

    public String cacheName() {
        return cacheName;
    }

    public long accesses() {
        return accesses;
    }

    public long hits() {
        return hits;
    }

    public long readAccesses() {
        return readAccesses;
    }

    public long readHits() {
        return readHits;
    }

    public long writeAccesses() {
        return writeAccesses;
    }

    public long writeHits() {
        return writeHits;
    }

    public long evictions() {
        return evictions;
    }

    public long writeBacks() {
        return writeBacks;
    }

    public long fetchesFromBelow() {
        return fetchesFromBelow;
    }

    public long prefetchesIssued() {
        return prefetchesIssued;
    }

    public long prefetchesUseful() {
        return prefetchesUseful;
    }

    /**
     * Bu seviyenin alt seviyeye ürettiği toplam trafik (blok sayısı):
     * getirilen bloklar + geri yazılan bloklar.
     *
     * <p>Write-back ile write-through farkını gösteren sayı budur.
     */
    public long trafficToNextLevel() {
        return fetchesFromBelow + writeBacks;
    }

    @Override
    public String toString() {
        return String.format("%s: %d erişim, %d hit (%%%.2f), %d miss, %d writeback",
                cacheName, accesses, hits, hitRate() * 100, misses(), writeBacks);
    }
}
