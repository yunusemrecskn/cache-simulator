package com.duzce.cachesim.gui;

import com.duzce.cachesim.core.AccessResult;
import com.duzce.cachesim.core.Cache;
import com.duzce.cachesim.core.CacheAccessResult;
import com.duzce.cachesim.core.Simulator;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JTable;
import javax.swing.Timer;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/**
 * Simülasyon sekmesi — adım adım çalıştırma ve canlı görselleştirme.
 *
 * <p>Sunumun görsel omurgasıdır. Kullanıcı "Oynat"a bastığında erişimler tek tek
 * işlenir, ızgarada hücreler yanıp söner, sağdaki günlüğe satırlar düşer ve
 * sayaçlar artar.
 *
 * <p><b>"Sadece MISS'lerde dur" seçeneği</b> demoyu kurtaran ayrıntıdır:
 * bir milyon erişimin çoğu hit'tir ve tek tek izlemenin anlamı yoktur.
 * Bu kutu işaretlendiğinde simülatör doğrudan bir sonraki miss'e atlar —
 * yani doğrudan ilginç olayın üzerine gidilir.
 */
public class SimulationPanel extends JPanel {

    /** Günlükte tutulan en fazla satır sayısı — bellek şişmesin diye sınırlı. */
    private static final int MAX_LOG_ROWS = 400;

    private final SimulationModel model;

    private final CacheVisualizerPanel visualizer = new CacheVisualizerPanel();
    private final AddressBreakdownPanel addressBreakdown = new AddressBreakdownPanel();
    private final JComboBox<String> cacheSelector = new JComboBox<>();

    private final JLabel currentAccessLabel = new JLabel(" ");
    private final OutcomeBadge outcomeBadge = new OutcomeBadge();

    private final DefaultTableModel logModel = new DefaultTableModel(
            new Object[]{"#", "Adres", "Tür", "Sonuç", "Karşılayan", "Olay"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable logTable = new JTable(logModel);

    /**
     * Anlık göstergeler.
     *
     * <p>Altı ayrı metin satırı yerine dört kart kullanılıyor; kalan iki sayı
     * (geri yazma ve atılan satır) kartların alt notlarında duruyor. Sunumda
     * uzaktan okunması gereken şey sayının kendisidir, etiketi değil.
     */
    private final KpiCard hitCard = new KpiCard("HIT", UiTheme.HIT,
            value -> String.format("%,.0f", value));
    private final KpiCard missCard = new KpiCard("MISS", UiTheme.MISS,
            value -> String.format("%,.0f", value));
    private final KpiCard hitRateCard = new KpiCard("HIT ORANI", UiTheme.PRIMARY,
            value -> String.format("%%%.2f", value));
    private final KpiCard progressCard = new KpiCard("İLERLEME", UiTheme.EVICTION,
            value -> String.format("%,.0f", value));

    private final JButton playButton = new JButton("►  Oynat");
    private final JCheckBox missOnly = new JCheckBox("Sadece MISS'lerde dur", true);
    private final JSlider speedSlider = new JSlider(1, 100, 60);

    /** Oynatma zamanlayıcısı — her tetiklenmede bir veya birkaç adım atılır. */
    private final Timer playTimer;

    /** Toplu koşum sırasında arayüz güncellemelerini kapatan bayrak. */
    private boolean bulkMode;

    public SimulationPanel(SimulationModel model) {
        this.model = model;

        setLayout(new BorderLayout(8, 8));
        setBorder(UiTheme.padding(8, 8, 8, 8));
        setBackground(UiTheme.PANEL_BG);

        playTimer = new Timer(50, e -> advance());

        add(buildTopBar(), BorderLayout.NORTH);
        add(buildCenter(), BorderLayout.CENTER);
        add(buildBottom(), BorderLayout.SOUTH);

        model.onConfigChanged(this::onConfigChanged);
        model.onReset(this::onReset);
        model.onStep(this::onStep);

        onConfigChanged();
    }

    // --- Arayüz kurulumu ----------------------------------------------------

    private JPanel buildTopBar() {
        JPanel panel = new JPanel(new BorderLayout(14, 4));
        panel.setOpaque(false);
        panel.setBorder(UiTheme.titledBorder("Şu Anki Erişim"));

        currentAccessLabel.setFont(UiTheme.MONO_BOLD);
        currentAccessLabel.setForeground(UiTheme.TEXT);

        JPanel labels = new JPanel(new BorderLayout(0, 6));
        labels.setOpaque(false);
        labels.add(currentAccessLabel, BorderLayout.NORTH);
        labels.add(outcomeBadge, BorderLayout.CENTER);

        panel.add(labels, BorderLayout.CENTER);
        panel.add(buildCounters(), BorderLayout.EAST);
        return panel;
    }

    private JPanel buildCenter() {
        JPanel center = new JPanel(new BorderLayout(8, 8));
        center.setOpaque(false);

        // Sol: cache ızgarası
        JPanel gridPanel = new JPanel(new BorderLayout(4, 4));
        gridPanel.setOpaque(false);
        gridPanel.setBorder(UiTheme.titledBorder("Cache İçeriği"));

        JPanel selectorRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        selectorRow.setOpaque(false);
        selectorRow.add(new JLabel("Gösterilen seviye:"));
        // Sabit genişlik: aksi hâlde kutu "L..." diye kısalıyor ve
        // projeksiyonda hangi seviyenin gösterildiği okunmuyor.
        cacheSelector.setPreferredSize(new Dimension(110, 26));
        selectorRow.add(cacheSelector);
        selectorRow.add(Box.createHorizontalStrut(16));
        selectorRow.add(legend());
        gridPanel.add(selectorRow, BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(visualizer);
        scroll.getVerticalScrollBar().setUnitIncrement(30);
        scroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        gridPanel.add(scroll, BorderLayout.CENTER);

        // Sağ: erişim günlüğü
        JPanel side = new JPanel(new BorderLayout(4, 8));
        side.setOpaque(false);
        side.setPreferredSize(new Dimension(430, 100));

        JPanel logPanel = new JPanel(new BorderLayout());
        logPanel.setOpaque(false);
        logPanel.setBorder(UiTheme.titledBorder("Erişim Günlüğü (son 400 erişim)"));
        configureLogTable();

        JScrollPane logScroll = new JScrollPane(logTable);
        logScroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        logPanel.add(logScroll, BorderLayout.CENTER);
        side.add(logPanel, BorderLayout.CENTER);

        center.add(gridPanel, BorderLayout.CENTER);
        center.add(side, BorderLayout.EAST);
        return center;
    }

    private JPanel legend() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        panel.setOpaque(false);
        panel.add(legendItem("HIT", UiTheme.HIT_LIGHT));
        panel.add(legendItem("MISS", UiTheme.MISS_LIGHT));
        panel.add(legendItem("Atıldı", UiTheme.EVICTION_LIGHT));
        panel.add(legendItem("Prefetch", UiTheme.PREFETCH_LIGHT));
        panel.add(legendItem("● kirli", Color.WHITE));
        return panel;
    }

    private JLabel legendItem(String text, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(UiTheme.TINY);
        label.setForeground(UiTheme.TEXT);
        label.setOpaque(true);
        label.setBackground(color);
        label.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.lerp(color, UiTheme.GRID_LINE, 0.6)),
                UiTheme.padding(3, 8, 3, 8)));
        return label;
    }

    private JPanel buildCounters() {
        JPanel row = new JPanel(new GridLayout(1, 4, 8, 0));
        row.setOpaque(false);
        row.add(hitCard);
        row.add(missCard);
        row.add(hitRateCard);
        row.add(progressCard);
        return row;
    }

    private void configureLogTable() {
        logTable.setFont(UiTheme.MONO_SMALL);
        logTable.setRowHeight(19);
        logTable.getTableHeader().setFont(UiTheme.SMALL);
        logTable.setAutoResizeMode(JTable.AUTO_RESIZE_LAST_COLUMN);

        int[] widths = {52, 84, 34, 52, 66, 130};
        for (int i = 0; i < widths.length; i++) {
            logTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }

        // "Sonuç" sütununu hit/miss rengine göre boya
        logTable.getColumnModel().getColumn(3).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                           boolean selected, boolean focused,
                                                           int row, int column) {
                Component component = super.getTableCellRendererComponent(
                        table, value, selected, focused, row, column);
                if (!selected) {
                    component.setBackground("HIT".equals(value) ? UiTheme.HIT_LIGHT : UiTheme.MISS_LIGHT);
                }
                return component;
            }
        });
    }

    /**
     * Alt bölge: adres ayrıştırma çubuğu ve kontroller.
     *
     * <p>Adres çubuğu ızgaranın altından buraya alındı. Sebebi yer kazancı:
     * çubuk tam genişlikte durunca bit alanları daha okunur olur ve ızgaraya
     * kalan dikey alan iki katına çıkar — sunumda aynı anda 12–14 set görünür,
     * 3 değil.
     */
    private JPanel buildBottom() {
        JPanel bottom = new JPanel(new BorderLayout(0, 8));
        bottom.setOpaque(false);
        bottom.add(addressBreakdown, BorderLayout.NORTH);
        bottom.add(buildControls(), BorderLayout.SOUTH);
        return bottom;
    }

    private JPanel buildControls() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        panel.setOpaque(false);
        panel.setBorder(UiTheme.titledBorder("Kontroller"));

        JButton resetButton = secondaryButton("◄◄  Sıfırla");
        resetButton.addActionListener(e -> model.reset());

        JButton stepButton = secondaryButton("►|  Tek Adım");
        stepButton.addActionListener(e -> singleStep());

        JButton run1000 = secondaryButton("►►  1.000 Adım");
        run1000.addActionListener(e -> runSteps(1000));

        JButton runAll = secondaryButton("►►|  Sonuna Kadar");
        runAll.addActionListener(e -> runToEnd());

        // Oynat düğmesi sunumun en çok basılan düğmesidir; tek renkli düğme
        // olması hocanın nereye basacağını aramasını engeller.
        playButton.setFont(UiTheme.SUBTITLE);
        playButton.setFocusPainted(false);
        playButton.setBackground(UiTheme.PRIMARY);
        playButton.setForeground(Color.WHITE);
        playButton.addActionListener(e -> togglePlay());

        speedSlider.setPreferredSize(new Dimension(150, 26));
        speedSlider.setToolTipText("Oynatma hızı");
        speedSlider.setOpaque(false);
        speedSlider.addChangeListener(e -> updateTimerDelay());

        JLabel speedLabel = new JLabel("Hız:");
        speedLabel.setForeground(UiTheme.TEXT_MUTED);

        missOnly.setOpaque(false);
        missOnly.setToolTipText("Erişimlerin çoğu hit'tir; bu kutu işaretliyken "
                + "simülatör doğrudan bir sonraki miss'e atlar.");
        // Sağdan boşluk: onay kutusunun kendi hesapladığı tercih genişliği,
        // çizilen metin için birkaç piksel dar kalıyor ve son harf kırpılıyordu
        // ("...dur" → "...du"). Kenarlıkla verilen pay tercih genişliğine
        // eklendiği için sorun yerleşim düzeninden bağımsız olarak çözülür.
        missOnly.setBorder(UiTheme.padding(0, 0, 0, 14));

        panel.add(resetButton);
        panel.add(stepButton);
        panel.add(playButton);
        panel.add(speedLabel);
        panel.add(speedSlider);
        panel.add(Box.createHorizontalStrut(10));
        panel.add(missOnly);
        panel.add(Box.createHorizontalStrut(10));
        panel.add(run1000);
        panel.add(runAll);

        return panel;
    }

    /** İkincil düğmelerin ortak biçimi — hepsi aynı görünsün diye tek yerde. */
    private static JButton secondaryButton(String text) {
        JButton button = new JButton(text);
        button.setFont(UiTheme.BODY);
        button.setFocusPainted(false);
        return button;
    }

    // --- Çalıştırma ---------------------------------------------------------

    private void togglePlay() {
        if (playTimer.isRunning()) {
            stopPlaying();
        } else {
            updateTimerDelay();
            playTimer.start();
            playButton.setText("■  Duraklat");
        }
    }

    private void stopPlaying() {
        playTimer.stop();
        playButton.setText("►  Oynat");
    }

    private void updateTimerDelay() {
        // Kaydırıcı sağa gittikçe bekleme kısalır.
        int delay = Math.max(5, 320 - speedSlider.getValue() * 3);
        playTimer.setDelay(delay);
    }

    /** Zamanlayıcının her tetiklenmesinde bir adım (veya sonraki miss'e kadar). */
    private void advance() {
        Simulator simulator = model.simulator();
        if (!simulator.hasNext()) {
            stopPlaying();
            return;
        }
        if (missOnly.isSelected()) {
            simulator.stepUntilMiss();
        } else {
            simulator.step();
        }
        refreshCounters();
    }

    private void singleStep() {
        stopPlaying();
        Simulator simulator = model.simulator();
        if (missOnly.isSelected()) {
            simulator.stepUntilMiss();
        } else {
            simulator.step();
        }
        refreshCounters();
    }

    private void runSteps(int count) {
        stopPlaying();
        runInBulk(() -> model.simulator().step(count));
    }

    private void runToEnd() {
        stopPlaying();
        runInBulk(() -> model.simulator().runToEnd());
    }

    /**
     * Arayüz güncellemelerini kapatarak toplu koşum yapar.
     *
     * <p>Milyonlarca erişimin her biri için günlük satırı eklemek ve yeniden
     * çizmek hem çok yavaştır hem de gereksizdir — kullanıcı zaten sonucu
     * görmek istiyordur. Koşum bitince arayüz bir kez tazelenir ve son erişim
     * gösterilir.
     */
    private void runInBulk(Runnable work) {
        int startPosition = model.simulator().position();

        bulkMode = true;
        setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.WAIT_CURSOR));
        try {
            work.run();
        } finally {
            bulkMode = false;
            setCursor(java.awt.Cursor.getDefaultCursor());
        }

        // Yalnızca gerçekten ilerleme olduysa günlüğe yaz. Simülasyon zaten
        // sona gelmişse hiç adım atılmaz; buna rağmen son erişimi eklemek
        // butona ikinci kez basıldığında yinelenen satır üretiyordu.
        if (model.simulator().position() > startPosition) {
            AccessResult last = model.simulator().lastResult();
            if (last != null) {
                updateCurrentAccess(last);
                appendLogRow(last);
                visualizer.showAccess(firstResultForSelectedCache(last));
            }
        }
        refreshAll();
    }

    // --- Model olayları -----------------------------------------------------

    private void onConfigChanged() {
        stopPlaying();
        rebuildCacheSelector();
        showSelectedCache();
        clearLog();
        // Yapılandırma değişince simülasyon baştan başlar; ekrandaki son sonuç
        // artık geçerli değildir, rozet eski bir hit/miss'i göstermemeli.
        currentAccessLabel.setText("Erişim bekleniyor…");
        outcomeBadge.clear("Başlamak için ► Oynat veya ►| Tek Adım");
        refreshAll();
    }

    private void onReset() {
        stopPlaying();
        clearLog();
        showSelectedCache();
        visualizer.clearHighlight();
        currentAccessLabel.setText("Erişim bekleniyor…");
        outcomeBadge.clear("Başlamak için ► Oynat veya ►| Tek Adım");

        // Sıfırlamada kartlar sayarak inmesin; sıfır anında görünsün.
        hitCard.setValueImmediately(0);
        missCard.setValueImmediately(0);
        hitRateCard.setValueImmediately(0);
        progressCard.setValueImmediately(0);
        refreshCounters();
    }

    /**
     * Her simülasyon adımında çağrılır.
     *
     * <p>Toplu koşumlarda ("1.000 Adım", "Sonuna Kadar") bu metot milyonlarca kez
     * tetiklenir. Her seferinde günlüğe satır eklemek ve ızgarayı yeniden çizmek
     * arayüzü dakikalarca kilitlerdi. Bu yüzden toplu koşum sırasında arayüz
     * güncellemesi tamamen atlanır; koşum bitince tek seferde tazelenir.
     */
    private void onStep(AccessResult result) {
        if (bulkMode) {
            return;
        }
        updateCurrentAccess(result);
        appendLogRow(result);
        visualizer.showAccess(firstResultForSelectedCache(result));
    }

    private void updateCurrentAccess(AccessResult result) {
        CacheAccessResult first = result.firstLevel();
        if (first == null) {
            return;
        }

        currentAccessLabel.setText(String.format("#%,d   %s   →   %s",
                model.simulator().position(), result.access().describe(),
                first.decoded().describe()));

        boolean hit = result.isL1Hit();
        StringBuilder outcome = new StringBuilder();
        outcome.append(hit ? "L1 HIT" : "L1 MISS");
        if (!hit) {
            outcome.append("  →  ").append(result.servicedBy()).append(" karşıladı");
            if (result.missType().isMiss()) {
                outcome.append("  ·  ").append(result.missType().turkishName()).append(" miss");
            }
        }
        outcome.append("   ·   ").append(result.latencyCycles()).append(" çevrim");
        outcomeBadge.setOutcome(outcome.toString(), hit ? UiTheme.HIT : UiTheme.MISS, hit);

        addressBreakdown.setDecodedAddress(first.decoded());
    }

    private void appendLogRow(AccessResult result) {
        CacheAccessResult first = result.firstLevel();
        if (first == null) {
            return;
        }

        StringBuilder event = new StringBuilder();
        if (first.evicted()) {
            event.append(String.format("atıldı way%d%s",
                    first.eviction().wayIndex(),
                    first.eviction().dirty() ? " (geri yazıldı)" : ""));
        }
        if (first.prefetchCount() > 0) {
            if (event.length() > 0) {
                event.append(", ");
            }
            event.append("prefetch ×").append(first.prefetchCount());
        }
        if (!first.hit() && first.missType().isMiss()) {
            if (event.length() > 0) {
                event.append(", ");
            }
            event.append(first.missType().turkishName());
        }

        logModel.addRow(new Object[]{
                model.simulator().position(),
                String.format("0x%08X", result.access().address()),
                String.valueOf(result.access().type().code()),
                first.hit() ? "HIT" : "MISS",
                result.servicedBy(),
                event.toString()});

        while (logModel.getRowCount() > MAX_LOG_ROWS) {
            logModel.removeRow(0);
        }
        int lastRow = logModel.getRowCount() - 1;
        logTable.scrollRectToVisible(logTable.getCellRect(lastRow, 0, true));
    }

    private void clearLog() {
        logModel.setRowCount(0);
    }

    // --- Cache seçimi -------------------------------------------------------

    private void rebuildCacheSelector() {
        String previous = (String) cacheSelector.getSelectedItem();
        cacheSelector.removeAllItems();
        for (Cache cache : model.simulator().hierarchy().caches()) {
            cacheSelector.addItem(cache.config().name());
        }
        // Dikkat: addItem boş bir combo'ya eklendiğinde ilk öğeyi (L1-I)
        // kendiliğinden seçer. Yani "seçim yok" durumu hiç oluşmaz ve
        // varsayılanın ayrıca kurulması gerekir — aksi hâlde simülasyon
        // sekmesi boş bir komut cache'i göstererek açılır.
        String target = (previous != null && containsItem(previous))
                ? previous
                : model.simulator().hierarchy().l1Data().config().name();
        cacheSelector.setSelectedItem(target);

        // Dinleyici yalnızca bir kez eklensin
        if (cacheSelector.getActionListeners().length == 0) {
            cacheSelector.addActionListener(e -> showSelectedCache());
        }
    }

    private boolean containsItem(String name) {
        for (int i = 0; i < cacheSelector.getItemCount(); i++) {
            if (name.equals(cacheSelector.getItemAt(i))) {
                return true;
            }
        }
        return false;
    }

    private void showSelectedCache() {
        Cache selected = selectedCache();
        visualizer.setCache(selected);
        if (selected != null) {
            addressBreakdown.setConfig(selected.config());
        }
        refreshCounters();
    }

    private Cache selectedCache() {
        String name = (String) cacheSelector.getSelectedItem();
        if (name == null) {
            return model.simulator().hierarchy().l1Data();
        }
        for (Cache cache : model.simulator().hierarchy().caches()) {
            if (cache.config().name().equals(name)) {
                return cache;
            }
        }
        return model.simulator().hierarchy().l1Data();
    }

    /** Gösterilen seviyeye ait sonucu bulur (yoksa null). */
    private CacheAccessResult firstResultForSelectedCache(AccessResult result) {
        Cache selected = selectedCache();
        if (selected == null) {
            return null;
        }
        return result.forLevel(selected.config().name()).orElse(null);
    }

    // --- Tazeleme -----------------------------------------------------------

    private void refreshAll() {
        refreshCounters();
        visualizer.repaint();
    }

    private void refreshCounters() {
        Cache cache = selectedCache();
        if (cache == null) {
            return;
        }
        var stats = cache.stats();

        hitCard.setValue(stats.hits());
        missCard.setValue(stats.misses());
        hitRateCard.setValue(stats.hitRate() * 100);
        progressCard.setValue(model.simulator().position());

        // Alt notlar: kartların ana rakamına sığmayan ama sunumda sorulabilecek
        // sayılar. Seviye adı hit oranı kartında duruyor — kullanıcı başka bir
        // seviye seçtiğinde kartların hangi cache'e ait olduğu belirsiz kalmasın.
        hitCard.setNote(String.format("atılan: %,d", stats.evictions()));
        missCard.setNote(String.format("geri yazma: %,d", stats.writeBacks()));
        hitRateCard.setNote("seviye: " + cache.config().name());
        progressCard.setNote(String.format("/ %,d erişim", model.simulator().totalAccesses()));
    }

    /** Sekme değiştirildiğinde oynatmayı durdurur. */
    public void onTabHidden() {
        stopPlaying();
    }
}
