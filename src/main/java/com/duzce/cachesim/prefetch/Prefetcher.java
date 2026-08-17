package com.duzce.cachesim.prefetch;

/**
 * Erişim desenini tahmin edip blokları <b>istenmeden önce</b> getiren birim.
 *
 * <p>Prefetching, {@code COMPULSORY} miss'lere karşı kullanılan başlıca silahtır:
 * bir blok ilk kez isteniyorsa cache'te olamaz — ama gelmesi <i>tahmin</i>
 * edilebilseydi, istendiği anda orada olurdu.
 *
 * <p><b>Bedava değildir:</b> yanlış tahmin edilen her blok, cache'te yer kaplayıp
 * gerçekten gereken bir bloğu kovar (cache kirlenmesi) ve boşuna bellek trafiği
 * üretir. Bu yüzden {@link com.duzce.cachesim.stats.CacheStats#prefetchAccuracy()}
 * ölçülür: isabet oranı düşükse prefetcher zarar veriyor demektir.
 */
public interface Prefetcher {

    /** Hiç blok getirilmeyeceğini belirten boş sonuç. */
    long[] NONE = new long[0];

    /** Arayüzde gösterilecek Türkçe ad. */
    String turkishName();

    /**
     * Bir erişim gerçekleştikten sonra çağrılır; prefetcher hangi blokların
     * önceden getirileceğine karar verir.
     *
     * @param blockAddress erişilen bloğun numarası
     * @param wasMiss      bu erişim miss miydi?
     * @return getirilecek blok numaraları (boş olabilir)
     */
    long[] onAccess(long blockAddress, boolean wasMiss);

    /** Simülasyon sıfırlanırken iç durumu temizler. */
    default void reset() {
        // Durum tutmayan prefetcher'lar için gerek yok.
    }

    /** Arayüz ipucunda gösterilecek açıklama. */
    String explanation();
}
