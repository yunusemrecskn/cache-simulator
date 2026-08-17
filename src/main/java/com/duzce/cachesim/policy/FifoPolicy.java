package com.duzce.cachesim.policy;

import com.duzce.cachesim.core.CacheLine;
import com.duzce.cachesim.core.CacheSet;

/**
 * FIFO — First In, First Out (İlk Giren İlk Çıkar).
 *
 * <p>Sete en önce giren satırı atar; sonradan kaç kez kullanıldığına bakmaz.
 *
 * <p>LRU'dan farkı tam olarak budur: LRU "en son ne zaman <b>kullanıldı</b>"a bakar,
 * FIFO "ne zaman <b>geldi</b>"ye bakar. Sürekli kullanılan bir satır bile,
 * yaşlandığı için FIFO tarafından atılabilir. Bu yüzden genelde LRU'dan kötüdür.
 *
 * <p>Donanımda çok ucuzdur: set başına tek bir sayaç (sıradaki kurban) yeter.
 */
public class FifoPolicy implements ReplacementPolicy {

    @Override
    public String turkishName() {
        return "FIFO (İlk Giren İlk Çıkar)";
    }

    @Override
    public int selectVictim(CacheSet set) {
        int victimWay = 0;
        long earliestInsert = Long.MAX_VALUE;

        for (int way = 0; way < set.associativity(); way++) {
            CacheLine line = set.line(way);
            if (line.getInsertTime() < earliestInsert) {
                earliestInsert = line.getInsertTime();
                victimWay = way;
            }
        }
        return victimWay;
    }

    @Override
    public String explanation() {
        return "Sete en önce giren satırı atar, sonradan kaç kez kullanıldığına bakmaz. "
                + "Donanımda çok ucuzdur ama sık kullanılan satırları da atabildiği için LRU'dan kötüdür.";
    }
}
