package com.duzce.cachesim.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.duzce.cachesim.policy.AllocationPolicy;
import com.duzce.cachesim.policy.ReplacementPolicyType;
import com.duzce.cachesim.policy.WritePolicy;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Cache motorunun temel davranışları — elle hesaplanabilir küçük senaryolarla.
 *
 * <p>Testler kasten <b>çok küçük</b> cache'ler kullanır (4 satır gibi). Böylece
 * beklenen hit/miss dizisi kâğıt üzerinde takip edilebilir; test başarısız
 * olduğunda nerede hata olduğu da anlaşılır.
 */
class CacheTest {

    /**
     * 4 satırlık direct-mapped cache: 256 bayt, 64 baytlık blok, 1-way.
     * → 4 satır, 4 set. Blok numarası mod 4 = set numarası.
     */
    private static Cache tinyDirectMapped() {
        return new Cache(new CacheConfig("test", 256, 64, 1,
                ReplacementPolicyType.LRU, WritePolicy.WRITE_BACK,
                AllocationPolicy.WRITE_ALLOCATE, 1));
    }

    /** Aynı kapasitede 2-way: 256 bayt, 64 B blok, 2-way → 2 set. */
    private static Cache tinyTwoWay(ReplacementPolicyType policy) {
        return new Cache(new CacheConfig("test", 256, 64, 2,
                policy, WritePolicy.WRITE_BACK,
                AllocationPolicy.WRITE_ALLOCATE, 1));
    }

    @Test
    @DisplayName("İlk erişim daima miss, aynı bloğa ikinci erişim hit olmalı")
    void firstAccessMissesSecondHits() {
        Cache cache = tinyDirectMapped();

        assertFalse(cache.access(MemoryAccess.read(0x0000)).hit(), "ilk erişim miss olmalı");
        assertTrue(cache.access(MemoryAccess.read(0x0000)).hit(), "ikinci erişim hit olmalı");

        // Aynı bloğun başka bir baytı da hit olmalı (64 B blok içinde)
        assertTrue(cache.access(MemoryAccess.read(0x003C)).hit(), "aynı bloktaki bayt hit olmalı");
    }

    @Test
    @DisplayName("Direct-mapped'te aynı sete düşen iki blok birbirini kovmalı")
    void directMappedThrashesOnSameSet() {
        Cache cache = tinyDirectMapped();

        // 4 set var; 0x000 ve 0x100 (256 bayt arayla) aynı sete düşer.
        long first = 0x000;
        long second = 0x100;

        cache.access(MemoryAccess.read(first));   // miss, yerleşir
        cache.access(MemoryAccess.read(second));  // miss, birincisini kovar
        assertFalse(cache.access(MemoryAccess.read(first)).hit(),
                "kovulmuş blok tekrar miss olmalı");

        assertEquals(3, cache.stats().misses(), "üç erişim de miss olmalı");
        assertEquals(0, cache.stats().hits(), "hiç hit olmamalı");
    }

    @Test
    @DisplayName("2-way'de aynı sete düşen iki blok bir arada durabilmeli")
    void twoWayHoldsBothBlocks() {
        Cache cache = tinyTwoWay(ReplacementPolicyType.LRU);

        // 2 set var; 0x000 ve 0x080 aynı sete düşer (blok 0 ve blok 2 → set 0).
        cache.access(MemoryAccess.read(0x000));   // miss
        cache.access(MemoryAccess.read(0x080));   // miss, ama boş way'e girer
        assertTrue(cache.access(MemoryAccess.read(0x000)).hit(),
                "2-way'de ilk blok hâlâ cache'te olmalı");
    }

    @Test
    @DisplayName("Direct-mapped ile 1-way set-associative aynı davranmalı")
    void directMappedEqualsOneWay() {
        Cache directMapped = tinyDirectMapped();
        Cache oneWay = new Cache(new CacheConfig("test", 256, 64, 1,
                ReplacementPolicyType.FIFO, WritePolicy.WRITE_BACK,
                AllocationPolicy.WRITE_ALLOCATE, 1));

        long[] addresses = {0x000, 0x040, 0x100, 0x000, 0x080, 0x100, 0x040};
        for (long address : addresses) {
            boolean a = directMapped.access(MemoryAccess.read(address)).hit();
            boolean b = oneWay.access(MemoryAccess.read(address)).hit();
            assertEquals(a, b, "0x" + Long.toHexString(address) + " için sonuçlar aynı olmalı");
        }
        // Direct-mapped'te politikanın hiçbir etkisi olamaz: tek seçenek vardır.
        assertEquals(directMapped.stats().hits(), oneWay.stats().hits(),
                "politika farkı direct-mapped'te sonucu değiştirmemeli");
    }

    @Test
    @DisplayName("Yazma, satırı kirli işaretlemeli ve atılırken geri yazma üretmeli")
    void dirtyLineCausesWriteBack() {
        Cache cache = tinyDirectMapped();

        cache.access(MemoryAccess.write(0x000));  // miss + yerleşir + dirty
        assertTrue(cache.set(0).line(0).isDirty(), "yazma sonrası satır kirli olmalı");

        // Aynı sete başka blok gelsin → kirli satır atılır
        CacheAccessResult result = cache.access(MemoryAccess.read(0x100));
        assertTrue(result.evicted(), "bir satır atılmalı");
        assertTrue(result.writeBack(), "kirli satır geri yazılmalı");
        assertEquals(1, cache.stats().writeBacks(), "bir geri yazma sayılmalı");
    }

    @Test
    @DisplayName("Write-through'ta satır hiç kirlenmemeli")
    void writeThroughNeverMarksDirty() {
        Cache cache = new Cache(new CacheConfig("test", 256, 64, 1,
                ReplacementPolicyType.LRU, WritePolicy.WRITE_THROUGH,
                AllocationPolicy.WRITE_ALLOCATE, 1));

        cache.access(MemoryAccess.write(0x000));
        assertFalse(cache.set(0).line(0).isDirty(),
                "write-through'ta dirty bit kullanılmaz");

        cache.access(MemoryAccess.read(0x100)); // atma
        assertEquals(0, cache.stats().writeBacks(),
                "write-through'ta geri yazma olmamalı");
    }

    @Test
    @DisplayName("No-write-allocate, write miss'te bloğu cache'e almamalı")
    void noWriteAllocateSkipsInstall() {
        Cache cache = new Cache(new CacheConfig("test", 256, 64, 1,
                ReplacementPolicyType.LRU, WritePolicy.WRITE_BACK,
                AllocationPolicy.NO_WRITE_ALLOCATE, 1));

        CacheAccessResult result = cache.access(MemoryAccess.write(0x000));

        assertFalse(result.hit(), "write miss olmalı");
        assertFalse(result.installed(), "blok cache'e alınmamalı");
        assertFalse(cache.set(0).line(0).isValid(), "satır boş kalmalı");
    }

    @Test
    @DisplayName("Boş way varken replacement politikası devreye girmemeli")
    void freeWayIsUsedBeforeEviction() {
        Cache cache = tinyTwoWay(ReplacementPolicyType.LRU);

        CacheAccessResult first = cache.access(MemoryAccess.read(0x000));
        CacheAccessResult second = cache.access(MemoryAccess.read(0x080));

        assertFalse(first.evicted(), "ilk yerleşimde atma olmamalı");
        assertFalse(second.evicted(), "boş way varken atma olmamalı");
        assertEquals(0, cache.stats().evictions(), "hiç eviction sayılmamalı");
    }

    @Test
    @DisplayName("Sıfırlama, cache'i ve sayaçları tamamen temizlemeli")
    void resetClearsEverything() {
        Cache cache = tinyDirectMapped();
        cache.access(MemoryAccess.write(0x000));
        cache.access(MemoryAccess.read(0x040));

        cache.reset();

        assertEquals(0, cache.stats().accesses(), "sayaçlar sıfırlanmalı");
        assertFalse(cache.set(0).line(0).isValid(), "satırlar boşalmalı");
        assertEquals(0.0, cache.occupancy(), 1e-9, "doluluk sıfır olmalı");
    }
}
