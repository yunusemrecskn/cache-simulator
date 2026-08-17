# Sunum Rehberi — Gelişmiş Cache Simülatörü

Bu belge sunum günü içindir. Hoca kodu okumuyor; projeyi çalıştırıp soru
soruyor. Dolayısıyla buradaki her şey **ekranda gösterilebilir** olana odaklıdır.

---

## 0. Sunumdan Önce (5 dakika)

```
1. CALISTIR.bat  → çift tıkla, pencere açılıyor mu kontrol et
2. Pencereyi kapatma — sunum boyunca açık kalsın
3. Ekran çözünürlüğü: pencere 1440×900 açılıyor, projeksiyonda tam ekran yap
4. Yazı tipi küçük gelirse projeksiyonda Windows ölçeklemesini %125 yap
```

**Yedek plan:** Bilgisayarda Java yoksa veya jar açılmazsa
`DOGRULAMA_RAPORU.bat` konsol raporunu bastırır — tüm sayılar orada da var.

---

## 1. Beş Dakikalık Demo Akışı

Sıra önemli: her adım bir öncekinin sorusunu cevaplıyor.

### Adım 1 — "Bu ne?" (30 saniye)

**Yapılandırma** sekmesini aç. Alttaki renkli adres çubuğunu göster.

> "32 bitlik adresi cache üç parçaya bölüyor: offset blok içindeki baytı,
> index hangi sete bakılacağını, tag da o sette doğru blok olup olmadığını
> söylüyor. Burada 32 KB, 64 baytlık blok, 4-way seçili — sağdaki türetilmiş
> değerler otomatik hesaplanıyor: 512 satır, 128 set, offset 6 bit, index 7
> bit, tag 19 bit."

**Canlı yap:** Blok boyutunu 64 → 128 yap. Çubuğun anında değiştiğini göster.

> "Blok büyüdü, offset 7 bite çıktı, index bir bit daraldı."

### Adım 2 — "Nasıl çalışıyor?" (60 saniye)

Üstteki **Çakışma Miss Gösterimi** senaryo butonuna bas. Açıklama penceresini
oku, kapat. Simülasyon sekmesine kendisi geçer.

**Tek Adım** butonuna 3-4 kez bas.

> "Her adımda bir bellek erişimi işleniyor. Üstte adres ayrışıyor, ızgarada
> ilgili set yanıyor: yeşil hit, kırmızı miss, turuncu atılan satır."

**Oynat**'a bas, hızı orta yap. Izgaranın sürekli kırmızı yandığını göster.

> "Dört dizi tam 32 KB aralıklarla duruyor, hepsi aynı setlere düşüyor.
> Direct-mapped'te birbirlerini sürekli kovuyorlar — miss oranı %100."

### Adım 3 — "Peki çözüm?" (45 saniye) ← **BURASI KRİTİK**

**Yapılandırma** sekmesine dön, associativity'yi **1 → 4** yap.
**Simülasyon** sekmesine dön, **Sonuna Kadar** bas.

> "Miss oranı %100'den %0,12'ye düştü. Tek değiştirdiğim şey associativity."

**İstatistik** sekmesine geç, 3C pasta grafiğini göster.

> "Ve 3C analizi neden olduğunu söylüyor: bu miss'lerin tamamı ÇAKIŞMA
> türündeydi. Toplam veri sadece 1 KB, cache 32 KB — kapasite sorunu yoktu.
> Yer vardı ama bloklar aynı sete tıkışmıştı."

### Adım 4 — "En çarpıcı sonuç" (90 saniye)

**Matris Çarpımı — Naive** senaryosuna bas, **Sonuna Kadar** çalıştır.
İstatistik sekmesinde miss oranını göster: **%25,22**.

Sonra **Matris Çarpımı — Tiled** senaryosuna bas, **Sonuna Kadar**.
Miss oranı: **%0,14**.

> "Aynı matris çarpımı. Aynı sonucu üretiyor. Erişim sayısı birebir aynı:
> 8.388.608. Tek fark döngü sırası — matrisi 16×16 bloklara böldük.
> Miss oranı 180 kat düştü. Donanımı hiç değiştirmedim."

Bu, sunumun en akılda kalan cümlesi olmalı.

### Adım 5 — "Hit oranı yeterli mi?" (45 saniye)

**Write-Back vs Write-Through** senaryosu → **Deney** sekmesi →
süpürme: *Yazma Politikası*, ölçü: *L1→L2 trafiği* → **DENEYİ ÇALIŞTIR**.

> "Dört yapılandırmanın da hit oranı %99,97 — birbirinden ayırt edemezsiniz.
> Ama trafiğe bakınca write-through 1600 kat fazla istek üretiyor. Hit oranı
> tek başına yetersiz bir ölçüt."

### Adım 6 — "Her optimizasyon işe yarar mı?" (45 saniye)

**Prefetcher Açık/Kapalı** senaryosu. Deney sekmesinde *Prefetcher*
süpürmesini sıralı taramada çalıştır: %1,56 → %0,02.

Sonra Yapılandırma'dan trace'i **Rastgele Erişim** yap, aynı süpürmeyi tekrarla,
ölçü olarak *Çakışma miss sayısı* seç.

> "Sıralı taramada prefetcher harika. Rastgele erişimde hiç kazandırmıyor,
> üstelik çakışma miss'ini 1.334'ten 3.065'e çıkarıyor — cache'i kirletiyor.
> Prefetching bedava değil."

### Kapanış (15 saniye)

**PNG Kaydet** butonuna bas.

> "Rapordaki bütün grafikler buradan çıktı. Ayrıca CSV olarak da dışa
> aktarılıyor."

---

## 2. Hocanın Muhtemel Soruları

### A. Temel kavram soruları

**S: Cache neden var?**
RAM'e erişim ~200 çevrim, L1'e ~4 çevrim sürüyor. Aradaki 50 katlık farkı
kapatmak için. Çalışıyor olmasının sebebi yerellik: programlar belleğe rastgele
değil, kümelenmiş biçimde erişiyor.

**S: Yerellik nedir?**
İki tür: **zamansal** (az önce kullandığın adresi yakında yine kullanırsın —
döngü değişkeni) ve **uzamsal** (bir adresi kullandıysan komşusunu da
kullanırsın — dizi taraması). Cache blok blok çalışıyor, çünkü uzamsal
yerelliğe bahis oynuyor.

**S: Tag neden gerekli?**
Index sadece hangi sete bakılacağını söylüyor. Aynı sete düşen binlerce farklı
adres var. Tag, o sette duran bloğun gerçekten aradığımız blok olup olmadığını
kesinleştiriyor. *(Ekranda göster: Yapılandırma sekmesindeki adres çubuğu.)*

**S: Set sayısını nasıl hesaplıyorsunuz?**
Satır sayısı = cache boyutu / blok boyutu. Set sayısı = satır sayısı /
associativity. 32768/64 = 512 satır, 512/4 = 128 set.

### B. Tasarım kararı soruları

**S: Neden 3C sınıflandırması yaptınız, nasıl ayırt ediyorsunuz?**
Bir miss'in *neden* olduğunu bilmeden çözümünü seçemezsiniz. Zorunlu miss'e
büyük blok veya prefetching, kapasiteye daha büyük cache, çakışmaya
associativity çare olur. Ayırt etmek için **gölge cache** çalıştırıyoruz: aynı
kapasitede fully-associative bir ikinci cache paralel işletiliyor. Gölgede de
miss varsa kapasite, gölgede hit ama asılda miss varsa çakışmadır.

**S: Bu sınıflandırmanın doğru olduğunu nereden biliyorsunuz?**
Testle. Fully-associative bir cache'te çakışma miss'i tanım gereği sıfır
olmalı. `--cli` raporunun 7. bölümü bunu her çalıştırmada kontrol ediyor.
Sıfır çıkmasaydı sınıflandırıcı hatalı olurdu.

**S: Neden PLRU de eklediniz, LRU varken?**
Çünkü gerçek Intel ve ARM işlemcileri LRU değil PLRU kullanıyor. LRU'nun
donanım maliyeti way sayısıyla hızla artıyor; PLRU ağaç tabanlı ve N−1 bit
yetiyor. Ölçtüğümüz her iş yükünde **PLRU ile LRU pratikte aynı** çıktı
(ikili arama %78,55 / %78,54 · matris %25,04 / %25,22) — bu tercihi
açıklayan bulgu budur. *(Karşılaştırma sekmesi → "Politikalar" hazır seti.)*

**S: Hangi replacement politikası en iyisi?**
**Değişiyor — ölçtük.** İkili aramada LFU önde (%70,5), çünkü orada en son
kullanılan bloklar bir daha görülmeyecek yapraklar; LRU tam da onları tutup
değerli üst düğümleri atıyor. Matris çarpımında ise sıralama tersine dönüyor:
Random %21,5 · PLRU %25,0 · LRU %25,2 · FIFO %25,7 · **LFU %30,9 (sonuncu)**.
Yani her iş yükünde kazanan tek bir politika yok; ders kitabındaki "LRU en
iyidir" ifadesi bir basitleştirme.

**S: Write-allocate ile no-write-allocate arasındaki fark ne?**
Write miss olduğunda: write-allocate önce bloğu cache'e getirir sonra yazar,
no-write-allocate doğrudan alt seviyeye yazar. Genelde write-back +
write-allocate ve write-through + no-write-allocate birlikte kullanılır.

**S: AMAT'ı nasıl hesaplıyorsunuz?**
`AMAT = L1 + L1_miss × (L2 + L2_miss × RAM)`. Dikkat edilmesi gereken nokta:
L2'nin miss oranı **yerel** orandır — L2'ye gelen isteklerin ne kadarını
kaçırdığıdır, tüm CPU erişimlerinin değil. Ayrıca formülle hesapladığımız
değeri simülasyonda ölçtüğümüz değerle karşılaştırıyoruz; iki bağımsız yol
birbirini doğruluyor.

### C. Zor / açık uçlu sorular

**S: Neden gerçek program çalıştırmıyorsunuz?**
Cache davranışını incelemek için veri değerine ihtiyaç yok — hit/miss kararı
yalnızca valid bitine ve tag karşılaştırmasına bağlı. Veri içeriğini tutmadığımız
için 8 milyon erişimi saniyeler içinde simüle edebiliyoruz. Bu, gerçek cache
simülatörlerinin (örn. Cachegrind trace modu) de yaptığı sadeleştirme.

**S: Geri yazmaları neden AMAT'a katmıyorsunuz?**
Gerçek işlemcilerde yazma tamponu geri yazmaları kritik yolun dışında tutuyor —
işlemci geri yazmanın bitmesini beklemiyor. Ders kitaplarındaki standart AMAT
tanımı da bu varsayımı kullanıyor. Ama trafiği **ölçüyoruz** ve ayrı bir sütunda
gösteriyoruz; write-back/write-through farkı orada görünüyor.

**S: Çok çekirdekli olsa ne değişirdi?**
Cache tutarlılığı (coherence) devreye girerdi — MESI gibi bir protokol
gerekirdi. Aynı bloğun iki çekirdekte kopyası varsa biri yazınca diğerinin
kopyası geçersiz kılınmalı. Bunu kapsam dışı bıraktık; tek başına bir proje
büyüklüğünde.

**S: Simülatörünüz gerçek bir işlemcinin sonucunu verir mi?**
Nitel olarak evet, nicel olarak yaklaşık. Yerellik etkileri, 3C dağılımı,
politika sıralaması doğru çıkıyor. Ama gerçek işlemcide sıra dışı yürütme,
çoklu bellek isteği, TLB ve sanal bellek de var — mutlak çevrim sayısı
birebir tutmaz.

**S: L2'yi kapatırsanız ne olur?**
*(Canlı yap: Yapılandırma sekmesinde "L2 seviyesi etkin" kutucuğunu kaldır —
ama **ikili arama** trace'iyle.)* Her L1 miss'i doğrudan 200 çevrimlik RAM'e
gider: AMAT 23,24'ten **151,30**'a fırlar. L2'nin varlık sebebi tam olarak bu.
Sıralı taramada ise L2 zaten hiçbir şey yakalamadığı için kapatmak AMAT'ı
hafifçe düşürür (7,31 → 7,13) — yani L2 bedava değildir, kendi gecikmesini
ancak veri tekrar kullanılıyorsa geri öder.

---

## 3. Hocanın Canlı Değiştirmek İsteyebileceği Şeyler

Her biri **Yapılandırma** sekmesinden anında değiştirilebilir; simülasyonu
yeniden çalıştırmak yeterli.

| Değiştirilen | Nerede | Ne olur |
|---|---|---|
| Associativity 1 → 4 | Yapılandırma → L1 | Çakışma senaryosunda miss %100 → %0,12 |
| Blok boyutu 64 → 128 | Yapılandırma → L1 | Adres çubuğu anında değişir; sıralı taramada miss yarıya iner |
| Cache boyutu 32 KB → 8 KB | Yapılandırma → L1 | Kapasite miss'i artar; 3C pastasında mavi dilim büyür |
| Politika LRU → FIFO | Yapılandırma → L1 | İkili aramada ikisi neredeyse aynı (%78,54) |
| Politika LRU → LFU | Yapılandırma → L1 | İkili aramada iyileşir (%78,5 → %70,5), matriste kötüleşir (%25,2 → %30,9) |
| Politika LRU → Random | Yapılandırma → L1 | Matris çarpımında LRU'yu geçer (%21,5 / %25,2) |
| Write-back → Write-through | Yapılandırma → L1 | Hit oranı aynı kalır, L1→L2 trafiği patlar |
| L2'yi kapat | Yapılandırma → L2 | **İkili aramada** AMAT fırlar: 23,24 → 151,30. Sıralı taramada tersi olur (aşağıdaki uyarı) |
| RAM gecikmesi 200 → 400 | Yapılandırma → Ana Bellek | AMAT ve hızlanma oranı büyür |
| Prefetcher aç | Yapılandırma → Ek Özellikler | Sıralı taramada kazanç, rastgelede zarar |
| Trace değiştir | Yapılandırma → Erişim Listesi | 11 hazır benchmark listeden seçilir |

**Uyarı:** Geçersiz bir kombinasyon girilirse (örn. blok boyutu cache
boyutundan büyük) arayüz kırmızı bir uyarı gösterir ve simülasyonu bozmaz.
Hoca bunu denerse sakin ol — bu bilinçli bir davranış, göster ve geç.

**L2 kapatma uyarısı — hangi trace'te yaptığın önemli:**
L2'yi kapatınca AMAT'ın fırlaması, L2'nin gerçekten miss yakalıyor olmasına
bağlıdır. **İkili aramada** L2 işini yapıyor: 23,24 → **151,30** çevrim.
Ama **sıralı taramada** L2'nin hit oranı sıfıra yakındır (veriler bir kez
okunup bırakılıyor); orada L2 yalnızca 12 çevrimlik gecikme ekler ve
kapatmak AMAT'ı 7,31'den 7,13'e **düşürür**.

Bu bir hata değil, ölçülmüş bir sonuçtur ve iyi bir cevaptır:
> "L2 bedava değil. Verinin tekrar kullanıldığı iş yüklerinde büyük kazanç
> sağlıyor, ama bir kez okunup bırakılan akış tipi erişimlerde sadece
> gecikme ekliyor. Ölçtük: ikili aramada 23'ten 151'e fırlıyor, sıralı
> taramada ise 7,31'den 7,13'e düşüyor."

Demoda L2 kapatmayı **ikili arama veya matris** trace'iyle yap.

---

## 4. Kim Neyi Anlatacak (6 kişi)

Toplam süre kısa, herkes 45-60 saniye konuşsun.

| Kişi | Konu | Ekranda gösterilecek |
|---|---|---|
| 1 | Problem + adres ayrıştırma | Yapılandırma sekmesi, adres çubuğu |
| 2 | Cache motoru + hit/miss akışı | Simülasyon sekmesi, tek adım |
| 3 | Çakışma senaryosu + associativity | Senaryo butonu, canlı 1→4 değişimi |
| 4 | 3C analizi + AMAT | İstatistik sekmesi, pasta grafik ve AMAT kutusu |
| 5 | Matris naive vs tiled | İki senaryo arka arkaya |
| 6 | Yazma politikası + prefetching + deney | Deney sekmesi, PNG/CSV dışa aktarım |

Her kişi kendi kısmının **beklenen sonucunu önce söylesin**, sonra çalıştırsın.
Bu, sunumu "şuna bakın" olmaktan çıkarıp "şu olacak — oldu" hâline getiriyor;
çok daha ikna edici.

---

## 5. Son Kontrol Listesi

- [ ] `DERLE.bat` çift tıkla → "BASARILI: target\CacheSimulator.jar hazir."
- [ ] `CALISTIR.bat` çift tıkla → pencere açılıyor
- [ ] Yedi senaryo butonunun her birine bir kez bas, hata çıkmıyor
- [ ] `mvn test` → 34 test geçiyor
- [ ] `DOGRULAMA_RAPORU.bat` → yedi bölüm eksiksiz basılıyor
- [ ] Deney sekmesinden bir PNG kaydet, dosya açılıyor
- [ ] `docs/PROJE_RAPORU.md` yazdırıldı / PDF'e çevrildi
- [ ] Sunum bilgisayarında Java 17+ var (`java -version`)
- [ ] Jar dosyası USB'de yedek duruyor

### Java sürümü tuzağı — sunum bilgisayarında dikkat

Jar **Java 17** hedefiyle derleniyor, ama birçok bilgisayarda birden fazla Java
kurulu olur ve varsayılan olan eski (Java 8 / 11) olabilir. Eski Java yeni kodu
çalıştıramaz ve `javaw` penceresiz çalıştığı için **hata mesajı bile
görünmeden** program hiç açılmaz.

`CALISTIR.bat` bunu kendisi çözüyor: kurulu Java'ları tarayıp 17+ olanların en
yükseğini seçiyor, hiç bulamazsa açık bir hata mesajı gösteriyor. Sunumdan önce
bir kez çift tıklayıp konsolda hangi Java'yı seçtiğini görmek yeterli.
