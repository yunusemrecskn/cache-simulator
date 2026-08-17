# Sunum Senaryosu — Adım Adım Tam Kılavuz

Bu belge `SUNUM_REHBERI.md`'nin ayrıntılı hâlidir. Orada "ne anlatılır" var;
burada **hangi butona basılır, ne yazacak, ne söylenir** var.

---

## BÖLÜM 0 — Sunumdan Bir Gece Önce (15 dakika)

Sırayla yap, hepsini işaretle:

| # | Yapılacak | Beklenen sonuç |
|---|---|---|
| 1 | Açık simülatör penceresi varsa **kapat** | Görev yöneticisinde `javaw.exe` kalmasın |
| 2 | `DERLE.bat` çift tıkla | `BASARILI: target\CacheSimulator.jar hazir.` |
| 3 | `CALISTIR.bat` çift tıkla | Pencere açılıyor, üstte **Düzce Üniversitesi · Bilgisayar Organizasyonu** yazıyor |
| 4 | Yedi senaryo butonuna tek tek bas | Her birinde açıklama kutusu çıkıyor, hata yok |
| 5 | `DOGRULAMA_RAPORU.bat` çift tıkla | 7 bölüm eksiksiz basılıyor |
| 6 | Deney sekmesinden bir PNG kaydet | Dosya masaüstünde açılıyor |
| 7 | Jar + iki .bat dosyasını USB'ye kopyala | Yedek hazır |

**Not:** Kodda değişiklik yapmadıysan Adım 2'yi atlayabilirsin — `target\CacheSimulator.jar`
zaten hazır. Yine de bir kez derlemek 34 birim testini de koşturur; içi rahat eder.

---

## BÖLÜM 1 — Programı Sıfırdan Açtım, Ekranda Ne Var?

`CALISTIR.bat` → pencere 1440×900 açılır. Yukarıdan aşağıya dört bölge:

```
┌─────────────────────────────────────────────────────────────────┐
│ ▌Gelişmiş Cache Simülatörü            [L1 HIT %0,00][AMAT][ERİŞİM] │ ← 1
│  Düzce Üniversitesi · Bilgisayar Organizasyonu                    │
├─────────────────────────────────────────────────────────────────┤
│ HAZIR SENARYOLAR: [Çakışma Miss][Matris·Naive][Matris·Tiled]...   │ ← 2
├─────────────────────────────────────────────────────────────────┤
│ [1·Yapılandırma][2·Simülasyon][3·İstatistik][4·Karşılaştırma]    │ ← 3
│ [5·Deney][6·Sözlük]                                              │
│                    (aktif sekmenin içeriği)                      │
├─────────────────────────────────────────────────────────────────┤
│ 32 KB, 64 B blok, 4-way, LRU · L2: 256 KB ...                    │ ← 4
└─────────────────────────────────────────────────────────────────┘
```

1. **Marka şeridi** — sağdaki üç rozet canlıdır: L1 hit oranı, AMAT, erişim sayacı.
   Saniyede 10 kez tazelenir. Sunumda uzaktan okunması gereken sayılar buradadır.
2. **Senaryo şeridi** — 7 hazır sahne. Tek tıkla yapılandırma + trace kurulur,
   açıklama kutusu açılır, program otomatik olarak Simülasyon sekmesine geçer.
3. **Altı sekme** — sıra numaralı, çünkü anlatım sırası budur.
4. **Durum çubuğu** — o an yürürlükte olan yapılandırmanın tek satırlık özeti.

### Açılıştaki varsayılan değerler (hoca "ne ayarlıydı?" derse)

| Ayar | Değer |
|---|---|
| Trace | Sıralı Tarama (32.768 erişim) |
| L1-I ve L1-D | 32 KB · 64 B blok · 4-way · LRU · write-back · write-allocate · 4 çevrim |
| L2 | 256 KB · 64 B blok · 8-way · LRU · 12 çevrim (etkin) |
| RAM | 200 çevrim |
| Prefetcher | Kapalı |
| 3C sınıflandırması | Açık |

---

## BÖLÜM 2 — Demo: Sahne Sahne (8–10 dakika)

Her sahnede üç şey var: **[TIKLA]** ne yapacaksın, **[SÖYLE]** ne diyeceksin,
**[BEKLE]** ekranda ne çıkacak. Sonucu görmeden önce söyle — sunumun ikna
gücünün tamamı buradan gelir.

---

### SAHNE 1 — "Adres nasıl parçalanıyor?" (60 sn)

**[TIKLA]** `1 · Yapılandırma` sekmesi. Alttaki renkli adres çubuğunu göster.

**[SÖYLE]**
> "32 bitlik adresi cache üç parçaya bölüyor. En sağdaki **offset** blok
> içindeki baytı, ortadaki **index** hangi sete bakılacağını, soldaki **tag**
> o sette gerçekten aradığımız blok var mı sorusunu cevaplıyor.
> Şu an 32 KB, 64 baytlık blok, 4-way seçili. Sağdaki kutu türetilmiş değerleri
> **anlık** hesaplıyor: 512 satır, 128 set, offset 6 bit, index 7 bit, tag 19 bit."

**[TIKLA]** Blok boyutu `64 B` → `128 B`.

**[BEKLE]** Çubuk anında yeniden çizilir; offset 7 bit, index 6 bit olur.

**[SÖYLE]**
> "Blok iki katına çıktı, offset bir bit büyüdü, index bir bit daraldı.
> Toplam yine 32 bit. Hiçbir şeyi yeniden çalıştırmadım, bu hesap canlı."

**[TIKLA]** Blok boyutunu `64 B`'ye geri al. *(Demonun geri kalanı buna bağlı.)*

---

### SAHNE 2 — "Hit ve miss ne demek?" (90 sn)

**[TIKLA]** Senaryo şeridinden **Çakışma Miss**. Açıklama kutusunu 10 saniye
oku, `Tamam`. Program Simülasyon sekmesine kendisi geçer.

**[ÖNEMLİ]** Kontroller satırında **"Sadece MISS'lerde dur"** kutusu varsayılan
olarak **işaretli**. İlk birkaç adımda hit de göstermek istiyorsan **işareti
kaldır**; miss'lere hızlı gitmek istediğinde geri koy.

**[TIKLA]** `►| Tek Adım` — 4–5 kez bas.

**[SÖYLE]**
> "Her basışta bir bellek erişimi işleniyor. Üstte 'Şu Anki Erişim' satırında
> adres ve sonucu var. Alttaki çubuk o adresin tag/index/offset ayrışımını
> gösteriyor. Ortadaki ızgara cache'in kendisi: her satır bir set, her hücre
> bir way. Yeşil hit, kırmızı miss, turuncu atılan satır, hücredeki nokta
> kirli (dirty) bit. Sağdaki günlük son 400 erişimi tutuyor."

**[TIKLA]** `► Oynat`, hız kaydırıcısını ortaya al.

**[BEKLE]** Izgara sürekli kırmızı yanıp söner.

**[SÖYLE]**
> "Bu senaryoda bellekte tam 32 KB aralıklarla duran dört küçük dizi sırayla
> geziliyor. Direct-mapped bir cache'te dördü de **aynı setlere** düşüyor ve
> birbirlerini sürekli kovuyorlar. Miss oranı %100."

**[TIKLA]** `■ Duraklat`.

---

### SAHNE 3 — "Çözüm: associativity" (90 sn) ← **DEMONUN KALBİ**

**[SÖYLE — sonucu önce söyle]**
> "Şimdi tek bir ayarı değiştireceğim: associativity 1'den 4'e. Cache boyutunu,
> blok boyutunu, hiçbir şeyi değiştirmiyorum. Miss oranı %100'den yaklaşık
> sıfıra düşecek."

**[TIKLA]** `1 · Yapılandırma` → L1 kutusu → Associativity: `1 (direct-mapped)` → `4`.

> **Not:** Bir ayarı değiştirdiğin anda simülasyon otomatik başa sarar.
> Bu bir hata değil — yeni yapılandırmayla eski sayaçları karıştırmamak için.

**[TIKLA]** `2 · Simülasyon` → `►►| Sonuna Kadar`.

**[BEKLE]** Miss oranı **%0,12**. Üstteki HIT ORANI rozeti %99,88.

**[TIKLA]** `3 · İstatistik` sekmesi.

**[SÖYLE]**
> "3C pasta grafiği **neden** olduğunu söylüyor: bu miss'lerin tamamı
> **ÇAKIŞMA** türündeydi. Toplam veri sadece 1 KB, cache 32 KB — kapasite
> sorunu hiç yoktu. Yer vardı ama bloklar aynı sete tıkışmıştı. Bir miss'in
> hangi C olduğunu bilmeden çözümünü seçemezsiniz: zorunluya büyük blok veya
> prefetching, kapasiteye büyük cache, çakışmaya associativity çare olur."

**[Hoca "nasıl ayırt ediyorsunuz?" derse]**
> "Gölge cache ile. Aynı kapasitede fully-associative ikinci bir cache paralel
> çalışıyor. Gölgede de miss varsa kapasite, gölgede hit ama asılda miss varsa
> çakışmadır. Bunu 34 birim testinden biri her derlemede doğruluyor."

---

### SAHNE 4 — "En çarpıcı sonuç: kodu değiştir, donanımı değil" (2 dk)

**[SÖYLE — önce]**
> "Şimdi donanıma hiç dokunmadan, sadece döngü sırasını değiştirerek miss
> oranını 180 kat düşüreceğim."

**[TIKLA]** Senaryo: **Matris · Naive** → açıklamayı kapat → `►►| Sonuna Kadar`.

**[BEKLE]** ~1,5 saniye sürer (8.388.608 erişim). Miss oranı **%25,22**.

**[TIKLA]** `3 · İstatistik` → sayıyı göster.

**[TIKLA]** Senaryo: **Matris · Tiled** → `►►| Sonuna Kadar` → `3 · İstatistik`.

**[BEKLE]** Miss oranı **%0,14**.

**[SÖYLE]**
> "Aynı matris çarpımı. Aynı sonucu üretiyor. Erişim sayısı **birebir aynı**:
> 8.388.608. Tek fark, matrisi 16×16 bloklara bölmemiz. Üç blok toplam 3 KB
> tutuyor ve L1'e rahatça sığıyor; getirilen her blok atılmadan önce defalarca
> kullanılıyor. Miss oranı 180 kat düştü — donanımı hiç değiştirmeden."

Bu, sunumun akılda kalması gereken cümlesidir. Yavaş söyle.

---

### SAHNE 5 — "Hit oranı yeterli bir ölçüt mü?" (90 sn)

**[TIKLA]** Senaryo: **Write-Back / Through** → `5 · Deney` sekmesi.

**[TIKLA]** Değiştirilecek değişken: **Yazma Politikası** ·
Grafikte gösterilecek: **Hit oranı (%)** → `► DENEYİ ÇALIŞTIR`.

**[BEKLE]** Dört yapılandırmanın da hit oranı ~%99,97 — grafik dümdüz.

**[SÖYLE]**
> "Dördü de aynı. Hit oranına bakarak bu politikalar arasında seçim yapamazsınız."

**[TIKLA]** Grafikte gösterilecek: **L1→L2 trafiği** *(deneyi tekrar çalıştırmaya
gerek yok, grafik anında yeniden çizilir)*.

**[BEKLE]** Write-back 128 istek, write-through 204.928 istek.

**[SÖYLE]**
> "Aynı koşumlar, farklı ölçü. Write-through yaklaşık **1600 kat** fazla bellek
> isteği üretiyor. Hit oranı tek başına yetersiz bir ölçüttür; enerji ve bant
> genişliği burada görünüyor."

---

### SAHNE 6 — "Her optimizasyon her programa yaramaz" (90 sn)

**[TIKLA]** Senaryo: **Prefetcher** → `5 · Deney` → değişken: **Prefetcher**,
ölçü: **Miss oranı (%)** → `► DENEYİ ÇALIŞTIR`.

**[BEKLE]** Kapalı %1,56 · Next-line %0,78 · Stride %0,02.

**[SÖYLE]**
> "Sıralı taramada prefetcher harika: bir sonraki bloğu istenmeden getirdiği
> için zorunlu miss'leri neredeyse siliyor."

**[TIKLA]** `1 · Yapılandırma` → Erişim Listesi: **Rastgele Erişim** →
`5 · Deney` → aynı süpürme → `► DENEYİ ÇALIŞTIR` → ölçü: **Çakışma miss sayısı**.

**[BEKLE]** Çakışma miss'i 1.334 → 3.065'e **çıkar**.

**[SÖYLE]**
> "Rastgele erişimde prefetcher hiçbir şey kazandırmıyor, üstelik zarar veriyor:
> tahmin ettiği bloklar kullanılmıyor ama cache'te yer kaplıyor — cache'i
> kirletiyor. Prefetching bedava değildir."

---

### SAHNE 7 — "Hangi replacement politikası en iyisi?" (60 sn)

**[TIKLA]** Senaryo: **Politikalar** → `4 · Karşılaştırma` → hazır set:
**Politikalar** → `► HEPSİNİ KOŞTUR`.

**[BEKLE]** İkili aramada: LFU %70,5 · Random %75,9 · LRU %78,54 ·
FIFO %78,5 · PLRU %78,55.

**[SÖYLE]**
> "Ders kitabı 'LRU en iyidir' der. Ölçtük, burada **LFU** kazanıyor. Sebebi
> şu: ikili aramada en son kullanılan bloklar bir daha görülmeyecek yapraklardır.
> LRU tam da onları taze sanıp tutuyor ve değerli üst düğümleri atıyor.
> Ama asıl bulgu şu: **PLRU ile LRU pratikte aynı** — %78,55'e karşı %78,54.
> Gerçek Intel ve ARM işlemcilerinin pahalı LRU yerine ucuz, N−1 bitlik
> ağaç tabanlı PLRU kullanmasının sebebi budur."

**[İstersen]** `1 · Yapılandırma`'dan trace'i **Matris Çarpımı (naive)** yapıp
aynı seti tekrar koştur: sıralama tersine döner —
Random %21,5 · PLRU %25,0 · LRU %25,2 · FIFO %25,7 · **LFU %30,9 (sonuncu)**.

> "Her iş yükünde kazanan tek bir politika yok."

---

### SAHNE 8 — Kapanış (30 sn)

**[TIKLA]** `5 · Deney` → `PNG Kaydet` → sonra `CSV Kaydet`.

**[SÖYLE]**
> "Rapordaki bütün grafikler buradan çıktı, ham sayılar da CSV olarak dışa
> aktarılıyor. Simülatör 34 birim testiyle doğrulanıyor ve `--cli` moduyla
> arayüzsüz bir doğrulama raporu da basabiliyor."

---

## BÖLÜM 3 — Sekme Sekme Tam Tur (hoca "şu sekme ne?" derse)

### 1 · Yapılandırma
- **Sol sütun, 4 kutu:** Erişim Listesi (11 benchmark + açıklaması), L1 (7 ayar),
  L2 (etkinlik kutusu + 4 ayar), Ana Bellek ve Ek Özellikler (RAM gecikmesi,
  prefetcher, 3C anahtarı).
- **Sağ sütun:** türetilmiş değerler — eşleme türü, satır sayısı, set sayısı,
  offset/index/tag bitleri, tag belleği maliyeti (KB). L1 ve L2 için ayrı ayrı.
- **Alt:** canlı adres ayrıştırma çubuğu.
- **Geçersiz kombinasyon** girilirse (örn. blok boyutu cache boyutundan büyük)
  kırmızı uyarı çıkar, **program çökmez**, son geçerli yapılandırma korunur.

### 2 · Simülasyon
- **Üst:** şu anki erişim + sonuç rozeti + dört sayaç kartı (HIT, MISS, HIT ORANI, İLERLEME).
- **Orta sol:** cache ızgarası. "Gösterilen seviye" kutusundan **L1-I / L1-D / L2**
  seçilir. Renk açıklaması yanında.
- **Orta sağ:** erişim günlüğü — `# · Adres · Tür · Sonuç · Karşılayan · Olay`.
  Son 400 satır tutulur.
- **Alt:** adres çubuğu + kontroller: `◄◄ Sıfırla`, `►| Tek Adım`, `► Oynat`,
  hız kaydırıcısı, `Sadece MISS'lerde dur`, `►► 1.000 Adım`, `►►| Sonuna Kadar`.

### 3 · İstatistik
- Dört KPI kartı: AMAT, hızlanma, hit oranı, erişim sayısı.
- Seviye bazlı tablo (L1-I, L1-D, L2 satırları).
- **3C pasta grafiği** (zorunlu / kapasite / çakışma) + çalışma kümesi notu.
- **AMAT kutusu:** formül açık yazılır, hesaplanan ve **ölçülen** değer yan yana —
  iki bağımsız yol birbirini doğrular.
- **Otomatik Yorum** satırı + `Tazele` butonu.

### 4 · Karşılaştırma
- `+ Şu Anki Yapılandırmayı Ekle`, `- Seçileni Çıkar`, `Temizle`,
  `► HEPSİNİ KOŞTUR`.
- Hazır setler: **Associativity**, **Politikalar**, **Blok boyutu**.
- PNG / CSV kaydet.
- **Deney sekmesinden farkı:** burada birbiriyle ilgisiz yapılandırmaları elle
  toplayıp yarıştırırsın; Deney'de tek bir değişken sistematik süpürülür.

### 5 · Deney
- **6 süpürme:** Associativity · Blok Boyutu · Cache Boyutu · Replacement
  Politikası · Yazma Politikası · Prefetcher.
- **7 ölçü:** Miss oranı · Hit oranı · AMAT · Hızlanma · Çakışma miss sayısı ·
  L1→L2 trafiği · RAM trafiği.
- Süpürme arka planda koşar, ilerleme çubuğu ilerler — **arayüz donmaz**.
- Altta otomatik sonuç cümlesi, sağda PNG/CSV.

### 6 · Sözlük
Kavram sözlüğü: cache, yerellik, blok, adres ayrıştırma, eşleme türleri,
3C modeli, yazma politikaları, replacement politikaları, AMAT formülü,
prefetching. **Hoca bir terim sorarsa buraya geç ve ekrandan oku.**

---

## BÖLÜM 4 — Hoca "Şunu Değiştir" Derse: Tüm Seçenekler

Hepsi `1 · Yapılandırma`'dan anında değişir. Değişiklikten sonra
`2 · Simülasyon` → `►►| Sonuna Kadar`.

| Ayar | Seçenekler | Değişince ne olur |
|---|---|---|
| Trace | 11 benchmark | Sahne tamamen değişir (aşağıdaki listeye bak) |
| L1 boyutu | 1 KB … 1 MB | Küçültünce kapasite miss'i artar, 3C'de mavi dilim büyür |
| Blok boyutu | 8 B … 1024 B | **U eğrisi**: önce iyileşir, sonra kötüleşir |
| Associativity | 1, 2, 4, 8, 16, 32, 64 | Çakışma miss'i erir; 8-way'den sonra kazanç durur |
| Replacement | LRU, FIFO, Random, LFU, PLRU | İş yüküne göre sıralama değişir (Sahne 7) |
| Yazma politikası | Write-back / Write-through | Hit oranı aynı, trafik ~1600 kat farklı |
| Tahsis politikası | Write-allocate / No-write-allocate | Write miss davranışı; WB+WA ve WT+NWA doğal eşleşmelerdir |
| L1 gecikmesi | 1 … 40 çevrim | AMAT'ın taban terimi değişir |
| L2 etkin | açık / kapalı | **İkili aramada** AMAT 23,24 → **151,30**. Sıralı taramada tersi: 7,31 → **7,13** |
| L2 boyutu / assoc / gecikme | aynı listeler | L2 hit oranı ve AMAT'ın ikinci terimi |
| RAM gecikmesi | 50 … 400 çevrim | AMAT ve hızlanma oranı büyür |
| Prefetcher | Kapalı / Next-line / Stride | Sıralıda kazanç, rastgelede zarar |
| 3C sınıflandırması | açık / kapalı | Kapatınca simülasyon hızlanır, pasta grafiği boşalır |

### 11 trace ve ne gösterdikleri

| Trace | Ne gösterir |
|---|---|
| Sıralı Tarama | En iyi durum; uzamsal yerellik. Miss %1,56 (hepsi zorunlu) |
| Adımlı Erişim | Sabit sıçramalı desen; stride prefetcher'ın alanı |
| Uzamsal Yerellik Yok | Her erişim yeni blok; blok büyütmenin faydasız olduğu durum |
| 2ⁿ Adımlı Erişim | **Çakışma tuzağı**: cache boşken miss %100 |
| Rastgele Erişim | En kötü durum; prefetcher zarar verir |
| İkili Arama | Replacement politikalarını ayırt eden test |
| Matris Çarpımı (naive) | Gerçek programda çakışma; %25,22 |
| Matris Çarpımı (tiled) | Aynı iş, cache dostu sıra; %0,14 |
| Yazma Yoğun | Write-back / write-through farkı |
| Dizi Doldurma | Saf yazma deseni; write-allocate etkisi |
| Çakışma Gösterimi | Associativity'nin etkisini izole eden sahne |

### "L2'yi kapat" tuzağı — hangi trace'te yaptığın önemli

L2 kapatılınca AMAT'ın fırlaması, L2'nin gerçekten miss yakalıyor olmasına
bağlıdır. Demoda bunu **ikili arama** veya **matris** trace'iyle yap.
Sıralı taramada L2 zaten hiçbir şey yakalamaz; kapatınca AMAT **düşer**
(7,31 → 7,13). Bu bir hata değil, ölçülmüş bir sonuçtur:

> "L2 bedava değil. Verinin tekrar kullanıldığı iş yüklerinde büyük kazanç
> sağlıyor, ama bir kez okunup bırakılan akış tipi erişimlerde sadece kendi
> gecikmesini ekliyor."

---

## BÖLÜM 5 — "Doğru çalıştığını nereden biliyorsunuz?"

Üç bağımsız cevap var; hangisini isterse onu göster:

1. **34 birim testi** — `DERLE.bat` her çalıştığında koşar.
   Adres ayrıştırma (7), cache mekaniği (9), hiyerarşi (8), replacement
   politikaları (6), 3C sınıflandırma (4).
2. **`DOGRULAMA_RAPORU.bat`** — arayüzsüz konsol raporu, yedi bölüm:
   varsayılan koşum · associativity süpürmesi · matris naive/tiled ·
   blok boyutu · yazma politikası · prefetcher · **doğrulama**.
   Yedinci bölüm kritik: fully-associative bir cache'te çakışma miss'i tanım
   gereği sıfır olmalıdır ve her koşumda sıfır çıkıyor.
3. **AMAT çifte hesabı** — İstatistik sekmesinde formülle hesaplanan değer ile
   simülasyonda ölçülen değer yan yana duruyor; iki bağımsız yol tutuyor.

**Yedek plan:** Sunum bilgisayarında arayüz açılmazsa `DOGRULAMA_RAPORU.bat`
tüm sayıları konsola basar. Demo oradan da yapılabilir.

---

## BÖLÜM 6 — Muhtemel Sorular ve Kısa Cevaplar

**Cache neden var?** RAM ~200 çevrim, L1 ~4 çevrim. 50 katlık farkı kapatmak
için. İşe yaramasının sebebi yerellik.

**Yerellik nedir?** Zamansal: az önce kullandığını yakında yine kullanırsın.
Uzamsal: bir adresi kullandıysan komşusunu da kullanırsın. Cache blok blok
çalışıyor, çünkü uzamsal yerelliğe bahis oynuyor.

**Tag neden gerekli?** Index sadece hangi sete bakılacağını söyler; o sete
düşen binlerce farklı adres var. Tag hangisi olduğunu kesinleştirir.

**Set sayısı nasıl hesaplanıyor?** Satır = boyut / blok. Set = satır /
associativity. 32768/64 = 512 satır, 512/4 = 128 set.

**Neden gerçek program çalıştırmıyorsunuz?** Hit/miss kararı yalnızca valid
bitine ve tag karşılaştırmasına bağlı; veri değerine ihtiyaç yok. Veri
tutmadığımız için 8 milyon erişimi saniyeler içinde simüle edebiliyoruz.
Cachegrind'in trace modu da aynı sadeleştirmeyi yapar.

**AMAT nasıl hesaplanıyor?** `AMAT = L1 + L1_miss × (L2 + L2_miss × RAM)`.
Dikkat: L2'nin miss oranı **yerel** orandır — L2'ye *gelen* isteklerin ne
kadarını kaçırdığıdır.

**Geri yazmalar neden AMAT'a katılmıyor?** Gerçek işlemcilerde yazma tamponu
onları kritik yolun dışında tutar. Ama trafiği ölçüp ayrı sütunda gösteriyoruz.

**Çok çekirdekli olsa ne değişirdi?** Cache tutarlılığı (MESI gibi bir
protokol) gerekirdi. Kapsam dışı bıraktık; tek başına bir proje büyüklüğünde.

**Gerçek bir işlemcinin sonucunu verir mi?** Nitel olarak evet — yerellik
etkileri, 3C dağılımı, politika sıralaması doğru çıkıyor. Nicel olarak
yaklaşık: sıra dışı yürütme, TLB, sanal bellek modellenmiyor.

---

## BÖLÜM 7 — Ters Giderse

| Sorun | Çözüm |
|---|---|
| Pencere hiç açılmıyor | Bilgisayarda Java 17+ yok. `CALISTIR.bat` konsolda hangi Java'yı seçtiğini yazar |
| `DERLE.bat` "Failed to delete jar" diyor | Simülatör açık. Pencereyi kapat, tekrar dene |
| Uzun koşum donmuş gibi | Fare imleci bekleme işaretine döner; 8,4 milyon erişim ~1,5 saniye sürer |
| Yanlışlıkla bir ayar bozuldu | İlgili senaryo butonuna bas — yapılandırmayı sıfırdan kurar |
| Kırmızı uyarı çıktı | Geçersiz kombinasyon; bilinçli davranış. Göster, "program çökmüyor" de, geç |
| Projeksiyonda yazılar küçük | Windows ölçeklemesini %125 yap, pencereyi tam ekran aç |

---

## BÖLÜM 8 — Altı Kişilik Görev Dağılımı

| Kişi | Sahne | Sekme |
|---|---|---|
| 1 | Sahne 1 — problem ve adres ayrıştırma | 1 · Yapılandırma |
| 2 | Sahne 2 — hit/miss akışı, ızgara | 2 · Simülasyon |
| 3 | Sahne 3 — çakışma ve associativity | 1 → 2 → 3 |
| 4 | Sahne 4 — matris naive vs tiled | Senaryo şeridi, 3 · İstatistik |
| 5 | Sahne 5 + 6 — yazma politikası, prefetching | 5 · Deney |
| 6 | Sahne 7 + 8 — politikalar, dışa aktarım | 4 · Karşılaştırma, 5 · Deney |

Herkes kendi sahnesinin **beklenen sonucunu önce söylesin**, sonra çalıştırsın.
Sunumu "şuna bakın"dan "şu olacak — oldu"ya çeviren şey budur.
