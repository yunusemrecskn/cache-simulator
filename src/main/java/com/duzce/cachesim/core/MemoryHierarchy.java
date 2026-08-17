package com.duzce.cachesim.core;

import com.duzce.cachesim.policy.WritePolicy;
import com.duzce.cachesim.stats.ThreeCClassifier;
import java.util.ArrayList;
import java.util.List;

/**
 * Cache seviyelerini birbirine bağlayan orkestratör.
 *
 * <pre>
 *   CPU ──┬── L1-I ──┐
 *         └── L1-D ──┴── L2 ── RAM
 * </pre>
 *
 * <p>{@link Cache} tek başına "bende var mı?" sorusunu cevaplar; seviyeler arası
 * trafiği yöneten bu sınıftır:
 *
 * <ul>
 *   <li><b>Miss zinciri:</b> L1'de bulunamayan blok L2'de aranır, orada da yoksa RAM'e inilir.</li>
 *   <li><b>Geri yazma (writeback):</b> Bir seviyede kirli satır atılırsa, alt seviyeye yazma gider.</li>
 *   <li><b>Write-through:</b> Yazma politikası doğrudan yazma ise, her yazma alt seviyeye de iletilir.</li>
 *   <li><b>No-write-allocate:</b> Cache'e alınmayan yazma doğrudan alt seviyeye geçer.</li>
 * </ul>
 *
 * <p><b>Gecikme modeli:</b> Toplam gecikme yalnızca <i>kritik yol</i> üzerinden
 * hesaplanır — yani isteği karşılamak için inilen seviyelerin gecikmeleri toplanır.
 * Geri yazmalar ve write-through yazmaları trafiğe sayılır ama gecikmeye eklenmez;
 * gerçek işlemcilerde bunlar yazma tamponu (write buffer) sayesinde kritik yolun
 * dışında kalır. Ders kitaplarındaki AMAT tanımı da bu varsayımı kullanır.
 */
public class MemoryHierarchy {

    private final HierarchyConfig config;

    private final Cache l1Instruction;
    private final Cache l1Data;
    private final Cache l2;          // null olabilir
    private final MainMemory mainMemory;

    /** İşlenen toplam CPU erişimi sayısı. */
    private long totalAccesses;

    /** İşlenen erişimlerin toplam gecikmesi — ölçülen gerçek AMAT için. */
    private long totalCycles;

    public MemoryHierarchy(HierarchyConfig config) {
        this.config = config;

        this.l1Instruction = new Cache(config.l1Instruction());
        this.l1Data = new Cache(config.l1Data());
        this.l2 = config.hasL2() ? new Cache(config.l2()) : null;
        this.mainMemory = new MainMemory(config.mainMemoryLatency());

        // Prefetcher yalnızca L1-D üzerinde çalışır: veri erişim desenleri
        // tahmin edilebilir, komut akışı ise zaten büyük ölçüde sıralıdır.
        l1Data.setPrefetcher(config.prefetcherType().create());

        if (config.enableThreeC()) {
            l1Data.setMissClassifier(new ThreeCClassifier(config.l1Data()));
            l1Instruction.setMissClassifier(new ThreeCClassifier(config.l1Instruction()));
        }
    }

    /**
     * Bir CPU erişimini tüm hiyerarşi boyunca işler.
     *
     * @return erişimin her seviyedeki sonucunu ve toplam maliyetini içeren rapor
     */
    public AccessResult access(MemoryAccess request) {
        totalAccesses++;

        List<CacheAccessResult> levelResults = new ArrayList<>(3);
        int latency = 0;
        int prefetchCount = 0;

        // --- 1. seviye: komut mu veri mi? ---
        Cache l1 = request.type().isInstruction() ? l1Instruction : l1Data;

        CacheAccessResult l1Result = l1.access(request);
        levelResults.add(l1Result);
        latency += l1.config().latencyCycles();
        prefetchCount += l1Result.prefetchCount();
        forwardSideTraffic(l1, l1Result, request);

        if (l1Result.hit()) {
            return finish(request, levelResults, l1.config().name(), latency, prefetchCount);
        }

        // --- 2. seviye: L2 (varsa) ---
        if (l2 != null) {
            // L1'in kaçırdığı bloğu getirmek için L2'ye okuma isteği gider.
            MemoryAccess fetch = new MemoryAccess(request.address(), AccessType.READ, request.size());

            CacheAccessResult l2Result = l2.access(fetch);
            levelResults.add(l2Result);
            latency += l2.config().latencyCycles();
            prefetchCount += l2Result.prefetchCount();
            forwardSideTraffic(l2, l2Result, fetch);

            if (l2Result.hit()) {
                return finish(request, levelResults, l2.config().name(), latency, prefetchCount);
            }
        }

        // --- Son durak: RAM ---
        latency += mainMemory.latencyCycles();
        mainMemory.recordRead();
        return finish(request, levelResults, "RAM", latency, prefetchCount);
    }

    private AccessResult finish(MemoryAccess request, List<CacheAccessResult> levelResults,
                                String servicedBy, int latency, int prefetchCount) {
        totalCycles += latency;
        return new AccessResult(request, levelResults, servicedBy, latency, prefetchCount);
    }

    /**
     * Bir seviyedeki erişimin alt seviyeye doğurduğu <b>yan trafiği</b> iletir.
     *
     * <p>Bu trafik erişimin kendisi değildir; onun yan etkisidir:
     * <ol>
     *   <li>Kirli bir satır atıldıysa içeriği alt seviyeye geri yazılmalı</li>
     *   <li>Write-through politikasında her yazma alt seviyeye de gitmeli</li>
     *   <li>No-write-allocate'te cache'e alınmayan yazma alt seviyeye geçmeli</li>
     * </ol>
     */
    private void forwardSideTraffic(Cache cache, CacheAccessResult result, MemoryAccess request) {
        // 1. Kirli satır atıldı → geri yazma
        if (result.writeBack()) {
            writeToNextLevel(cache, result.eviction().blockAddress());
        }

        // 2 ve 3: yazma isteğinin alt seviyeye iletilmesi.
        // else-if kullanılıyor ki write-through + no-write-allocate birleşiminde
        // aynı yazma iki kez sayılmasın.
        if (request.type().isWrite()) {
            if (cache.config().writePolicy() == WritePolicy.WRITE_THROUGH) {
                writeToNextLevel(cache, request.address());
            } else if (result.isMiss() && !result.installed()) {
                writeToNextLevel(cache, request.address());
            }
        }

        // 4. Prefetch edilen her blok alt seviyeden gerçekten getirilmelidir.
        //    Bu iletilmezse prefetching bedava görünür ve "açık/kapalı"
        //    karşılaştırması yanıltıcı olur.
        for (PrefetchEvent prefetch : result.prefetches()) {
            if (prefetch.causedWriteBack()) {
                writeToNextLevel(cache, prefetch.eviction().blockAddress());
            }
            fetchFromNextLevel(cache, prefetch.blockAddress());
        }
    }

    /** Bir blok getirme isteğini verilen seviyenin altındaki seviyeye iletir. */
    private void fetchFromNextLevel(Cache from, long address) {
        Cache next = nextLevelOf(from);

        if (next == null) {
            mainMemory.recordRead();
            return;
        }

        MemoryAccess fetch = new MemoryAccess(address, AccessType.READ, 1);
        CacheAccessResult result = next.access(fetch);
        forwardSideTraffic(next, result, fetch);
        fillFromBelowIfNeeded(next, result, address);
    }

    /**
     * Bir seviye kaçırıp bloğu kendine yerleştirdiyse, o blok bir alt seviyeden
     * gerçekten getirilmelidir.
     *
     * <p>Talep yolunda ({@link #access}) bu zincir zaten açıkça yürünür. Ama yan
     * trafik yollarında (geri yazma, write-through, prefetch) zincirin devamını
     * burada takip etmek gerekir; aksi hâlde bir L2 miss'i ana belleğe hiç ulaşmaz
     * ve RAM okuma sayısı gerçekte olması gerekenden az çıkar.
     */
    private void fillFromBelowIfNeeded(Cache cache, CacheAccessResult result, long address) {
        if (result.isMiss() && result.installed()) {
            fetchFromNextLevel(cache, address);
        }
    }

    /** Bir yazmayı verilen seviyenin altındaki seviyeye iletir. */
    private void writeToNextLevel(Cache from, long address) {
        Cache next = nextLevelOf(from);

        if (next == null) {
            mainMemory.recordWrite();
            return;
        }

        MemoryAccess write = new MemoryAccess(address, AccessType.WRITE, 1);
        CacheAccessResult result = next.access(write);
        // Alt seviye de kendi yan trafiğini doğurabilir (örn. L2'den RAM'e geri yazma).
        // Zincir RAM'de sonlandığı için özyineleme sınırlıdır.
        forwardSideTraffic(next, result, write);
        // Write-allocate ile yazma kaçırıldıysa blok önce getirilmelidir.
        fillFromBelowIfNeeded(next, result, address);
    }

    /** Verilen cache'in bir altındaki seviye; RAM'e ulaşıldıysa {@code null}. */
    private Cache nextLevelOf(Cache cache) {
        if (cache == l1Instruction || cache == l1Data) {
            return l2;
        }
        return null;
    }

    /** Tüm seviyeleri ve sayaçları baştaki hâline döndürür. */
    public void reset() {
        l1Instruction.reset();
        l1Data.reset();
        if (l2 != null) {
            l2.reset();
        }
        mainMemory.reset();
        totalAccesses = 0;
        totalCycles = 0;
    }

    // --- AMAT ---------------------------------------------------------------

    /**
     * Ölçülen ortalama bellek erişim süresi (çevrim/erişim).
     *
     * <p>Formülle hesaplanan değil, simülasyonda gerçekten biriken gecikmenin
     * erişim sayısına bölümüdür. {@link com.duzce.cachesim.stats.AmatCalculator}
     * formül üzerinden hesaplar; ikisinin birbirine çok yakın çıkması motorun
     * doğru çalıştığının işaretidir.
     */
    public double measuredAmat() {
        return totalAccesses == 0 ? 0.0 : (double) totalCycles / totalAccesses;
    }

    /** Cache hiç olmasaydı her erişim kaç çevrim sürerdi? */
    public int amatWithoutCache() {
        return mainMemory.latencyCycles();
    }

    /** Cache sayesinde elde edilen hızlanma katsayısı. */
    public double speedup() {
        double amat = measuredAmat();
        return amat == 0 ? 0.0 : amatWithoutCache() / amat;
    }

    // --- Erişimciler --------------------------------------------------------

    public HierarchyConfig config() {
        return config;
    }

    public Cache l1Instruction() {
        return l1Instruction;
    }

    public Cache l1Data() {
        return l1Data;
    }

    /** L2 cache; yapılandırmada kapalıysa {@code null}. */
    public Cache l2() {
        return l2;
    }

    public MainMemory mainMemory() {
        return mainMemory;
    }

    public long totalAccesses() {
        return totalAccesses;
    }

    public long totalCycles() {
        return totalCycles;
    }

    /** Arayüzdeki tabloyu besleyen seviye listesi (üstten alta). */
    public List<Cache> caches() {
        List<Cache> list = new ArrayList<>(3);
        list.add(l1Instruction);
        list.add(l1Data);
        if (l2 != null) {
            list.add(l2);
        }
        return list;
    }

    /**
     * L1-I ve L1-D birleştirilmiş hit oranı — "genel L1 hit oranı" olarak
     * arayüzde gösterilen değer.
     */
    public double combinedL1HitRate() {
        long accesses = l1Instruction.stats().accesses() + l1Data.stats().accesses();
        long hits = l1Instruction.stats().hits() + l1Data.stats().hits();
        return accesses == 0 ? 0.0 : (double) hits / accesses;
    }

    @Override
    public String toString() {
        return config.shortDescription();
    }
}
