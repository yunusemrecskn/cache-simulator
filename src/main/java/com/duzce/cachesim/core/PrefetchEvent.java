package com.duzce.cachesim.core;

/**
 * Prefetcher'ın önceden getirdiği bir blok.
 *
 * <p>Bu kaydın var olmasının sebebi <b>dürüst muhasebe</b>dir. Prefetch edilen blok
 * gökten inmez: alt seviyeden getirilir ve bu trafik gerçektir. Ayrıca sete
 * sığmıyorsa mevcut bir satırı kovar; kovulan satır kirliyse ayrıca geri yazma
 * trafiği doğar.
 *
 * <p>Bu maliyetler hesaba katılmazsa prefetching bedava görünür ve
 * "prefetcher açık/kapalı" karşılaştırması yanıltıcı olur —
 * hangi tasarımın gerçekten kazandırdığı anlaşılamaz.
 *
 * @param blockAddress önceden getirilen bloğun bayt adresi
 * @param eviction     yer açmak için atılan satır; atma olmadıysa {@code null}
 */
public record PrefetchEvent(long blockAddress, Eviction eviction) {

    /** Bu prefetch bir satırı kovdu mu? */
    public boolean causedEviction() {
        return eviction != null;
    }

    /** Kovulan satır kirli miydi (geri yazma trafiği doğdu mu)? */
    public boolean causedWriteBack() {
        return eviction != null && eviction.dirty();
    }
}
