package com.duzce.cachesim.experiment;

/**
 * Deney süpürmesinde değiştirilecek değişken.
 *
 * <p>Bir süpürme, tek bir parametreyi bir dizi değer boyunca değiştirip diğer her
 * şeyi sabit tutar ve sonuçları grafiğe döker. Bilimsel yöntemin en temel hâlidir:
 * <i>tek değişkeni değiştir, etkisini ölç.</i>
 *
 * <p>Her süpürme, dersteki bir bilinen davranışı doğrular. Grafik beklenen şekli
 * vermiyorsa ya simülatörde hata vardır ya da ilginç bir şey keşfedilmiştir —
 * ikisi de rapora yazılacak değerdedir.
 */
public enum SweepType {

    /**
     * Associativity: 1, 2, 4, 8, 16 way.
     * <p><b>Beklenen:</b> Miss oranı monoton düşer, ama azalan getiriyle —
     * 8-way'den sonra kazanç neredeyse durur. Çakışma miss'leri erir.
     */
    ASSOCIATIVITY("Associativity", "Way sayısı"),

    /**
     * Blok boyutu: 8, 16, 32, 64, 128, 256 bayt.
     * <p><b>Beklenen:</b> <b>U eğrisi</b>. Önce düşer (uzamsal yerellik kullanılır),
     * sonra yükselir (blok sayısı azalır, bloklar birbirini kovar).
     * Sunumda gösterilecek en öğretici grafiktir.
     */
    BLOCK_SIZE("Blok Boyutu", "Blok boyutu (bayt)"),

    /**
     * Cache boyutu: 1 KB'den 1 MB'ye.
     * <p><b>Beklenen:</b> Miss oranı düşer ve çalışma kümesi sığdığı noktada
     * keskin bir dirsek yapar. O dirsek programın çalışma kümesinin büyüklüğüdür.
     */
    CACHE_SIZE("Cache Boyutu", "Cache boyutu (bayt)"),

    /**
     * Replacement politikası: LRU, FIFO, Random, LFU, PLRU.
     *
     * <p><b>Beklenen:</b> Kazanan iş yüküne göre değişir — ölçtük:
     * ikili aramada LFU önde (%70,5 karşı LRU %78,5), matris çarpımında ise
     * Random önde (%21,5 karşı LRU %25,2) ve LFU sonuncu (%30,9).
     *
     * <p>Her iş yükünde sabit kalan tek sonuç <b>PLRU ≈ LRU</b> eşitliğidir;
     * PLRU'nun gerçek işlemcilerde neden tercih edildiğini gösteren bulgu budur.
     */
    REPLACEMENT_POLICY("Replacement Politikası", "Politika"),

    /**
     * Yazma politikası: write-back / write-through × allocate kombinasyonları.
     * <p><b>Beklenen:</b> Hit oranları birbirine yakın, <b>bellek trafiği</b>
     * kat kat farklı. Bu süpürmede miss oranı değil trafik grafiği anlamlıdır.
     */
    WRITE_POLICY("Yazma Politikası", "Politika"),

    /**
     * Prefetcher: kapalı / next-line / stride.
     * <p><b>Beklenen:</b> Sıralı erişimde next-line büyük kazanç sağlar,
     * rastgele erişimde hiçbiri işe yaramaz (hatta zarar verir).
     */
    PREFETCHER("Prefetcher", "Prefetcher türü");

    private final String turkishName;
    private final String axisLabel;

    SweepType(String turkishName, String axisLabel) {
        this.turkishName = turkishName;
        this.axisLabel = axisLabel;
    }

    /** Arayüzdeki açılır listede görünecek ad. */
    public String turkishName() {
        return turkishName;
    }

    /** Grafiğin X ekseni başlığı. */
    public String axisLabel() {
        return axisLabel;
    }

    /**
     * Bu süpürmede asıl bakılması gereken ölçü, miss oranı yerine bellek trafiği mi?
     * (Yazma politikası süpürmesinde fark trafikte ortaya çıkar.)
     */
    public boolean measuresTraffic() {
        return this == WRITE_POLICY;
    }

    @Override
    public String toString() {
        return turkishName;
    }
}
