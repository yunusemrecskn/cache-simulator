package com.duzce.cachesim.gui;

import com.duzce.cachesim.core.HierarchyConfig;
import com.duzce.cachesim.policy.AllocationPolicy;
import com.duzce.cachesim.policy.ReplacementPolicyType;
import com.duzce.cachesim.policy.WritePolicy;
import com.duzce.cachesim.prefetch.PrefetcherType;
import com.duzce.cachesim.trace.BenchmarkCatalog;
import com.duzce.cachesim.trace.TraceSource;

/**
 * Hazır gösteri senaryoları — sunumun omurgası.
 *
 * <p>Her senaryo, cache tasarımıyla ilgili <b>tek bir soruyu</b> cevaplayacak
 * şekilde yapılandırma + trace ikilisini hazır kurar. Sunumda ayarlarla uğraşıp
 * vakit kaybetmek yerine tek tıkla doğru sahne kurulur.
 *
 * <p>Her senaryonun bir de <b>beklenen sonucu</b> yazılıdır; arayüz bunu ekranda
 * gösterir. Böylece hoca sonucu görmeden önce ne olacağını okur, sonra sonucun
 * gerçekten öyle çıktığını görür — anlatım çok daha ikna edici olur.
 */
public enum Scenario {

    CONFLICT_MISS(
            "Çakışma Miss Gösterimi",
            """
            Bellekte tam 32 KB aralıklarla duran 4 küçük dizi sırayla geziliyor. \
            Direct-mapped bir cache'te dördü de aynı setlere düşer ve birbirlerini \
            sürekli kovar.

            BEKLENEN: Direct-mapped ve 2-way'de miss oranı ~%100. Associativity 4'e \
            çıkarıldığında miss'ler kaybolur. Toplam veri yalnızca 1 KB olduğu için \
            kapasite sorunu yoktur — 3C grafiği neredeyse tamamen ÇAKIŞMA çıkar.

            DENEYECEĞİMİZ İŞLEM: Yapılandırma sekmesinden associativity'yi 1 → 4 yapıyoruz.""") {
        @Override
        public HierarchyConfig config() {
            return HierarchyConfig.defaultConfig()
                    .withBothL1(c -> c.withAssociativity(1));
        }

        @Override
        public TraceSource trace() {
            return BenchmarkCatalog.CONFLICT_DEMO.source();
        }
    },

    MATRIX_NAIVE(
            "Matris Çarpımı — Naive",
            """
            128×128 matris çarpımının klasik üç döngülü hâli. B matrisi sütun boyunca \
            gezildiği için her erişim yeni bir blok ister; getirilen 64 baytın yalnızca \
            4'ü kullanılır.

            BEKLENEN: Miss oranı ~%25. 3C grafiğinde miss'lerin büyük çoğunluğu \
            KAPASİTE değil ÇAKIŞMA çıkar — sebebi bir satırın 128 × 4 = 512 bayt, \
            yani tam ikinin kuvveti olmasıdır. B sütun boyunca gezilirken adresler \
            512 bayt atlar, index bitleri hep aynı birkaç değeri alır ve erişimler \
            bir avuç sete yığılır. Yani bu, "2ⁿ Adım Tuzağı" senaryosunun gerçek bir \
            programdaki hâlidir.

            DENEYECEĞİMİZ İŞLEM: Şimdi "Matris — Tiled" senaryosuna geçiyoruz. Aynı işlem, \
            aynı sayıda erişim, farklı sıra.""") {
        @Override
        public HierarchyConfig config() {
            return HierarchyConfig.defaultConfig();
        }

        @Override
        public TraceSource trace() {
            return BenchmarkCatalog.MATRIX_NAIVE.source();
        }
    },

    MATRIX_TILED(
            "Matris Çarpımı — Tiled",
            """
            Aynı 128×128 çarpım, ama matris 16×16 bloklara bölünerek yapılıyor. \
            Erişim SAYISI birebir aynı (8.388.608), sadece SIRA farklı.

            BEKLENEN: Miss oranı ~%25'ten ~%0,14'e düşer — yaklaşık 180 kat iyileşme. \
            Üç adet 16×16 blok toplam 3 KB tutar ve L1'e rahatça sığar; getirilen her \
            blok atılmadan önce defalarca kullanılır.

            MESAJ: Donanımı hiç değiştirmeden, sadece kodu cache'e göre yazarak \
            büyük hızlanma elde edilebilir.""") {
        @Override
        public HierarchyConfig config() {
            return HierarchyConfig.defaultConfig();
        }

        @Override
        public TraceSource trace() {
            return BenchmarkCatalog.MATRIX_TILED.source();
        }
    },

    WRITE_BACK_VS_THROUGH(
            "Write-Back vs Write-Through",
            """
            Cache'e sığan 8 KB'lık bir sayaç dizisi 100 kez güncelleniyor.

            BEKLENEN: Hit oranı iki politikada da ~%99,97 — yani hit oranına bakarak \
            aralarında fark göremeyiz. Fark BELLEK TRAFİĞİNDE ortaya çıkar: \
            write-back 128 istek üretirken write-through 204.928 istek üretir. \
            Yaklaşık 1600 kat fark.

            DENEYECEĞİMİZ İŞLEM: Deney sekmesinde "Yazma Politikası" süpürmesini çalıştırıyor \
            ve grafikte "L1→L2 trafiği" ölçüsünü seçiyoruz.""") {
        @Override
        public HierarchyConfig config() {
            return HierarchyConfig.defaultConfig()
                    .withBothL1(c -> c.withWritePolicy(WritePolicy.WRITE_BACK)
                            .withAllocationPolicy(AllocationPolicy.WRITE_ALLOCATE));
        }

        @Override
        public TraceSource trace() {
            return BenchmarkCatalog.WRITE_HEAVY.source();
        }
    },

    PREFETCH_DEMO(
            "Prefetcher Açık / Kapalı",
            """
            Bir dizi baştan sona sırayla taranıyor — prefetcher'ın en parladığı desen.

            BEKLENEN: Prefetcher kapalıyken miss oranı ~%1,56. Next-line ile ~%0,78, \
            stride ile ~%0,02'ye iner. Prefetcher bir sonraki bloğu istenmeden önce \
            getirdiği için ZORUNLU miss'ler büyük ölçüde silinir.

            DENEYECEĞİMİZ İŞLEM: Aynı deneyi "Rastgele Erişim" trace'iyle tekrarlıyoruz — \
            orada prefetcher hiçbir işe yaramaz, hatta cache'i kirletip zarar verir. \
            Her tasarım kararı her programa yaramaz.""") {
        @Override
        public HierarchyConfig config() {
            return HierarchyConfig.defaultConfig()
                    .withPrefetcher(PrefetcherType.NEXT_LINE);
        }

        @Override
        public TraceSource trace() {
            return BenchmarkCatalog.SEQUENTIAL_SCAN.source();
        }
    },

    POLICY_COMPARISON(
            "LRU / FIFO / Random / PLRU",
            """
            İkili arama, replacement politikalarını ayırt etmek için iyi bir testtir: \
            arama ağacının üst düğümleri sürekli tekrar kullanılırken alt düğümler \
            bir daha görülmez.

            BEKLENEN: Miss oranları — LFU %70,5 · Random %75,9 · LRU %78,5 · FIFO %78,5 \
            · PLRU %78,5. Yani burada LRU değil LFU kazanır: ikili aramada en son \
            kullanılan bloklar bir daha görülmeyecek yapraklardır, LRU tam da onları \
            taze sanıp tutar; LFU ise çok kullanılan üst düğümleri korur.

            ASIL BULGU: PLRU ile LRU pratikte aynı çıkıyor (%78,55 / %78,54). Gerçek \
            Intel/ARM işlemcilerinin neden pahalı LRU yerine ucuz PLRU kullandığı budur.

            DENEYECEĞİMİZ İŞLEM: Karşılaştırma sekmesinde "Politikalar" hazır setine \
            basıyoruz. Sonra aynı süpürmeyi Matris — Naive trace'inde tekrarlayınca \
            sıralama değişiyor (Random %21,5 · PLRU %25,0 · LRU %25,2 · FIFO %25,7 \
            · LFU %30,9) — her iş yükünde kazanan politika yok.""") {
        @Override
        public HierarchyConfig config() {
            return HierarchyConfig.defaultConfig()
                    .withBothL1(c -> c.withSize(8 * 1024)
                            .withReplacementType(ReplacementPolicyType.LRU));
        }

        @Override
        public TraceSource trace() {
            return BenchmarkCatalog.BINARY_SEARCH.source();
        }
    },

    POWER_OF_TWO_STRIDE(
            "İkinin Kuvveti Adım Tuzağı",
            """
            Erişimler tam 1024 baytlık (ikinin kuvveti) adımlarla ilerliyor. Bu, \
            adresin index bitlerinin hep aynı birkaç değeri almasına yol açar.

            BEKLENEN: Cache'in büyük kısmı BOŞ dururken tüm erişimler bir avuç sete \
            yığılır ve miss oranı %100'e çıkar. 3C grafiği bunların ÇAKIŞMA olduğunu \
            gösterir — yani sorun kapasite değildir.

            GERÇEK HAYAT: Bu yüzden matris boyutları kasten ikinin kuvvetinden kaçınılarak \
            seçilir (1024 yerine 1025 sütun gibi). "Array padding" tekniğinin sebebi budur.""") {
        @Override
        public HierarchyConfig config() {
            return HierarchyConfig.defaultConfig();
        }

        @Override
        public TraceSource trace() {
            return BenchmarkCatalog.STRIDE_POWER_OF_TWO.source();
        }
    };

    private final String turkishName;
    private final String explanation;

    Scenario(String turkishName, String explanation) {
        this.turkishName = turkishName;
        this.explanation = explanation;
    }

    /** Tam ad — pencere başlıklarında ve açıklama kutusunda kullanılır. */
    public String turkishName() {
        return turkishName;
    }

    /**
     * Senaryo şeridindeki butonun üstünde yazan kısa ad.
     *
     * <p>Yedi tam ad yan yana sığmaz; şerit alt satıra taşar ve sunumda ekranın
     * üçte biri butonlara gider. Kısa ad yalnızca bir görüntüleme ayrıntısıdır —
     * senaryonun kimliği yine {@link #turkishName()}'dir.
     */
    public String shortName() {
        return switch (this) {
            case CONFLICT_MISS -> "Çakışma Miss";
            case MATRIX_NAIVE -> "Matris · Naive";
            case MATRIX_TILED -> "Matris · Tiled";
            case WRITE_BACK_VS_THROUGH -> "Write-Back / Through";
            case PREFETCH_DEMO -> "Prefetcher";
            case POLICY_COMPARISON -> "Politikalar";
            case POWER_OF_TWO_STRIDE -> "2ⁿ Adım Tuzağı";
        };
    }

    /** Senaryonun ne gösterdiğini ve ne beklendiğini anlatan metin. */
    public String explanation() {
        return explanation;
    }

    /** Bu senaryonun kurduğu hiyerarşi yapılandırması. */
    public abstract HierarchyConfig config();

    /** Bu senaryonun kullandığı erişim listesi. */
    public abstract TraceSource trace();

    @Override
    public String toString() {
        return turkishName;
    }
}
