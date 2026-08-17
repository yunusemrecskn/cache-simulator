package com.duzce.cachesim.trace.benchmark;

import com.duzce.cachesim.core.MemoryAccess;
import java.util.List;

/**
 * Sabit adımlı (stride) erişim — her seferinde aynı miktarda sıçramak.
 *
 * <pre>
 *   for (int i = 0; i &lt; n; i += adim)  toplam += dizi[i];
 * </pre>
 *
 * <p>Gerçek hayatta çok yaygındır: bir yapı dizisinde (array of structs) sadece
 * tek bir alanı okumak, ya da bir matrisin sütununu gezmek bu deseni üretir.
 *
 * <p><b>Uzamsal yerelliğin nasıl kaybolduğunu</b> gösterir. Adım küçükse (1-2 eleman)
 * getirilen bloğun büyük kısmı kullanılır. Adım blok boyutunu aşınca her erişim
 * yeni bir blok ister ve getirilen 64 baytın yalnızca 4'ü kullanılır — cache'in
 * verimi 16'da bire düşer.
 *
 * <p>Ayrıca <b>stride prefetcher'ın</b> next-line'a üstünlüğünü kanıtlayan
 * benchmark budur: next-line yalnızca "+1 blok" desenini yakalar, stride ise
 * sıçramanın büyüklüğünü öğrenip doğru bloğu getirir.
 */
public class StrideAccess extends BenchmarkGenerator {

    private final long baseAddress;
    private final int elementCount;
    private final int strideElements;
    private final int passes;

    /**
     * @param baseAddress    dizinin başlangıç adresi
     * @param elementCount   dizideki toplam eleman sayısı
     * @param strideElements her adımda kaç eleman atlanacak
     * @param passes         kaç tur dönülecek
     */
    public StrideAccess(long baseAddress, int elementCount, int strideElements, int passes) {
        if (strideElements < 1) {
            throw new IllegalArgumentException("Adım en az 1 olmalı: " + strideElements);
        }
        this.baseAddress = baseAddress;
        this.elementCount = elementCount;
        this.strideElements = strideElements;
        this.passes = passes;
    }

    /** Varsayılan: 16 elemanlık adımla (64 bayt = tam bir blok) tarama. */
    public static StrideAccess defaultStride() {
        return new StrideAccess(0x10000, 65536, 16, 4);
    }

    /**
     * Uzamsal yerelliğin tamamen yok olduğu uç durum: adım 256 eleman = 1024 bayt.
     *
     * <p>Bu adım, süpürmede denenen <b>en büyük blok boyutuna eşittir</b>. Dolayısıyla
     * hiçbir blok boyutu iki erişimi aynı bloğa denk getiremez; getirilen her bloğun
     * yalnızca 4 baytı kullanılır.
     *
     * <p>Blok büyütmenin <b>zararlı</b> olduğu durumu izole eder: uzamsal yerellikten
     * kazanç yokken, blok büyüdükçe cache'e sığan blok sayısı azalır ve miss oranı
     * yükselir. Sıralı tarama ile birlikte bakıldığında klasik <b>U eğrisinin</b>
     * iki kolu ayrı ayrı görülmüş olur.
     *
     * <p>Çalışma kümesi kasten cache'e yakın seçilmiştir. Küçük bloklarda dokunulan
     * bölgeler cache'e rahatça sığar; bloklar büyüdükçe satır sayısı azalır,
     * bölgeler sığmamaya başlar ve miss oranı yükselir. Çalışma kümesi çok büyük
     * seçilseydi her blok boyutunda %100 miss çıkar ve etki görünmezdi.
     *
     * <p><b>Adım neden 260, 256 değil?</b> 256 eleman = 1024 bayt <i>ikinin
     * kuvvetidir</i> ve index bitlerinin yalnızca birkaç kombinasyonunu üretir;
     * tüm erişimler avuç içi kadar sete tıkışır ve ortaya kapasite değil çakışma
     * sorunu çıkar. Bu patoloji {@link #powerOfTwoStride()} ile ayrıca gösterilir.
     * Burada kapasite etkisini izole etmek istediğimiz için ikinin kuvveti olmayan
     * bir adım seçilmiştir.
     */
    public static StrideAccess noSpatialLocality() {
        return new StrideAccess(0x10000, 24960, 260, 200);
    }

    /**
     * <b>İkinin kuvveti adım patolojisi</b> — gerçek programlarda sık rastlanan
     * ve şaşırtıcı bir tuzak.
     *
     * <p>Adım tam olarak 1024 bayt (ikinin kuvveti) seçilirse, adresin index
     * bitleri her erişimde aynı birkaç değeri alır. Sonuçta binlerce set boş
     * dururken tüm erişimler bir avuç sete yığılır ve cache'in %99'u kullanılmaz.
     *
     * <p>Bu yüzden gerçek hayatta matris boyutları kasten ikinin kuvvetinden
     * kaçınılarak seçilir (örneğin 1024 yerine 1025 sütunlu diziler kullanılır) —
     * "array padding" denen tekniğin sebebi tam olarak budur.
     *
     * <p>3C sınıflandırması bu miss'leri {@code CONFLICT} olarak etiketler ve
     * associativity artırıldığında düzelirler; kapasite miss'i olsalardı düzelmezdi.
     */
    public static StrideAccess powerOfTwoStride() {
        return new StrideAccess(0x10000, 24576, 256, 200);
    }

    @Override
    protected void generate(List<MemoryAccess> out) {
        for (int pass = 0; pass < passes; pass++) {
            for (int i = 0; i < elementCount; i += strideElements) {
                read(out, elementAddress(baseAddress, i));
            }
        }
    }

    @Override
    public String turkishName() {
        return String.format("Sabit Adımlı Erişim (adım=%d eleman)", strideElements);
    }

    @Override
    public String description() {
        return String.format(
                "Dizide %d elemanlık (%d bayt) sabit sıçramalarla ilerler. Adım blok boyutunu "
                        + "aştığında getirilen her bloğun yalnızca küçük bir kısmı kullanılır ve uzamsal "
                        + "yerellik kaybolur. Stride prefetcher'ın next-line'a üstünlüğünü gösterir.",
                strideElements, strideElements * ELEMENT_SIZE);
    }
}
