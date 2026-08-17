package com.duzce.cachesim.policy;

import com.duzce.cachesim.core.CacheLine;
import com.duzce.cachesim.core.CacheSet;

/**
 * LRU — Least Recently Used (En Uzun Süredir Kullanılmayan).
 *
 * <p>En uzun süredir dokunulmayan satırı atar. Mantığı <b>zamansal yerellik</b>
 * varsayımıdır: az önce kullandığın veriyi yakında yine kullanırsın; uzun
 * süredir kullanmadığını muhtemelen bir daha kullanmazsın.
 *
 * <p>Pratikte en iyi sonuçları veren politikadır — ama gerçek donanımda pahalıdır:
 * N-way bir sette tam sıralamayı tutmak N·log2(N) bit gerektirir ve her erişimde
 * güncellenmesi gerekir. Bu yüzden gerçek işlemciler {@link PlruPolicy} kullanır.
 *
 * <p>Simülatörde bu maliyet yok: her satırın {@code lastAccessTime} damgasını
 * okuyup en küçüğü seçmek yeterli.
 */
public class LruPolicy implements ReplacementPolicy {

    @Override
    public String turkishName() {
        return "LRU (En Uzun Süredir Kullanılmayan)";
    }

    @Override
    public int selectVictim(CacheSet set) {
        int victimWay = 0;
        long oldestTime = Long.MAX_VALUE;

        for (int way = 0; way < set.associativity(); way++) {
            CacheLine line = set.line(way);
            if (line.getLastAccessTime() < oldestTime) {
                oldestTime = line.getLastAccessTime();
                victimWay = way;
            }
        }
        return victimWay;
    }

    @Override
    public String explanation() {
        return "En uzun süredir erişilmemiş satırı atar. Zamansal yerellikten faydalanır ve "
                + "genelde en iyi hit oranını verir; ancak donanımda uygulanması pahalıdır.";
    }
}
