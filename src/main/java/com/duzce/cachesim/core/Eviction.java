package com.duzce.cachesim.core;

/**
 * Yer açmak için bir satırın atılması olayı.
 *
 * <p>Set doluyken yeni bir blok gelirse, replacement politikası bir kurban seçer
 * ve o satır atılır. Kurban <b>kirli</b> (dirty) ise, içindeki değişiklik henüz
 * alt seviyeye yansımamıştır — atılmadan önce geri yazılması gerekir.
 * Hiyerarşi bu kaydı görüp alt seviyeye bir yazma gönderir.
 *
 * @param wayIndex     atılan satırın way indeksi
 * @param tag          atılan bloğun etiketi
 * @param blockAddress atılan bloğun tam adresi — alt seviyeye geri yazarken gerekir
 * @param dirty        atılan satır kirli miydi? (true → geri yazma trafiği doğar)
 */
public record Eviction(int wayIndex, long tag, long blockAddress, boolean dirty) {

    /** Bu atma alt seviyeye geri yazma trafiği üretir mi? */
    public boolean causesWriteBack() {
        return dirty;
    }

    @Override
    public String toString() {
        return String.format("way%d tag=0x%X%s", wayIndex, tag, dirty ? " (kirli → geri yazıldı)" : "");
    }
}
