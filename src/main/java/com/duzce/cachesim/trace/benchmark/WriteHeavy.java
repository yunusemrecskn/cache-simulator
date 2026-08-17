package com.duzce.cachesim.trace.benchmark;

import com.duzce.cachesim.core.MemoryAccess;
import java.util.List;

/**
 * Yazma yoğun iş yükü — <b>write-back / write-through farkını</b> gösteren benchmark.
 *
 * <pre>
 *   for (tur = 0; tur &lt; T; tur++)
 *       for (i = 0; i &lt; n; i++)
 *           sayac[i]++;        // oku + yaz
 * </pre>
 *
 * <p>Küçük bir sayaç dizisi defalarca güncellenir. Dizi cache'e rahatça sığar,
 * yani tüm erişimler ilk turdan sonra hit olur. Hit oranı her iki yazma
 * politikasında da neredeyse aynıdır — <b>fark hit oranında değil, bellek
 * trafiğinde ortaya çıkar:</b>
 *
 * <pre>
 *   WRITE-THROUGH : her yazma alt seviyeye gider
 *                   → T × n adet bellek yazması
 *
 *   WRITE-BACK    : yazmalar cache'te birikir, satır dirty kalır
 *                   → yalnızca satır atılırken bir kez yazılır
 *                   → n/16 civarı bellek yazması   (100 kat az)
 * </pre>
 *
 * <p>Demoda bu iki sayı yan yana gösterilir. Hoca "write-back neden tercih edilir?"
 * diye sorduğunda cevap ekranda durmaktadır: hit oranları eşit, trafik farkı 100 kat.
 *
 * <p>Ayrıca write-allocate / no-write-allocate karşılaştırması için de kullanılır:
 * dizi tekrar tekrar okunduğu için burada write-allocate kazançlıdır.
 */
public class WriteHeavy extends BenchmarkGenerator {

    private final long baseAddress;
    private final int elementCount;
    private final int passes;
    private final boolean readBeforeWrite;

    /**
     * @param baseAddress     sayaç dizisinin adresi
     * @param elementCount    sayaç sayısı
     * @param passes          dizi kaç kez baştan sona güncellenecek
     * @param readBeforeWrite {@code sayac[i]++} gibi önce okuyup sonra mı yazsın,
     *                        yoksa {@code sayac[i] = 0} gibi doğrudan mı yazsın
     */
    public WriteHeavy(long baseAddress, int elementCount, int passes, boolean readBeforeWrite) {
        this.baseAddress = baseAddress;
        this.elementCount = elementCount;
        this.passes = passes;
        this.readBeforeWrite = readBeforeWrite;
    }

    /** Varsayılan: 2048 sayaçlı (8 KB) dizi, 100 tur artırma. */
    public static WriteHeavy defaultWriteHeavy() {
        return new WriteHeavy(0x10000, 2048, 100, true);
    }

    /**
     * Dizi doldurma deseni ({@code memset} gibi): okumadan doğrudan yazar.
     *
     * <p>No-write-allocate'in getirme trafiğini nasıl sıfırladığını gösterir
     * (8.192 → 0). Ancak bu modelde yazmalar birleştirilmediği için her yazma
     * ayrı bir istek olarak alt seviyeye iner ve <b>toplam</b> trafik yine de
     * write-allocate'in üstünde kalır. Gerçek işlemcilerde bu farkı yazma
     * birleştiren tamponlar kapatır; onu modellemek kapsam dışıdır.
     */
    public static WriteHeavy fillPattern() {
        return new WriteHeavy(0x10000, 65536, 2, false);
    }

    @Override
    protected void generate(List<MemoryAccess> out) {
        for (int pass = 0; pass < passes; pass++) {
            for (int i = 0; i < elementCount; i++) {
                long address = elementAddress(baseAddress, i);
                if (readBeforeWrite) {
                    read(out, address);
                }
                write(out, address);
            }
        }
    }

    @Override
    public String turkishName() {
        return readBeforeWrite
                ? String.format("Yazma Yoğun (%d sayaç × %d tur)", elementCount, passes)
                : String.format("Dizi Doldurma (%d eleman × %d tur)", elementCount, passes);
    }

    @Override
    public String description() {
        if (readBeforeWrite) {
            return String.format(
                    "Cache'e sığan %d KB'lık bir sayaç dizisini %d kez günceller. Hit oranı her iki "
                            + "yazma politikasında da yüksektir; fark bellek trafiğinde ortaya çıkar. "
                            + "Write-through her yazmayı belleğe iletirken, write-back yalnızca satır "
                            + "atılırken bir kez yazar.",
                    (elementCount * ELEMENT_SIZE) / 1024, passes);
        }
        return String.format(
                "%d KB'lık bir diziyi okumadan baştan sona doldurur (memset deseni). Bloklar "
                        + "yazılmadan önce hiç okunmadığı için no-write-allocate blok getirmeyi "
                        + "tamamen ortadan kaldırır (8.192 getirme → 0). Buna karşılık her yazma "
                        + "tek tek alt seviyeye iner; yazmaları birleştiren bir yazma tamponu "
                        + "modellenmediğinden toplam trafik yine de write-allocate'in üstünde "
                        + "kalır (262.144 / 15.872).",
                (elementCount * ELEMENT_SIZE) / 1024);
    }
}
