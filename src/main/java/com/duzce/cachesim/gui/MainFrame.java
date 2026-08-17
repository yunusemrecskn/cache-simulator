package com.duzce.cachesim.gui;

import com.duzce.cachesim.core.MemoryHierarchy;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;

/**
 * Uygulamanın ana penceresi.
 *
 * <pre>
 *  ┌──────────────────────────────────────────────────────────┐
 *  │ HAZIR SENARYOLAR: [Çakışma] [Matris] [Write-Back] ...     │
 *  ├──────────────────────────────────────────────────────────┤
 *  │ ┌Yapılandırma┬Simülasyon┬İstatistik┬Karşılaştırma┬Deney┐ │
 *  │ │                                                      │ │
 *  │ │              (aktif sekmenin içeriği)                │ │
 *  │ └──────────────────────────────────────────────────────┘ │
 *  ├──────────────────────────────────────────────────────────┤
 *  │ Durum: 12.847 / 50.000  │  Hit: %94,2  │  AMAT: 7,6 çv   │
 *  └──────────────────────────────────────────────────────────┘
 * </pre>
 *
 * <p>Tüm paneller aynı {@link SimulationModel} nesnesini paylaşır; birbirlerini
 * tanımazlar. Bir sekmede ayar değişince model haber verir ve diğerleri
 * kendilerini tazeler.
 */
public class MainFrame extends JFrame {

    private final SimulationModel model = new SimulationModel();

    private final JTabbedPane tabs = new JTabbedPane();
    private final SimulationPanel simulationPanel;
    private final StatsPanel statsPanel;

    private final HeaderBar headerBar = new HeaderBar();
    private final JLabel statusLabel = new JLabel(" ");
    private final JLabel scenarioLabel = new JLabel(" ");

    public MainFrame() {
        setTitle("Gelişmiş Cache Simülatörü — Düzce Üniversitesi Bilgisayar Organizasyonu");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1100, 700));
        setSize(1440, 900);
        setLocationRelativeTo(null);
        getContentPane().setBackground(UiTheme.PANEL_BG);

        simulationPanel = new SimulationPanel(model);
        statsPanel = new StatsPanel(model);

        tabs.addTab("1 · Yapılandırma", new ConfigPanel(model));
        tabs.addTab("2 · Simülasyon", simulationPanel);
        tabs.addTab("3 · İstatistik", statsPanel);
        tabs.addTab("4 · Karşılaştırma", new ComparisonPanel(model));
        tabs.addTab("5 · Deney", new ExperimentPanel(model));
        tabs.addTab("6 · Sözlük", buildGlossaryTab());

        tabs.addChangeListener(e -> onTabChanged());
        tabs.setBorder(UiTheme.padding(6, 8, 0, 8));

        add(buildHeader(), BorderLayout.NORTH);
        add(tabs, BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);

        model.onConfigChanged(this::refreshStatus);
        model.onReset(this::refreshStatus);

        // Başlıktaki göstergeler adım başına DEĞİL, saniyede on kez tazelenir.
        //
        // Adım dinleyicisine bağlıyken "Sonuna Kadar" düğmesi 8,4 milyon erişimlik
        // matris trace'inde her adımda bir yeniden çizim isteği üretiyordu; koşum
        // 1,5 saniye yerine yarım saatten uzun sürüyor ve pencere o süre boyunca
        // donuyordu. Toplu koşum sırasında EDT zaten meşgul olduğu için bu zamanlayıcı
        // koşum boyunca hiç tetiklenmez, koşum biter bitmez bir kez çalışıp son
        // durumu gösterir. Adım adım ilerlerken ise gösterge canlı kalır.
        new javax.swing.Timer(100, e -> refreshStatus()).start();

        refreshStatus();
    }

    // --- Başlık bölgesi -----------------------------------------------------

    /** Marka şeridi ile senaryo şeridini üst üste yerleştirir. */
    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(headerBar, BorderLayout.NORTH);
        header.add(new ScenarioBar(this::applyScenario), BorderLayout.SOUTH);
        return header;
    }

    // --- Senaryolar ---------------------------------------------------------

    /** Hazır bir senaryoyu uygular: yapılandırma + trace kurulur, açıklama gösterilir. */
    private void applyScenario(Scenario scenario) {
        model.setScenario(scenario.config(), scenario.trace());

        scenarioLabel.setText("Senaryo: " + scenario.turkishName());
        headerBar.setScenarioName(scenario.turkishName());
        tabs.setSelectedIndex(1); // Simülasyon sekmesine geç

        JOptionPane.showMessageDialog(this, buildScenarioCard(scenario),
                scenario.turkishName(), JOptionPane.PLAIN_MESSAGE);
    }

    /**
     * Senaryo açıklaması için biçimlendirilmiş kart.
     *
     * <p>Sunumda bu kutu her senaryo tıklamasında ekrana yansır ve hoca sonucu
     * görmeden önce ne beklendiğini buradan okur; okunaklı olması doğrudan
     * anlatımın kalitesini etkiler.
     *
     * <p><b>Neden HTML değil?</b> Başlangıçta bu kart HTML etiketleriyle
     * biçimlendirilmişti. Swing'in HTML çizicisi metni verilen genişlikte
     * sarmadı ve satırlar kutunun dışına taştı. Başlık ayrı bir etiket,
     * gövde ise satır sarması açık bir metin alanı olunca sonuç her pencere
     * boyutunda öngörülebilir hâle gelir.
     */
    private JPanel buildScenarioCard(Scenario scenario) {
        JLabel title = new JLabel(scenario.turkishName());
        title.setFont(UiTheme.DISPLAY.deriveFont(17f));
        title.setForeground(UiTheme.PRIMARY_DARK);
        title.setBorder(UiTheme.padding(14, 18, 10, 18));

        JTextArea body = new JTextArea(scenario.explanation());
        body.setEditable(false);
        body.setLineWrap(true);
        body.setWrapStyleWord(true);
        body.setFont(UiTheme.BODY);
        body.setForeground(UiTheme.TEXT);
        body.setBackground(Color.WHITE);
        body.setBorder(UiTheme.padding(0, 18, 14, 18));
        body.setCaretPosition(0);

        JScrollPane scroll = new JScrollPane(body,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        card.setPreferredSize(new Dimension(600, 320));
        card.add(title, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    // --- Sekme değişimi -----------------------------------------------------

    private void onTabChanged() {
        // Başka sekmeye geçilince oynatma sürmesin.
        simulationPanel.onTabHidden();

        // İstatistik sekmesi açıldığında güncel sayıları göster.
        if (tabs.getSelectedComponent() == statsPanel) {
            statsPanel.refresh();
        }
        refreshStatus();
    }

    // --- Durum çubuğu -------------------------------------------------------

    private JPanel buildStatusBar() {
        JPanel panel = new JPanel(new BorderLayout(12, 0));
        panel.setBackground(UiTheme.CARD_BG);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UiTheme.BORDER),
                UiTheme.padding(6, 12, 6, 12)));

        statusLabel.setFont(UiTheme.MONO_SMALL);
        statusLabel.setForeground(UiTheme.TEXT);
        scenarioLabel.setFont(UiTheme.SMALL);
        scenarioLabel.setForeground(UiTheme.TEXT_MUTED);
        scenarioLabel.setHorizontalAlignment(SwingConstants.RIGHT);

        panel.add(statusLabel, BorderLayout.CENTER);
        panel.add(scenarioLabel, BorderLayout.EAST);
        return panel;
    }

    /**
     * Alt çubuğu ve üstteki canlı rozetleri tazeler.
     *
     * <p>Her simülasyon adımında çağrılır; bu yüzden burada ağır bir hesap
     * yapılmaz — okunan değerlerin hepsi hiyerarşinin hazır tuttuğu sayaçlardır.
     */
    private void refreshStatus() {
        MemoryHierarchy hierarchy = model.simulator().hierarchy();

        headerBar.setStats(
                hierarchy.combinedL1HitRate(),
                hierarchy.measuredAmat(),
                model.simulator().position(),
                model.simulator().totalAccesses());

        statusLabel.setText(model.config().shortDescription());
    }

    // --- Sözlük sekmesi -----------------------------------------------------

    /**
     * Kısa kavram sözlüğü.
     *
     * <p>Sunumda hafıza tazelemek ve hocanın sorduğu bir terimi anında göstermek için.
     */
    private JPanel buildGlossaryTab() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(UiTheme.padding(10, 10, 10, 10));
        panel.setBackground(UiTheme.PANEL_BG);

        JTextArea text = new JTextArea(GLOSSARY);
        text.setEditable(false);
        text.setFont(UiTheme.MONO_SMALL);
        text.setBackground(Color.WHITE);
        text.setForeground(UiTheme.TEXT);
        text.setBorder(UiTheme.padding(10, 14, 10, 14));

        JScrollPane scroll = new JScrollPane(text);
        scroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        scroll.getVerticalScrollBar().setUnitIncrement(18);

        JPanel card = new JPanel(new BorderLayout());
        card.setOpaque(false);
        card.setBorder(UiTheme.titledBorder("Kavram Sözlüğü — sunumda hızlı başvuru"));
        card.add(scroll, BorderLayout.CENTER);

        panel.add(card, BorderLayout.CENTER);

        text.setCaretPosition(0);
        return panel;
    }

    private static final String GLOSSARY = """
            TEMEL KAVRAMLAR
            ═══════════════════════════════════════════════════════════════════

            Cache          İşlemci ile RAM arasındaki küçük ve hızlı ara bellek.
                           Var olma sebebi: RAM ~200 çevrim, L1 ~4 çevrim.

            Yerellik       Cache'in çalışmasını sağlayan iki varsayım:
                           · Zamansal : az önce kullandığını yakında yine kullanırsın
                           · Uzamsal  : bir adresi kullandıysan komşusunu da kullanırsın

            Blok (line)    Cache'in tek seferde getirdiği bayt grubu (tipik 64 bayt).
                           Cache byte byte değil, blok blok çalışır.

            ADRES AYRIŞTIRMA
            ═══════════════════════════════════════════════════════════════════

            OFFSET         Blok içinde kaçıncı bayt?     log2(blok boyutu) bit
            INDEX          Hangi sete bakılacak?         log2(set sayısı)  bit
            TAG            O sette doğru blok mu?        geri kalan bitler

            Örnek: 32 KB cache, 64 B blok, 4-way
                   satır = 32768/64 = 512 ·  set = 512/4 = 128
                   offset = 6 bit · index = 7 bit · tag = 32-6-7 = 19 bit

            EŞLEME TÜRLERİ
            ═══════════════════════════════════════════════════════════════════

            Direct-mapped  Her bloğun tek bir yeri var. Basit ve hızlı,
                           ama çakışma miss'i çok.
            N-way          Blok, setin N yerinden birine girebilir. Denge noktası.
            Fully-assoc.   Blok her yere girebilir. En az miss, ama pahalı
                           (tüm etiketleri aynı anda aramak gerekir).

            3C MİSS MODELİ
            ═══════════════════════════════════════════════════════════════════

            ZORUNLU        Bu bloğa ilk kez dokunuluyor; kaçınılmazdı.
            (compulsory)   → Çözüm: büyük blok, prefetching

            KAPASİTE       Çalışma kümesi cache'e sığmıyor.
            (capacity)     → Çözüm: daha büyük cache

            ÇAKIŞMA        Yer vardı ama bloklar aynı sete tıkıştı.
            (conflict)     → Çözüm: associativity artırmak, victim cache

            Nasıl ayırt ediliyor? Aynı kapasitede fully-associative bir "gölge
            cache" paralel çalıştırılır. Gölgede de miss varsa kapasite, gölgede
            hit ama asılda miss varsa çakışmadır.

            YAZMA POLİTİKALARI
            ═══════════════════════════════════════════════════════════════════

            Write-back     Sadece cache'e yaz, dirty işaretle. Satır atılırken
                           bir kez belleğe yaz. → çok az trafik (modern tercih)
            Write-through  Hem cache'e hem belleğe yaz. → basit ama çok trafik

            Write-allocate     Write miss'te bloğu önce getir, sonra yaz
            No-write-allocate  Write miss'te doğrudan alt seviyeye yaz

            REPLACEMENT POLİTİKALARI
            ═══════════════════════════════════════════════════════════════════

            LRU     En uzun süredir kullanılmayanı at. En iyi, ama donanımda pahalı.
            FIFO    İlk gireni at. Ucuz ama LRU'dan kötü.
            Random  Rastgele at. Bedava; yüksek associativity'de LRU'ya yakın.
            LFU     En az kullanılanı at. Bayat blokların takılı kalması sorunu var.
            PLRU    LRU'nun N-1 bitlik ağaç tabanlı ucuz taklidi.
                    → Gerçek Intel/ARM işlemcilerinin kullandığı politika budur.

            AMAT — ORTALAMA BELLEK ERİŞİM SÜRESİ
            ═══════════════════════════════════════════════════════════════════

            AMAT = L1 + L1_miss × ( L2 + L2_miss × RAM )

            Örnek: L1=4, L2=12, RAM=200; L1 miss %5, L2 miss %30
                   AMAT = 4 + 0,05 × (12 + 0,30 × 200) = 7,6 çevrim
                   Cache'siz 200 çevrimdi → 26 kat hızlanma

            DİKKAT: L2'nin miss oranı YEREL orandır — L2'ye gelen isteklerin
            ne kadarını kaçırdığıdır, tüm CPU erişimlerinin değil.

            PREFETCHING
            ═══════════════════════════════════════════════════════════════════

            Next-line   N. bloğa erişildiyse N+1'i de getir. Sıralı taramada çok iyi.
            Stride      Erişimler arasındaki farkı öğrenip bir sonrakini tahmin eder.
                        Sabit sıçramalı desenlerde next-line'ın yakalayamadığını yakalar.

            Bedava değildir: yanlış tahmin edilen blok cache'i kirletir ve
            gereksiz bellek trafiği üretir.
            """;
}
