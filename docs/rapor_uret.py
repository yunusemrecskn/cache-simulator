# -*- coding: utf-8 -*-
"""Gelişmiş Cache Simülatörü — proje raporunu .docx olarak üretir."""

import os
from docx import Document
from docx.enum.section import WD_SECTION
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH, WD_BREAK
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt, RGBColor

PROJE = r"C:\Users\hp\OneDrive - Fatih Sultan Mehmet Vakıf Üniversitesi\Masaüstü\Bilgisayar_Organizasyonu_Projesi"
LOGO = os.path.join(PROJE, "docs", "assets", "duzce_logo.png")
CIKTI = os.path.join(PROJE, "docs", "Cache_Simulatoru_Proje_Raporu.docx")

LACIVERT = RGBColor(0x1B, 0x3A, 0x6B)
TURKUAZ = RGBColor(0x2A, 0x9D, 0xB5)
GRI = RGBColor(0x55, 0x5F, 0x6D)
SIYAH = RGBColor(0x1A, 0x1A, 0x1A)

GOVDE = "Times New Roman"
BASLIK = "Calibri"
KOD = "Consolas"

doc = Document()

# ---------------------------------------------------------------- sayfa düzeni
for s in doc.sections:
    s.page_width, s.page_height = Cm(21.0), Cm(29.7)
    s.top_margin, s.bottom_margin = Cm(2.5), Cm(2.5)
    s.left_margin, s.right_margin = Cm(2.5), Cm(2.0)

st = doc.styles["Normal"]
st.font.name = GOVDE
st.font.size = Pt(11)
st.font.color.rgb = SIYAH
st._element.rPr.rFonts.set(qn("w:eastAsia"), GOVDE)
st.paragraph_format.space_after = Pt(6)
st.paragraph_format.line_spacing = 1.25

for ad, boyut, renk in (("Heading 1", 16, LACIVERT), ("Heading 2", 13, LACIVERT),
                        ("Heading 3", 11.5, TURKUAZ)):
    h = doc.styles[ad]
    h.font.name = BASLIK
    h.font.size = Pt(boyut)
    h.font.bold = True
    h.font.color.rgb = renk
    h.paragraph_format.space_before = Pt(16 if ad == "Heading 1" else 12)
    h.paragraph_format.space_after = Pt(6)
    h.paragraph_format.keep_with_next = True


# ------------------------------------------------------------------ yardımcılar
def alan(p, kod):
    """Word alan kodu ekler (PAGE, TOC ...) — Word açılışta hesaplar."""
    r = p.add_run()
    b = OxmlElement("w:fldChar"); b.set(qn("w:fldCharType"), "begin")
    t = OxmlElement("w:instrText"); t.set(qn("xml:space"), "preserve"); t.text = kod
    ay = OxmlElement("w:fldChar"); ay.set(qn("w:fldCharType"), "separate")
    yz = OxmlElement("w:t"); yz.text = "…"
    sn = OxmlElement("w:fldChar"); sn.set(qn("w:fldCharType"), "end")
    for e in (b, t, ay, yz, sn):
        r._r.append(e)
    return r


def golge(hucre, renk="1B3A6B"):
    sh = OxmlElement("w:shd")
    sh.set(qn("w:val"), "clear"); sh.set(qn("w:fill"), renk)
    hucre._tc.get_or_add_tcPr().append(sh)


def p(metin="", stil=None, hiza=None, once=None, sonra=None, boyut=None,
      kalin=False, renk=None, italik=False):
    par = doc.add_paragraph(style=stil)
    if hiza is not None:
        par.alignment = hiza
    if once is not None:
        par.paragraph_format.space_before = Pt(once)
    if sonra is not None:
        par.paragraph_format.space_after = Pt(sonra)
    if metin:
        r = par.add_run(metin)
        r.bold, r.italic = kalin, italik
        if boyut:
            r.font.size = Pt(boyut)
        if renk:
            r.font.color.rgb = renk
    return par


def zengin(parcalar, stil=None, hiza=None):
    """[('metin', 'b'|'i'|''), ...] — kalın/italik karışık paragraf."""
    par = doc.add_paragraph(style=stil)
    if hiza is not None:
        par.alignment = hiza
    for metin, bicim in parcalar:
        r = par.add_run(metin)
        r.bold = "b" in bicim
        r.italic = "i" in bicim
    return par


def madde(metin, seviye=0):
    par = doc.add_paragraph(style="List Bullet" if seviye == 0 else "List Bullet 2")
    parts = metin.split("**")
    for i, parca in enumerate(parts):
        r = par.add_run(parca)
        r.bold = i % 2 == 1
    return par


def kod_blok(metin):
    par = doc.add_paragraph()
    pf = par.paragraph_format
    pf.space_before, pf.space_after, pf.line_spacing = Pt(6), Pt(10), 1.0
    pf.left_indent = Cm(0.4)
    r = par.add_run(metin)
    r.font.name, r.font.size = KOD, Pt(8.5)
    r._element.rPr.rFonts.set(qn("w:eastAsia"), KOD)
    pPr = par._p.get_or_add_pPr()
    sh = OxmlElement("w:shd"); sh.set(qn("w:val"), "clear"); sh.set(qn("w:fill"), "F4F6F8")
    pPr.append(sh)
    return par


def tablo(basliklar, satirlar, genislikler=None, boyut=9):
    t = doc.add_table(rows=1, cols=len(basliklar))
    t.style = "Table Grid"
    t.alignment = WD_TABLE_ALIGNMENT.CENTER
    t.autofit = True
    for i, b in enumerate(basliklar):
        h = t.rows[0].cells[i]
        h.text = ""
        par = h.paragraphs[0]
        r = par.add_run(b)
        r.bold = True
        r.font.size = Pt(boyut)
        r.font.color.rgb = RGBColor(0xFF, 0xFF, 0xFF)
        r.font.name = BASLIK
        golge(h)
    for satir in satirlar:
        hucreler = t.add_row().cells
        for i, deger in enumerate(satir):
            hucreler[i].text = ""
            par = hucreler[i].paragraphs[0]
            par.paragraph_format.space_after = Pt(2)
            par.paragraph_format.line_spacing = 1.0
            for j, parca in enumerate(str(deger).split("**")):
                r = par.add_run(parca)
                r.bold = j % 2 == 1
                r.font.size = Pt(boyut)
    if genislikler:
        for satir in t.rows:
            for i, g in enumerate(genislikler):
                satir.cells[i].width = Cm(g)
    doc.add_paragraph().paragraph_format.space_after = Pt(4)
    return t


def tablo_basligi(metin):
    par = doc.add_paragraph()
    par.alignment = WD_ALIGN_PARAGRAPH.CENTER
    par.paragraph_format.space_before = Pt(8)
    par.paragraph_format.space_after = Pt(4)
    r = par.add_run(metin)
    r.bold = True
    r.font.size = Pt(9)
    r.font.color.rgb = GRI
    return par


# --------------------------------------------------------------- KAPAK SAYFASI
p(sonra=0)
par = doc.add_paragraph()
par.alignment = WD_ALIGN_PARAGRAPH.CENTER
par.add_run().add_picture(LOGO, width=Cm(5.6))

p("T.C.", hiza=WD_ALIGN_PARAGRAPH.CENTER, once=14, sonra=0, boyut=13, kalin=True, renk=LACIVERT)
p("DÜZCE ÜNİVERSİTESİ", hiza=WD_ALIGN_PARAGRAPH.CENTER, sonra=0, boyut=17, kalin=True, renk=LACIVERT)
p("«FAKÜLTE ADI»", hiza=WD_ALIGN_PARAGRAPH.CENTER, sonra=0, boyut=13, kalin=True, renk=LACIVERT)
p("«BÖLÜM ADI»", hiza=WD_ALIGN_PARAGRAPH.CENTER, sonra=18, boyut=13, kalin=True, renk=LACIVERT)

cizgi = doc.add_paragraph()
cizgi.alignment = WD_ALIGN_PARAGRAPH.CENTER
r = cizgi.add_run("◆ ◆ ◆")
r.font.color.rgb = TURKUAZ
r.font.size = Pt(11)

p("GELİŞMİŞ CACHE SİMÜLATÖRÜ", hiza=WD_ALIGN_PARAGRAPH.CENTER, once=16, sonra=4,
  boyut=22, kalin=True, renk=LACIVERT)
p("Yapılandırılabilir Çok Seviyeli İşlemci Önbelleği Simülatörü ve\n"
  "Cache Tasarım Parametrelerinin Deneysel Analizi",
  hiza=WD_ALIGN_PARAGRAPH.CENTER, sonra=6, boyut=12, italik=True, renk=GRI)
p("DÖNEM PROJESİ RAPORU", hiza=WD_ALIGN_PARAGRAPH.CENTER, sonra=20, boyut=12,
  kalin=True, renk=TURKUAZ)

p("Ders", hiza=WD_ALIGN_PARAGRAPH.CENTER, sonra=0, boyut=10, renk=GRI)
p("Bilgisayar Organizasyonu", hiza=WD_ALIGN_PARAGRAPH.CENTER, sonra=10, boyut=12, kalin=True)

p("Danışman Öğretim Üyesi", hiza=WD_ALIGN_PARAGRAPH.CENTER, sonra=0, boyut=10, renk=GRI)
p("«ÜNVAN AD SOYAD»", hiza=WD_ALIGN_PARAGRAPH.CENTER, sonra=14, boyut=12, kalin=True)

p("Hazırlayanlar", hiza=WD_ALIGN_PARAGRAPH.CENTER, sonra=6, boyut=10, renk=GRI)

kapak_t = doc.add_table(rows=6, cols=2)
kapak_t.alignment = WD_TABLE_ALIGNMENT.CENTER
kapak_t.style = "Table Grid"
ogrenciler = [("«ÖĞRENCİ NO 1»", "«AD SOYAD 1»"), ("«ÖĞRENCİ NO 2»", "«AD SOYAD 2»"),
              ("«ÖĞRENCİ NO 3»", "«AD SOYAD 3»"), ("«ÖĞRENCİ NO 4»", "«AD SOYAD 4»"),
              ("«ÖĞRENCİ NO 5»", "«AD SOYAD 5»"), ("«ÖĞRENCİ NO 6»", "«AD SOYAD 6»")]
for i, (no, ad) in enumerate(ogrenciler):
    for j, deger in enumerate((no, ad)):
        h = kapak_t.rows[i].cells[j]
        h.width = Cm(4.2 if j == 0 else 6.4)
        h.text = ""
        par = h.paragraphs[0]
        par.alignment = WD_ALIGN_PARAGRAPH.CENTER
        par.paragraph_format.space_after = Pt(2)
        r = par.add_run(deger)
        r.font.size = Pt(11)
        r.bold = j == 1

p("DÜZCE — AĞUSTOS 2026", hiza=WD_ALIGN_PARAGRAPH.CENTER, once=22, boyut=11,
  kalin=True, renk=LACIVERT)

doc.add_page_break()

# ------------------------------------------------------------------ İÇİNDEKİLER
# Başlık bilinçli olarak Heading stili DEĞİL: aksi hâlde içindekiler kendi
# kendini de listeliyor.
p("İÇİNDEKİLER", hiza=WD_ALIGN_PARAGRAPH.CENTER, sonra=14, boyut=16,
  kalin=True, renk=LACIVERT)
icindekiler = doc.add_paragraph()
alan(icindekiler, r'TOC \o "1-2" \h \z \u')
doc.add_page_break()

# ------------------------------------------------------------------- 1. ÖZET
p("1. ÖZET", stil="Heading 1")
p("Bu proje, yapılandırılabilir çok seviyeli bir işlemci önbelleği (cache) "
  "simülatörüdür. Bir bellek erişim listesini (trace) okur, bu erişimleri kurulan "
  "cache hiyerarşisinde tek tek işler ve sonucu hem sayısal istatistiklerle hem de "
  "canlı görselleştirmeyle sunar.")
p("Simülatör gerçek bir program çalıştırmaz. Girdisi, bir programın ürettiği adres "
  "dizisidir:")
kod_blok("R 0x400000 4        # 0x400000 adresinden 4 bayt oku\n"
         "W 0x7FFF12 8        # 0x7FFF12 adresine 8 bayt yaz\n"
         "R 0x400004 4")
p("Her erişim için simülatör adresi tag / index / offset alanlarına böler, ilgili "
  "sette etiketi arar, hit veya miss kararı verir, gerekiyorsa bir kurban satır seçip "
  "atar ve kirli satırları alt seviyeye geri yazar. Bu adımların tamamı arayüzde adım "
  "adım izlenebilir.")
zengin([("Ölçülen sonuç: ", "b"),
        ("Simülatör 34 birim testinin tamamını geçmekte, konsol doğrulama raporundaki "
         "yedi senaryonun tamamı beklenen davranışı üretmektedir. Çalışmanın en çarpıcı "
         "bulgusu, aynı matris çarpımının yalnızca döngü sırası değiştirilerek — donanım "
         "hiç değiştirilmeden — ", ""),
        ("yaklaşık 180 kat", "b"),
        (" daha az miss üretmesidir.", "")])

# --------------------------------------------------------------- 2. AMAÇ/KAPSAM
p("2. AMAÇ VE KAPSAM", stil="Heading 1")
p("2.1. Amaç", stil="Heading 2")
p("Cache tasarım parametrelerinin (boyut, blok boyutu, associativity, replacement "
  "politikası, yazma politikası, prefetching) program performansına etkisini ölçülebilir "
  "ve gösterilebilir hâle getirmek.")
p("Ders kitabında formül olarak verilen ilişkilerin — 3C miss modeli, AMAT denklemi, "
  "blok boyutu U eğrisi — gerçekten çıkıp çıkmadığını deneysel olarak sınamak.")

p("2.2. Kapsam İçi", stil="Heading 2")
tablo(["Konu", "Kapsam"], [
    ["Cache yapılandırması", "Boyut, blok boyutu, associativity (direct-mapped → fully-associative)"],
    ["Hiyerarşi", "Ayrık L1-I + L1-D → birleşik L2 → RAM, seviye başına gecikme"],
    ["Replacement", "LRU, FIFO, Random, LFU, PLRU (5 politika)"],
    ["Yazma", "Write-back / write-through × write-allocate / no-write-allocate"],
    ["Prefetching", "Next-line, stride"],
    ["Analiz", "3C miss sınıflandırması, AMAT, seviyeler arası trafik"],
    ["İş yükleri", "9 sentetik benchmark üreteci (katalogda 11 hazır iş yükü) + dosyadan trace okuma"],
    ["Deney", "Tek parametre süpürme, grafik, PNG/CSV dışa aktarım"],
], genislikler=[4.5, 11.5])

p("2.3. Kapsam Dışı (Bilinçli Sadeleştirmeler)", stil="Heading 2")
p("Aşağıdakiler eksiklik değil, öğrenci projesi ölçeğinde alınmış bilinçli "
  "kararlardır:")
zengin([("Veri içeriği tutulmaz. ", "b"),
        ("Hit/miss kararı yalnızca valid bitine ve tag karşılaştırmasına bağlıdır; blok "
         "içindeki baytların değeri sonucu değiştirmez. Bu sayede milyonlarca erişim "
         "saniyeler içinde simüle edilebilir.", "")])
zengin([("Gecikme yalnızca kritik yoldan hesaplanır. ", "b"),
        ("Geri yazmalar ve write-through yazmaları trafiğe sayılır, ancak AMAT'a "
         "eklenmez. Gerekçe: gerçek işlemcilerde yazma tamponu (write buffer) bu "
         "işlemleri kritik yolun dışında tutar; ders kitaplarındaki standart AMAT tanımı "
         "da bu varsayımı kullanır.", "")])
zengin([("Tek çekirdek. ", "b"),
        ("MESI gibi cache tutarlılık (coherence) protokolleri kapsam dışıdır; çok "
         "çekirdekli tutarlılık başlı başına bir proje büyüklüğündedir.", "")])
zengin([("Sanal bellek yok. ", "b"),
        ("Adresler doğrudan fiziksel kabul edilir; TLB modellenmez.", "")])

# --------------------------------------------------------------------- 3. MİMARİ
p("3. MİMARİ", stil="Heading 1")
p("3.1. Katmanlar", stil="Heading 2")
kod_blok(
    "┌──────────────────────────────────────────────────────┐\n"
    "│  gui/                    cli/                        │  sunum katmanı\n"
    "│  Swing arayüz            konsol doğrulama raporu     │\n"
    "└────────────────────┬─────────────────────────────────┘\n"
    "                     │  tek sözleşme: AccessResult\n"
    "┌────────────────────▼─────────────────────────────────┐\n"
    "│  core/     Cache motoru                              │\n"
    "│  policy/   Replacement + yazma politikaları          │  iş katmanı\n"
    "│  prefetch/ Prefetcher stratejileri                   │\n"
    "│  stats/    Sayaçlar, 3C, AMAT                        │\n"
    "└────────────────────┬─────────────────────────────────┘\n"
    "┌────────────────────▼─────────────────────────────────┐\n"
    "│  trace/       Erişim listeleri, benchmark üreteçleri │  veri katmanı\n"
    "│  experiment/  Süpürme motoru, CSV dışa aktarım       │\n"
    "└──────────────────────────────────────────────────────┘")
zengin([("Tasarım kuralı: ", "b"),
        ("core paketi hiçbir GUI sınıfına bağımlı değildir. Motor ile arayüz arasındaki "
         "tek sözleşme AccessResult nesnesidir. Bunun pratik sonucu, aynı motorun hem "
         "Swing arayüzünden hem de --cli konsol modundan değiştirilmeden "
         "kullanılabilmesidir; nitekim doğrulama raporu bunu yapar.", "")])

p("3.2. Paket Sorumlulukları", stil="Heading 2")
tablo(["Paket", "Başlıca sınıflar", "Sorumluluk"], [
    ["core", "CacheConfig, AddressDecoder, DecodedAddress, CacheLine, CacheSet, Cache, "
             "MemoryHierarchy, MainMemory, Simulator, AccessResult, MissClassifier",
     "Cache motorunun tamamı"],
    ["policy", "ReplacementPolicy + LRU/FIFO/Random/LFU/PLRU, WritePolicy, AllocationPolicy",
     "Strategy deseniyle takılıp çıkarılabilir politikalar"],
    ["prefetch", "Prefetcher + NoPrefetcher, NextLinePrefetcher, StridePrefetcher",
     "Önceden getirme stratejileri"],
    ["trace", "TraceSource, TraceFileSource, TraceFileWriter, BenchmarkCatalog, "
              "benchmark/ altında 8 üreteç sınıfı",
     "Erişim listesi üretimi ve dosya G/Ç"],
    ["stats", "CacheStats, ThreeCClassifier, AmatCalculator", "Sayım ve analiz"],
    ["experiment", "ExperimentRunner, SweepType, SimulationSummary, CsvExporter",
     "Parametre süpürme ve dışa aktarım"],
    ["gui", "MainFrame + 6 sekme paneli, CacheVisualizerPanel, ScenarioBar, Scenario, "
            "SimulationModel, UiTheme, ChartExporter", "Swing arayüz"],
    ["cli", "ConsoleReport", "Arayüzsüz doğrulama raporu"],
], genislikler=[2.2, 7.3, 6.5], boyut=8.5)

p("3.3. Kullanılan Tasarım Desenleri", stil="Heading 2")
zengin([("Strategy — ", "b"),
        ("ReplacementPolicy ve Prefetcher arayüzleri. Yeni bir politika eklemek için tek "
         "bir sınıf yazmak yeterlidir; Cache sınıfına dokunulmaz.", "")])
zengin([("Observer — ", "b"),
        ("SimulationModel, panellerin ortak veri kaynağıdır. Paneller birbirini tanımaz; "
         "bir sekmede ayar değişince model haber verir ve diğer paneller kendini tazeler.", "")])
zengin([("Immutable configuration — ", "b"),
        ("CacheConfig ve HierarchyConfig değişmezdir; withAssociativity(4) gibi metotlar "
         "yeni nesne döndürür. Bu sayede karşılaştırma ve süpürme motoru, aynı temel "
         "yapılandırmadan onlarca varyant üretirken yan etki riski taşımaz.", "")])

# ------------------------------------------------------------- 4. ÇALIŞMA MANTIĞI
p("4. ÇALIŞMA MANTIĞI", stil="Heading 1")
p("4.1. Adres Ayrıştırma", stil="Heading 2")
p("32 bitlik adres üç alana bölünür:")
kod_blok(
    " 31                    13 12        6 5        0\n"
    "┌────────────────────────┬───────────┬──────────┐\n"
    "│         TAG            │   INDEX   │  OFFSET  │\n"
    "│        19 bit          │   7 bit   │  6 bit   │\n"
    "└────────────────────────┴───────────┴──────────┘")
madde("**OFFSET** = log2(blok boyutu) → blok içinde kaçıncı bayt")
madde("**INDEX** = log2(set sayısı) → hangi sete bakılacak")
madde("**TAG** = kalan bitler → o sette doğru blok mu")
p("Örnek hesap (arayüzün canlı gösterdiği değer): 32 KB cache, 64 B blok, 4-way "
  "→ satır sayısı = 32768/64 = 512, set sayısı = 512/4 = 128 → offset = log2(64) = 6 bit, "
  "index = log2(128) = 7 bit, tag = 32 − 6 − 7 = 19 bit.")

p("4.2. Bir Erişimin İşlenmesi", stil="Heading 2")
kod_blok(
    "adres gelir\n"
    "   │\n"
    "   ├─ ayrıştır → tag, index, offset\n"
    "   │\n"
    "   ├─ set[index] içindeki tüm way'lerde tag ara\n"
    "   │\n"
    "   ├─ BULUNDU (HIT) ────────► politikaya haber ver, bitti\n"
    "   │\n"
    "   └─ BULUNAMADI (MISS)\n"
    "         │\n"
    "         ├─ boş (invalid) way var mı? → oraya yerleş\n"
    "         │\n"
    "         └─ yoksa → replacement politikası kurban seçer\n"
    "                      │\n"
    "                      ├─ kurban dirty mi? → alt seviyeye geri yaz\n"
    "                      │\n"
    "                      └─ bloğu alt seviyeden getir, yerleştir")

p("4.3. 3C Miss Sınıflandırması", stil="Heading 2")
zengin([("Bir miss'in hangi türden olduğunu ayırt etmek için ", ""),
        ("gölge cache", "b"),
        (" tekniği kullanılır: asıl cache ile aynı kapasitede, ancak fully-associative "
         "bir ikinci cache paralel çalıştırılır.", "")])
tablo(["Durum", "Sınıf", "Anlamı"], [
    ["Bu bloğa ilk kez dokunuluyor", "**ZORUNLU**", "Kaçınılmazdı"],
    ["Gölgede de miss", "**KAPASİTE**", "Çalışma kümesi cache'e sığmıyor"],
    ["Gölgede hit, asılda miss", "**ÇAKIŞMA**", "Yer vardı ama bloklar aynı sete tıkıştı"],
], genislikler=[6.0, 3.0, 7.0])
zengin([("Bu tekniğin doğruluğu testle sınanmaktadır: fully-associative bir cache'te "
         "çakışma miss'i ", ""), ("tanım gereği sıfır", "b"),
        (" olmalıdır. Doğrulama raporunun 7. bölümü bunu her çalıştırmada kontrol eder.", "")])

p("4.4. AMAT — Ortalama Bellek Erişim Süresi", stil="Heading 2")
kod_blok("AMAT = L1_gecikme + L1_miss_oranı × ( L2_gecikme + L2_miss_oranı × RAM_gecikme )")
p("Simülatör bu değeri iki bağımsız yoldan hesaplar: (a) yukarıdaki formülle, "
  "(b) simülasyon sırasında biriktirilen gerçek çevrim sayısını erişim sayısına bölerek. "
  "İkisinin birbirine yakın çıkması bir doğrulama testidir.")
p("Arayüz formülü, sayılar yerine konmuş hâliyle ekranda gösterir:")
kod_blok("AMAT = 4 + 0,2522 × ( 12 + 0,0015 × 200 )\n"
         "     = 4 + 0,2522 × 12,29\n"
         "     = 7,10 çevrim\n\n"
         "Cache'siz olsaydı : 200 çevrim\n"
         "HIZLANMA          : 28,2 kat")
zengin([("Dikkat edilmesi gereken nokta: L2'nin miss oranı ", ""), ("yerel", "b"),
        (" orandır — L2'ye gelen isteklerin ne kadarını kaçırdığıdır, tüm CPU "
         "erişimlerinin değil.", "")])

# --------------------------------------------------------- 5. DENEYSEL SONUÇLAR
p("5. DENEYSEL SONUÇLAR", stil="Heading 1")
p("Aşağıdaki tabloların tamamı java -jar CacheSimulator.jar --cli komutuyla yeniden "
  "üretilebilir. Varsayılan yapılandırma: L1 32 KB / 64 B / 4-way / LRU, "
  "L2 256 KB / 64 B / 8-way / LRU, RAM 200 çevrim.")

p("5.1. Çakışma Miss'i ve Associativity", stil="Heading 2")
zengin([("Bellekte tam 32 KB aralıklarla duran 4 küçük dizi sırayla geziliyor. Toplam "
         "veri yalnızca 1 KB — yani kapasite sorunu ", ""), ("yok", "b"), (".", "")])
tablo_basligi("Tablo 5.1 — Associativity süpürmesi (çakışma gösterimi iş yükü)")
tablo(["Yapılandırma", "Miss %", "AMAT", "Çakışma miss"], [
    ["direct-mapped", "100,00%", "16,25 çv", "12.784"],
    ["2-way", "100,00%", "16,25 çv", "12.784"],
    ["**4-way**", "**0,12%**", "**4,27 çv**", "**0**"],
    ["8-way", "0,12%", "4,27 çv", "0"],
    ["16-way", "0,12%", "4,27 çv", "0"],
], genislikler=[5.0, 3.6, 3.6, 3.8])
zengin([("Bulgu: ", "b"),
        ("4 dizi 4 way'e sığdığı anda miss oranı %100'den %0,12'ye çöküyor. Miss'lerin "
         "tamamı 3C analizinde ÇAKIŞMA çıkıyor — cache'in %99'u boş dururken tüm "
         "erişimler birkaç sete yığılmıştı.", "")])

p("5.2. Matris Çarpımı: Naive ve Tiled", stil="Heading 2")
zengin([("128×128 matris çarpımı. ", ""),
        ("Erişim sayısı iki versiyonda birebir aynı (8.388.608)", "b"),
        (" — değişen tek şey erişim sırasıdır.", "")])
tablo_basligi("Tablo 5.2 — Naive ve tiled matris çarpımının karşılaştırması")
tablo(["Versiyon", "Hit %", "Miss %", "AMAT", "Hızlanma", "Çakışma miss"], [
    ["naive", "74,78%", "25,22%", "7,10 çv", "28,2×", "1.982.728"],
    ["**tiled**", "**99,86%**", "**0,14%**", "**4,08 çv**", "**49,0×**", "**1.528**"],
], genislikler=[2.8, 2.5, 2.5, 2.5, 2.5, 3.2])
zengin([("Bulgu: ", "b"), ("Miss oranı ", ""), ("179,8 kat", "b"),
        (" düştü. Donanım değişmedi, işlem sayısı değişmedi — yalnızca döngü sırası "
         "değişti. Projenin en güçlü mesajı budur: cache'e uygun yazılmış kod, aynı "
         "donanımda kat kat hızlıdır.", "")])
zengin([("Miss'lerin türü neden çakışma? ", "b"),
        ("Sezgi «B matrisi 64 KB, 32 KB'lık L1'e sığmıyor, demek ki kapasite» der. "
         "3C sınıflandırıcısı ise farklı söylüyor: naive versiyonda 1.982.728 çakışmaya "
         "karşılık yalnızca 130.048 kapasite miss'i var. Sebep, matris satırının "
         "128 × 4 = 512 bayt — tam ikinin kuvveti — olmasıdır. Sütun boyunca gezilirken "
         "adresin index bitleri hep aynı birkaç değeri alır ve erişimler bir avuç sete "
         "yığılır.", "")])
p("Bu, 3C sınıflandırmasının neden gerekli olduğunun da kanıtıdır: sınıflandırma "
  "olmasaydı «cache'i büyütelim» derdik, oysa doğru çözüm erişim sırasını değiştirmek "
  "(tiling) veya matris genişliğini ikinin kuvvetinden kaçırmaktı (array padding).")

p("5.3. Blok Boyutu — U Eğrisinin İki Kolu", stil="Heading 2")
zengin([("Sıralı tarama", "b"), (" (uzamsal yerellik mükemmel):", "")])
tablo_basligi("Tablo 5.3a — Blok boyutunun sıralı taramaya etkisi")
tablo(["Blok", "8 B", "16 B", "32 B", "64 B", "128 B", "256 B", "512 B", "1024 B"], [
    ["Miss %", "12,50", "6,25", "3,13", "1,56", "0,78", "0,39", "0,20", "0,10"],
], boyut=8.5)
p("Blok büyüdükçe miss oranı sürekli düşüyor — her blok her seferinde tamamen "
  "kullanılıyor.")
zengin([("Yerelliksiz adımlı erişim", "b"),
        (" (adım = 1024 bayt, denenen en büyük bloğa eşit):", "")])
tablo_basligi("Tablo 5.3b — Uzamsal yerellik yokken blok büyütmenin etkisi")
tablo(["Blok", "8 B", "64 B", "256 B", "512 B", "1024 B"], [
    ["Miss %", "0,50", "0,50", "0,50", "66,83", "100,00"],
], boyut=8.5)
p("Hiçbir blok boyutu iki erişimi aynı bloğa denk getiremiyor; blok büyüdükçe sadece "
  "satır sayısı azalıyor, dolayısıyla miss oranı artıyor.")
zengin([("Bulgu: ", "b"),
        ("İki tablo birlikte ders kitabındaki U eğrisinin iki kolunu verir. «Blok "
         "büyütmek iyidir» tek başına yanlıştır — iş yüküne bağlıdır.", "")])

p("5.4. İkinin Kuvveti Adım Tuzağı", stil="Heading 2")
p("Erişimler tam 1024 baytlık adımlarla ilerlediğinde index bitleri hep aynı birkaç "
  "değeri alır:")
tablo_basligi("Tablo 5.4 — İkinin kuvveti adımda associativity'nin çaresizliği")
tablo(["Yapılandırma", "direct", "2-way", "4-way", "8-way", "16-way"], [
    ["Miss %", "100,00", "100,00", "100,00", "100,00", "100,00"],
    ["Çakışma miss", "19.104", "19.104", "19.104", "19.104", "19.104"],
], boyut=8.5)
zengin([("Bulgu: ", "b"),
        ("Associativity artırmak bu patolojiyi 16-way'e kadar çözmüyor. Gerçek hayatta "
         "matris boyutlarının kasten ikinin kuvvetinden kaçınılarak seçilmesinin "
         "(1024 yerine 1025 sütun — «array padding») sebebi tam olarak budur.", "")])

p("5.5. Yazma Politikası", stil="Heading 2")
p("8 KB'lık sayaç dizisi 100 kez güncelleniyor (409.600 erişim).")
tablo_basligi("Tablo 5.5 — Yazma politikalarının hit oranı ve trafik karşılaştırması")
tablo(["Yapılandırma", "Hit %", "AMAT", "L1→L2 trafiği", "RAM trafiği"], [
    ["Write-back + allocate", "99,97%", "4,07 çv", "**128**", "128"],
    ["Write-back + no-allocate", "99,97%", "4,07 çv", "**128**", "128"],
    ["Write-through + allocate", "99,97%", "4,00 çv", "**204.928**", "128"],
    ["Write-through + no-allocate", "99,97%", "4,00 çv", "**204.928**", "128"],
], genislikler=[5.6, 2.4, 2.4, 3.2, 2.4])
zengin([("Bulgu: ", "b"), ("Hit oranlarına bakarak aralarında fark ", ""),
        ("göremezsiniz", "b"), (" — dördü de %99,97. Fark trafikte: yaklaşık ", ""),
        ("1600 kat", "b"),
        (". Bu, «hit oranı tek başına yetersiz bir ölçüttür» tezinin kanıtıdır. RAM "
         "sütununda fark görünmez, çünkü 256 KB'lık L2 bu yazmaların tamamını emer.", "")])

p("5.6. Prefetching", stil="Heading 2")
zengin([("Sıralı tarama:", "b")])
tablo_basligi("Tablo 5.6a — Prefetcher'ın sıralı taramadaki kazancı")
tablo(["Prefetcher", "Miss %", "AMAT", "Hızlanma"], [
    ["Kapalı", "1,56%", "7,31 çv", "27,4×"],
    ["Next-line", "0,78%", "5,66 çv", "35,4×"],
    ["**Stride**", "**0,02%**", "**4,04 çv**", "**49,5×**"],
], genislikler=[4.0, 3.0, 3.0, 3.0])
zengin([("Rastgele erişim:", "b")])
tablo_basligi("Tablo 5.6b — Aynı prefetcher'ın yerelliksiz iş yükündeki zararı")
tablo(["Prefetcher", "Miss %", "AMAT", "Çakışma miss", "L1→L2 trafiği"], [
    ["Kapalı", "75,18%", "25,52 çv", "1.334", "24.635"],
    ["Next-line", "75,27%", "19,88 çv", "**3.065**", "**45.033**"],
    ["Stride", "75,18%", "25,52 çv", "1.334", "24.635"],
], genislikler=[3.4, 2.8, 2.8, 3.4, 3.6])
zengin([("Bulgu: ", "b"),
        ("Prefetching bedava değildir. Yerelliğin olmadığı iş yükünde next-line miss "
         "oranını iyileştirmediği gibi çakışma miss'ini 1.334'ten 3.065'e çıkarıyor "
         "(cache kirlenmesi) ve trafiği neredeyse ikiye katlıyor. Her tasarım kararı her "
         "programa yaramaz.", "")])

p("5.7. Replacement Politikalarının Karşılaştırması", stil="Heading 2")
p("İkili arama ve matris çarpımı iş yüklerinde beş politika ayrı ayrı ölçüldü:")
tablo_basligi("Tablo 5.7 — Replacement politikalarının iş yüküne göre sıralaması (miss %)")
tablo(["Politika", "İkili arama", "Matris (naive)"], [
    ["LRU", "78,54%", "25,22%"],
    ["FIFO", "78,50%", "25,70%"],
    ["Random", "75,90%", "**21,50%**"],
    ["LFU", "**70,50%**", "30,90%"],
    ["PLRU", "78,55%", "25,04%"],
], genislikler=[4.5, 5.5, 5.5])
zengin([("Bulgu: ", "b"),
        ("Her iş yükünde kazanan tek bir politika yoktur. İkili aramada LFU öndedir, "
         "çünkü orada en son kullanılan bloklar bir daha görülmeyecek yapraklardır ve "
         "LRU tam da onları taze sanıp tutar. Matris çarpımında ise sıralama tersine "
         "döner ve LFU sonuncu olur. Her koşulda sabit kalan tek sonuç ", ""),
        ("PLRU ≈ LRU", "b"),
        (" eşitliğidir (%78,55'e karşı %78,54); gerçek Intel ve ARM işlemcilerinin "
         "donanımda pahalı olan LRU yerine N−1 bitlik ağaç tabanlı PLRU'yu tercih "
         "etmesinin ölçülmüş gerekçesi budur.", "")])

# ------------------------------------------------------------------ 6. DOĞRULAMA
p("6. DOĞRULAMA", stil="Heading 1")
p("6.1. Birim Testleri", stil="Heading 2")
zengin([("mvn test ile ", ""), ("34 test", "b"), (" çalışır ve tamamı geçer:", "")])
tablo(["Test sınıfı", "Test sayısı"], [
    ["AddressDecoderTest", "7"],
    ["CacheTest", "9"],
    ["MemoryHierarchyTest", "8"],
    ["ReplacementPolicyTest", "6"],
    ["ThreeCClassifierTest", "4"],
    ["**Toplam**", "**34**"],
], genislikler=[8.0, 4.0])
zengin([("Testler yalnızca «çalışıyor mu» diye bakmaz; ders bilgisinden türeyen ", ""),
        ("çelişki testleri", "b"), (" içerir:", "")])
for m in [
    "**Elle hesaplanmış bit genişlikleri**: 32 KB / 64 B / 4-way için offset = 6, index = 7, tag = 19",
    "**Fully-associative cache'te çakışma miss'i = 0** — tanım gereği sıfır olmalı; değilse sınıflandırıcı hatalıdır",
    "**LRU ile FIFO farklı sonuç vermeli** — aynı çıkıyorsa biri yanlış uygulanmıştır",
    "**PLRU az önce kullanılan satırı kurban seçmemeli**",
    "**Direct-mapped ≡ 1-way set-associative** — iki yol aynı sonucu vermeli",
    "**Write-through, write-back'ten 10 kattan fazla trafik üretmeli**",
    "**Tiled matmul, naive'den en az 10 kat az miss üretmeli** (erişim sayıları eşitken)",
    "**Formülle hesaplanan AMAT ≈ ölçülen AMAT** — iki bağımsız yol",
    "**Kapasite sınırlı iş yükünde associativity artışı kazandırmamalı** — 3C modelinin öngörüsü",
]:
    madde(m)

p("6.2. Uçtan Uca Doğrulama", stil="Heading 2")
p("java -jar CacheSimulator.jar --cli komutu yedi senaryoyu koşturur ve her birinin "
  "başında beklenen davranışı yazar, ardından ölçülen sonucu basar. Böylece sonucun "
  "doğru olup olmadığı okuyucu tarafından denetlenebilir. Raporun 5. bölümündeki tüm "
  "tablolar bu çıktıdan alınmıştır.")

# --------------------------------------------------------------- 7. TEKNOLOJİLER
p("7. KULLANILAN TEKNOLOJİLER", stil="Heading 1")
tablo(["Bileşen", "Sürüm", "Gerekçe"], [
    ["Java", "21 (17+ ile çalışır)", "Ders dili; record ve sealed sınıflar kullanıldı"],
    ["Swing", "JDK'nın parçası", "Ek kurulum gerektirmez, tek jar ile dağıtılır"],
    ["FlatLaf", "3.5.4", "Modern arayüz görünümü. Yüklenemezse program sistem "
                        "görünümüne düşer, çalışmaya devam eder"],
    ["JFreeChart", "1.5.4", "Grafikler ve PNG dışa aktarım"],
    ["JUnit 5", "—", "Birim testleri"],
    ["Maven", "3.9.16", "Derleme; maven-shade-plugin ile tek çalıştırılabilir jar"],
], genislikler=[3.0, 3.6, 9.4])

# ----------------------------------------------------------------- 8. İŞ BÖLÜMÜ
p("8. İŞ BÖLÜMÜ", stil="Heading 1")
p("Proje altı kişilik bir grup tarafından geliştirilmiştir. İş bölümü, projenin "
  "katmanlı mimarisiyle örtüşecek biçimde yapılmış; her üye bağımsız derlenip test "
  "edilebilen bir paketten sorumlu olmuştur. Böylece üyeler birbirini beklemeden "
  "ilerleyebilmiş, birleştirme sırasında çakışma yaşanmamıştır.")
tablo(["Öğrenci", "Sorumluluk alanı", "Yaptığı işler"], [
    ["«AD SOYAD 1»", "**Çekirdek motor**\n(core)",
     "Adres ayrıştırma (AddressDecoder), cache satırı ve set yapıları, Cache sınıfının "
     "hit/miss ve yerleştirme mantığı, çok seviyeli hiyerarşi (MemoryHierarchy), "
     "simülasyon döngüsü (Simulator)"],
    ["«AD SOYAD 2»", "**Politikalar**\n(policy, prefetch)",
     "Beş replacement politikasının (LRU, FIFO, Random, LFU, PLRU) Strategy deseniyle "
     "gerçeklenmesi, write-back / write-through ve allocate politikaları, next-line ve "
     "stride prefetcher'ları"],
    ["«AD SOYAD 3»", "**İş yükleri**\n(trace)",
     "Trace dosya biçimi, okuyucu ve yazıcı sınıflar, 11 hazır benchmark üreteci "
     "(sıralı tarama, adımlı erişim, ikili arama, naive ve tiled matris çarpımı, yazma "
     "yoğun, çakışma gösterimi), benchmark kataloğu"],
    ["«AD SOYAD 4»", "**Analiz ve deney**\n(stats, experiment)",
     "3C miss sınıflandırıcısının gölge cache tekniğiyle gerçeklenmesi, AMAT hesabı ve "
     "formül–ölçüm karşılaştırması, parametre süpürme motoru, CSV dışa aktarım"],
    ["«AD SOYAD 5»", "**Arayüz — giriş katmanı**\n(gui)",
     "Ana pencere ve sekme düzeni, yapılandırma paneli ve canlı türetilmiş değerler, "
     "adres ayrıştırma çubuğu, cache ızgarası görselleştirmesi, adım adım simülasyon "
     "paneli"],
    ["«AD SOYAD 6»", "**Arayüz — analiz katmanı**\n(gui)",
     "İstatistik paneli ve 3C pasta grafiği, karşılaştırma paneli, deney paneli ve "
     "grafik altyapısı, hazır senaryo şeridi, PNG/CSV dışa aktarım arayüzü"],
], genislikler=[3.2, 3.8, 9.0], boyut=8.5)
p("Ortak yürütülen işler: birim testlerinin yazımı, konsol doğrulama raporunun "
  "senaryolarının belirlenmesi, deney sonuçlarının yorumlanması ve bu raporun "
  "hazırlanması tüm grup üyelerinin katkısıyla yapılmıştır.")

# -------------------------------------------------------------------- 9. SONUÇ
p("9. SONUÇ", stil="Heading 1")
p("Simülatör, cache tasarımının merkezî derslerini ölçülebilir biçimde "
  "göstermektedir:")
for i, m in enumerate([
    "**Associativity, çakışma miss'lerini yok eder** — ama kapasite miss'ine çare "
    "değildir (5.1 ve 5.4 birlikte).",
    "**Cache'e uygun kod, donanımdan bağımsız olarak kat kat hızlıdır** — aynı işlem, "
    "aynı erişim sayısı, 180 kat daha az miss (5.2).",
    "**Blok boyutunun optimumu iş yüküne bağlıdır** — U eğrisinin iki kolu da deneysel "
    "olarak üretildi (5.3).",
    "**Hit oranı tek başına yetersiz bir ölçüttür** — dört yazma yapılandırması aynı hit "
    "oranını verirken trafikleri 1600 kat farklıdır (5.5).",
    "**Her optimizasyon her iş yükünde kazandırmaz** — prefetching yerelliksiz erişimde "
    "zarar verir (5.6).",
    "**Ders kitabındaki «LRU en iyidir» ifadesi bir basitleştirmedir** — kazanan politika "
    "iş yüküne göre değişir, değişmeyen tek sonuç PLRU ≈ LRU eşitliğidir (5.7).",
], 1):
    par = doc.add_paragraph(style="List Number")
    for j, parca in enumerate(m.split("**")):
        r = par.add_run(parca)
        r.bold = j % 2 == 1
p("Bu sonuçların tamamı simülatör üzerinden yeniden üretilebilir ve 34 birim testiyle "
  "desteklenmektedir. Projenin ulaştığı temel çıkarım şudur: cache başarımı yalnızca "
  "donanım parametrelerinin değil, yazılımın bellek erişim deseninin de bir "
  "fonksiyonudur; ikisi birlikte değerlendirilmeden yapılan iyileştirme çabaları "
  "yanıltıcı olabilir.")

# ---------------------------------------------------------------- 10. KAYNAKÇA
p("10. KAYNAKÇA", stil="Heading 1")
for k in [
    "Hennessy, J. L., & Patterson, D. A. (2017). Computer Architecture: A Quantitative "
    "Approach (6th ed.). Morgan Kaufmann.",
    "Patterson, D. A., & Hennessy, J. L. (2020). Computer Organization and Design: The "
    "Hardware/Software Interface (6th ed.). Morgan Kaufmann.",
    "Hill, M. D., & Smith, A. J. (1989). Evaluating Associativity in CPU Caches. IEEE "
    "Transactions on Computers, 38(12), 1612–1630.",
    "Smith, A. J. (1982). Cache Memories. ACM Computing Surveys, 14(3), 473–530.",
    "Lam, M. S., Rothberg, E. E., & Wolf, M. E. (1991). The Cache Performance and "
    "Optimization of Blocked Algorithms. ASPLOS IV, 63–74.",
    "Drepper, U. (2007). What Every Programmer Should Know About Memory. Red Hat, Inc.",
]:
    par = doc.add_paragraph(k)
    par.paragraph_format.left_indent = Cm(0.8)
    par.paragraph_format.first_line_indent = Cm(-0.8)
    par.paragraph_format.space_after = Pt(6)

# ------------------------------------------------------- EK A: ÇALIŞTIRMA
p("EK A. KURULUM VE ÇALIŞTIRMA", stil="Heading 1")
p("Projenin çalışması için yalnızca Java 17 veya üzeri gerekir; tüm bağımlılıklar jar "
  "dosyasının içindedir, ayrıca hiçbir kurulum yapılmaz.")
p("A.1. Arayüzü başlatma", stil="Heading 2")
kod_blok("java -jar CacheSimulator.jar")
p("Windows'ta CALISTIR.bat dosyasına çift tıklamak da yeterlidir; betik sistemdeki "
  "Java sürümlerini tarayıp 17 ve üzeri olanların en yenisini kendisi seçer.")
p("A.2. Konsol doğrulama raporu", stil="Heading 2")
kod_blok("java -jar CacheSimulator.jar --cli")
p("Bu komut, raporun 5. bölümündeki tüm tabloları arayüz olmadan yeniden üretir "
  "(DOGRULAMA_RAPORU.bat ile de çalıştırılabilir).")
p("A.3. Kaynak koddan derleme ve test", stil="Heading 2")
kod_blok("mvn clean package     # derler, 34 testi koşar, jar üretir\n"
         "mvn test              # yalnızca testleri koşar")
p("A.4. Teslim edilen dosyalar", stil="Heading 2")
tablo(["Dosya / klasör", "Açıklama"], [
    ["target/CacheSimulator.jar", "Çalıştırılabilir program (tek dosya)"],
    ["src/", "Java kaynak kodu ve birim testleri"],
    ["docs/", "Proje raporu ve sunum belgeleri"],
    ["traces/", "Örnek erişim listesi dosyaları"],
    ["CALISTIR.bat / DERLE.bat / DOGRULAMA_RAPORU.bat", "Windows kısayolları"],
    ["README.md", "Kısa tanıtım ve kullanım özeti"],
], genislikler=[6.5, 9.5])

# ------------------------------------------------------------------- alt bilgi
for s in doc.sections:
    s.different_first_page_header_footer = True
    ust = s.first_page_footer.paragraphs[0]
    ust.text = ""
    alt = s.footer.paragraphs[0]
    alt.alignment = WD_ALIGN_PARAGRAPH.CENTER
    alt.text = ""
    r = alt.add_run("Gelişmiş Cache Simülatörü — Bilgisayar Organizasyonu Dönem Projesi   ·   ")
    r.font.size, r.font.color.rgb, r.font.name = Pt(8), GRI, GOVDE
    alan(alt, "PAGE")
    for run in alt.runs:
        run.font.size, run.font.color.rgb = Pt(8), GRI

doc.save(CIKTI)
print("DOCX uretildi:", CIKTI)
