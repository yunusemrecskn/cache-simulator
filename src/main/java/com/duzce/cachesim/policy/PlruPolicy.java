package com.duzce.cachesim.policy;

import com.duzce.cachesim.core.CacheSet;

/**
 * PLRU — Pseudo-LRU (Ağaç Tabanlı Sözde-LRU).
 *
 * <p><b>Gerçek işlemcilerin kullandığı politika budur.</b> Intel ve ARM
 * çekirdekleri gerçek LRU kullanmaz, çünkü LRU'nun maliyeti way sayısıyla hızla
 * büyür: N-way bir set için tam sıralama tutmak yaklaşık N·log2(N) bit ister.
 * PLRU ise sadece <b>N−1 bit</b> ile LRU'ya çok yakın sonuç verir.
 *
 * <p><b>Nasıl çalışır?</b> Way'ler bir ikili ağacın yaprakları olur, her iç düğümde
 * tek bir bit vardır. Bit "hangi tarafa gidilirse daha eski satır bulunur"u gösterir.
 *
 * <pre>
 *   4-way için 3 bit:
 *
 *              b0                b = 0  → sol dal daha "eski"
 *            ╱    ╲              b = 1  → sağ dal daha "eski"
 *          b1      b2
 *         ╱ ╲     ╱ ╲
 *       w0   w1 w2   w3
 *
 *   KURBAN BULMA:  kökten başla, bitleri takip et, yaprağa in.
 *     b0=0 → sola;  b1=1 → sağa  ⇒ kurban = w1
 *
 *   ERİŞİM SONRASI: gidilen yoldaki bitleri TERSİNE çevir.
 *     (yani "bu dal artık taze, kurbanı öbür tarafta ara")
 * </pre>
 *
 * <p>4-way'de LRU 8 bit isterken PLRU 3 bit yeter; 16-way'de fark daha da açılır.
 * Karşılığında PLRU bazen "en eski"yi değil "eskilerden biri"ni seçer — pratikte
 * hit oranı farkı %1'in altındadır.
 *
 * <p>Associativity ikinin kuvveti değilse ağaç kurulamaz; bu durumda sınıf
 * otomatik olarak LRU davranışına düşer.
 */
public class PlruPolicy implements ReplacementPolicy {

    /** Set başına ağaç bitleri: {@code treeBits[setIndex][dugumIndeksi]}. */
    private int[][] treeBits;

    /** Ağacın derinliği = log2(associativity). */
    private int levels;

    /** Associativity ikinin kuvveti değilse LRU'ya düşeriz. */
    private boolean fallbackToLru;

    private final LruPolicy lruFallback = new LruPolicy();

    @Override
    public String turkishName() {
        return "PLRU (Ağaç Tabanlı Sözde-LRU)";
    }

    @Override
    public void initialize(int setCount, int associativity) {
        fallbackToLru = !isPowerOfTwo(associativity);
        if (fallbackToLru) {
            treeBits = null;
            levels = 0;
            return;
        }
        levels = Integer.numberOfTrailingZeros(associativity); // log2
        // Bir ikili ağaçta yaprak sayısı N ise iç düğüm sayısı N-1'dir.
        treeBits = new int[setCount][Math.max(1, associativity - 1)];
    }

    @Override
    public int selectVictim(CacheSet set) {
        if (fallbackToLru) {
            return lruFallback.selectVictim(set);
        }

        int[] bits = treeBits[set.index()];
        int node = 0;
        int way = 0;

        // Kökten yaprağa in: her düğümde bit hangi tarafı gösteriyorsa oraya git.
        for (int level = 0; level < levels; level++) {
            int direction = bits[node];          // 0 = sol, 1 = sağ
            way = (way << 1) | direction;        // yaprak numarasını bit bit kur
            node = 2 * node + 1 + direction;     // çocuk düğüme geç
        }
        return way;
    }

    @Override
    public void onAccess(CacheSet set, int wayIndex) {
        if (fallbackToLru) {
            return;
        }

        int[] bits = treeBits[set.index()];
        int node = 0;

        // Erişilen yaprağa giden yoldaki bitleri ters yöne çevir:
        // "bu dal taze, bir dahaki kurbanı diğer tarafta ara."
        for (int level = 0; level < levels; level++) {
            int direction = (wayIndex >> (levels - 1 - level)) & 1;
            bits[node] = 1 - direction;
            node = 2 * node + 1 + direction;
        }
    }

    @Override
    public void reset() {
        if (treeBits != null) {
            for (int[] setBits : treeBits) {
                java.util.Arrays.fill(setBits, 0);
            }
        }
    }

    @Override
    public String explanation() {
        return "Way'leri bir ikili ağacın yaprakları gibi düşünür ve sadece N−1 bit kullanır. "
                + "Gerçek Intel/ARM işlemcilerinin yöntemidir: LRU'ya çok yakın sonuç verir, "
                + "ama donanım maliyeti çok daha düşüktür.";
    }

    private static boolean isPowerOfTwo(int value) {
        return value > 0 && (value & (value - 1)) == 0;
    }
}
