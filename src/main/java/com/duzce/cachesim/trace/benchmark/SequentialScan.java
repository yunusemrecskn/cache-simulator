package com.duzce.cachesim.trace.benchmark;

import com.duzce.cachesim.core.MemoryAccess;
import java.util.List;

/**
 * Sıralı tarama — bir diziyi baştan sona okumak.
 *
 * <pre>
 *   for (int i = 0; i &lt; n; i++)  toplam += dizi[i];
 * </pre>
 *
 * <p><b>Uzamsal yerelliğin saf hâli.</b> 64 baytlık bloklarda 4 baytlık int'ler
 * okunuyorsa, bir blok getirildikten sonra 16 erişim art arda hit olur:
 * miss oranı ideal olarak 1/16 ≈ %6,25'tir.
 *
 * <p>Bu yüzden <b>blok boyutu deneyinin</b> temel benchmark'ıdır: blok büyüdükçe
 * her miss daha çok veri getirir ve miss oranı düşer. Ama sonsuza kadar değil —
 * çok büyük bloklar cache'teki blok sayısını azaltır ve miss oranı tekrar yükselir.
 * Ortaya çıkan U eğrisi sunumda gösterilecek grafiktir.
 *
 * <p>Ayrıca next-line prefetcher'ın en parladığı desendir: bir sonraki blok
 * neredeyse her zaman gerçekten istenir.
 */
public class SequentialScan extends BenchmarkGenerator {

    private final long baseAddress;
    private final int elementCount;
    private final int passes;

    /**
     * @param baseAddress  dizinin başlangıç adresi
     * @param elementCount dizideki eleman sayısı
     * @param passes       dizi kaç kez baştan sona taranacak
     */
    public SequentialScan(long baseAddress, int elementCount, int passes) {
        this.baseAddress = baseAddress;
        this.elementCount = elementCount;
        this.passes = passes;
    }

    /** Varsayılan: 0x10000'den başlayan 8192 elemanlık dizi, 4 tur. */
    public static SequentialScan defaultScan() {
        return new SequentialScan(0x10000, 8192, 4);
    }

    @Override
    protected void generate(List<MemoryAccess> out) {
        for (int pass = 0; pass < passes; pass++) {
            for (int i = 0; i < elementCount; i++) {
                read(out, elementAddress(baseAddress, i));
            }
        }
    }

    @Override
    public String turkishName() {
        return String.format("Sıralı Tarama (%d eleman × %d tur)", elementCount, passes);
    }

    @Override
    public String description() {
        return "Bir diziyi baştan sona okur. Uzamsal yerelliğin en saf örneğidir: bir blok "
                + "getirildikten sonra o bloktaki tüm elemanlar art arda hit olur. Blok boyutunun "
                + "etkisini ve next-line prefetcher'ın faydasını göstermek için idealdir.";
    }
}
