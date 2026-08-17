package com.duzce.cachesim.prefetch;

/**
 * Stride (Sabit Adım) prefetcher — düzenli sıçramaları öğrenen strateji.
 *
 * <p>Next-line yalnızca "+1" desenini yakalar. Ama gerçek programlarda erişimler
 * sık sık sabit ama 1'den büyük adımlarla ilerler:
 *
 * <pre>
 *   Bir matrisin SÜTUNUNU gezerken:
 *     B[0][j], B[1][j], B[2][j] ...
 *   adresler her seferinde satır uzunluğu kadar sıçrar → adım = N
 * </pre>
 *
 * <p><b>Nasıl öğrenir?</b> Ardışık iki erişim arasındaki farkı (stride) hatırlar.
 * Aynı fark üst üste tekrarlarsa "desen tuttu" der ve bir sonraki adresi tahmin eder:
 *
 * <pre>
 *   fark = suanki - onceki
 *   if (fark == oncekiFark) guven++  else  guven = 0, oncekiFark = fark
 *   if (guven >= esik)  getir(suanki + fark)
 * </pre>
 *
 * <p><b>Güven sayacı neden var?</b> Tek bir tesadüfi eşleşmeye kanıp yanlış blok
 * getirmemek için. Desenin en az {@code CONFIDENCE_THRESHOLD} kez üst üste
 * tutması beklenir; ancak o zaman prefetch başlar. Bu, rastgele erişim yapan
 * programlarda prefetcher'ın zarar vermesini engeller.
 */
public class StridePrefetcher implements Prefetcher {

    /** Prefetch başlamadan önce desenin kaç kez üst üste tutması gerektiği. */
    private static final int CONFIDENCE_THRESHOLD = 2;

    /** Henüz erişim görülmediğini belirten işaret. */
    private static final long NO_PREVIOUS = Long.MIN_VALUE;

    private long previousBlock = NO_PREVIOUS;
    private long lastStride;
    private int confidence;

    @Override
    public String turkishName() {
        return "Stride (Sabit Adım)";
    }

    @Override
    public long[] onAccess(long blockAddress, boolean wasMiss) {
        if (previousBlock == NO_PREVIOUS) {
            previousBlock = blockAddress;
            return NONE;
        }

        long stride = blockAddress - previousBlock;
        previousBlock = blockAddress;

        // Aynı bloğa tekrar erişim desen sayılmaz.
        if (stride == 0) {
            return NONE;
        }

        if (stride == lastStride) {
            confidence++;
        } else {
            lastStride = stride;
            confidence = 0;
            return NONE;
        }

        if (confidence < CONFIDENCE_THRESHOLD) {
            return NONE;
        }

        long predicted = blockAddress + stride;
        if (predicted < 0) {
            return NONE;
        }
        return new long[]{predicted};
    }

    @Override
    public void reset() {
        previousBlock = NO_PREVIOUS;
        lastStride = 0;
        confidence = 0;
    }

    @Override
    public String explanation() {
        return "Ardışık erişimler arasındaki farkı öğrenir. Aynı adım üst üste tekrarlarsa "
                + "bir sonraki adresi tahmin edip önceden getirir. Matris sütunu gezme gibi "
                + "sabit sıçramalı desenlerde next-line'ın yakalayamadığı erişimleri yakalar.";
    }
}
