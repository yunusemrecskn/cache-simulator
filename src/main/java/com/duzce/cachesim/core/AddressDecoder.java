package com.duzce.cachesim.core;

/**
 * Adresleri tag / index / offset parçalarına ayıran birim.
 *
 * <p>Donanımda bu iş kablolamayla yapılır — adresin belirli bitleri doğrudan
 * ilgili yere gider, hiçbir hesap yoktur:
 *
 * <pre>
 *   adres:  ... t t t t | i i i i i i i | o o o o o o
 *                  ↓             ↓            ↓
 *              karşılaştırıcıya  set seçiciye  (kullanılmaz)
 * </pre>
 *
 * <p>Yazılımda aynı şeyi kaydırma ve maskeleme ile yaparız:
 * <pre>
 *   offset = adres &amp; (blokBoyutu - 1)
 *   index  = (adres &gt;&gt; offsetBit) &amp; (setSayisi - 1)
 *   tag    = adres &gt;&gt; (offsetBit + indexBit)
 * </pre>
 *
 * <p>Maskelerin bu kadar basit olmasının sebebi boyutların ikinin kuvveti
 * olmasıdır — {@code CacheConfig} bunu zorunlu kılar.
 */
public class AddressDecoder {

    private final int offsetBits;
    private final int indexBits;
    private final int blockSizeBytes;

    private final long offsetMask;
    private final long indexMask;

    public AddressDecoder(CacheConfig config) {
        this.offsetBits = config.offsetBits();
        this.indexBits = config.indexBits();
        this.blockSizeBytes = config.blockSizeBytes();

        // (2^n - 1) → alttaki n biti seçen maske
        this.offsetMask = (1L << offsetBits) - 1;
        this.indexMask = (1L << indexBits) - 1;
    }

    /** Adresi üç parçaya ayırır. */
    public DecodedAddress decode(long address) {
        int blockOffset = (int) (address & offsetMask);
        int setIndex = (int) ((address >>> offsetBits) & indexMask);
        long tag = address >>> (offsetBits + indexBits);
        return new DecodedAddress(address, tag, setIndex, blockOffset);
    }

    /** Sadece set numarası gerekiyorsa (nesne üretmeden). */
    public int setIndexOf(long address) {
        return (int) ((address >>> offsetBits) & indexMask);
    }

    /** Sadece etiket gerekiyorsa (nesne üretmeden). */
    public long tagOf(long address) {
        return address >>> (offsetBits + indexBits);
    }

    /**
     * Adresin ait olduğu blok numarası.
     * Aynı bloktaki tüm adresler aynı değeri verir.
     */
    public long blockAddressOf(long address) {
        return address >>> offsetBits;
    }

    /** Blok numarasından o bloğun başlangıç adresi. */
    public long baseAddressOfBlock(long blockAddress) {
        return blockAddress << offsetBits;
    }

    /**
     * Etiket ve set numarasından adresi geri kurar — ayrıştırmanın tersi.
     *
     * <p>Bir satır atılırken elimizde sadece tag ve setIndex vardır; kirli satırı
     * alt seviyeye geri yazabilmek için adresi yeniden üretmek gerekir.
     */
    public long reconstructAddress(long tag, int setIndex) {
        return (tag << (offsetBits + indexBits)) | ((long) setIndex << offsetBits);
    }

    public int offsetBits() {
        return offsetBits;
    }

    public int indexBits() {
        return indexBits;
    }

    public int tagBits() {
        return CacheConfig.ADDRESS_BITS - indexBits - offsetBits;
    }

    public int blockSizeBytes() {
        return blockSizeBytes;
    }
}
