package com.duzce.cachesim.gui;

import com.duzce.cachesim.core.Cache;
import com.duzce.cachesim.core.MemoryHierarchy;
import com.duzce.cachesim.core.MissType;
import com.duzce.cachesim.experiment.SimulationSummary;
import com.duzce.cachesim.stats.AmatCalculator;
import com.duzce.cachesim.stats.CacheStats;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.PiePlot;
import org.jfree.data.general.DefaultPieDataset;

/**
 * İstatistik sekmesi — simülasyonun sayısal özeti.
 *
 * <p>Üç bölümden oluşur:
 * <ol>
 *   <li><b>Seviye tablosu</b>: her cache seviyesinin erişim, hit, miss, writeback sayıları</li>
 *   <li><b>3C pasta grafiği</b>: miss'lerin neden olduğu — hangi tasarım değişikliğinin
 *       işe yarayacağını doğrudan söyler</li>
 *   <li><b>AMAT kutusu</b>: formül, sayılar yerine konmuş hâli ve hızlanma katsayısı</li>
 * </ol>
 *
 * <p>En altta simülatörün <b>kendi sonucunu yorumladığı</b> bir satır durur.
 * Sunumda hoca "bu sonuç ne anlama geliyor?" diye sorduğunda cevap ekrandadır.
 */
public class StatsPanel extends JPanel {

    private final SimulationModel model;

    private final DefaultTableModel levelTableModel = new DefaultTableModel(
            new Object[]{"Seviye", "Erişim", "Hit", "Miss", "Hit %", "Writeback", "Eviction"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable levelTable = new JTable(levelTableModel);

    private final DefaultPieDataset<String> pieDataset = new DefaultPieDataset<>();
    private final JFreeChart pieChart;

    private final JTextArea amatText = new JTextArea(8, 40);
    private final JLabel speedupLabel = new JLabel(" ", SwingConstants.CENTER);
    private final JLabel commentLabel = new JLabel(" ");
    private final JLabel workingSetLabel = new JLabel(" ");

    /**
     * Üstteki dört büyük gösterge.
     *
     * <p>Sunumda hocanın sorduğu sayılar bunlardır; tablodaki satırları
     * gözle taramak yerine doğrudan okunabilsinler diye ayrıca büyük gösterilir.
     */
    private final KpiCard amatCard = new KpiCard("AMAT (ÇEVRİM)", UiTheme.PRIMARY,
            value -> String.format("%.2f", value));
    private final KpiCard speedupCard = new KpiCard("HIZLANMA", UiTheme.HIT,
            value -> String.format("%.1f×", value));
    private final KpiCard hitRateCard = new KpiCard("L1 HIT ORANI", UiTheme.TAG_COLOR,
            value -> String.format("%%%.2f", value));
    private final KpiCard accessCard = new KpiCard("TOPLAM ERİŞİM", UiTheme.EVICTION,
            value -> String.format("%,.0f", value));

    public StatsPanel(SimulationModel model) {
        this.model = model;

        setLayout(new BorderLayout(8, 8));
        setBorder(UiTheme.padding(8, 8, 8, 8));
        setBackground(UiTheme.PANEL_BG);

        pieChart = createPieChart();

        add(buildTop(), BorderLayout.NORTH);
        add(buildCenter(), BorderLayout.CENTER);
        add(buildBottom(), BorderLayout.SOUTH);

        model.onConfigChanged(this::refresh);
        model.onReset(this::refresh);

        refresh();
    }

    // --- Arayüz kurulumu ----------------------------------------------------

    private JPanel buildTop() {
        JPanel container = new JPanel(new BorderLayout(0, 8));
        container.setOpaque(false);

        JPanel kpiRow = new JPanel(new GridLayout(1, 4, 10, 0));
        kpiRow.setOpaque(false);
        kpiRow.add(amatCard);
        kpiRow.add(speedupCard);
        kpiRow.add(hitRateCard);
        kpiRow.add(accessCard);
        container.add(kpiRow, BorderLayout.NORTH);

        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);
        panel.setBorder(UiTheme.titledBorder("Seviye Bazlı İstatistikler"));

        levelTable.setFont(UiTheme.MONO_SMALL);
        levelTable.setRowHeight(24);
        levelTable.setShowVerticalLines(false);
        levelTable.setGridColor(UiTheme.BORDER);
        levelTable.getTableHeader().setFont(UiTheme.SMALL_BOLD);
        levelTable.getTableHeader().setReorderingAllowed(false);
        levelTable.setEnabled(false);

        JScrollPane scroll = new JScrollPane(levelTable);
        scroll.setPreferredSize(new Dimension(700, 122));
        scroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        panel.add(scroll, BorderLayout.CENTER);

        container.add(panel, BorderLayout.CENTER);
        return container;
    }

    private JPanel buildCenter() {
        JPanel panel = new JPanel(new GridLayout(1, 2, 10, 0));
        panel.setOpaque(false);

        // Sol: 3C pasta grafiği
        JPanel piePanel = new JPanel(new BorderLayout());
        piePanel.setOpaque(false);
        piePanel.setBorder(UiTheme.titledBorder("3C Miss Analizi (L1)"));

        ChartPanel chartPanel = new ChartPanel(pieChart);
        chartPanel.setPreferredSize(new Dimension(380, 260));
        piePanel.add(chartPanel, BorderLayout.CENTER);

        workingSetLabel.setFont(UiTheme.SMALL);
        workingSetLabel.setForeground(UiTheme.TEXT_MUTED);
        workingSetLabel.setBorder(UiTheme.padding(2, 6, 2, 6));
        piePanel.add(workingSetLabel, BorderLayout.SOUTH);

        // Sağ: AMAT
        JPanel amatPanel = new JPanel(new BorderLayout(4, 6));
        amatPanel.setOpaque(false);
        amatPanel.setBorder(UiTheme.titledBorder("AMAT — Ortalama Bellek Erişim Süresi"));

        amatText.setEditable(false);
        amatText.setFont(UiTheme.MONO);
        amatText.setBackground(Color.WHITE);
        amatText.setForeground(UiTheme.TEXT);
        amatText.setBorder(UiTheme.padding(10, 12, 10, 12));

        JScrollPane amatScroll = new JScrollPane(amatText);
        amatScroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        amatPanel.add(amatScroll, BorderLayout.CENTER);

        // Alttaki büyük satır formülün sonucunu tekrarlar; hızlanma katsayısı
        // üstteki kartta durduğu için burada aynı sayı iki kez yazılmaz.
        speedupLabel.setFont(UiTheme.BIG_NUMBER);
        speedupLabel.setForeground(UiTheme.PRIMARY_DARK);
        speedupLabel.setBorder(UiTheme.padding(6, 4, 6, 4));
        amatPanel.add(speedupLabel, BorderLayout.SOUTH);

        panel.add(piePanel);
        panel.add(amatPanel);
        return panel;
    }

    private JPanel buildBottom() {
        JPanel panel = new JPanel(new BorderLayout(8, 0));
        panel.setOpaque(false);
        panel.setBorder(UiTheme.titledBorder("Otomatik Yorum"));

        commentLabel.setFont(UiTheme.SUBTITLE);
        panel.add(commentLabel, BorderLayout.CENTER);

        JButton refreshButton = new JButton("Tazele");
        refreshButton.addActionListener(e -> refresh());
        panel.add(refreshButton, BorderLayout.EAST);

        return panel;
    }

    private JFreeChart createPieChart() {
        JFreeChart chart = ChartFactory.createPieChart(null, pieDataset, true, true, false);
        chart.setBackgroundPaint(Color.WHITE);
        chart.setBorderVisible(false);
        if (chart.getLegend() != null) {
            chart.getLegend().setItemFont(UiTheme.SMALL);
            chart.getLegend().setBorder(0, 0, 0, 0);
            chart.getLegend().setBackgroundPaint(Color.WHITE);
        }

        @SuppressWarnings("unchecked")
        PiePlot<String> plot = (PiePlot<String>) chart.getPlot();
        plot.setBackgroundPaint(Color.WHITE);
        plot.setOutlineVisible(false);
        plot.setLabelFont(UiTheme.SMALL);
        plot.setShadowPaint(null);
        // Dilimler arasına beyaz ayraç: renkler bitişikken sınır kaybolur.
        // "default" ön ekli metotlar tüm dilimlere birden uygulanır; anahtarlı
        // olanlar tek bir dilimi hedefler.
        plot.setDefaultSectionOutlinePaint(Color.WHITE);
        plot.setDefaultSectionOutlineStroke(new java.awt.BasicStroke(2f));
        plot.setLabelBackgroundPaint(new Color(0xF8, 0xFA, 0xFC));
        plot.setLabelOutlinePaint(null);
        plot.setLabelShadowPaint(null);
        plot.setNoDataMessage("Henüz miss verisi yok — simülasyonu çalıştırın.");
        plot.setNoDataMessageFont(UiTheme.BODY);

        // Renkler MissType ile aynı olsun ki arayüz her yerde tutarlı kalsın.
        plot.setSectionPaint(MissType.COMPULSORY.turkishName(), MissType.COMPULSORY.color());
        plot.setSectionPaint(MissType.CAPACITY.turkishName(), MissType.CAPACITY.color());
        plot.setSectionPaint(MissType.CONFLICT.turkishName(), MissType.CONFLICT.color());

        return chart;
    }

    // --- Tazeleme -----------------------------------------------------------

    /** Tüm göstergeleri güncel simülasyon durumundan yeniden hesaplar. */
    public void refresh() {
        MemoryHierarchy hierarchy = model.simulator().hierarchy();

        refreshLevelTable(hierarchy);
        refreshPie(hierarchy);
        refreshAmat(hierarchy);
        refreshComment(hierarchy);

        hitRateCard.setValue(hierarchy.combinedL1HitRate() * 100);
        accessCard.setValue(hierarchy.totalAccesses());
        hitRateCard.setNote("L1-I ve L1-D birlikte");
        accessCard.setNote(model.config().shortDescription().length() > 34
                ? "işlenen bellek erişimi"
                : model.config().shortDescription());
    }

    private void refreshLevelTable(MemoryHierarchy hierarchy) {
        levelTableModel.setRowCount(0);

        for (Cache cache : hierarchy.caches()) {
            CacheStats s = cache.stats();
            levelTableModel.addRow(new Object[]{
                    s.cacheName(),
                    String.format("%,d", s.accesses()),
                    String.format("%,d", s.hits()),
                    String.format("%,d", s.misses()),
                    String.format("%%%.2f", s.hitRate() * 100),
                    String.format("%,d", s.writeBacks()),
                    String.format("%,d", s.evictions())});
        }

        levelTableModel.addRow(new Object[]{
                "RAM",
                String.format("%,d", hierarchy.mainMemory().totalAccesses()),
                "—", "—", "—",
                String.format("%,d", hierarchy.mainMemory().writes()),
                "—"});
    }

    private void refreshPie(MemoryHierarchy hierarchy) {
        long compulsory = missCount(hierarchy, MissType.COMPULSORY);
        long capacity = missCount(hierarchy, MissType.CAPACITY);
        long conflict = missCount(hierarchy, MissType.CONFLICT);

        pieDataset.clear();
        if (compulsory + capacity + conflict == 0) {
            workingSetLabel.setText(model.config().enableThreeC()
                    ? "Henüz sınıflandırılacak miss oluşmadı."
                    : "3C sınıflandırması kapalı — Yapılandırma sekmesinden açabilirsiniz.");
            return;
        }

        // Yalnızca sıfırdan büyük dilimler eklenir. Sıfır değerli bir dilim
        // pastada görünmez ama etiketi yine de çizilir; ok çizgileriyle boş
        // yere kalabalık yapar ve projeksiyonda okunurluğu düşürür.
        // Üç sayının tamamı aşağıdaki özet satırında zaten yazıyor.
        addSliceIfPositive(MissType.COMPULSORY.turkishName(), compulsory);
        addSliceIfPositive(MissType.CAPACITY.turkishName(), capacity);
        addSliceIfPositive(MissType.CONFLICT.turkishName(), conflict);

        workingSetLabel.setText(String.format(
                "Zorunlu: %,d   ·   Kapasite: %,d   ·   Çakışma: %,d",
                compulsory, capacity, conflict));
    }

    private void addSliceIfPositive(String name, long value) {
        if (value > 0) {
            pieDataset.setValue(name, value);
        }
    }

    private long missCount(MemoryHierarchy hierarchy, MissType type) {
        return hierarchy.l1Instruction().stats().missTypeCount(type)
                + hierarchy.l1Data().stats().missTypeCount(type);
    }

    private void refreshAmat(MemoryHierarchy hierarchy) {
        AmatCalculator calculator = AmatCalculator.from(hierarchy);

        StringBuilder sb = new StringBuilder();
        sb.append(calculator.formulaTemplate()).append('\n');
        sb.append(calculator.formulaWithNumbers()).append('\n');
        sb.append(calculator.formulaSimplified()).append('\n');
        sb.append(calculator.formulaResult()).append('\n');
        sb.append('\n');
        sb.append(String.format("Simülasyonda ölçülen : %.2f çevrim%n", hierarchy.measuredAmat()));
        sb.append(String.format("Cache olmasaydı      : %d çevrim%n", calculator.amatWithoutCache()));

        amatText.setText(sb.toString());
        amatText.setCaretPosition(0);

        double measured = hierarchy.measuredAmat();

        // Henüz hiç erişim işlenmediyse hızlanma da gösterilmez. Aksi hâlde
        // formülden gelen teorik değer yüzünden AMAT kartı 0,00 dururken
        // hızlanma kartı 50,0× yazıyordu; sunumda ilk açılan ekran buydu.
        double speedup = hierarchy.totalAccesses() == 0 ? 0 : calculator.speedup();

        speedupLabel.setText(measured > 0
                ? String.format("AMAT = %.2f çevrim", measured)
                : "AMAT = —");

        amatCard.setValue(measured);
        speedupCard.setValue(Math.max(0, speedup));
        amatCard.setNote(String.format("cache'siz: %d çevrim", calculator.amatWithoutCache()));
        speedupCard.setNote("cache'siz duruma göre");
    }

    private void refreshComment(MemoryHierarchy hierarchy) {
        if (hierarchy.totalAccesses() == 0) {
            commentLabel.setText("Simülasyon henüz çalıştırılmadı.");
            commentLabel.setForeground(UiTheme.TEXT_MUTED);
            return;
        }

        SimulationSummary summary = SimulationSummary.from(
                model.config().shortDescription(), hierarchy);

        commentLabel.setText("<html>" + summary.automaticComment() + "</html>");
        commentLabel.setForeground(switch (summary.dominantMissType()) {
            case CONFLICT -> UiTheme.MISS;
            case CAPACITY -> UiTheme.EVICTION;
            case COMPULSORY -> UiTheme.TAG_COLOR;
            case NONE -> UiTheme.TEXT_MUTED;
        });
    }
}
