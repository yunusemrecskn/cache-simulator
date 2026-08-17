package com.duzce.cachesim.policy;

import com.duzce.cachesim.core.CacheSet;

/**
 * Bir set dolduğunda hangi satırın atılacağına karar veren strateji.
 *
 * <p>Cache'e yeni bir blok gelecek ve setteki tüm way'ler doluysa, birini
 * feda etmek gerekir. Hangisini? İşte bu arayüzün cevapladığı soru budur.
 *
 * <p><b>Kullanım akışı:</b>
 * <pre>
 *   1. Cache kurulurken   → initialize(setCount, associativity)
 *   2. Her hit'te         → onAccess(set, way)        (politika durumunu tazeler)
 *   3. Set dolu + miss    → selectVictim(set)         (kurbanı seçer)
 *   4. Yeni blok konunca  → onAccess(set, way)        (yeni satır "taze" sayılır)
 * </pre>
 *
 * <p>Politikanın kendi durumunu tutması gerekiyorsa (örneğin PLRU'nun ağaç bitleri)
 * {@link #initialize} içinde set sayısı kadar yer ayırır. LRU, FIFO ve LFU gibi
 * politikalar ise satırın kendi üzerindeki zaman damgalarını okur, ek yer istemez.
 */
public interface ReplacementPolicy {

    /** Arayüzde gösterilecek Türkçe ad — örn. "LRU (En Uzun Süredir Kullanılmayan)". */
    String turkishName();

    /**
     * Cache kurulurken bir kez çağrılır. Politika, gerekiyorsa
     * set başına durumunu burada ayırır.
     *
     * @param setCount      cache'teki set sayısı
     * @param associativity set başına way sayısı
     */
    default void initialize(int setCount, int associativity) {
        // Çoğu politikanın ek duruma ihtiyacı yok.
    }

    /**
     * Bu setten atılacak satırın way indeksini seçer.
     *
     * <p>Yalnızca set tamamen doluyken çağrılır — boş (invalid) way varsa
     * cache zaten oraya yerleştirir, politikaya sormaz.
     *
     * @param set kurban aranacak set
     * @return atılacak satırın way indeksi (0 .. associativity-1)
     */
    int selectVictim(CacheSet set);

    /**
     * Bir satıra erişildiğinde (hit) veya yeni satır yerleştirildiğinde çağrılır.
     * Politika "bu satır az önce kullanıldı" bilgisini burada işler.
     *
     * @param set       erişilen set
     * @param wayIndex  erişilen way
     */
    default void onAccess(CacheSet set, int wayIndex) {
        // LRU/LFU gibi politikalar CacheLine üzerindeki sayaçları kullandığı için
        // varsayılan olarak ek iş yoktur.
    }

    /** Simülasyon sıfırlanırken politikanın iç durumunu temizler. */
    default void reset() {
        // Durum tutmayan politikalar için gerek yok.
    }

    /** Bu politikanın nasıl çalıştığını anlatan kısa açıklama (arayüz ipucu). */
    String explanation();
}
