package com.duzce.cachesim.core;

import java.awt.Color;

/**
 * Miss'in sebebi — literatürdeki <b>3C modeli</b>.
 *
 * <p>Her miss aynı değildir. Sebebini bilmek, hangi tasarım değişikliğinin
 * işe yarayacağını söyler:
 *
 * <table border="1">
 *   <caption>3C modeli</caption>
 *   <tr><th>Tür</th><th>Sebep</th><th>Çözüm</th></tr>
 *   <tr><td>COMPULSORY</td><td>Bu bloğa ilk kez dokunuluyor</td><td>Daha büyük blok, prefetching</td></tr>
 *   <tr><td>CAPACITY</td><td>Çalışma kümesi cache'e sığmıyor</td><td>Daha büyük cache</td></tr>
 *   <tr><td>CONFLICT</td><td>Yer vardı ama eşleme yüzünden tıkıştı</td><td>Daha fazla associativity, victim cache</td></tr>
 * </table>
 *
 * @see com.duzce.cachesim.stats.ThreeCClassifier sınıflandırmanın nasıl yapıldığı
 */
public enum MissType {

    /** Miss değil — hit oldu. */
    NONE("Hit", new Color(0x2E, 0x7D, 0x32)),

    /**
     * Zorunlu (soğuk başlangıç) miss: blok ilk kez isteniyor,
     * cache'te olması fiziksel olarak imkânsızdı.
     */
    COMPULSORY("Zorunlu", new Color(0x15, 0x65, 0xC0)),

    /**
     * Kapasite miss'i: blok daha önce getirilmişti ama cache toplamda
     * yetmediği için atıldı. Fully-associative bir cache'te bile olurdu.
     */
    CAPACITY("Kapasite", new Color(0xEF, 0x6C, 0x00)),

    /**
     * Çakışma miss'i: cache'te yer vardı, ama blok başka bloklarla aynı sete
     * düştüğü için atıldı. <b>Associativity artırılarak önlenebilir.</b>
     */
    CONFLICT("Çakışma", new Color(0xC6, 0x28, 0x28));

    private final String turkishName;
    private final Color color;

    MissType(String turkishName, Color color) {
        this.turkishName = turkishName;
        this.color = color;
    }

    /** Arayüzde ve grafiklerde gösterilecek Türkçe ad. */
    public String turkishName() {
        return turkishName;
    }

    /** Grafiklerde tutarlı renk kullanmak için. */
    public Color color() {
        return color;
    }

    /** Bu gerçekten bir miss mi (NONE değil mi)? */
    public boolean isMiss() {
        return this != NONE;
    }

    /** Kullanıcıya gösterilecek kısa açıklama — arayüzde ipucu (tooltip) olarak. */
    public String explanation() {
        return switch (this) {
            case NONE -> "Blok cache'te bulundu.";
            case COMPULSORY -> "Bu bloğa ilk kez erişiliyor; cache'te olması imkânsızdı. "
                    + "Çözüm: daha büyük blok boyutu veya prefetching.";
            case CAPACITY -> "Cache toplamda yetersiz kaldı; blok daha önce getirilip atılmıştı. "
                    + "Çözüm: daha büyük cache.";
            case CONFLICT -> "Cache'te boş yer vardı ama blok, eşleme kuralı yüzünden dolu bir sete düştü. "
                    + "Çözüm: associativity artırmak veya victim cache.";
        };
    }
}
