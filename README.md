# Gelişmiş Cache Simülatörü

**Bilgisayar Organizasyonu dönem projesi — Düzce Üniversitesi yaz okulu, Ağustos 2026**

Hazırlayan: **Yunus Emre Coşkun** (Fatih Sultan Mehmet Vakıf Üniversitesi, Bilgisayar Mühendisliği)

Yapılandırılabilir, çok seviyeli bir işlemci önbelleği (cache) simülatörü.
Bellek erişim listelerini adım adım simüle eder, sonucu canlı görselleştirme ve
grafiklerle sunar.

---

## Hızlı Başlangıç

### Çalıştırma

> Depoda hazır jar yok: önce `mvn clean package` ile `target/CacheSimulator.jar` üretin.

```
java -jar CacheSimulator.jar
```

Yalnızca **Java 17 veya üzeri** gerekir. Başka hiçbir şey kurulmaz —
tüm bağımlılıklar jar dosyasının içindedir.

Konsol modu (arayüz olmadan doğrulama raporu):

```
java -jar CacheSimulator.jar --cli
```

### Kaynak koddan derleme

```
mvn clean package
```

Çıktı: `target/CacheSimulator.jar`

Testleri çalıştırmak için:

```
mvn test
```

---

## Ne Yapıyor?

Simülatör gerçek program çalıştırmaz; bir **erişim listesi (trace)** okur ve bu
erişimleri kurduğunuz cache hiyerarşisinde tek tek işler:

```
┌──────────────┐
│ TRACE        │  R 0x400000 4
│ • dosyadan   │  W 0x7FFF12 8
│ • üreteçten  │  R 0x400004 4
└──────┬───────┘
       ▼
┌──────────────────────────────────────────┐
│         BELLEK HİYERARŞİSİ               │
│   L1-I ─┐                                │
│         ├─→ L2 ─→ RAM                    │
│   L1-D ─┘                                │
│   • adres → tag / index / offset         │
│   • sette tag ara → hit / miss           │
│   • yer yoksa politika kurban seçer      │
│   • kirli satır → geri yazma             │
└──────┬───────────────────────────────────┘
       ▼
İstatistikler · 3C analizi · AMAT · Canlı görselleştirme
```

---

## Özellikler

### Cache yapılandırması
- Boyut, blok boyutu, associativity (direct-mapped / N-way / fully-associative)
- Adres ayrıştırma: tag / index / offset bit genişlikleri **canlı görselleştirme ile**
- Çok seviyeli hiyerarşi: ayrık **L1-I + L1-D → birleşik L2 → RAM**
- Seviye başına yapılandırılabilir gecikme

### Replacement politikaları
| Politika | Açıklama |
|---|---|
| **LRU** | En uzun süredir kullanılmayanı atar. Sezgisel olarak en iyisi, donanımda pahalı. |
| **FIFO** | İlk gireni atar. Ucuz; ölçümlerimizde LRU'ya çok yakın çıktı. |
| **Random** | Rastgele atar. Matris çarpımında LRU'yu geçti (%21,5 / %25,2). |
| **LFU** | En az kullanılanı atar. İkili aramada en iyisi (%70,5), matriste en kötüsü (%30,9). |
| **PLRU** | Ağaç tabanlı sözde-LRU, N−1 bit. **Gerçek Intel/ARM işlemcilerinin yöntemi.** |

**Ölçülmüş bulgu:** Her iş yükünde kazanan tek bir politika yoktur — kazanan
erişim desenine göre değişir. Her koşulda sabit kalan tek sonuç **PLRU ≈ LRU**
eşitliğidir; gerçek işlemcilerdeki tercihi açıklayan bulgu budur.

### Yazma politikaları
- **Write-back / Write-through** × **Write-allocate / No-write-allocate**
- Dirty bit takibi, geri yazma trafiği ölçümü

### Gelişmiş analiz
- **3C miss sınıflandırması** (compulsory / capacity / conflict) — gölge cache tekniğiyle
- **AMAT** hesabı, formülü adım adım ekranda gösterilerek
- **Prefetching**: next-line ve stride, maliyetleri dahil dürüst muhasebeyle
- Seviyeler arası trafik ölçümü

### Benchmark üreteçleri
| Benchmark | Ne gösterir |
|---|---|
| Sıralı Tarama | Uzamsal yerelliğin saf hâli; blok boyutunun etkisi |
| Sabit Adımlı Erişim | Uzamsal yerelliğin kaybolması; stride prefetcher'ın üstünlüğü |
| Yerelliksiz Adım (260) | Blok büyütmenin **zararlı** olduğu kol; U eğrisinin diğer yarısı |
| İkinin Kuvveti Adım | Klasik patoloji: cache'in %99'u boşken %100 miss |
| Rastgele Erişim | Yerelliğin hiç olmadığı taban çizgisi |
| İkili Arama | Güçlü zamansal, zayıf uzamsal yerellik |
| Matris Çarpımı (naive) | Sütun taramasının bedeli |
| Matris Çarpımı (tiled) | **Aynı işlem, farklı sıra → ~180 kat daha az miss** |
| Yazma Yoğun | Write-back / write-through trafiği farkı (~1600 kat) |
| Dizi Doldurma | `memset` deseni: no-write-allocate getirmeyi sıfırlar (8.192 → 0), ama yazma birleştirme modellenmediği için toplam trafik yine de yüksek kalır |
| Çakışma Gösterimi | Saf conflict miss'ler; associativity'nin gücü |

---

## Arayüz

```
┌────────────────────────────────────────────────────────────────┐
│ ▣ GELİŞMİŞ CACHE SİMÜLATÖRÜ    [L1 HIT %94,2][AMAT 7,6][12.847]│
│ ▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬░░░░░░░░░░░░░░░░░░░░░░  ← ilerleme çubuğu   │
├────────────────────────────────────────────────────────────────┤
│ HAZIR SENARYOLAR: (Çakışma) (Matris·Naive) (Matris·Tiled) ...  │
├────────────────────────────────────────────────────────────────┤
│ ┌1·Yapılandırma┬2·Simülasyon┬3·İstatistik┬4·Karş.┬5·Deney┬6·Sözlük┐
│ │                                                            │  │
│ │                   (aktif sekme içeriği)                    │  │
│ └────────────────────────────────────────────────────────────┘  │
├────────────────────────────────────────────────────────────────┤
│ L1: 32 KB, 64 B blok, 4-way, LRU │ L2: 256 KB │ RAM: 200 çevrim │
└────────────────────────────────────────────────────────────────┘
```

**Üst şerit** her sekmede görünür: hit oranı ve AMAT sürekli ekranda durur,
alttaki ince çubuk trace'in ne kadarının işlendiğini akıcı biçimde gösterir.

**1 · Yapılandırma** — Ayarlar ve bunlardan anında hesaplanan türetilmiş değerler
(set sayısı, bit genişlikleri, tag belleği yükü). Altta renkli adres ayrıştırma çubuğu.

**2 · Simülasyon** — Cache ızgarası canlı boyanır (yeşil hit, kırmızı miss,
turuncu atılan satır, mor prefetch); erişilen hücrenin çevresinde yarım saniyede
sönen bir halka belirir, böylece gözün ızgarada nereye bakacağı bellidir.
Sonuç büyük bir **HIT / MISS rozetiyle** gösterilir ve dört sayaç kartı
(hit, miss, hit oranı, ilerleme) hedef değere sayarak gider.
Adım adım / oynat / hız ayarı. **"Sadece MISS'lerde dur"** seçeneği doğrudan
ilginç anlara atlar.

**3 · İstatistik** — Seviye tablosu, 3C pasta grafiği, AMAT kutusu ve simülatörün
kendi sonucu hakkındaki **otomatik yorumu**.

**4 · Karşılaştırma** — Birden çok yapılandırmayı aynı trace üzerinde koşturup
çubuk grafikte kıyaslar. Hazır setler: associativity, politikalar, blok boyutu.

**5 · Deney** — Tek parametreyi süpürüp grafik üretir. **PNG ve CSV dışa aktarım**
(rapor buradan beslenir).

**6 · Sözlük** — Kavram özeti; sunumda hızlı başvuru için.

---

## Proje Yapısı

```
src/main/java/com/duzce/cachesim/
├── core/        Cache motoru — arayüzden tamamen bağımsız
│                CacheConfig, AddressDecoder, CacheLine, CacheSet, Cache,
│                MemoryHierarchy, MainMemory, Simulator, AccessResult
├── policy/      Replacement ve yazma politikaları (Strategy deseni)
├── prefetch/    Prefetcher stratejileri
├── trace/       Erişim listeleri ve benchmark üreteçleri
├── stats/       Sayaçlar, 3C sınıflandırıcı, AMAT hesabı
├── experiment/  Süpürme motoru, CSV dışa aktarım
├── gui/         Swing arayüz
└── cli/         Konsol doğrulama raporu
```

**Tasarım kuralı:** `core` paketi hiçbir GUI sınıfına bağlı değildir. Motor ile
arayüz arasındaki tek sözleşme `AccessResult` nesnesidir — GUI motorun içini
bilmeden çalışabilir.

---

## Doğrulama

`mvn test` ile 34 birim testi çalışır. Öne çıkanlar:

- **Elle hesaplanmış değerler**: 32 KB / 64 B / 4-way için offset=6, index=7, tag=19 bit
- **Fully-associative cache'te çakışma miss'i = 0** — 3C sınıflandırıcısının kanıtı
  (tanım gereği sıfır olmalı; değilse sınıflandırıcı hatalıdır)
- **LRU ile FIFO farklı sonuç vermeli** — aynı çıkıyorsa biri yanlış uygulanmıştır
- **PLRU az önce kullanılan satırı kurban seçmemeli**
- **Direct-mapped ≡ 1-way set-associative**
- **Write-through, write-back'ten 10 kattan fazla trafik üretmeli**
- **Tiled matmul, naive'den en az 10 kat az miss üretmeli** (erişim sayıları eşitken)
- **Formülle hesaplanan AMAT ≈ simülasyonda ölçülen AMAT** (bağımsız iki yol)
- **Kapasite sınırlı iş yükünde associativity artışı kazandırmamalı** — 3C modelinin öngörüsü

Ayrıca `java -jar CacheSimulator.jar --cli` yedi senaryoyu koşturup sonuçları
beklenen davranışla birlikte basar.

### Doğrulanmış bulgular

| Senaryo | Sonuç |
|---|---|
| Çakışma gösterimi | direct-mapped %100 miss → 4-way %0,12 miss |
| Matris naive vs tiled | %25,22 → %0,14 miss (**180 kat**), erişim sayısı aynı |
| Write-back vs write-through | 128 → 204.928 alt seviye isteği (**1600 kat**) |
| Prefetcher (sıralı tarama) | %1,56 → %0,02 miss |
| Prefetcher (rastgele erişim) | kazanç yok; çakışma miss'i 1.334 → 3.065 (cache kirlenmesi) |
| Blok boyutu | Sıralı erişimde sürekli iyileşme; yerelliksiz erişimde %0,50 → %100 kötüleşme |

---

## İş Bölümü (6 kişilik grup)

| # | Sorumluluk | Paket / Dosyalar |
|---|---|---|
| 1 | **Çekirdek motor** | `core/` — Cache, CacheSet, CacheLine, AddressDecoder, MemoryHierarchy |
| 2 | **Politikalar** | `policy/`, `prefetch/` — 5 replacement politikası, yazma politikaları, 2 prefetcher |
| 3 | **Trace & Benchmark** | `trace/` — dosya okuma/yazma, 11 benchmark üreteci |
| 4 | **İstatistik & Deney** | `stats/`, `experiment/` — 3C sınıflandırıcı, AMAT, süpürme motoru, CSV |
| 5 | **Arayüz — giriş** | `gui/` — MainFrame, ConfigPanel, AddressBreakdownPanel, CacheVisualizerPanel, SimulationPanel |
| 6 | **Arayüz — analiz** | `gui/` — StatsPanel, ComparisonPanel, ExperimentPanel, ScenarioBar, ChartExporter |

---

## Teknik Bilgiler

- **Java 17** hedefiyle derlenir (`release 17`) — 17 ve üzeri her sürümde çalışır.
  Geliştirme JDK 21 ile yapıldı; hedef bilinçli olarak 17'de tutuldu ki sunum
  bilgisayarındaki Java sürümü ne olursa olsun jar açılsın.
- **Swing** — arayüz (JDK'nın parçası, ek kurulum yok)
- **FlatLaf 3.5.4** — modern arayüz görünümü (yüklenemezse sistem görünümüne düşer)
- **JFreeChart 1.5.4** — grafikler
- **JUnit 5** — testler
- **Maven** — derleme; `maven-shade-plugin` ile tek çalıştırılabilir jar

### Bilinen basitleştirmeler

Öğrenci projesi kapsamında bilinçli olarak dışarıda bırakılanlar:

- **Veri içeriği tutulmaz.** Hit/miss kararı yalnızca valid ve tag bitlerine bağlıdır;
  blokların içindeki baytların değeri sonucu değiştirmez. Bu sayede milyonlarca erişim
  hızla simüle edilir.
- **Gecikme yalnızca kritik yoldan hesaplanır.** Geri yazmalar ve write-through
  yazmaları trafiğe sayılır ama AMAT'a eklenmez — gerçek işlemcilerde yazma tamponu
  bunları kritik yolun dışında tutar. Ders kitaplarındaki AMAT tanımı da bu varsayımı kullanır.
- **Tek çekirdek.** MESI gibi cache tutarlılık protokolleri kapsam dışıdır.
- **Sanal bellek yok.** Adresler doğrudan fiziksel kabul edilir; TLB modellenmez.
