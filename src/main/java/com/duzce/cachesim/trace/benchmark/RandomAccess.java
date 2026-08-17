package com.duzce.cachesim.trace.benchmark;

import com.duzce.cachesim.core.MemoryAccess;
import java.util.List;
import java.util.Random;

/**
 * Rastgele erişim — yereliğin hiç olmadığı en kötü durum.
 *
 * <pre>
 *   for (int i = 0; i &lt; n; i++)  toplam += dizi[rastgele()];
 * </pre>
 *
 * <p>Karma tablo (hash table) aramaları, grafik gezinme ve işaretçi takibi
 * gibi işlerin bellek davranışını temsil eder.
 *
 * <p><b>Neden önemli?</b> Karşılaştırma için bir <i>taban çizgisi</i> sağlar.
 * Ne prefetcher işe yarar (tahmin edilecek desen yok), ne blok boyutunu artırmak
 * (getirilen komşu veriler kullanılmaz), ne de politika değiştirmek belirgin
 * fayda getirir. Miss oranını düşüren tek şey, çalışma kümesinin cache'e sığmasıdır.
 *
 * <p>Bu yüzden demoda "her tasarım kararı her programa yaramaz" mesajını verir.
 *
 * <p>Deneylerin tekrarlanabilir olması için sabit tohum kullanılır — aynı trace
 * her üretildiğinde birebir aynı çıkar, rapordaki sayılar tutarlı kalır.
 */
public class RandomAccess extends BenchmarkGenerator {

    private static final long SEED = 12345L;

    private final long baseAddress;
    private final int elementCount;
    private final int accessCount;

    /**
     * @param baseAddress  dizinin başlangıç adresi
     * @param elementCount dizinin büyüklüğü (erişim aralığı)
     * @param accessCount  kaç rastgele erişim üretilecek
     */
    public RandomAccess(long baseAddress, int elementCount, int accessCount) {
        this.baseAddress = baseAddress;
        this.elementCount = elementCount;
        this.accessCount = accessCount;
    }

    /** Varsayılan: 32768 elemanlık (128 KB) dizide 32768 rastgele okuma. */
    public static RandomAccess defaultRandom() {
        return new RandomAccess(0x10000, 32768, 32768);
    }

    @Override
    protected void generate(List<MemoryAccess> out) {
        Random random = new Random(SEED);
        for (int i = 0; i < accessCount; i++) {
            int index = random.nextInt(elementCount);
            read(out, elementAddress(baseAddress, index));
        }
    }

    @Override
    public String turkishName() {
        return String.format("Rastgele Erişim (%d eleman, %d erişim)", elementCount, accessCount);
    }

    @Override
    public String description() {
        return "Dizide rastgele konumlara erişir. Ne zamansal ne uzamsal yerellik vardır; "
                + "prefetcher, büyük blok ve akıllı politikalar burada işe yaramaz. "
                + "Diğer benchmark'ların ne kadar kazandırdığını ölçmek için taban çizgisidir.";
    }
}
