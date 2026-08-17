package com.duzce.cachesim.core;

import com.duzce.cachesim.policy.ReplacementPolicy;
import com.duzce.cachesim.prefetch.NoPrefetcher;
import com.duzce.cachesim.prefetch.Prefetcher;
import com.duzce.cachesim.stats.CacheStats;
import java.util.ArrayList;
import java.util.List;

/**
 * Tek seviyeli bir cache — simülatörün kalbi.
 *
 * <p>Bu sınıf <b>tek başına</b> çalışır: alt seviyeyi bilmez, üst seviyeyi bilmez,
 * arayüzü hiç bilmez. Sadece "şu adrese eriştim, ne oldu?" sorusuna cevap verir.
 * Seviyeleri birbirine bağlamak {@link MemoryHierarchy} sınıfının işidir.
 *
 * <p><b>Erişim algoritması:</b>
 * <pre>
 *   1. Adresi tag / index / offset olarak böl
 *   2. index ile seti bul
 *   3. o setteki way'lerde tag ara
 *      ├─ bulundu  → HIT: satırı tazele, yazma ise dirty işaretle
 *      └─ bulunamadı → MISS:
 *           a) boş way var mı?      → oraya yerleştir
 *           b) yoksa politika kurban seçsin
 *              kurban kirliyse → geri yazma trafiği doğar
 *           c) yeni bloğu yerleştir
 *   4. prefetcher'a sor: başka blok getirilecek mi?
 * </pre>
 *
 * <p>Not: write miss'te blok her zaman getirilmez —
 * {@code NO_WRITE_ALLOCATE} politikasında yazma doğrudan alt seviyeye geçer.
 */
public class Cache {

    private final CacheConfig config;
    private final AddressDecoder decoder;
    private final CacheSet[] sets;
    private final ReplacementPolicy policy;
    private final CacheStats stats;

    /** Varsayılan olarak prefetching kapalıdır. */
    private Prefetcher prefetcher = new NoPrefetcher();

    /** Opsiyonel 3C sınıflandırıcı. Null ise miss'ler sınıflandırılmaz. */
    private MissClassifier missClassifier;

    /**
     * Simülasyon saati. Gerçek zaman değil, sadece "kaçıncı olay" sayacıdır;
     * LRU ve FIFO'nun karşılaştırdığı zaman damgaları buradan gelir.
     */
    private long clock;

    public Cache(CacheConfig config) {
        this.config = config;
        this.decoder = new AddressDecoder(config);
        this.stats = new CacheStats(config.name());

        this.sets = new CacheSet[config.setCount()];
        for (int i = 0; i < sets.length; i++) {
            sets[i] = new CacheSet(i, config.associativity());
        }

        this.policy = config.replacementType().create();
        this.policy.initialize(config.setCount(), config.associativity());
    }

    /**
     * Bir bellek erişimini bu cache üzerinde işler.
     *
     * @return erişimde ne olduğunun tam raporu
     */
    public CacheAccessResult access(MemoryAccess memoryAccess) {
        clock++;

        DecodedAddress decoded = decoder.decode(memoryAccess.address());
        CacheSet set = sets[decoded.setIndex()];
        long blockAddress = decoder.blockAddressOf(memoryAccess.address());

        int way = set.findWay(decoded.tag());
        boolean isHit = way >= 0;

        CacheAccessResult result = isHit
                ? handleHit(memoryAccess, decoded, set, way)
                : handleMiss(memoryAccess, decoded, set);

        // 3C sınıflandırma: hit'te de çağrılır, çünkü gölge yapının asıl cache ile
        // aynı adımda ilerlemesi gerekir.
        if (missClassifier != null) {
            MissType type = missClassifier.classify(blockAddress, isHit);
            if (!isHit) {
                result = result.withMissType(type);
            }
        }

        List<PrefetchEvent> prefetches = runPrefetcher(blockAddress, !isHit);
        if (!prefetches.isEmpty()) {
            result = result.withPrefetches(prefetches);
        }

        stats.record(result);
        return result;
    }

    /** Blok bulundu: satırı tazele, gerekiyorsa kirlet. */
    private CacheAccessResult handleHit(MemoryAccess memoryAccess, DecodedAddress decoded,
                                        CacheSet set, int way) {
        CacheLine line = set.line(way);
        line.touch(clock);
        policy.onAccess(set, way);

        if (memoryAccess.type().isWrite() && config.writePolicy().usesDirtyBit()) {
            line.markDirty();
        }

        // Bu satır prefetch ile gelmişti ve gerçekten kullanıldı → isabetli tahmin.
        if (line.wasPrefetched()) {
            stats.recordPrefetchUseful();
            line.clearPrefetchFlag();
        }

        return CacheAccessResult.hit(config.name(), memoryAccess, decoded, way);
    }

    /** Blok bulunamadı: allocate politikasına göre yerleştir veya atla. */
    private CacheAccessResult handleMiss(MemoryAccess memoryAccess, DecodedAddress decoded,
                                         CacheSet set) {
        boolean isWrite = memoryAccess.type().isWrite();
        boolean shouldAllocate = !isWrite || config.allocationPolicy().allocatesOnWriteMiss();

        if (!shouldAllocate) {
            // NO_WRITE_ALLOCATE: yazma doğrudan alt seviyeye gider, cache'e dokunulmaz.
            return new CacheAccessResult(config.name(), memoryAccess, decoded,
                    false, -1, false, null, List.of(), MissType.NONE);
        }

        InstallOutcome outcome = installBlock(set, decoded.tag(), false);

        if (isWrite && config.writePolicy().usesDirtyBit()) {
            set.line(outcome.way()).markDirty();
        }

        return new CacheAccessResult(config.name(), memoryAccess, decoded,
                false, outcome.way(), true, outcome.eviction(), List.of(), MissType.NONE);
    }

    /**
     * Bloğu sete yerleştirir; gerekirse kurban seçip atar.
     *
     * <p>Önce boş way aranır — boş yer varsa replacement politikasına hiç sorulmaz.
     * Politika ancak set tamamen doluyken devreye girer.
     */
    private InstallOutcome installBlock(CacheSet set, long tag, boolean byPrefetcher) {
        int way = set.findFreeWay();
        Eviction eviction = null;

        if (way < 0) {
            way = policy.selectVictim(set);
            CacheLine victim = set.line(way);
            long victimAddress = decoder.reconstructAddress(victim.getTag(), set.index());
            eviction = new Eviction(way, victim.getTag(), victimAddress, victim.isDirty());
        }

        set.install(way, tag, clock, byPrefetcher);
        policy.onAccess(set, way);

        return new InstallOutcome(way, eviction);
    }

    /**
     * Prefetcher'a danışır ve tahmin edilen blokları önceden getirir.
     *
     * <p>Getirilen her blok için bir {@link PrefetchEvent} üretilir. Hiyerarşi bu
     * olayları görüp alt seviyeye gerçek trafiği iletir — aksi hâlde prefetching
     * bedava görünür ve karşılaştırma yanıltıcı olur.
     *
     * @return üretilen prefetch olayları (boş olabilir)
     */
    private List<PrefetchEvent> runPrefetcher(long blockAddress, boolean wasMiss) {
        long[] predicted = prefetcher.onAccess(blockAddress, wasMiss);
        if (predicted.length == 0) {
            return List.of();
        }

        List<PrefetchEvent> events = new ArrayList<>(predicted.length);
        for (long predictedBlock : predicted) {
            if (predictedBlock < 0) {
                continue;
            }
            long address = decoder.baseAddressOfBlock(predictedBlock);
            DecodedAddress decodedPrefetch = decoder.decode(address);
            CacheSet set = sets[decodedPrefetch.setIndex()];

            // Zaten cache'teyse boşuna getirme.
            if (set.findWay(decodedPrefetch.tag()) >= 0) {
                continue;
            }

            clock++;
            InstallOutcome outcome = installBlock(set, decodedPrefetch.tag(), true);
            Eviction eviction = outcome.eviction();
            stats.recordPrefetchInstall(eviction != null, eviction != null && eviction.dirty());
            events.add(new PrefetchEvent(address, eviction));
        }
        return events;
    }

    /** Cache'i baştaki boş hâline döndürür. */
    public void reset() {
        for (CacheSet set : sets) {
            set.clear();
        }
        policy.reset();
        prefetcher.reset();
        stats.reset();
        clock = 0;
        if (missClassifier != null) {
            missClassifier.reset();
        }
    }

    // --- Erişimciler --------------------------------------------------------

    public CacheConfig config() {
        return config;
    }

    public AddressDecoder decoder() {
        return decoder;
    }

    public CacheStats stats() {
        return stats;
    }

    public ReplacementPolicy policy() {
        return policy;
    }

    /** Arayüzdeki cache ızgarasının okuduğu setler. */
    public CacheSet[] sets() {
        return sets;
    }

    public CacheSet set(int index) {
        return sets[index];
    }

    public Prefetcher prefetcher() {
        return prefetcher;
    }

    public void setPrefetcher(Prefetcher prefetcher) {
        this.prefetcher = prefetcher == null ? new NoPrefetcher() : prefetcher;
    }

    public void setMissClassifier(MissClassifier missClassifier) {
        this.missClassifier = missClassifier;
    }

    /** Cache'in doluluk oranı [0,1] — arayüzdeki gösterge için. */
    public double occupancy() {
        int valid = 0;
        for (CacheSet set : sets) {
            valid += set.validCount();
        }
        return (double) valid / config.lineCount();
    }

    @Override
    public String toString() {
        return config.toString();
    }

    /** {@link #installBlock} sonucunu taşıyan yardımcı kayıt. */
    private record InstallOutcome(int way, Eviction eviction) {
    }
}
