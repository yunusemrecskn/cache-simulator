# Gelişmiş Cache Simülatörü — Proje Raporu

**Düzce Üniversitesi**
**Bilgisayar Organizasyonu — Dönem Projesi**
**Tarih:** 12 Ağustos 2026

---

## 1. Özet

Bu proje, yapılandırılabilir çok seviyeli bir işlemci önbelleği (cache)
simülatörüdür. Bir bellek erişim listesini (trace) okur, bu erişimleri kurulan
cache hiyerarşisinde tek tek işler ve sonucu hem sayısal istatistiklerle hem de
canlı görselleştirmeyle sunar.

Simülatör gerçek bir program çalıştırmaz. Girdisi, bir programın ürettiği
adres dizisidir:

```
R 0x400000 4        # 0x400000 adresinden 4 bayt oku
W 0x7FFF12 8        # 0x7FFF12 adresine 8 bayt yaz
R 0x400004 4
```

Her erişim için simülatör adresi tag / index / offset alanlarına böler, ilgili
sette etiketi arar, hit veya miss kararı verir, gerekiyorsa bir kurban satır
seçip atar ve kirli satırları alt seviyeye geri yazar. Bu adımların tamamı
arayüzde adım adım izlenebilir.

**Ölçülen sonuç:** Simülatör 34 birim testinin tamamını geçmekte, konsol
doğrulama raporundaki yedi senaryonun tamamı beklenen davranışı üretmektedir.

---

## 2. Amaç ve Kapsam

### 2.1 Amaç

Cache tasarım parametrelerinin (boyut, blok boyutu, associativity, replacement
politikası, yazma politikası, prefetching) program performansına etkisini
ölçülebilir ve gösterilebilir hâle getirmek.

Ders kitabında formül olarak verilen ilişkilerin — 3C miss modeli, AMAT
denklemi, blok boyutu U eğrisi — gerçekten çıkıp çıkmadığını deneysel olarak
sınamak.

### 2.2 Kapsam içi

| Konu | Kapsam |
|---|---|
| Cache yapılandırması | Boyut, blok boyutu, associativity (direct-mapped → fully-associative) |
| Hiyerarşi | Ayrık L1-I + L1-D → birleşik L2 → RAM, seviye başına gecikme |
| Replacement | LRU, FIFO, Random, LFU, PLRU (5 politika) |
| Yazma | Write-back / write-through × write-allocate / no-write-allocate |
| Prefetching | Next-line, stride |
| Analiz | 3C miss sınıflandırması, AMAT, seviyeler arası trafik |
| İş yükleri | 9 sentetik benchmark üreteci + dosyadan trace okuma |
| Deney | Tek parametre süpürme, grafik, PNG/CSV dışa aktarım |

### 2.3 Kapsam dışı (bilinçli sadeleştirmeler)

Bunlar eksiklik değil, öğrenci projesi ölçeğinde alınmış bilinçli kararlardır:

**Veri içeriği tutulmaz.** Hit/miss kararı yalnızca `valid` bitine ve tag
karşılaştırmasına bağlıdır; blok içindeki baytların değeri sonucu değiştirmez.
Bu sayede milyonlarca erişim saniyeler içinde simüle edilebilir. Cache
davranışını incelemek için veri değerine ihtiyaç yoktur.

**Gecikme yalnızca kritik yoldan hesaplanır.** Geri yazmalar ve write-through
yazmaları trafiğe sayılır, ancak AMAT'a eklenmez. Gerekçe: gerçek işlemcilerde
yazma tamponu (write buffer) bu işlemleri kritik yolun dışında tutar. Ders
kitaplarındaki standart AMAT tanımı da bu varsayımı kullanır.

**Tek çekirdek.** MESI gibi cache tutarlılık (coherence) protokolleri kapsam
dışıdır. Çok çekirdekli tutarlılık başlı başına bir proje büyüklüğündedir.

**Sanal bellek yok.** Adresler doğrudan fiziksel kabul edilir; TLB modellenmez.

---

## 3. Mimari

### 3.1 Katmanlar

```
┌──────────────────────────────────────────────────────┐
│  gui/                    cli/                        │  sunum katmanı
│  Swing arayüz            konsol doğrulama raporu     │
└────────────────────┬─────────────────────────────────┘
                     │  tek sözleşme: AccessResult
┌────────────────────▼─────────────────────────────────┐
│  core/     Cache motoru                              │
│  policy/   Replacement + yazma politikaları          │  iş katmanı
│  prefetch/ Prefetcher stratejileri                   │
│  stats/    Sayaçlar, 3C, AMAT                        │
└────────────────────┬─────────────────────────────────┘
┌────────────────────▼─────────────────────────────────┐
│  trace/       Erişim listeleri, benchmark üreteçleri │  veri katmanı
│  experiment/  Süpürme motoru, CSV dışa aktarım       │
└──────────────────────────────────────────────────────┘
```

**Tasarım kuralı:** `core` paketi hiçbir GUI sınıfına bağımlı değildir. Motor
ile arayüz arasındaki tek sözleşme `AccessResult` nesnesidir. Bunun pratik
sonucu, aynı motorun hem Swing arayüzünden hem de `--cli` konsol modundan
değiştirilmeden kullanılabilmesidir — nitekim doğrulama raporu bunu yapar.

### 3.2 Paket sorumlulukları

| Paket | Sınıflar | Sorumluluk |
|---|---|---|
| `core` | `CacheConfig`, `AddressDecoder`, `DecodedAddress`, `CacheLine`, `CacheSet`, `Cache`, `MemoryHierarchy`, `MainMemory`, `Simulator`, `AccessResult`, `MissClassifier` | Cache motorunun tamamı |
| `policy` | `ReplacementPolicy` + LRU/FIFO/Random/LFU/PLRU, `WritePolicy`, `AllocationPolicy` | Strategy deseniyle takılıp çıkarılabilir politikalar |
| `prefetch` | `Prefetcher` + `NoPrefetcher`, `NextLinePrefetcher`, `StridePrefetcher` | Önceden getirme stratejileri |
| `trace` | `TraceSource`, `TraceFileSource`, `TraceFileWriter`, `BenchmarkCatalog`, `benchmark/` altında 8 üreteç sınıfı (katalogda 11 hazır benchmark) | Erişim listesi üretimi ve dosya G/Ç |
| `stats` | `CacheStats`, `ThreeCClassifier`, `AmatCalculator` | Sayım ve analiz |
| `experiment` | `ExperimentRunner`, `SweepType`, `SimulationSummary`, `CsvExporter` | Parametre süpürme |
| `gui` | `MainFrame` + 6 sekme paneli, `CacheVisualizerPanel`, `ScenarioBar`, `Scenario`, `SimulationModel`, `UiTheme`, `ChartExporter` | Swing arayüz |
| `cli` | `ConsoleReport` | Arayüzsüz doğrulama raporu |

### 3.3 Kullanılan tasarım desenleri

**Strategy** — `ReplacementPolicy` ve `Prefetcher` arayüzleri. Yeni bir
politika eklemek için tek bir sınıf yazmak yeterlidir; `Cache` sınıfına
dokunulmaz.

**Observer** — `SimulationModel`, panellerin ortak veri kaynağıdır. Paneller
birbirini tanımaz; bir sekmede ayar değişince model haber verir ve diğer
paneller kendini tazeler.

**Immutable configuration** — `CacheConfig` ve `HierarchyConfig` değişmezdir;
`withAssociativity(4)` gibi metotlar yeni nesne döndürür. Bu sayede
karşılaştırma ve süpürme motoru, aynı temel yapılandırmadan onlarca varyant
üretirken yan etki riski taşımaz.

---

## 4. Çalışma Mantığı

### 4.1 Adres ayrıştırma

32 bitlik adres üç alana bölünür:

```
 31                    13 12        6 5        0
┌────────────────────────┬───────────┬──────────┐
│         TAG            │   INDEX   │  OFFSET  │
│        19 bit          │   7 bit   │  6 bit   │
└────────────────────────┴───────────┴──────────┘
```

- **OFFSET** = log2(blok boyutu) → blok içinde kaçıncı bayt
- **INDEX** = log2(set sayısı) → hangi sete bakılacak
- **TAG** = kalan bitler → o sette doğru blok mu

Örnek hesap (arayüzün canlı gösterdiği değer): 32 KB cache, 64 B blok, 4-way
→ satır sayısı = 32768/64 = 512, set sayısı = 512/4 = 128
→ offset = log2(64) = 6 bit, index = log2(128) = 7 bit, tag = 32−6−7 = 19 bit

### 4.2 Bir erişimin işlenmesi

```
adres gelir
   │
   ├─ ayrıştır → tag, index, offset
   │
   ├─ set[index] içindeki tüm way'lerde tag ara
   │
   ├─ BULUNDU (HIT) ────────► politikaya haber ver, bitti
   │
   └─ BULUNAMADI (MISS)
         │
         ├─ boş (invalid) way var mı? → oraya yerleş
         │
         └─ yoksa → replacement politikası kurban seçer
                      │
                      ├─ kurban dirty mi? → alt seviyeye geri yaz
                      │
                      └─ bloğu alt seviyeden getir, yerleştir
```

### 4.3 3C miss sınıflandırması

Bir miss'in hangi türden olduğunu ayırt etmek için **gölge cache** tekniği
kullanılır: asıl cache ile aynı kapasitede, ancak fully-associative bir ikinci
cache paralel çalıştırılır.

| Durum | Sınıf | Anlamı |
|---|---|---|
| Bu bloğa ilk kez dokunuluyor | **ZORUNLU** | Kaçınılmazdı |
| Gölgede de miss | **KAPASİTE** | Çalışma kümesi cache'e sığmıyor |
| Gölgede hit, asılda miss | **ÇAKIŞMA** | Yer vardı ama bloklar aynı sete tıkıştı |

Bu tekniğin doğruluğu testle sınanmaktadır: fully-associative bir cache'te
çakışma miss'i **tanım gereği sıfır** olmalıdır. Doğrulama raporunun 7. bölümü
bunu her çalıştırmada kontrol eder.

### 4.4 AMAT

```
AMAT = L1_gecikme + L1_miss_oranı × ( L2_gecikme + L2_miss_oranı × RAM_gecikme )
```

Simülatör bu değeri iki bağımsız yoldan hesaplar: (a) yukarıdaki formülle,
(b) simülasyon sırasında biriktirilen gerçek çevrim sayısını erişim sayısına
bölerek. İkisinin birbirine yakın çıkması bir doğrulama testidir.

Arayüz formülü sayılar yerine konmuş hâliyle ekranda gösterir:

```
AMAT = 4 + 0,2522 × ( 12 + 0,0015 × 200 )
     = 4 + 0,2522 × 12,29
     = 7,10 çevrim

Cache'siz olsaydı : 200 çevrim
HIZLANMA          : 28,2 kat
```

---

## 5. Deneysel Sonuçlar

Aşağıdaki tabloların tamamı `java -jar CacheSimulator.jar --cli` komutuyla
yeniden üretilebilir. Varsayılan yapılandırma: L1 32 KB / 64 B / 4-way / LRU,
L2 256 KB / 64 B / 8-way / LRU, RAM 200 çevrim.

### 5.1 Çakışma miss'i ve associativity

Bellekte tam 32 KB aralıklarla duran 4 küçük dizi sırayla geziliyor. Toplam
veri yalnızca 1 KB — yani kapasite sorunu **yok**.

| Yapılandırma | Miss % | AMAT | Çakışma miss |
|---|---|---|---|
| direct-mapped | 100,00% | 16,25 çv | 12.784 |
| 2-way | 100,00% | 16,25 çv | 12.784 |
| **4-way** | **0,12%** | **4,27 çv** | **0** |
| 8-way | 0,12% | 4,27 çv | 0 |
| 16-way | 0,12% | 4,27 çv | 0 |

**Bulgu:** 4 dizi 4 way'e sığdığı anda miss oranı %100'den %0,12'ye çöküyor.
Miss'lerin tamamı 3C analizinde ÇAKIŞMA çıkıyor — cache'in %99'u boş dururken
tüm erişimler birkaç sete yığılmıştı.

### 5.2 Matris çarpımı: naive vs tiled

128×128 matris çarpımı. **Erişim sayısı iki versiyonda birebir aynı
(8.388.608)** — değişen tek şey erişim sırası.

| Versiyon | Hit % | Miss % | AMAT | Hızlanma | Çakışma miss |
|---|---|---|---|---|---|
| naive | 74,78% | 25,22% | 7,10 çv | 28,2× | 1.982.728 |
| **tiled** | **99,86%** | **0,14%** | **4,08 çv** | **49,0×** | **1.528** |

**Bulgu:** Miss oranı **179,8 kat** düştü. Donanım değişmedi, işlem sayısı
değişmedi — yalnızca döngü sırası değişti. Projenin en güçlü mesajı budur:
cache'e uygun yazılmış kod, aynı donanımda kat kat hızlıdır.

**Miss'lerin türü neden çakışma?** Sezgi "B matrisi 64 KB, 32 KB'lık L1'e
sığmıyor, demek ki kapasite" der. 3C sınıflandırıcısı ise farklı söylüyor:
naive versiyonda 1.982.728 çakışmaya karşılık yalnızca 130.048 kapasite
miss'i var. Sebep, matris satırının 128 × 4 = **512 bayt** — tam ikinin
kuvveti — olmasıdır. Sütun boyunca gezilirken adresin index bitleri hep aynı
birkaç değeri alır ve erişimler bir avuç sete yığılır. Yani naive matris
çarpımı, bölüm 5.1'deki *ikinin kuvveti adım tuzağının* gerçek bir programdaki
görünümüdür; sığmama ve çakışma üst üste bindiği için sonuç bu kadar kötüdür.

Bu, 3C sınıflandırmasının neden gerekli olduğunun da kanıtıdır: sınıflandırma
olmasaydı "cache'i büyütelim" derdik, oysa doğru çözüm erişim sırasını
değiştirmek (tiling) veya matris genişliğini ikinin kuvvetinden kaçırmaktı
(*array padding*).

### 5.3 Blok boyutu — U eğrisinin iki kolu

**Sıralı tarama** (uzamsal yerellik mükemmel):

| Blok | 8 B | 16 B | 32 B | 64 B | 128 B | 256 B | 512 B | 1024 B |
|---|---|---|---|---|---|---|---|---|
| Miss % | 12,50 | 6,25 | 3,13 | 1,56 | 0,78 | 0,39 | 0,20 | 0,10 |

Blok büyüdükçe miss oranı sürekli düşüyor — her blok her seferinde tamamen
kullanılıyor.

**Yerelliksiz adımlı erişim** (adım = 1024 bayt, denenen en büyük bloğa eşit):

| Blok | 8 B | 64 B | 256 B | 512 B | 1024 B |
|---|---|---|---|---|---|
| Miss % | 0,50 | 0,50 | 0,50 | 66,83 | 100,00 |

Hiçbir blok boyutu iki erişimi aynı bloğa denk getiremiyor; blok büyüdükçe
sadece satır sayısı azalıyor, dolayısıyla miss oranı **artıyor**.

**Bulgu:** İki tablo birlikte ders kitabındaki U eğrisinin iki kolunu verir.
"Blok büyütmek iyidir" tek başına yanlıştır — iş yüküne bağlıdır.

### 5.4 İkinin kuvveti adım tuzağı

Erişimler tam 1024 baytlık adımlarla ilerlediğinde index bitleri hep aynı
birkaç değeri alır:

| Yapılandırma | direct | 2-way | 4-way | 8-way | 16-way |
|---|---|---|---|---|---|
| Miss % | 100,00 | 100,00 | 100,00 | 100,00 | 100,00 |
| Çakışma miss | 19.104 | 19.104 | 19.104 | 19.104 | 19.104 |

**Bulgu:** Associativity artırmak bu patolojiyi 16-way'e kadar çözmüyor.
Gerçek hayatta matris boyutlarının kasten ikinin kuvvetinden kaçınılarak
seçilmesinin (1024 yerine 1025 sütun — "array padding") sebebi tam olarak
budur.

### 5.5 Yazma politikası

8 KB'lık sayaç dizisi 100 kez güncelleniyor (409.600 erişim).

| Yapılandırma | Hit % | AMAT | **L1→L2 trafiği** | RAM trafiği |
|---|---|---|---|---|
| Write-back + allocate | 99,97% | 4,07 çv | **128** | 128 |
| Write-back + no-allocate | 99,97% | 4,07 çv | **128** | 128 |
| Write-through + allocate | 99,97% | 4,00 çv | **204.928** | 128 |
| Write-through + no-allocate | 99,97% | 4,00 çv | **204.928** | 128 |

**Bulgu:** Hit oranlarına bakarak aralarında fark **göremezsiniz** — dördü de
%99,97. Fark trafikte: yaklaşık **1600 kat**. Bu, "hit oranı tek başına
yetersiz bir ölçüttür" tezinin kanıtıdır. RAM sütununda fark görünmez, çünkü
256 KB'lık L2 bu yazmaların tamamını emer.

### 5.6 Prefetching

**Sıralı tarama:**

| Prefetcher | Miss % | AMAT | Hızlanma |
|---|---|---|---|
| Kapalı | 1,56% | 7,31 çv | 27,4× |
| Next-line | 0,78% | 5,66 çv | 35,4× |
| **Stride** | **0,02%** | **4,04 çv** | **49,5×** |

**Rastgele erişim:**

| Prefetcher | Miss % | AMAT | Çakışma miss | L1→L2 trafiği |
|---|---|---|---|---|
| Kapalı | 75,18% | 25,52 çv | 1.334 | 24.635 |
| Next-line | 75,27% | 19,88 çv | **3.065** | **45.033** |
| Stride | 75,18% | 25,52 çv | 1.334 | 24.635 |

**Bulgu:** Prefetching bedava değildir. Yerelliğin olmadığı iş yükünde
next-line miss oranını iyileştirmediği gibi çakışma miss'ini 1.334'ten
3.065'e çıkarıyor (cache kirlenmesi) ve trafiği neredeyse ikiye katlıyor.
Her tasarım kararı her programa yaramaz.

---

## 6. Doğrulama

### 6.1 Birim testleri

`mvn test` ile **34 test** çalışır ve tamamı geçer:

| Test sınıfı | Test sayısı |
|---|---|
| `AddressDecoderTest` | 7 |
| `CacheTest` | 9 |
| `MemoryHierarchyTest` | 8 |
| `ReplacementPolicyTest` | 6 |
| `ThreeCClassifierTest` | 4 |
| **Toplam** | **34** |

Testler yalnızca "çalışıyor mu" diye bakmaz; ders bilgisinden türeyen
**çelişki testleri** içerir:

- **Elle hesaplanmış bit genişlikleri**: 32 KB / 64 B / 4-way için
  offset=6, index=7, tag=19
- **Fully-associative cache'te çakışma miss'i = 0** — tanım gereği sıfır
  olmalı; değilse sınıflandırıcı hatalıdır
- **LRU ile FIFO farklı sonuç vermeli** — aynı çıkıyorsa biri yanlış
  uygulanmıştır
- **PLRU az önce kullanılan satırı kurban seçmemeli**
- **Direct-mapped ≡ 1-way set-associative** — iki yol aynı sonucu vermeli
- **Write-through, write-back'ten 10 kattan fazla trafik üretmeli**
- **Tiled matmul, naive'den en az 10 kat az miss üretmeli** (erişim sayıları
  eşitken)
- **Formülle hesaplanan AMAT ≈ ölçülen AMAT** — iki bağımsız yol
- **Kapasite sınırlı iş yükünde associativity artışı kazandırmamalı** — 3C
  modelinin öngörüsü

### 6.2 Uçtan uca doğrulama

`java -jar CacheSimulator.jar --cli` yedi senaryoyu koşturur ve her birinin
başında **beklenen davranışı yazar**, ardından ölçülen sonucu basar. Böylece
sonucun doğru olup olmadığı okuyucu tarafından denetlenebilir.

---

## 7. Kullanılan Teknolojiler

| Bileşen | Sürüm | Gerekçe |
|---|---|---|
| Java | 21 (17+ ile çalışır) | Ders dili; record ve sealed sınıflar kullanıldı |
| Swing | JDK'nın parçası | Ek kurulum gerektirmez, tek jar ile dağıtılır |
| FlatLaf | 3.5.4 | Modern arayüz görünümü (yuvarlak köşe, düz renk, okunur tipografi). Yüklenemezse program sistem görünümüne düşer, çalışmaya devam eder |
| JFreeChart | 1.5.4 | Grafikler |
| JUnit 5 | — | Birim testleri |
| Maven | 3.9.16 | Derleme; `maven-shade-plugin` ile tek çalıştırılabilir jar |

---

## 8. İş Bölümü (6 kişilik grup)

| # | Sorumluluk | Paket / Dosyalar |
|---|---|---|
| 1 | **Çekirdek motor** | `core/` — Cache, CacheSet, CacheLine, AddressDecoder, MemoryHierarchy, Simulator |
| 2 | **Politikalar** | `policy/`, `prefetch/` — 5 replacement politikası, yazma politikaları, 2 prefetcher |
| 3 | **Trace & Benchmark** | `trace/` — dosya okuma/yazma, 11 benchmark üreteci |
| 4 | **İstatistik & Deney** | `stats/`, `experiment/` — 3C sınıflandırıcı, AMAT, süpürme motoru, CSV |
| 5 | **Arayüz — giriş** | `gui/` — MainFrame, ConfigPanel, AddressBreakdownPanel, CacheVisualizerPanel, SimulationPanel |
| 6 | **Arayüz — analiz** | `gui/` — StatsPanel, ComparisonPanel, ExperimentPanel, ScenarioBar, ChartExporter |

---

## 9. Sonuç

Simülatör, cache tasarımının merkezî derslerini ölçülebilir biçimde
göstermektedir:

1. **Associativity, çakışma miss'lerini yok eder** — ama kapasite miss'ine
   çare değildir (5.1 ve 5.4 birlikte).
2. **Cache'e uygun kod, donanımdan bağımsız olarak kat kat hızlıdır** — aynı
   işlem, aynı erişim sayısı, 180 kat daha az miss (5.2).
3. **Blok boyutunun optimumu iş yüküne bağlıdır** — U eğrisinin iki kolu da
   deneysel olarak üretildi (5.3).
4. **Hit oranı tek başına yetersiz bir ölçüttür** — dört yazma yapılandırması
   aynı hit oranını verirken trafikleri 1600 kat farklıdır (5.5).
5. **Her optimizasyon her iş yükünde kazandırmaz** — prefetching yerelliksiz
   erişimde zarar verir (5.6).

Bu sonuçların tamamı simülatör üzerinden yeniden üretilebilir ve 34 birim
testiyle desteklenmektedir.
