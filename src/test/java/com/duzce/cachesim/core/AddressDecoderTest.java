package com.duzce.cachesim.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.duzce.cachesim.policy.AllocationPolicy;
import com.duzce.cachesim.policy.ReplacementPolicyType;
import com.duzce.cachesim.policy.WritePolicy;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Adres ayrıştırma ve yapılandırma hesaplarının doğrulaması.
 *
 * <p>Bu testler elle hesaplanmış değerlerle karşılaştırma yapar — yani
 * simülatörün cevabı, sınavda kâğıt üzerinde bulunacak cevapla aynı olmalıdır.
 */
class AddressDecoderTest {

    /** Ders örneği: 32 KB cache, 64 B blok, 4-way. */
    private static CacheConfig standardConfig() {
        return new CacheConfig("test", 32 * 1024, 64, 4,
                ReplacementPolicyType.LRU, WritePolicy.WRITE_BACK,
                AllocationPolicy.WRITE_ALLOCATE, 4);
    }

    @Test
    @DisplayName("32 KB / 64 B / 4-way için türetilmiş değerler elle hesapla aynı olmalı")
    void derivedValuesMatchHandCalculation() {
        CacheConfig config = standardConfig();

        // 32768 / 64 = 512 satır
        assertEquals(512, config.lineCount(), "toplam satır sayısı");
        // 512 / 4 = 128 set
        assertEquals(128, config.setCount(), "set sayısı");
        // log2(64) = 6
        assertEquals(6, config.offsetBits(), "offset bit sayısı");
        // log2(128) = 7
        assertEquals(7, config.indexBits(), "index bit sayısı");
        // 32 - 7 - 6 = 19
        assertEquals(19, config.tagBits(), "tag bit sayısı");
    }

    @Test
    @DisplayName("Adres doğru üç parçaya bölünmeli")
    void decodesAddressIntoThreeFields() {
        AddressDecoder decoder = new AddressDecoder(standardConfig());

        // 0x0040AB1C = 0000 0000 0100 0000 1010 1011 0001 1100
        //   offset = alt 6 bit  = 011100b = 28
        //   index  = sonraki 7  = 0101100b = 44
        //   tag    = kalan 19   = 0x0040AB1C >>> 13 = 0x205
        DecodedAddress decoded = decoder.decode(0x0040AB1CL);

        assertEquals(28, decoded.blockOffset(), "offset");
        assertEquals(44, decoded.setIndex(), "index");
        assertEquals(0x0040AB1CL >>> 13, decoded.tag(), "tag");
    }

    @Test
    @DisplayName("Aynı bloktaki adresler aynı set ve tag'e düşmeli")
    void addressesInSameBlockShareSetAndTag() {
        AddressDecoder decoder = new AddressDecoder(standardConfig());

        // 64 baytlık blokta 0x1000 ile 0x103F aynı bloktadır.
        DecodedAddress first = decoder.decode(0x1000);
        DecodedAddress last = decoder.decode(0x103F);

        assertEquals(first.setIndex(), last.setIndex(), "aynı set");
        assertEquals(first.tag(), last.tag(), "aynı tag");

        // 0x1040 ise bir sonraki bloktur.
        DecodedAddress next = decoder.decode(0x1040);
        assertEquals(first.setIndex() + 1, next.setIndex(), "bir sonraki set");
    }

    @Test
    @DisplayName("Adres geri kurma, ayrıştırmanın tersi olmalı")
    void reconstructIsInverseOfDecode() {
        AddressDecoder decoder = new AddressDecoder(standardConfig());

        long original = 0x0040AB00L; // blok başlangıcı
        DecodedAddress decoded = decoder.decode(original);
        long rebuilt = decoder.reconstructAddress(decoded.tag(), decoded.setIndex());

        assertEquals(original, rebuilt, "tag ve index'ten adres geri kurulmalı");
    }

    @Test
    @DisplayName("Blok boyutu iki katına çıkınca offset bir bit artmalı, tag bir bit azalmalı")
    void doublingBlockSizeShiftsOneBit() {
        CacheConfig small = standardConfig();
        CacheConfig large = small.withBlockSize(128);

        assertEquals(small.offsetBits() + 1, large.offsetBits(), "offset bir bit artmalı");
        assertEquals(small.indexBits() - 1, large.indexBits(), "index bir bit azalmalı");
        assertEquals(small.tagBits(), large.tagBits(), "tag değişmemeli (toplam sabit)");
    }

    @Test
    @DisplayName("Geçersiz yapılandırmalar reddedilmeli")
    void rejectsInvalidConfigurations() {
        // Boyut ikinin kuvveti değil
        assertThrows(IllegalArgumentException.class,
                () -> new CacheConfig("x", 30000, 64, 4, ReplacementPolicyType.LRU,
                        WritePolicy.WRITE_BACK, AllocationPolicy.WRITE_ALLOCATE, 4),
                "ikinin kuvveti olmayan boyut reddedilmeli");

        // Blok cache'ten büyük
        assertThrows(IllegalArgumentException.class,
                () -> new CacheConfig("x", 1024, 2048, 1, ReplacementPolicyType.LRU,
                        WritePolicy.WRITE_BACK, AllocationPolicy.WRITE_ALLOCATE, 4),
                "cache'ten büyük blok reddedilmeli");

        // Associativity satır sayısından büyük
        assertThrows(IllegalArgumentException.class,
                () -> new CacheConfig("x", 1024, 64, 32, ReplacementPolicyType.LRU,
                        WritePolicy.WRITE_BACK, AllocationPolicy.WRITE_ALLOCATE, 4),
                "satır sayısını aşan associativity reddedilmeli");
    }

    @Test
    @DisplayName("Eşleme türleri doğru tanınmalı")
    void identifiesMappingTypes() {
        CacheConfig config = standardConfig();

        assertEquals(true, config.withAssociativity(1).isDirectMapped(),
                "1-way direct-mapped olmalı");
        assertEquals(true, config.withAssociativity(config.lineCount()).isFullyAssociative(),
                "associativity = satır sayısı fully-associative olmalı");
        assertEquals(false, config.isDirectMapped(), "4-way direct-mapped olmamalı");
    }
}
