package com.duzce.cachesim.trace.benchmark;

import com.duzce.cachesim.core.MemoryAccess;
import java.util.List;

/**
 * Çakışma (conflict) miss'lerini <b>saf hâlde</b> üreten gösteri benchmark'ı.
 *
 * <p>Sunumun en çarpıcı anı buradan gelir: aynı trace, direct-mapped cache'te
 * neredeyse %100 miss verirken, tek yapılan değişiklik associativity'yi artırmak
 * olduğunda miss oranı sıfıra yakın düşer. Kapasite değişmez, blok değişmez,
 * politika değişmez — sadece <i>eşleme</i> değişir.
 *
 * <h2>Kurgu</h2>
 * Birkaç <b>küçük</b> dizi, bellekte tam olarak <b>cache boyutu kadar aralıklarla</b>
 * yerleştirilir:
 *
 * <pre>
 *   dizi0 → adres 0x10000
 *   dizi1 → adres 0x10000 + 32 KB
 *   dizi2 → adres 0x10000 + 64 KB
 *   dizi3 → adres 0x10000 + 96 KB
 * </pre>
 *
 * <p>32 KB'lık direct-mapped bir cache'te index bitleri adresin alt 15 bitinden
 * gelir; 32 KB'lık bir sıçrama bu bitleri hiç değiştirmez. Sonuç: <b>dört dizi de
 * aynı setlere düşer.</b>
 *
 * <p>Program dizileri sırayla gezerse, her erişim bir öncekini kovar:
 * <pre>
 *   oku dizi0[0] → set 0'a yerleşir
 *   oku dizi1[0] → set 0, dizi0[0]'ı KOVAR
 *   oku dizi2[0] → set 0, dizi1[0]'ı KOVAR
 *   oku dizi3[0] → set 0, dizi2[0]'ı KOVAR
 *   oku dizi0[0] → set 0'da yok! MISS  ← oysa cache'in %97'si boş
 * </pre>
 *
 * <h2>Neden kesinlikle conflict, capacity değil?</h2>
 * Diziler kasten çok küçük tutulur. Varsayılan ayarda dört dizi toplam 1 KB yer
 * kaplar; 32 KB'lık cache'in yalnızca %3'ü. Yer <b>fazlasıyla</b> vardır, sorun
 * tamamen bloklarının aynı sete tıkışmasıdır. 3C sınıflandırıcı da bu miss'leri
 * {@code CONFLICT} olarak etiketler — pasta grafiği neredeyse tamamen kırmızı çıkar.
 *
 * <p>Associativity dizi sayısına eşit veya büyük olduğunda hepsi aynı sette yan yana
 * durabilir ve miss'ler kaybolur.
 */
public class ConflictDemo extends BenchmarkGenerator {

    private final long baseAddress;
    private final int arrayCount;
    private final int separationBytes;
    private final int elementsPerArray;
    private final int passes;

    /**
     * @param baseAddress      ilk dizinin adresi
     * @param arrayCount       kaç dizi kullanılacak (associativity eşiğini belirler)
     * @param separationBytes  diziler arası mesafe — cache boyutuna eşit olmalı
     * @param elementsPerArray dizi başına eleman sayısı (küçük tutulur)
     * @param passes           tüm diziler kaç kez gezilecek
     */
    public ConflictDemo(long baseAddress, int arrayCount, int separationBytes,
                        int elementsPerArray, int passes) {
        if (arrayCount < 2) {
            throw new IllegalArgumentException("En az 2 dizi gerekir: " + arrayCount);
        }
        this.baseAddress = baseAddress;
        this.arrayCount = arrayCount;
        this.separationBytes = separationBytes;
        this.elementsPerArray = elementsPerArray;
        this.passes = passes;
    }

    /**
     * Varsayılan: 32 KB aralıklı 4 dizi, her biri 64 eleman (256 bayt), 50 tur.
     *
     * <p>32 KB'lık bir cache'te: direct-mapped ve 2-way başarısız olur,
     * <b>4-way'de miss'ler kaybolur</b>. Associativity süpürmesinde net bir
     * basamak oluşturur.
     */
    public static ConflictDemo defaultDemo() {
        return new ConflictDemo(0x10000, 4, 32 * 1024, 64, 50);
    }

    @Override
    protected void generate(List<MemoryAccess> out) {
        for (int pass = 0; pass < passes; pass++) {
            for (int i = 0; i < elementsPerArray; i++) {
                // Aynı indeksi tüm dizilerde sırayla oku — her biri diğerini kovar.
                for (int array = 0; array < arrayCount; array++) {
                    long arrayBase = baseAddress + (long) array * separationBytes;
                    read(out, elementAddress(arrayBase, i));
                }
            }
        }
    }

    @Override
    public String turkishName() {
        return String.format("Çakışma Gösterimi (%d dizi, %d KB aralık)",
                arrayCount, separationBytes / 1024);
    }

    @Override
    public String description() {
        long workingSet = (long) arrayCount * elementsPerArray * ELEMENT_SIZE;
        return String.format(
                "Bellekte tam %d KB aralıklarla yerleştirilmiş %d küçük diziyi sırayla gezer. "
                        + "Diziler aynı setlere düştüğü için birbirlerini sürekli kovar. Toplam çalışma "
                        + "kümesi yalnızca %d bayt olduğundan kapasite sorunu yoktur — tüm miss'ler "
                        + "CONFLICT'tir. Associativity %d'e çıkarıldığında miss'ler kaybolur.",
                separationBytes / 1024, arrayCount, workingSet, arrayCount);
    }
}
