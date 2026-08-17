package com.duzce.cachesim.trace.benchmark;

import com.duzce.cachesim.core.MemoryAccess;
import java.util.List;
import java.util.Random;

/**
 * İkili arama (binary search) — <b>zamansal yerelliğin</b> güzel bir örneği.
 *
 * <pre>
 *   while (alt &lt;= ust) {
 *       orta = (alt + ust) / 2;
 *       oku dizi[orta];
 *       ...
 *   }
 * </pre>
 *
 * <h2>İlginç olan ne?</h2>
 * Her arama dizinin <b>tam ortasından</b> başlar. Sonra ya sol yarının ortasına
 * ya da sağ yarının ortasına gider. Yani erişimler bir ikili arama ağacının
 * düğümlerine karşılık gelir:
 *
 * <pre>
 *              [orta]              ← her aramada erişilir      (1 adres)
 *            ╱        ╲
 *      [1/4]            [3/4]      ← aramaların yarısında      (2 adres)
 *      ╱   ╲            ╱   ╲
 *   [1/8] [3/8]     [5/8] [7/8]    ← dörtte birinde            (4 adres)
 *      ...                             ...
 * </pre>
 *
 * <p>Ağacın <b>üst katmanları</b> çok az sayıda farklı adresten oluşur ve sürekli
 * tekrar erişilir — bunlar cache'te kalır, hep hit olur. <b>Alt katmanlar</b> ise
 * dizinin her yerine dağılmıştır ve nadiren tekrar erişilir — hep miss olur.
 *
 * <p>Bu yüzden arama başına miss sayısı, dizinin tamamı ile değil, dizinin
 * <i>cache'e sığmayan kısmı</i> ile orantılıdır. Uzamsal yerellik neredeyse yoktur
 * (sıçramalar büyük), ama zamansal yerellik güçlüdür. Sıralı taramanın tam tersi
 * bir profil sunar ve karşılaştırma için değerlidir.
 */
public class BinarySearch extends BenchmarkGenerator {

    private static final long SEED = 777L;

    private final long baseAddress;
    private final int elementCount;
    private final int searchCount;

    /**
     * @param baseAddress  sıralı dizinin başlangıç adresi
     * @param elementCount dizideki eleman sayısı
     * @param searchCount  kaç arama yapılacak
     */
    public BinarySearch(long baseAddress, int elementCount, int searchCount) {
        if (elementCount < 1) {
            throw new IllegalArgumentException("Dizi en az 1 eleman içermeli");
        }
        this.baseAddress = baseAddress;
        this.elementCount = elementCount;
        this.searchCount = searchCount;
    }

    /** Varsayılan: 65536 elemanlık (256 KB) dizide 5000 arama. */
    public static BinarySearch defaultSearch() {
        return new BinarySearch(0x10000, 65536, 5000);
    }

    @Override
    protected void generate(List<MemoryAccess> out) {
        Random random = new Random(SEED);

        for (int s = 0; s < searchCount; s++) {
            int target = random.nextInt(elementCount);

            int low = 0;
            int high = elementCount - 1;
            while (low <= high) {
                int mid = (low + high) >>> 1;
                read(out, elementAddress(baseAddress, mid));

                if (mid == target) {
                    break;
                }
                if (mid < target) {
                    low = mid + 1;
                } else {
                    high = mid - 1;
                }
            }
        }
    }

    @Override
    public String turkishName() {
        return String.format("İkili Arama (%d eleman, %d arama)", elementCount, searchCount);
    }

    @Override
    public String description() {
        return "Sıralı bir dizide tekrar tekrar ikili arama yapar. Arama ağacının üst düğümleri "
                + "her aramada kullanıldığı için cache'te kalır ve hep hit olur; alt düğümler ise "
                + "dizinin her yerine dağıldığı için hep miss olur. Uzamsal yerelliğin zayıf, "
                + "zamansal yerelliğin güçlü olduğu bir profildir.";
    }
}
