package com.duzce.cachesim.core;

/**
 * Bir adresin cache tarafından üç parçaya ayrılmış hâli.
 *
 * <p>Cache'in yaptığı ilk iş budur — gelen adresi böler:
 *
 * <pre>
 *   32 bit adres:  0000 0000 0100 0000 1010 1011 0001 1100   (0x0040AB1C)
 *                  └──────── TAG ─────────┘└─INDEX─┘└─OFF──┘
 *
 *   OFFSET → blok içinde kaçıncı bayt?   log2(blok boyutu) bit
 *   INDEX  → hangi sete bakacağım?       log2(set sayısı)  bit
 *   TAG    → o sette aradığım blok mu?   geri kalan bitler
 * </pre>
 *
 * <p><b>Neden bu sıra?</b> Ardışık adresler aynı bloğa düşsün diye offset en altta;
 * komşu bloklar farklı setlere dağılsın diye index onun üstünde. Böylece bir dizi
 * taranırken bloklar tüm setlere yayılır, hepsi tek sete yığılmaz.
 *
 * @param address     ayrıştırılan tam adres
 * @param tag         etiket — sette doğru bloğu bulmak için karşılaştırılır
 * @param setIndex    hangi set (0 .. setCount-1)
 * @param blockOffset blok içindeki bayt konumu
 */
public record DecodedAddress(long address, long tag, int setIndex, int blockOffset) {

    /**
     * Bu adresin ait olduğu blok numarası.
     * Aynı bloğa düşen tüm adresler için aynıdır.
     */
    public long blockAddress(int blockSizeBytes) {
        return address / blockSizeBytes;
    }

    /** Arayüzde gösterim: {@code Tag=0x00205  Index=88  Offset=28}. */
    public String describe() {
        return String.format("Tag=0x%X  Index=%d  Offset=%d", tag, setIndex, blockOffset);
    }

    @Override
    public String toString() {
        return String.format("0x%08X → %s", address, describe());
    }
}
