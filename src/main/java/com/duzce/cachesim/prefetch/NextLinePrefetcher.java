package com.duzce.cachesim.prefetch;

/**
 * Next-Line (Sonraki Satır) prefetcher — en basit ve en yaygın strateji.
 *
 * <p>Kuralı tek cümle: <b>"N. bloğa erişildiyse N+1'i de getir."</b>
 *
 * <p>Dayandığı varsayım uzamsal yereliktir. Bir diziyi baştan sona tararken
 * erişimler zaten sırayla ilerler; bir sonraki bloğu önceden getirmek
 * neredeyse her seferinde isabet eder.
 *
 * <p>Sadece <b>miss</b> durumunda tetiklenir. Hit'te de tetiklenseydi aynı
 * blokları defalarca ister, boşuna trafik üretirdi.
 *
 * <p>{@code degree} parametresi kaç blok ileriye bakılacağını belirler:
 * degree=1 → N+1; degree=2 → N+1 ve N+2. Daha agresif prefetch daha çok
 * compulsory miss'i yakalar ama yanlış tahmin riski de artar.
 */
public class NextLinePrefetcher implements Prefetcher {

    private final int degree;

    /** Varsayılan: yalnızca bir sonraki bloğu getir. */
    public NextLinePrefetcher() {
        this(1);
    }

    /**
     * @param degree kaç blok ileriye kadar getirilecek (en az 1)
     */
    public NextLinePrefetcher(int degree) {
        if (degree < 1) {
            throw new IllegalArgumentException("Prefetch derecesi en az 1 olmalı: " + degree);
        }
        this.degree = degree;
    }

    @Override
    public String turkishName() {
        return degree == 1 ? "Next-Line (Sonraki Satır)" : "Next-Line ×" + degree;
    }

    @Override
    public long[] onAccess(long blockAddress, boolean wasMiss) {
        if (!wasMiss) {
            return NONE;
        }
        long[] blocks = new long[degree];
        for (int i = 0; i < degree; i++) {
            blocks[i] = blockAddress + i + 1;
        }
        return blocks;
    }

    @Override
    public String explanation() {
        return "Bir blok miss olduğunda hemen ardındaki bloğu da getirir. Sıralı tarama yapan "
                + "programlarda (dizi gezme, matris satır okuma) compulsory miss'leri büyük ölçüde siler.";
    }
}
