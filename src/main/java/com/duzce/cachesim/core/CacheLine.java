package com.duzce.cachesim.core;

/**
 * Cache'teki tek bir satır (line / block frame).
 *
 * <p>Gerçek donanımda bir satır şöyle görünür:
 * <pre>
 *   [ V ][ D ][   TAG   ][        VERİ (64 bayt)        ]
 *     │    │       │                    │
 *     │    │       │                    └─ simülatörde tutmuyoruz:
 *     │    │       │                       hit/miss için veri gerekmez
 *     │    │       └─ bu satırdaki blok hangisi?
 *     │    └─ yazıldı mı? (atılırken belleğe geri yazılmalı mı?)
 *     └─ içinde geçerli veri var mı?
 * </pre>
 *
 * <p><b>Veriyi neden tutmuyoruz?</b> Simülatör performans ölçer, program çalıştırmaz.
 * Bir erişimin hit mi miss mi olduğu sadece valid/tag bilgisine bağlıdır; içerideki
 * baytların değeri sonucu değiştirmez. Bu sayede 64 baytlık blokları saklamadan
 * milyonlarca erişimi hızla simüle edebiliriz.
 *
 * <p>Zaman damgaları ({@code lastAccessTime}, {@code insertTime}) ve {@code useCount},
 * replacement politikalarının kurban seçerken okuduğu bilgilerdir.
 */
public class CacheLine {

    /** Bu satırda geçerli bir blok var mı? Başlangıçta tüm satırlar geçersizdir. */
    private boolean valid;

    /** Yazıldı mı? Atılırken alt seviyeye geri yazılması gerekir. */
    private boolean dirty;

    /** Bu satırdaki bloğun etiketi. {@code valid} false ise anlamsızdır. */
    private long tag;

    /** Bu satıra en son ne zaman erişildi? → LRU kullanır. */
    private long lastAccessTime;

    /** Bu satır cache'e ne zaman girdi? → FIFO kullanır. */
    private long insertTime;

    /** Bu satıra kaç kez erişildi? → LFU kullanır. */
    private long useCount;

    /** Bu satır prefetcher tarafından mı getirildi? → prefetch isabet oranı için. */
    private boolean prefetched;

    /** Yeni bir cache satırı — başlangıçta boş (invalid). */
    public CacheLine() {
        invalidate();
    }

    /**
     * Bu satır aranan bloğu tutuyor mu?
     * Hem geçerli olmalı hem de etiketi tutmalı.
     */
    public boolean matches(long searchTag) {
        return valid && tag == searchTag;
    }

    /**
     * Satıra yeni bir blok yerleştirir. Önceki içerik neyse silinir —
     * çağıran taraf gerekiyorsa önce {@link #isDirty()} kontrolüyle geri yazmalıdır.
     *
     * @param newTag       yeni bloğun etiketi
     * @param currentTime  simülasyon saati (zaman damgaları için)
     * @param byPrefetcher bu blok prefetcher tarafından mı getirildi?
     */
    public void install(long newTag, long currentTime, boolean byPrefetcher) {
        this.valid = true;
        this.dirty = false;
        this.tag = newTag;
        this.insertTime = currentTime;
        this.lastAccessTime = currentTime;
        this.useCount = 1;
        this.prefetched = byPrefetcher;
    }

    /** Satıra erişildi — LRU ve LFU'nun okuduğu sayaçları tazeler. */
    public void touch(long currentTime) {
        this.lastAccessTime = currentTime;
        this.useCount++;
    }

    /** Satırı boşaltır (geçersiz kılar). */
    public void invalidate() {
        this.valid = false;
        this.dirty = false;
        this.tag = -1;
        this.lastAccessTime = -1;
        this.insertTime = -1;
        this.useCount = 0;
        this.prefetched = false;
    }

    // --- Erişimciler -------------------------------------------------------

    public boolean isValid() {
        return valid;
    }

    public boolean isDirty() {
        return dirty;
    }

    /** Yazma olduğunda satırı kirli işaretler (write-back politikasında). */
    public void markDirty() {
        this.dirty = true;
    }

    /** Geri yazma yapıldıktan sonra kirliliği temizler. */
    public void clearDirty() {
        this.dirty = false;
    }

    public long getTag() {
        return tag;
    }

    public long getLastAccessTime() {
        return lastAccessTime;
    }

    public long getInsertTime() {
        return insertTime;
    }

    public long getUseCount() {
        return useCount;
    }

    public boolean wasPrefetched() {
        return prefetched;
    }

    /** Prefetch ile gelen satıra gerçek bir erişim olduğunda işareti kaldırılır. */
    public void clearPrefetchFlag() {
        this.prefetched = false;
    }

    /** Arayüzdeki cache ızgarasında hücre içinde gösterilecek metin. */
    public String displayText() {
        if (!valid) {
            return "---";
        }
        return String.format("0x%X%s", tag, dirty ? "*" : "");
    }

    @Override
    public String toString() {
        if (!valid) {
            return "[bos]";
        }
        return String.format("[V%s tag=0x%X kullanim=%d]", dirty ? " D" : "", tag, useCount);
    }
}
