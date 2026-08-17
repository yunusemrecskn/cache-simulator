package com.duzce.cachesim.core;

import com.duzce.cachesim.policy.AllocationPolicy;
import com.duzce.cachesim.policy.ReplacementPolicyType;
import com.duzce.cachesim.policy.WritePolicy;

/**
 * Tek bir cache seviyesinin yapılandırması ve ondan türeyen tüm hesaplar.
 *
 * <p>Bu sınıf projenin matematiksel çekirdeğidir. Kullanıcı arayüzde dört sayı
 * girer (boyut, blok, associativity, gecikme) ve geri kalan her şey buradan çıkar:
 *
 * <pre>
 *   Örnek: 32 KB cache, 64 B blok, 4-way
 *
 *   Toplam satır  = 32768 / 64      = 512 satır
 *   Set sayısı    = 512   / 4       = 128 set
 *   Offset bit    = log2(64)        = 6 bit
 *   Index  bit    = log2(128)       = 7 bit
 *   Tag    bit    = 32 - 7 - 6      = 19 bit
 * </pre>
 *
 * <p>Bu hesap, sunumda hocanın en olası sorusudur; arayüzdeki "Türetilmiş Değerler"
 * paneli doğrudan bu metotları gösterir.
 *
 * @param name             seviye adı — "L1-I", "L1-D", "L2"
 * @param sizeBytes        toplam veri kapasitesi (bayt)
 * @param blockSizeBytes   blok (satır) boyutu (bayt)
 * @param associativity    set başına way sayısı (1 = direct-mapped)
 * @param replacementType  kurban seçme politikası
 * @param writePolicy      write hit davranışı
 * @param allocationPolicy write miss davranışı
 * @param latencyCycles    bu seviyede hit'in maliyeti (çevrim)
 */
public record CacheConfig(
        String name,
        int sizeBytes,
        int blockSizeBytes,
        int associativity,
        ReplacementPolicyType replacementType,
        WritePolicy writePolicy,
        AllocationPolicy allocationPolicy,
        int latencyCycles) {

    /** Simülatörün varsaydığı adres genişliği. */
    public static final int ADDRESS_BITS = 32;

    public CacheConfig {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Cache adı boş olamaz");
        }
        if (!isPowerOfTwo(sizeBytes)) {
            throw new IllegalArgumentException(
                    name + ": cache boyutu ikinin kuvveti olmalı, verilen: " + sizeBytes);
        }
        if (!isPowerOfTwo(blockSizeBytes)) {
            throw new IllegalArgumentException(
                    name + ": blok boyutu ikinin kuvveti olmalı, verilen: " + blockSizeBytes);
        }
        if (blockSizeBytes > sizeBytes) {
            throw new IllegalArgumentException(
                    name + ": blok boyutu (" + blockSizeBytes + " B) cache boyutundan ("
                            + sizeBytes + " B) büyük olamaz");
        }
        if (associativity < 1) {
            throw new IllegalArgumentException(
                    name + ": associativity en az 1 olmalı, verilen: " + associativity);
        }

        int lines = sizeBytes / blockSizeBytes;
        if (associativity > lines) {
            throw new IllegalArgumentException(
                    name + ": associativity (" + associativity + ") toplam satır sayısından ("
                            + lines + ") büyük olamaz");
        }
        if (lines % associativity != 0) {
            throw new IllegalArgumentException(
                    name + ": toplam satır sayısı (" + lines + ") associativity'ye ("
                            + associativity + ") tam bölünmeli");
        }
        // Sıfır gecikme fiziksel olarak anlamsızdır: hit'i bedava sayan bir seviye
        // AMAT'ı olduğundan küçük gösterir. Arayüzdeki listede zaten en küçük
        // değer 1'dir; bu kontrol programca kurulan yapılandırmaları da kapsar.
        if (latencyCycles < 1) {
            throw new IllegalArgumentException(
                    name + ": gecikme en az 1 çevrim olmalı, verilen: " + latencyCycles);
        }
        if (replacementType == null || writePolicy == null || allocationPolicy == null) {
            throw new IllegalArgumentException(name + ": politikalar null olamaz");
        }
    }

    // --- Türetilmiş değerler ------------------------------------------------

    /** Cache'teki toplam satır (blok çerçevesi) sayısı. */
    public int lineCount() {
        return sizeBytes / blockSizeBytes;
    }

    /** Set sayısı = toplam satır / associativity. */
    public int setCount() {
        return lineCount() / associativity;
    }

    /** Blok içi konum için gereken bit sayısı = log2(blok boyutu). */
    public int offsetBits() {
        return Integer.numberOfTrailingZeros(blockSizeBytes);
    }

    /** Set seçimi için gereken bit sayısı = log2(set sayısı). */
    public int indexBits() {
        return Integer.numberOfTrailingZeros(setCount());
    }

    /** Etiket için kalan bit sayısı. */
    public int tagBits() {
        return ADDRESS_BITS - indexBits() - offsetBits();
    }

    /**
     * Etiket belleğinin donanım maliyeti (bayt).
     *
     * <p>Cache'in "gizli" maliyetidir: veri kapasitesinin yanında her satır için
     * ayrıca tag + valid + dirty bitleri saklanır. Arayüzde gösterilir çünkü
     * "neden fully-associative kullanmıyoruz?" sorusunun cevabının bir parçasıdır.
     */
    public double tagOverheadBytes() {
        int bitsPerLine = tagBits() + 1 + (writePolicy.usesDirtyBit() ? 1 : 0);
        return lineCount() * bitsPerLine / 8.0;
    }

    /** Her bloğun tek bir yere girebildiği durum. */
    public boolean isDirectMapped() {
        return associativity == 1;
    }

    /** Bloğun herhangi bir yere girebildiği durum (tek set). */
    public boolean isFullyAssociative() {
        return setCount() == 1;
    }

    /** Arayüzde eşleme türünün Türkçe adı. */
    public String mappingName() {
        if (isDirectMapped()) {
            return "Direct-Mapped (Doğrudan Eşlemeli)";
        }
        if (isFullyAssociative()) {
            return "Fully-Associative (Tam İlişkisel)";
        }
        return associativity + "-way Set-Associative";
    }

    // --- Değiştirilmiş kopyalar (deney süpürmeleri için) --------------------

    public CacheConfig withSize(int newSizeBytes) {
        return new CacheConfig(name, newSizeBytes, blockSizeBytes, associativity,
                replacementType, writePolicy, allocationPolicy, latencyCycles);
    }

    public CacheConfig withBlockSize(int newBlockSizeBytes) {
        return new CacheConfig(name, sizeBytes, newBlockSizeBytes, associativity,
                replacementType, writePolicy, allocationPolicy, latencyCycles);
    }

    public CacheConfig withAssociativity(int newAssociativity) {
        return new CacheConfig(name, sizeBytes, blockSizeBytes, newAssociativity,
                replacementType, writePolicy, allocationPolicy, latencyCycles);
    }

    public CacheConfig withReplacementType(ReplacementPolicyType newType) {
        return new CacheConfig(name, sizeBytes, blockSizeBytes, associativity,
                newType, writePolicy, allocationPolicy, latencyCycles);
    }

    public CacheConfig withWritePolicy(WritePolicy newPolicy) {
        return new CacheConfig(name, sizeBytes, blockSizeBytes, associativity,
                replacementType, newPolicy, allocationPolicy, latencyCycles);
    }

    public CacheConfig withAllocationPolicy(AllocationPolicy newPolicy) {
        return new CacheConfig(name, sizeBytes, blockSizeBytes, associativity,
                replacementType, writePolicy, newPolicy, latencyCycles);
    }

    public CacheConfig withName(String newName) {
        return new CacheConfig(newName, sizeBytes, blockSizeBytes, associativity,
                replacementType, writePolicy, allocationPolicy, latencyCycles);
    }

    public CacheConfig withLatency(int newLatencyCycles) {
        return new CacheConfig(name, sizeBytes, blockSizeBytes, associativity,
                replacementType, writePolicy, allocationPolicy, newLatencyCycles);
    }

    /**
     * Aynı kapasite ve blok boyutunda fully-associative bir eş — 3C
     * sınıflandırmasında "gölge cache" olarak kullanılır.
     *
     * @see com.duzce.cachesim.stats.ThreeCClassifier
     */
    public CacheConfig asFullyAssociative() {
        return new CacheConfig(name + "-golge", sizeBytes, blockSizeBytes, lineCount(),
                replacementType, writePolicy, allocationPolicy, latencyCycles);
    }

    // --- Hazır yapılandırmalar ---------------------------------------------

    /** Tipik bir L1 veri cache'i: 32 KB, 64 B blok, 4-way, 4 çevrim. */
    public static CacheConfig defaultL1Data() {
        return new CacheConfig("L1-D", 32 * 1024, 64, 4,
                ReplacementPolicyType.LRU, WritePolicy.WRITE_BACK,
                AllocationPolicy.WRITE_ALLOCATE, 4);
    }

    /** Tipik bir L1 komut cache'i: 32 KB, 64 B blok, 4-way, 4 çevrim. */
    public static CacheConfig defaultL1Instruction() {
        return new CacheConfig("L1-I", 32 * 1024, 64, 4,
                ReplacementPolicyType.LRU, WritePolicy.WRITE_BACK,
                AllocationPolicy.WRITE_ALLOCATE, 4);
    }

    /** Tipik bir L2 birleşik cache: 256 KB, 64 B blok, 8-way, 12 çevrim. */
    public static CacheConfig defaultL2() {
        return new CacheConfig("L2", 256 * 1024, 64, 8,
                ReplacementPolicyType.LRU, WritePolicy.WRITE_BACK,
                AllocationPolicy.WRITE_ALLOCATE, 12);
    }

    // --- Gösterim -----------------------------------------------------------

    /** Kısa özet: {@code 32 KB, 64 B blok, 4-way, LRU}. */
    public String shortDescription() {
        return String.format("%s, %d B blok, %s, %s",
                formatBytes(sizeBytes), blockSizeBytes,
                isDirectMapped() ? "direct-mapped" : associativity + "-way",
                replacementType.name());
    }

    /** İnsan okur biçimde bayt: 1024 → "1 KB". */
    public static String formatBytes(int bytes) {
        if (bytes >= 1024 * 1024) {
            return (bytes / (1024 * 1024)) + " MB";
        }
        if (bytes >= 1024) {
            return (bytes / 1024) + " KB";
        }
        return bytes + " B";
    }

    private static boolean isPowerOfTwo(int value) {
        return value > 0 && (value & (value - 1)) == 0;
    }

    @Override
    public String toString() {
        return name + " (" + shortDescription() + ")";
    }
}
