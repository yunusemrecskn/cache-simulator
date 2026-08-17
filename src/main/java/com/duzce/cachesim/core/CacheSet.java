package com.duzce.cachesim.core;

import java.util.HashMap;
import java.util.Map;

/**
 * Bir cache seti — aynı index'e düşen blokların yarıştığı yer.
 *
 * <p>Set, {@code associativity} kadar {@link CacheLine} (way) içerir:
 * <pre>
 *   4-way bir set:
 *       way0        way1        way2        way3
 *   [ 0x1F2 ]   [ 0x0A5 ]   [  ---  ]   [ 0x330* ]
 * </pre>
 *
 * <p>Bir blok yalnızca index'inin işaret ettiği <b>tek bir sete</b> girebilir,
 * ama o setin herhangi bir way'ine yerleşebilir. Associativity ne kadar yüksekse
 * aynı sete düşen bloklar birbirini o kadar az kovar — <b>conflict miss</b> azalır.
 *
 * <p>Uç durumlar:
 * <ul>
 *   <li><b>associativity = 1</b> → direct-mapped: her bloğun tek bir yeri var</li>
 *   <li><b>set sayısı = 1</b> → fully-associative: blok istediği yere girebilir</li>
 * </ul>
 *
 * <h2>Arama hızı üzerine bir not</h2>
 * Donanımda bir setteki tüm way'ler <i>aynı anda</i> karşılaştırılır (paralel
 * karşılaştırıcılar). Yazılımda bunu sırayla yapmak zorundayız. Küçük
 * associativity'de (4-8 way) dizi taraması en hızlı yoldur. Ama 3C sınıflandırması
 * için kullanılan <b>fully-associative gölge cache</b>'te tek sette yüzlerce way
 * olur ve doğrusal tarama simülasyonu belirgin şekilde yavaşlatır. Bu yüzden
 * associativity {@value #INDEX_THRESHOLD}'in üzerindeyse etiket→way eşlemesi
 * için ayrıca bir sözlük tutulur ve arama sabit zamanlı olur.
 */
public class CacheSet {

    /** Bu değerin üzerindeki associativity'de sözlük tabanlı aramaya geçilir. */
    private static final int INDEX_THRESHOLD = 8;

    private final int index;
    private final CacheLine[] lines;

    /** Yüksek associativity'de hızlı arama için etiket→way sözlüğü; küçükte {@code null}. */
    private final Map<Long, Integer> tagIndex;

    /** Geçerli satır sayısı — boş way aramasını kısa devre etmek için. */
    private int validCount;

    /**
     * @param index         bu setin cache içindeki sıra numarası
     * @param associativity set başına way (satır) sayısı
     */
    public CacheSet(int index, int associativity) {
        if (associativity < 1) {
            throw new IllegalArgumentException("Associativity en az 1 olmalı: " + associativity);
        }
        this.index = index;
        this.lines = new CacheLine[associativity];
        for (int i = 0; i < associativity; i++) {
            lines[i] = new CacheLine();
        }
        this.tagIndex = associativity > INDEX_THRESHOLD
                ? new HashMap<>(associativity * 2)
                : null;
    }

    /** Bu setin cache içindeki sıra numarası. */
    public int index() {
        return index;
    }

    /** Set başına way sayısı. */
    public int associativity() {
        return lines.length;
    }

    /** Belirli bir way'deki satır. */
    public CacheLine line(int wayIndex) {
        return lines[wayIndex];
    }

    /** Tüm way'ler — replacement politikalarının tarama yapması için. */
    public CacheLine[] lines() {
        return lines;
    }

    /**
     * Aranan etiketi tutan way'i bulur.
     *
     * @return way indeksi, bulunamazsa -1
     */
    public int findWay(long tag) {
        if (tagIndex != null) {
            Integer way = tagIndex.get(tag);
            return way == null ? -1 : way;
        }
        for (int way = 0; way < lines.length; way++) {
            if (lines[way].matches(tag)) {
                return way;
            }
        }
        return -1;
    }

    /**
     * Boş (geçersiz) bir way arar.
     *
     * <p>Boş yer varsa replacement politikasına hiç sorulmaz — cache doğal
     * olarak oraya yerleştirir. Politika ancak set tamamen dolduğunda devreye girer.
     *
     * @return boş way indeksi, hepsi doluysa -1
     */
    public int findFreeWay() {
        if (validCount == lines.length) {
            return -1;
        }
        for (int way = 0; way < lines.length; way++) {
            if (!lines[way].isValid()) {
                return way;
            }
        }
        return -1;
    }

    /**
     * Bir way'e yeni blok yerleştirir ve set defterini günceller.
     *
     * <p>Satırlara doğrudan {@code line(way).install(...)} çağrısı yapmak yerine
     * bu metodun kullanılması gerekir; aksi hâlde hızlı arama sözlüğü ile
     * gerçek içerik birbirinden ayrışır.
     */
    public void install(int wayIndex, long tag, long currentTime, boolean byPrefetcher) {
        CacheLine line = lines[wayIndex];

        if (line.isValid()) {
            if (tagIndex != null) {
                tagIndex.remove(line.getTag());
            }
        } else {
            validCount++;
        }

        line.install(tag, currentTime, byPrefetcher);

        if (tagIndex != null) {
            tagIndex.put(tag, wayIndex);
        }
    }

    /** Bir way'i boşaltır ve set defterini günceller. */
    public void invalidate(int wayIndex) {
        CacheLine line = lines[wayIndex];
        if (!line.isValid()) {
            return;
        }
        if (tagIndex != null) {
            tagIndex.remove(line.getTag());
        }
        line.invalidate();
        validCount--;
    }

    /** Setteki tüm way'ler dolu mu? */
    public boolean isFull() {
        return validCount == lines.length;
    }

    /** Setteki geçerli satır sayısı — arayüzde doluluk göstergesi için. */
    public int validCount() {
        return validCount;
    }

    /** Setteki tüm satırları boşaltır. */
    public void clear() {
        for (CacheLine line : lines) {
            line.invalidate();
        }
        if (tagIndex != null) {
            tagIndex.clear();
        }
        validCount = 0;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("set" + index + " ");
        for (CacheLine line : lines) {
            sb.append(line.displayText()).append(' ');
        }
        return sb.toString().trim();
    }
}
