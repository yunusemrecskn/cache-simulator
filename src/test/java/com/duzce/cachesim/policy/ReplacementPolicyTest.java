package com.duzce.cachesim.policy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.duzce.cachesim.core.Cache;
import com.duzce.cachesim.core.CacheConfig;
import com.duzce.cachesim.core.MemoryAccess;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Replacement politikalarının doğru kurbanı seçtiğinin doğrulaması.
 *
 * <p>Politikaların birbirinden <b>farklı</b> davrandığını göstermek de önemlidir:
 * hepsi aynı sonucu veriyorsa ya test yeterince ayırt edici değildir ya da
 * politikalardan biri yanlış uygulanmıştır.
 */
class ReplacementPolicyTest {

    /** 2 satırlık tek setli (fully-associative) cache — kurban seçimini izole eder. */
    private static Cache twoLineCache(ReplacementPolicyType policy) {
        return new Cache(new CacheConfig("test", 128, 64, 2,
                policy, WritePolicy.WRITE_BACK, AllocationPolicy.WRITE_ALLOCATE, 1));
    }

    @Test
    @DisplayName("LRU en uzun süredir kullanılmayanı atmalı")
    void lruEvictsLeastRecentlyUsed() {
        Cache cache = twoLineCache(ReplacementPolicyType.LRU);

        cache.access(MemoryAccess.read(0x000));   // A yerleşir
        cache.access(MemoryAccess.read(0x040));   // B yerleşir (set dolu)
        cache.access(MemoryAccess.read(0x000));   // A'ya tekrar erişildi → B en eski
        cache.access(MemoryAccess.read(0x080));   // C gelir → LRU B'yi atmalı

        // A hâlâ cache'te olmalı
        assertTrue(cache.access(MemoryAccess.read(0x000)).hit(),
                "LRU, yakında kullanılan A'yı korumalıydı");
    }

    @Test
    @DisplayName("FIFO, sonradan kullanılmış olsa bile ilk gireni atmalı")
    void fifoEvictsFirstInserted() {
        Cache cache = twoLineCache(ReplacementPolicyType.FIFO);

        cache.access(MemoryAccess.read(0x000));   // A yerleşir (ilk giren)
        cache.access(MemoryAccess.read(0x040));   // B yerleşir
        cache.access(MemoryAccess.read(0x000));   // A'ya tekrar erişildi — FIFO umursamaz
        cache.access(MemoryAccess.read(0x080));   // C gelir → FIFO A'yı atmalı

        // A atılmış olmalı; LRU olsaydı korunurdu. Fark tam da burada.
        assertEquals(false, cache.access(MemoryAccess.read(0x000)).hit(),
                "FIFO, sonradan kullanılsa bile en eski gireni atmalıydı");
    }

    @Test
    @DisplayName("LRU ile FIFO aynı erişim dizisinde farklı sonuç vermeli")
    void lruAndFifoDifferOnSameTrace() {
        // Yukarıdaki iki testin birleşimi: aynı dizide farklı hit sayısı çıkmalı.
        long[] trace = {0x000, 0x040, 0x000, 0x080, 0x000};

        Cache lru = twoLineCache(ReplacementPolicyType.LRU);
        Cache fifo = twoLineCache(ReplacementPolicyType.FIFO);

        for (long address : trace) {
            lru.access(MemoryAccess.read(address));
            fifo.access(MemoryAccess.read(address));
        }

        assertNotEquals(lru.stats().hits(), fifo.stats().hits(),
                "bu dizide LRU ve FIFO farklı sonuç vermeli — "
                        + "aynı çıkıyorsa politikalardan biri yanlış");
    }

    @Test
    @DisplayName("PLRU, az önce kullanılan satırı kurban seçmemeli")
    void plruDoesNotEvictJustUsedLine() {
        // 4-way tek set: PLRU ağacı 3 bitle çalışır.
        Cache cache = new Cache(new CacheConfig("test", 256, 64, 4,
                ReplacementPolicyType.PLRU, WritePolicy.WRITE_BACK,
                AllocationPolicy.WRITE_ALLOCATE, 1));

        // Dört bloğu yerleştir → set dolar
        for (int i = 0; i < 4; i++) {
            cache.access(MemoryAccess.read(i * 64L));
        }
        // İlk bloğa tekrar eriş → "taze" işaretlenmeli
        cache.access(MemoryAccess.read(0x000));

        // Yeni bir blok gelsin → PLRU, az önce kullanılan 0x000'i atmamalı
        cache.access(MemoryAccess.read(4 * 64L));

        assertTrue(cache.access(MemoryAccess.read(0x000)).hit(),
                "PLRU az önce kullanılan satırı kurban seçmemeliydi");
    }

    @Test
    @DisplayName("Tüm politikalar aynı sayıda erişimi işlemeli")
    void allPoliciesProcessSameAccessCount() {
        long[] trace = {0x000, 0x040, 0x080, 0x0C0, 0x000, 0x040, 0x100, 0x000};

        for (ReplacementPolicyType policy : ReplacementPolicyType.values()) {
            Cache cache = twoLineCache(policy);
            for (long address : trace) {
                cache.access(MemoryAccess.read(address));
            }
            assertEquals(trace.length, cache.stats().accesses(),
                    policy + " tüm erişimleri işlemeli");
            assertEquals(cache.stats().accesses(),
                    cache.stats().hits() + cache.stats().misses(),
                    policy + " için hit + miss = toplam erişim olmalı");
        }
    }

    @Test
    @DisplayName("Random politikası sabit tohumla tekrarlanabilir olmalı")
    void randomPolicyIsReproducible() {
        long[] trace = {0x000, 0x040, 0x080, 0x000, 0x0C0, 0x040, 0x080};

        Cache first = twoLineCache(ReplacementPolicyType.RANDOM);
        Cache second = twoLineCache(ReplacementPolicyType.RANDOM);

        for (long address : trace) {
            first.access(MemoryAccess.read(address));
            second.access(MemoryAccess.read(address));
        }

        assertEquals(first.stats().hits(), second.stats().hits(),
                "aynı tohumla iki koşum aynı sonucu vermeli — "
                        + "rapordaki sayıların tutarlı olması buna bağlı");
    }
}
