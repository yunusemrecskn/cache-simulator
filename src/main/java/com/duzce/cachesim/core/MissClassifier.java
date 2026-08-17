package com.duzce.cachesim.core;

/**
 * Bir miss'in <b>neden</b> olduğunu belirleyen birim (3C modeli).
 *
 * <p>Arayüz {@code core} paketinde durur ki {@link Cache} sınıfı sınıflandırmanın
 * nasıl yapıldığını bilmek zorunda kalmasın — sadece "birine sor" der.
 * Gerçek uygulama {@code stats} paketindedir.
 *
 * @see com.duzce.cachesim.stats.ThreeCClassifier
 */
public interface MissClassifier {

    /**
     * Her erişimde çağrılır — hit olsa bile, çünkü sınıflandırıcının kendi
     * gölge yapısını asıl cache ile aynı adımda tutması gerekir.
     *
     * @param blockAddress erişilen bloğun numarası
     * @param wasHit       asıl cache'te hit mi oldu?
     * @return hit ise {@link MissType#NONE}, değilse miss'in sebebi
     */
    MissType classify(long blockAddress, boolean wasHit);

    /** Simülasyon sıfırlanırken iç durumu temizler. */
    void reset();
}
