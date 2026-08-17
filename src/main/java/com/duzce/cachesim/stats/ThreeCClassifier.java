package com.duzce.cachesim.stats;

import com.duzce.cachesim.core.AccessType;
import com.duzce.cachesim.core.Cache;
import com.duzce.cachesim.core.CacheConfig;
import com.duzce.cachesim.core.MemoryAccess;
import com.duzce.cachesim.core.MissClassifier;
import com.duzce.cachesim.core.MissType;
import java.util.HashSet;
import java.util.Set;

/**
 * Miss'leri 3C modeline göre sınıflandırır: <b>compulsory / capacity / conflict</b>.
 *
 * <p>Projeyi "ödev" seviyesinden çıkarıp "simülatör" seviyesine taşıyan parça budur.
 * Miss sayısını herkes sayar; <i>neden</i> miss olduğunu söylemek asıl değerli olandır,
 * çünkü doğrudan hangi tasarım değişikliğinin işe yarayacağını gösterir.
 *
 * <h2>Gölge cache tekniği</h2>
 * Sınıflandırma için iki ek yapı tutulur:
 * <ol>
 *   <li><b>Görülen bloklar kümesi</b> — bu bloğa daha önce hiç dokunuldu mu?</li>
 *   <li><b>Gölge cache</b> — asıl cache ile <i>aynı kapasitede</i> ama
 *       <i>fully-associative</i> bir kopya. Aynı erişim akışını paralel işler.</li>
 * </ol>
 *
 * Karar tablosu:
 * <pre>
 *   Blok ilk kez görülüyor        → COMPULSORY  (cache'te olması imkânsızdı)
 *   Gölgede de miss                → CAPACITY    (fully-assoc bile tutamadı, yer gerçekten yoktu)
 *   Gölgede hit, asılda miss       → CONFLICT    (yer VARDI, eşleme yüzünden kaybettik)
 * </pre>
 *
 * <p><b>Neden fully-associative gölge?</b> Fully-associative cache'te conflict miss
 * kavramı yoktur — blok herhangi bir yere girebildiği için "yer vardı ama eşleme
 * engelledi" durumu oluşamaz. Dolayısıyla gölgedeki miss'ler saf kapasite miss'idir.
 * Asıl cache'in fazladan yaptığı miss'ler ise eşlemenin faturasıdır.
 *
 * <p><b>Doğrulama:</b> Asıl cache zaten fully-associative ise, gölge ile birebir aynı
 * davranır ve <b>conflict sayısı sıfır</b> çıkar. Testlerde bu kontrol edilir —
 * sıfır çıkmıyorsa sınıflandırıcı hatalıdır.
 *
 * <p><b>Maliyet:</b> Her erişim ikinci bir cache üzerinde de işlenir ve fully-associative
 * arama doğrusaldır. Bu yüzden arayüzde kapatılabilir bir seçenektir.
 */
public class ThreeCClassifier implements MissClassifier {

    private final Cache shadowCache;
    private final int blockSizeBytes;

    /** Şimdiye kadar en az bir kez dokunulmuş blokların kümesi. */
    private final Set<Long> seenBlocks = new HashSet<>();

    /**
     * @param realConfig sınıflandırılacak asıl cache'in yapılandırması
     */
    public ThreeCClassifier(CacheConfig realConfig) {
        // Aynı kapasite, aynı blok boyutu, aynı replacement politikası —
        // tek fark: fully-associative. Böylece aradaki fark yalnızca eşlemeden gelir.
        this.shadowCache = new Cache(realConfig.asFullyAssociative());
        this.blockSizeBytes = realConfig.blockSizeBytes();
    }

    @Override
    public MissType classify(long blockAddress, boolean wasHit) {
        // Gölge cache her erişimde ilerletilir — hit'te bile. Aksi hâlde asıl cache
        // ile aynı adımda kalmaz ve karşılaştırma anlamını yitirir.
        long byteAddress = blockAddress * blockSizeBytes;
        boolean shadowHit = shadowCache
                .access(new MemoryAccess(byteAddress, AccessType.READ, 1))
                .hit();

        boolean firstTouch = seenBlocks.add(blockAddress);

        if (wasHit) {
            return MissType.NONE;
        }
        if (firstTouch) {
            // Bu bloğa ilk kez dokunuluyor; hiçbir tasarım bunu önleyemezdi.
            return MissType.COMPULSORY;
        }
        // Blok daha önce getirilmişti ama artık yok. Peki fully-assoc tutabilir miydi?
        return shadowHit ? MissType.CONFLICT : MissType.CAPACITY;
    }

    @Override
    public void reset() {
        seenBlocks.clear();
        shadowCache.reset();
    }

    /** Şimdiye kadar dokunulan farklı blok sayısı — programın çalışma kümesi. */
    public int distinctBlocksTouched() {
        return seenBlocks.size();
    }

    /** Çalışma kümesinin bayt cinsinden büyüklüğü. */
    public long workingSetBytes() {
        return (long) seenBlocks.size() * blockSizeBytes;
    }
}
