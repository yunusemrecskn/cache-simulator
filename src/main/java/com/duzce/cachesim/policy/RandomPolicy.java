package com.duzce.cachesim.policy;

import com.duzce.cachesim.core.CacheSet;
import java.util.Random;

/**
 * RANDOM — Rastgele seçim.
 *
 * <p>Setteki way'lerden birini rastgele atar. Hiçbir geçmiş bilgisi tutmaz,
 * donanımda neredeyse bedavadır (basit bir sözde-rastgele sayaç yeter).
 *
 * <p><b>Şaşırtıcı sonuç:</b> Büyük ve yüksek associativity'li cache'lerde
 * LRU'ya çok yaklaşır. Sebebi, associativity arttıkça "hangi satırı atarsan at"
 * farkının azalmasıdır. Bu yüzden bazı gerçek işlemciler L2/L3 seviyesinde
 * rastgele veya rastgeleye yakın politikalar kullanır.
 *
 * <p>Deneylerin tekrarlanabilir olması için sabit bir tohum (seed) kullanılır —
 * aynı simülasyon her çalıştırıldığında aynı sonucu verir. Bu, rapordaki
 * sayıların tutarlı olması açısından önemlidir.
 */
public class RandomPolicy implements ReplacementPolicy {

    /** Tekrarlanabilirlik için sabit tohum. */
    private static final long SEED = 42L;

    private Random random = new Random(SEED);

    @Override
    public String turkishName() {
        return "Random (Rastgele)";
    }

    @Override
    public int selectVictim(CacheSet set) {
        return random.nextInt(set.associativity());
    }

    @Override
    public void reset() {
        // Aynı tohumdan yeniden başlat → deney tekrar edilebilir kalsın.
        random = new Random(SEED);
    }

    @Override
    public String explanation() {
        return "Kurbanı rastgele seçer. Hiç geçmiş bilgisi tutmadığı için donanımda en ucuz "
                + "politikadır; yüksek associativity'de LRU'ya şaşırtıcı derecede yaklaşır.";
    }
}
