package com.duzce.cachesim.gui;

import com.duzce.cachesim.core.HierarchyConfig;
import com.duzce.cachesim.experiment.ExperimentRunner;
import com.duzce.cachesim.experiment.SimulationSummary;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.SwingWorker;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.renderer.category.BarRenderer;
import org.jfree.chart.renderer.category.StandardBarPainter;
import org.jfree.data.category.DefaultCategoryDataset;

/**
 * Karşılaştırma sekmesi — elle seçilmiş birkaç yapılandırmayı yan yana koyar.
 *
 * <p>Deney sekmesi tek bir parametreyi otomatik süpürür; bu sekme ise
 * <b>istediğiniz</b> yapılandırmaları karşılaştırmanızı sağlar. Kullanım akışı:
 *
 * <ol>
 *   <li>Yapılandırma sekmesinde bir ayar kur</li>
 *   <li>Buraya gelip "Şu Anki Yapılandırmayı Ekle"ye bas</li>
 *   <li>Ayarı değiştirip tekrar ekle (istediğin kadar)</li>
 *   <li>"Hepsini Koştur" → aynı trace üzerinde hepsi çalışır, çubuk grafikte kıyaslanır</li>
 * </ol>
 *
 * <p>Ayrıca hazır karşılaştırma setleri vardır — sunumda tek tıkla klasik
 * kıyaslamalar kurulur.
 */
public class ComparisonPanel extends JPanel {

    private final SimulationModel model;

    /** Karşılaştırılacak yapılandırmalar — sıra korunur. */
    private final Map<String, HierarchyConfig> configs = new LinkedHashMap<>();
    private final DefaultListModel<String> listModel = new DefaultListModel<>();
    private final JList<String> configList = new JList<>(listModel);

    private final DefaultCategoryDataset missDataset = new DefaultCategoryDataset();
    private final JFreeChart chart;

    private final JLabel statusLabel = new JLabel(" ");
    private List<SimulationSummary> lastResults = List.of();

    public ComparisonPanel(SimulationModel model) {
        this.model = model;

        setLayout(new BorderLayout(8, 8));
        setBorder(UiTheme.padding(8, 8, 8, 8));
        setBackground(UiTheme.PANEL_BG);

        chart = createChart();

        add(buildToolbar(), BorderLayout.NORTH);
        add(buildCenter(), BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);
    }

    // --- Arayüz kurulumu ----------------------------------------------------

    private JPanel buildToolbar() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));
        panel.setOpaque(false);
        panel.setBorder(UiTheme.titledBorder("Karşılaştırma Listesi"));

        JButton addCurrent = new JButton("+ Şu Anki Yapılandırmayı Ekle");
        addCurrent.addActionListener(e -> addCurrentConfig());

        JButton removeSelected = new JButton("- Seçileni Çıkar");
        removeSelected.addActionListener(e -> removeSelected());

        JButton clear = new JButton("Temizle");
        clear.addActionListener(e -> clearAll());

        JButton runAll = new JButton("► HEPSİNİ KOŞTUR");
        runAll.addActionListener(e -> runComparison());

        panel.add(addCurrent);
        panel.add(removeSelected);
        panel.add(clear);
        panel.add(new JLabel("   Hazır setler:"));
        panel.add(presetButton("Associativity", this::presetAssociativity));
        panel.add(presetButton("Politikalar", this::presetPolicies));
        panel.add(presetButton("Blok boyutu", this::presetBlockSizes));
        panel.add(runAll);

        return panel;
    }

    private JButton presetButton(String text, Runnable action) {
        JButton button = new JButton(text);
        button.setFont(UiTheme.SMALL);
        button.addActionListener(e -> {
            action.run();
            runComparison();
        });
        return button;
    }

    private JSplitPane buildCenter() {
        configList.setFont(UiTheme.MONO_SMALL);
        JScrollPane listScroll = new JScrollPane(configList);
        listScroll.setPreferredSize(new Dimension(300, 100));
        listScroll.setBorder(UiTheme.titledBorder("Eklenen Yapılandırmalar"));

        ChartPanel chartPanel = new ChartPanel(chart);
        chartPanel.setPreferredSize(new Dimension(700, 360));

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, listScroll, chartPanel);
        split.setResizeWeight(0.28);
        split.setBorder(null);
        return split;
    }

    private JPanel buildStatusBar() {
        JPanel panel = new JPanel(new BorderLayout(8, 0));
        panel.setOpaque(false);

        // Gövde yazı tipi (kalın değil) bilinçli: etiketin metni HTML ve içinde
        // <b> ile vurgulanan parçalar var. Etiketin kendi yazı tipi de kalın
        // olduğunda Swing'in HTML çizicisi kalın parçaların genişliğini yanlış
        // hesaplıyor ve harfler üst üste biniyordu ("En iyi:direct-mapped").
        // Ayrıca vurgu ancak çevresi normalken vurgu sayılır.
        statusLabel.setFont(UiTheme.BODY);
        statusLabel.setBorder(UiTheme.padding(6, 6, 6, 6));
        panel.add(statusLabel, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 4));
        buttons.setOpaque(false);

        JButton savePng = new JButton("PNG Kaydet");
        savePng.addActionListener(e -> ChartExporter.savePng(this, chart, "karsilastirma"));

        JButton saveCsv = new JButton("CSV Kaydet");
        saveCsv.addActionListener(e -> ChartExporter.saveCsv(this, lastResults, "karsilastirma"));

        buttons.add(savePng);
        buttons.add(saveCsv);
        panel.add(buttons, BorderLayout.EAST);

        return panel;
    }

    private JFreeChart createChart() {
        JFreeChart created = ChartFactory.createBarChart(
                null, "Yapılandırma", "Miss oranı (%)", missDataset,
                PlotOrientation.VERTICAL, true, true, false);
        // Grafik kartın içinde durduğu için zemini de kartla aynı olmalı;
        // gri bir dikdörtgen kartın ortasında yama gibi görünüyordu.
        created.setBackgroundPaint(Color.WHITE);
        created.setBorderVisible(false);
        if (created.getLegend() != null) {
            created.getLegend().setItemFont(UiTheme.SMALL);
            created.getLegend().setBackgroundPaint(Color.WHITE);
            created.getLegend().setBorder(0, 0, 0, 0);
        }

        CategoryPlot plot = created.getCategoryPlot();
        plot.setBackgroundPaint(Color.WHITE);
        plot.setOutlineVisible(false);
        plot.setRangeGridlinePaint(UiTheme.BORDER);
        plot.setDomainGridlinesVisible(false);
        plot.setNoDataMessage("Yapılandırma ekleyip \"Hepsini Koştur\"a basın.");
        styleAxes(plot);

        BarRenderer renderer = (BarRenderer) plot.getRenderer();
        renderer.setBarPainter(new StandardBarPainter());
        renderer.setDrawBarOutline(false);
        renderer.setShadowVisible(false);
        // Çubuklar arası boşluk: bitişik çubuklar tek bir blok gibi okunuyordu.
        renderer.setItemMargin(0.10);
        renderer.setMaximumBarWidth(0.14);
        renderer.setSeriesPaint(0, UiTheme.MISS);
        renderer.setSeriesPaint(1, UiTheme.TAG_COLOR);
        renderer.setDefaultItemLabelsVisible(true);
        renderer.setDefaultItemLabelFont(UiTheme.SMALL_BOLD);
        renderer.setDefaultItemLabelPaint(UiTheme.TEXT);

        return created;
    }

    /** Eksen yazı tiplerini ve renklerini arayüzün geri kalanıyla eşitler. */
    private static void styleAxes(CategoryPlot plot) {
        plot.getDomainAxis().setLabelFont(UiTheme.SMALL_BOLD);
        plot.getDomainAxis().setTickLabelFont(UiTheme.SMALL);
        plot.getDomainAxis().setLabelPaint(UiTheme.TEXT_MUTED);
        plot.getDomainAxis().setTickLabelPaint(UiTheme.TEXT);
        plot.getDomainAxis().setAxisLinePaint(UiTheme.GRID_LINE);

        plot.getRangeAxis().setLabelFont(UiTheme.SMALL_BOLD);
        plot.getRangeAxis().setTickLabelFont(UiTheme.SMALL);
        plot.getRangeAxis().setLabelPaint(UiTheme.TEXT_MUTED);
        plot.getRangeAxis().setTickLabelPaint(UiTheme.TEXT);
        plot.getRangeAxis().setAxisLinePaint(UiTheme.GRID_LINE);
    }

    // --- Liste yönetimi -----------------------------------------------------

    private void addCurrentConfig() {
        String label = uniqueLabel(model.config().l1Data().shortDescription());
        configs.put(label, model.config());
        listModel.addElement(label);
        statusLabel.setText(configs.size() + " yapılandırma listede.");
    }

    /** Aynı etiketten birden çok olursa sonuna numara ekler. */
    private String uniqueLabel(String base) {
        if (!configs.containsKey(base)) {
            return base;
        }
        int suffix = 2;
        while (configs.containsKey(base + " (" + suffix + ")")) {
            suffix++;
        }
        return base + " (" + suffix + ")";
    }

    private void removeSelected() {
        String selected = configList.getSelectedValue();
        if (selected == null) {
            return;
        }
        configs.remove(selected);
        listModel.removeElement(selected);
    }

    private void clearAll() {
        configs.clear();
        listModel.clear();
        missDataset.clear();
        lastResults = List.of();
        statusLabel.setText("Liste temizlendi.");
    }

    // --- Hazır setler -------------------------------------------------------

    private void presetAssociativity() {
        clearAll();
        HierarchyConfig base = model.config();
        for (int assoc : new int[]{1, 2, 4, 8}) {
            String label = assoc == 1 ? "direct-mapped" : assoc + "-way";
            try {
                configs.put(label, base.withBothL1(c -> c.withAssociativity(assoc)));
                listModel.addElement(label);
            } catch (IllegalArgumentException ignored) {
                // Bu associativity mevcut cache boyutunda geçersiz — atlanır.
            }
        }
    }

    private void presetPolicies() {
        clearAll();
        HierarchyConfig base = model.config();
        for (var policy : com.duzce.cachesim.policy.ReplacementPolicyType.values()) {
            String label = policy.name();
            configs.put(label, base.withBothL1(c -> c.withReplacementType(policy)));
            listModel.addElement(label);
        }
    }

    private void presetBlockSizes() {
        clearAll();
        HierarchyConfig base = model.config();
        for (int blockSize : new int[]{16, 32, 64, 128, 256}) {
            String label = blockSize + " B blok";
            try {
                configs.put(label, base.withBothL1(c -> c.withBlockSize(blockSize)));
                listModel.addElement(label);
            } catch (IllegalArgumentException ignored) {
                // Geçersiz kombinasyon — atlanır.
            }
        }
    }

    // --- Koşum --------------------------------------------------------------

    private void runComparison() {
        if (configs.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Önce en az bir yapılandırma ekleyin.",
                    "Liste boş", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        statusLabel.setText("Koşuluyor…");
        Map<String, HierarchyConfig> snapshot = new LinkedHashMap<>(configs);

        new SwingWorker<List<SimulationSummary>, Void>() {
            @Override
            protected List<SimulationSummary> doInBackground() {
                return new ExperimentRunner().compare(snapshot, model.trace());
            }

            @Override
            protected void done() {
                try {
                    lastResults = get();
                    redrawChart();
                    updateStatus();
                } catch (Exception e) {
                    statusLabel.setText("Hata: " + e.getMessage());
                }
            }
        }.execute();
    }

    private void redrawChart() {
        missDataset.clear();
        for (SimulationSummary result : lastResults) {
            missDataset.addValue(result.l1MissPercent(), "Miss oranı (%)", result.label());
        }
    }

    private void updateStatus() {
        if (lastResults.isEmpty()) {
            statusLabel.setText("Sonuç yok.");
            return;
        }

        SimulationSummary best = lastResults.get(0);
        SimulationSummary worst = lastResults.get(0);
        for (SimulationSummary r : lastResults) {
            if (r.l1MissPercent() < best.l1MissPercent()) {
                best = r;
            }
            if (r.l1MissPercent() > worst.l1MissPercent()) {
                worst = r;
            }
        }

        // Düz metin, HTML değil.
        //
        // Bu etiket önce "<html>… <b>%s</b> …</html>" biçimindeydi ve kalın
        // parçadan önceki boşluk (normal boşluk da, &nbsp; de) sıfır genişlikle
        // çizilip harfler üst üste biniyordu: "En iyi:direct-mapped". Sunumda
        // okunması gereken bir satırın Swing'in HTML çizicisine bağımlı olması
        // gereksiz bir risktir; vurgu kaybı bu güvenceye değer.
        statusLabel.setText(String.format(
                "Trace: %s   ·   En iyi: %s (%%%.2f miss, AMAT %.2f çv)"
                        + "   ·   En kötü: %s (%%%.2f miss, AMAT %.2f çv)",
                model.trace().turkishName(),
                best.label(), best.l1MissPercent(), best.amat(),
                worst.label(), worst.l1MissPercent(), worst.amat()));
    }
}
