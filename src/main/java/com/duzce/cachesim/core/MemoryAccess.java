package com.duzce.cachesim.core;

/**
 * Tek bir bellek erişimi — simülatörün temel girdi birimi.
 *
 * <p>Simülatör gerçek program çalıştırmaz; bunun yerine bir <b>erişim listesi
 * (trace)</b> okur. Trace dosyasındaki her satır bir {@code MemoryAccess} olur:
 *
 * <pre>
 *   R 0x00400000 4     → MemoryAccess(0x400000, READ,  4)
 *   W 0x7FFF1234 8     → MemoryAccess(0x7FFF1234, WRITE, 8)
 * </pre>
 *
 * @param address erişilen bayt adresi
 * @param type    okuma / yazma / komut getirme
 * @param size    erişilen bayt sayısı (1, 2, 4, 8...) — istatistik ve
 *                blok sınırı aşan erişimleri tespit için
 */
public record MemoryAccess(long address, AccessType type, int size) {

    public MemoryAccess {
        if (address < 0) {
            throw new IllegalArgumentException("Adres negatif olamaz: " + address);
        }
        if (size <= 0) {
            throw new IllegalArgumentException("Erişim boyutu pozitif olmalı: " + size);
        }
        if (type == null) {
            throw new IllegalArgumentException("Erişim türü null olamaz");
        }
    }

    /** Kolaylık: 4 baytlık okuma. */
    public static MemoryAccess read(long address) {
        return new MemoryAccess(address, AccessType.READ, 4);
    }

    /** Kolaylık: 4 baytlık yazma. */
    public static MemoryAccess write(long address) {
        return new MemoryAccess(address, AccessType.WRITE, 4);
    }

    /** Kolaylık: 4 baytlık komut getirme. */
    public static MemoryAccess fetch(long address) {
        return new MemoryAccess(address, AccessType.FETCH, 4);
    }

    /**
     * Bu erişimin ait olduğu blok numarası.
     *
     * <p>Cache bayt bazında değil <b>blok</b> bazında çalışır. 64 baytlık bloklarda
     * 0x1000 ve 0x1004 adresleri aynı bloğa düşer — ikincisi hit olur.
     */
    public long blockAddress(int blockSizeBytes) {
        return address / blockSizeBytes;
    }

    /** Arayüzde gösterim: {@code OKU 0x0040AB1C (4 bayt)}. */
    public String describe() {
        return String.format("%s 0x%08X (%d bayt)", type.turkishName().toUpperCase(), address, size);
    }

    @Override
    public String toString() {
        return String.format("%c 0x%X %d", type.code(), address, size);
    }
}
