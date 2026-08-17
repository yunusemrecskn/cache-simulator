package com.duzce.cachesim.policy;

/**
 * Yazma cache'te <b>bulunduğunda</b> (write hit) ne yapılacağı.
 */
public enum WritePolicy {

    /**
     * Sadece cache'e yaz, satırı "kirli" (dirty) işaretle.
     * Satır atılırken bir kez alt seviyeye yazılır.
     *
     * <p>Aynı satıra 100 kez yazarsan alt seviyeye <b>1</b> yazma gider.
     * Bu yüzden bellek trafiği çok daha düşüktür — modern işlemcilerin tercihi.
     */
    WRITE_BACK("Write-Back (Geri Yazma)"),

    /**
     * Hem cache'e hem alt seviyeye aynı anda yaz. Dirty bit gerekmez,
     * satır atılırken geri yazma da olmaz.
     *
     * <p>Aynı satıra 100 kez yazarsan alt seviyeye <b>100</b> yazma gider.
     * Basit ve tutarlı, ama trafik yoğun.
     */
    WRITE_THROUGH("Write-Through (Doğrudan Yazma)");

    private final String turkishName;

    WritePolicy(String turkishName) {
        this.turkishName = turkishName;
    }

    public String turkishName() {
        return turkishName;
    }

    /** Bu politikada satırlar kirlenebilir mi? */
    public boolean usesDirtyBit() {
        return this == WRITE_BACK;
    }

    public String explanation() {
        return switch (this) {
            case WRITE_BACK -> "Yazma sadece cache'e yapılır, satır dirty işaretlenir. "
                    + "Alt seviyeye yazma ancak satır atılırken olur → az bellek trafiği.";
            case WRITE_THROUGH -> "Yazma hem cache'e hem alt seviyeye yapılır. "
                    + "Dirty bit gerekmez ama her yazma bellek trafiği üretir.";
        };
    }

    @Override
    public String toString() {
        return turkishName;
    }
}
