package com.duzce.cachesim.policy;

/**
 * Yazma cache'te <b>bulunmadığında</b> (write miss) ne yapılacağı.
 */
public enum AllocationPolicy {

    /**
     * Bloğu alt seviyeden getir, cache'e yerleştir, sonra yaz.
     *
     * <p>Mantık: "bir kere yazdıysan yakında tekrar okursun/yazarsın."
     * Genelde write-back ile birlikte kullanılır.
     */
    WRITE_ALLOCATE("Write-Allocate (Getir ve Yaz)"),

    /**
     * Bloğu cache'e alma, doğrudan alt seviyeye yaz.
     *
     * <p>Mantık: "bir daha dokunmayacaksan cache'i kirletme."
     * Büyük dizileri baştan sona doldururken (memset gibi) faydalıdır;
     * genelde write-through ile birlikte kullanılır.
     */
    NO_WRITE_ALLOCATE("No-Write-Allocate (Getirme)");

    private final String turkishName;

    AllocationPolicy(String turkishName) {
        this.turkishName = turkishName;
    }

    public String turkishName() {
        return turkishName;
    }

    /** Write miss durumunda blok cache'e getirilecek mi? */
    public boolean allocatesOnWriteMiss() {
        return this == WRITE_ALLOCATE;
    }

    public String explanation() {
        return switch (this) {
            case WRITE_ALLOCATE -> "Write miss'te blok önce cache'e getirilir, sonra yazılır. "
                    + "Aynı bloğa tekrar erişilecekse kazançlıdır.";
            case NO_WRITE_ALLOCATE -> "Write miss'te blok cache'e alınmaz, yazma doğrudan alt seviyeye gider. "
                    + "Bir daha okunmayacak veriler cache'i kirletmez.";
        };
    }

    @Override
    public String toString() {
        return turkishName;
    }
}
