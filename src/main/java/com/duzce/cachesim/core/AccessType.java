package com.duzce.cachesim.core;

/**
 * Bir bellek erişiminin türü.
 *
 * <p>FETCH ile READ ayrımı önemlidir: komut getirme (fetch) L1-I cache'ine,
 * veri okuma/yazma ise L1-D cache'ine gider. Gerçek işlemciler bu iki cache'i
 * ayırır çünkü işlemci aynı çevrimde hem komut hem veri isteyebilir.
 */
public enum AccessType {

    /** Veri okuma (load). L1-D cache'ine gider. */
    READ("Oku"),

    /** Veri yazma (store). L1-D cache'ine gider. */
    WRITE("Yaz"),

    /** Komut getirme (instruction fetch). L1-I cache'ine gider. */
    FETCH("Getir");

    private final String turkishName;

    AccessType(String turkishName) {
        this.turkishName = turkishName;
    }

    /** Arayüzde gösterilecek Türkçe ad. */
    public String turkishName() {
        return turkishName;
    }

    /** Bu erişim cache içeriğini kirletir mi? */
    public boolean isWrite() {
        return this == WRITE;
    }

    /** Bu erişim komut cache'ine mi gitmeli? */
    public boolean isInstruction() {
        return this == FETCH;
    }

    /**
     * Trace dosyasındaki tek harfli kodu çözer: R / W / F.
     *
     * @throws IllegalArgumentException tanınmayan kod verilirse
     */
    public static AccessType fromCode(char code) {
        return switch (Character.toUpperCase(code)) {
            case 'R', 'L' -> READ;   // Read / Load
            case 'W', 'S' -> WRITE;  // Write / Store
            case 'F', 'I' -> FETCH;  // Fetch / Instruction
            default -> throw new IllegalArgumentException(
                    "Bilinmeyen erişim türü kodu: '" + code + "' (beklenen: R, W veya F)");
        };
    }

    /** Trace dosyasına yazılacak tek harfli kod. */
    public char code() {
        return switch (this) {
            case READ -> 'R';
            case WRITE -> 'W';
            case FETCH -> 'F';
        };
    }
}
