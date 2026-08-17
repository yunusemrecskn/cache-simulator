package com.duzce.cachesim.gui;

import com.duzce.cachesim.experiment.ExperimentRunner;
import com.duzce.cachesim.experiment.SimulationSummary;
import com.duzce.cachesim.experiment.SweepType;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.List;
import java.util.Locale;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.renderer.category.LineAndShapeRenderer;
import org.jfree.data.category.DefaultCategoryDataset;

/**
 * Deney sekmesi — tek bir parametreyi süpürüp etkisini grafikle gösterir.
 *
 * <p>Bilimsel yöntemin arayüzdeki karşılığıdır: bir değişkeni değiştir, diğer her
 * şeyi sabit tut, sonucu ölç. Rapordaki grafikler buradan üretilir.
 *
 * <p>Süpürmeler binlerce simülasyon koşturabildiği için iş <b>arka planda</b>
 * ({@link SwingWorker}) yapılır ve ilerleme çubuğu güncellenir. Aksi hâlde arayüz
 * donar ve program kilitlenmiş gibi görünürdü — sunumda en kötü senaryo budur.
 */
public class ExperimentPanel extends JPanel {

    private final SimulationModel model;

    private final JComboBox<SweepType> sweepSelect = new JComboBox<>(SweepType.values());
    private final JComboBox<Metric> metricSelect = new JComboBox<>(Metric.values());
    private final JButton runButton = new JButton("► DENEYİ ÇALIŞTIR");
    private final JProgressBar progressBar = new JProgressBar();
    private final JLabel baseConfigLabel = new JLabel(" ");
    private final JLabel conclusionLabel = new JLabel(" ");

    private final DefaultCategoryDataset dataset = new DefaultCategoryDataset();
    private final JFreeChart chart;

    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"Yapılandırma", "Hit %", "Miss %", "AMAT", "Hızlanma",
                    "Zorunlu", "Kapasite", "Çakışma", "L1→L2", "RAM"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable resultTable = new JTable(tableModel);

    private List<SimulationSummary> lastResults = List.of();

    /** Grafikte gösterilebilecek ölçüler. */
    private enum Metric {
        MISS_RATE("Miss oranı (%)", SimulationSummary::l1MissPercent),
        HIT_RATE("Hit oranı (%)", SimulationSummary::l1HitPercent),
        AMAT("AMAT (çevrim)", SimulationSummary::amat),
        SPEEDUP("Hızlanma (kat)", SimulationSummary::speedup),
        CONFLICT("Çakışma miss sayısı", r -> (double) r.conflictMisses()),
        L1_TRAFFIC("L1→L2 trafiği", r -> (double) r.l1TrafficDown()),
        RAM_TRAFFIC("RAM trafiği", r -> (double) r.totalMemoryTraffic());

        private final String turkishName;
        private final java.util.function.ToDoubleFunction<SimulationSummary> extractor;

        Metric(String turkishName, java.util.function.ToDoubleFunction<SimulationSummary> extractor) {
            this.turkishName = turkishName;
            this.extractor = extractor;
        }

        double valueOf(SimulationSummary summary) {
            return extractor.applyAsDouble(summary);
        }

        @Override
        public String toString() {
            return turkishName;
        }
    }

    public ExperimentPanel(SimulationModel model) {
        this.model = model;

        setLayout(new BorderLayout(8, 8));
        setBorder(UiTheme.padding(8, 8, 8, 8));
        setBackground(UiTheme.PANEL_BG);

        chart = createChart();

        add(buildControls(), BorderLayout.NORTH);
        add(buildCenter(), BorderLayout.CENTER);
        add(buildBottom(), BorderLayout.SOUTH);

        model.onConfigChanged(this::refreshBaseLabel);
        refreshBaseLabel();
    }

    // --- Arayüz kurulumu ----------------------------------------------------

    private JPanel buildControls() {
        JPanel panel = new JPanel(new BorderLayout(6, 4));
        panel.setOpaque(false);
        panel.setBorder(UiTheme.titledBorder("Süpürme Ayarı"));

        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        row.setOpaque(false);
        row.add(new JLabel("Değiştirilecek değişken:"));
        row.add(sweepSelect);
        row.add(new JLabel("   Grafikte gösterilecek:"));
        row.add(metricSelect);
        row.add(runButton);

        metricSelect.addActionListener(e -> redrawChart());
        runButton.addActionListener(e -> runExperiment());

        progressBar.setStringPainted(true);
        progressBar.setString("Hazır");
        progressBar.setPreferredSize(new Dimension(200, 20));
        row.add(progressBar);

        baseConfigLabel.setFont(UiTheme.SMALL);
        baseConfigLabel.setForeground(UiTheme.TEXT_MUTED);
        baseConfigLabel.setBorder(UiTheme.padding(2, 6, 2, 6));

        panel.add(row, BorderLayout.CENTER);
        panel.add(baseConfigLabel, BorderLayout.SOUTH);
        return panel;
    }

    private JSplitPane buildCenter() {
        ChartPanel chartPanel = new ChartPanel(chart);
        chartPanel.setPreferredSize(new Dimension(760, 340));

        resultTable.setFont(UiTheme.MONO_SMALL);
        resultTable.setRowHeight(21);
        resultTable.getTableHeader().setFont(UiTheme.SMALL);
        resultTable.setEnabled(false);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                chartPanel, new JScrollPane(resultTable));
        split.setResizeWeight(0.62);
        split.setBorder(null);
        return split;
    }

    private JPanel buildBottom() {
        JPanel panel = new JPanel(new BorderLayout(8, 0));
        panel.setOpaque(false);

        // Kalın değil: etiket HTML ve içinde <b> vurguları var. Kalın bir taban
        // yazı tipiyle Swing'in HTML çizicisi vurgulu parçaları üst üste
        // bindiriyor. Bkz. ComparisonPanel'deki aynı not.
        conclusionLabel.setFont(UiTheme.BODY);
        conclusionLabel.setBorder(UiTheme.padding(6, 6, 6, 6));
        panel.add(conclusionLabel, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 4));
        buttons.setOpaque(false);

        JButton savePng = new JButton("PNG Kaydet");
        savePng.addActionListener(e -> ChartExporter.savePng(this, chart, suggestedFileName()));

        JButton saveCsv = new JButton("CSV Kaydet");
        saveCsv.addActionListener(e -> ChartExporter.saveCsv(this, lastResults, suggestedFileName()));

        buttons.add(savePng);
        buttons.add(saveCsv);
        panel.add(buttons, BorderLayout.EAST);

        return panel;
    }

    private JFreeChart createChart() {
        JFreeChart created = ChartFactory.createLineChart(
                null, "Yapılandırma", "Değer", dataset);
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
        plot.setNoDataMessage("Deneyi çalıştırın.");

        plot.getDomainAxis().setLabelFont(UiTheme.SMALL_BOLD);
        plot.getDomainAxis().setTickLabelFont(UiTheme.SMALL);
        plot.getDomainAxis().setLabelPaint(UiTheme.TEXT_MUTED);
        plot.getDomainAxis().setTickLabelPaint(UiTheme.TEXT);
        plot.getRangeAxis().setLabelFont(UiTheme.SMALL_BOLD);
        plot.getRangeAxis().setTickLabelFont(UiTheme.SMALL);
        plot.getRangeAxis().setLabelPaint(UiTheme.TEXT_MUTED);
        plot.getRangeAxis().setTickLabelPaint(UiTheme.TEXT);

        LineAndShapeRenderer renderer = new LineAndShapeRenderer(true, true);
        renderer.setSeriesPaint(0, UiTheme.PRIMARY);
        renderer.setSeriesStroke(0, new java.awt.BasicStroke(2.8f,
                java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
        plot.setRenderer(renderer);

        NumberAxis axis = (NumberAxis) plot.getRangeAxis();
        axis.setAutoRangeIncludesZero(true);

        return created;
    }

    // --- Deneyin çalıştırılması ---------------------------------------------

    private void runExperiment() {
        SweepType sweepType = (SweepType) sweepSelect.getSelectedItem();
        if (sweepType == null) {
            return;
        }

        runButton.setEnabled(false);
        progressBar.setValue(0);
        progressBar.setString("Çalışıyor…");
        conclusionLabel.setText("Deney sürüyor…");

        ExperimentRunner runner = new ExperimentRunner();

        // Süpürme binlerce simülasyon koşturabilir; arayüz donmasın diye
        // iş arka plan iş parçacığında yapılır.
        SwingWorker<List<SimulationSummary>, Integer> worker =
                new SwingWorker<>() {
                    @Override
                    protected List<SimulationSummary> doInBackground() {
                        runner.setProgressListener((done, total) -> {
                            int percent = total == 0 ? 100 : done * 100 / total;
                            SwingUtilities.invokeLater(() -> {
                                progressBar.setValue(percent);
                                progressBar.setString(done + " / " + total);
                            });
                        });
                        return runner.sweep(model.config(), model.trace(), sweepType);
                    }

                    @Override
                    protected void done() {
                        runButton.setEnabled(true);
                        try {
                            lastResults = get();
                            redrawChart();
                            fillTable();
                            updateConclusion(sweepType);
                            progressBar.setString("Tamamlandı");
                        } catch (Exception e) {
                            progressBar.setString("Hata");
                            JOptionPane.showMessageDialog(ExperimentPanel.this,
                                    "Deney çalıştırılamadı:\n" + e.getMessage(),
                                    "Hata", JOptionPane.ERROR_MESSAGE);
                        }
                    }
                };
        worker.execute();
    }

    private void redrawChart() {
        Metric metric = (Metric) metricSelect.getSelectedItem();
        if (metric == null) {
            return;
        }

        dataset.clear();
        for (SimulationSummary result : lastResults) {
            dataset.addValue(metric.valueOf(result), metric.toString(), result.label());
        }

        SweepType sweepType = (SweepType) sweepSelect.getSelectedItem();
        chart.getCategoryPlot().getDomainAxis().setLabel(
                sweepType == null ? "Yapılandırma" : sweepType.axisLabel());
        chart.getCategoryPlot().getRangeAxis().setLabel(metric.toString());
    }

    private void fillTable() {
        tableModel.setRowCount(0);
        for (SimulationSummary r : lastResults) {
            tableModel.addRow(new Object[]{
                    r.label(),
                    String.format("%.2f", r.l1HitPercent()),
                    String.format("%.2f", r.l1MissPercent()),
                    String.format("%.2f", r.amat()),
                    String.format("%.1f×", r.speedup()),
                    String.format("%,d", r.compulsoryMisses()),
                    String.format("%,d", r.capacityMisses()),
                    String.format("%,d", r.conflictMisses()),
                    String.format("%,d", r.l1TrafficDown()),
                    String.format("%,d", r.totalMemoryTraffic())});
        }
    }

    /** Deneyin sonucunu bir cümlede özetler — sunumda okunacak satır budur. */
    private void updateConclusion(SweepType sweepType) {
        if (lastResults.isEmpty()) {
            conclusionLabel.setText("Sonuç yok.");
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

        if (sweepType.measuresTraffic()) {
            SimulationSummary lightest = lastResults.get(0);
            SimulationSummary heaviest = lastResults.get(0);
            for (SimulationSummary r : lastResults) {
                if (r.l1TrafficDown() < lightest.l1TrafficDown()) {
                    lightest = r;
                }
                if (r.l1TrafficDown() > heaviest.l1TrafficDown()) {
                    heaviest = r;
                }
            }
            double ratio = lightest.l1TrafficDown() == 0 ? 0
                    : (double) heaviest.l1TrafficDown() / lightest.l1TrafficDown();
            // Düz metin — aşağıdaki dala düşülen tuzağın aynısı: HTML kullanılınca
            // <b> etiketinden önceki boşluk sıfır genişlikte çizilip kelimeler
            // birbirine giriyordu ("asıl farktrafikte").
            conclusionLabel.setText(String.format(
                    "Hit oranları birbirine yakın; asıl fark TRAFİKTE:   "
                            + "en az trafik %s (%,d istek)   ·   en çok %s (%,d istek)"
                            + "   ·   %.0f kat fark",
                    lightest.label(), lightest.l1TrafficDown(),
                    heaviest.label(), heaviest.l1TrafficDown(), ratio));
            return;
        }

        double improvement = best.l1MissPercent() == 0
                ? Double.POSITIVE_INFINITY
                : worst.l1MissPercent() / best.l1MissPercent();

        // Düz metin: HTML kullanıldığında kalın parçadan önceki boşluk sıfır
        // genişlikte çiziliyor ve harfler üst üste biniyor. Bkz. ComparisonPanel.
        conclusionLabel.setText(String.format(
                "En iyi: %s (%%%.2f miss)   ·   En kötü: %s (%%%.2f miss)%s",
                best.label(), best.l1MissPercent(),
                worst.label(), worst.l1MissPercent(),
                Double.isFinite(improvement)
                        ? String.format("   ·   %.1f kat fark", improvement)
                        : ""));
    }

    private void refreshBaseLabel() {
        baseConfigLabel.setText("Sabit tutulanlar → " + model.config().shortDescription()
                + "   |   Trace: " + model.trace().turkishName());
    }

    /**
     * Kaydetme penceresinde önerilen dosya adı.
     *
     * <p><b>{@code Locale.ROOT} şart:</b> bu makine Türkçe locale'de çalışıyor ve
     * locale'siz {@code toLowerCase()} büyük {@code I} harfini noktasız {@code ı}'ya
     * çeviriyor — {@code ASSOCIATIVITY} adı {@code assocıatıvıty} olup dosya adı
     * bozuk görünüyordu. Burada amaç Türkçe metin üretmek değil, İngilizce enum adını
     * sabit biçimde küçültmek; o yüzden locale'den bağımsız {@code ROOT} kullanılır.
     */
    private String suggestedFileName() {
        SweepType sweepType = (SweepType) sweepSelect.getSelectedItem();
        String name = sweepType == null
                ? "deney"
                : sweepType.name().toLowerCase(Locale.ROOT);
        return "deney-" + name;
    }
}
