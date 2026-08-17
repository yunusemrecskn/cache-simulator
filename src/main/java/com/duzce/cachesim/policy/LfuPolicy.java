package com.duzce.cachesim.policy;

import com.duzce.cachesim.core.CacheLine;
import com.duzce.cachesim.core.CacheSet;

/**
 * LFU — Least Frequently Used (En Az Kullanılan).
 *
 * <p>En az sayıda erişilen satırı atar. Mantığı: "çok kullanılan veri değerlidir."
 *
 * <p><b>Bilinen zayıflığı — bayatlama (cache pollution):</b> Programın başında
 * yoğun kullanılıp sonra bir daha dokunulmayan bir blok, yüksek sayacı sayesinde
 * cache'te sonsuza kadar kalır ve gerçekten gereken bloklara yer bırakmaz.
 * LRU bu tuzağa düşmez çünkü sayıya değil <b>tazeliğe</b> bakar.
 *
 * <p>Eşitlik durumunda (aynı kullanım sayısı) en eski erişilen satır seçilir —
 * yani LFU eşitlikte LRU gibi davranır.
 */
public class LfuPolicy implements ReplacementPolicy {

    @Override
    public String turkishName() {
        return "LFU (En Az Kullanılan)";
    }

    @Override
    public int selectVictim(CacheSet set) {
        int victimWay = 0;
        long lowestCount = Long.MAX_VALUE;
        long oldestTime = Long.MAX_VALUE;

        for (int way = 0; way < set.associativity(); way++) {
            CacheLine line = set.line(way);
            long count = line.getUseCount();
            long time = line.getLastAccessTime();

            // Daha az kullanılan kazanır; eşitlikte daha eski erişilen kazanır.
            if (count < lowestCount || (count == lowestCount && time < oldestTime)) {
                lowestCount = count;
                oldestTime = time;
                victimWay = way;
            }
        }
        return victimWay;
    }

    @Override
    public String explanation() {
        return "En az erişilen satırı atar. Başta çok kullanılıp sonra terk edilen blokların "
                + "cache'te takılı kalması (bayatlama) bu politikanın bilinen zayıflığıdır.";
    }
}
