package com.duzce.cachesim.trace;

import com.duzce.cachesim.core.MemoryAccess;
import java.util.List;

/**
 * Bir erişim listesi (trace) kaynağı.
 *
 * <p>Simülatör gerçek program çalıştırmaz; bir <b>erişim listesi</b> okur.
 * Bu liste ya bir dosyadan gelir ({@link TraceFileSource}) ya da bilinen bir
 * algoritmanın erişim desenini taklit eden bir üreteçten
 * ({@link com.duzce.cachesim.trace.benchmark.BenchmarkGenerator}).
 *
 * <p><b>Neden liste, akış değil?</b> Aynı trace'i birden fazla yapılandırmada
 * koşturmak zorundayız — karşılaştırma sekmesi ve deney süpürmeleri bunun
 * üzerine kurulu. Erişimler bellekte tutulunca tekrar tekrar oynatmak bedava olur.
 * Bir milyon erişim yaklaşık 30 MB yer kaplar; öğrenci projesi ölçeğinde sorun değildir.
 */
public interface TraceSource {

    /** Arayüzde gösterilecek Türkçe ad — örn. "Matris Çarpımı 128×128 (naive)". */
    String turkishName();

    /** Bu trace'in ne yaptığını anlatan kısa açıklama. */
    String description();

    /** Erişimlerin tamamı, sırayla. */
    List<MemoryAccess> accesses();

    /** Erişim sayısı. */
    default int size() {
        return accesses().size();
    }
}
