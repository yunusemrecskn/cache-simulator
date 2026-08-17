package com.duzce.cachesim.gui;

import com.duzce.cachesim.core.CacheConfig;
import com.duzce.cachesim.core.HierarchyConfig;
import com.duzce.cachesim.policy.AllocationPolicy;
import com.duzce.cachesim.policy.ReplacementPolicyType;
import com.duzce.cachesim.policy.WritePolicy;
import com.duzce.cachesim.prefetch.PrefetcherType;
import com.duzce.cachesim.trace.BenchmarkCatalog;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

/**
 * Yapılandırma sekmesi — kullanıcının cache hiyerarşisini kurduğu ekran.
 *
 * <p>Sol tarafta ayarlar, sağ tarafta bu ayarlardan <b>anında hesaplanan</b>
 * türetilmiş değerler durur. Aşağıda ise {@link AddressBreakdownPanel} adres
 * bitlerinin nasıl bölündüğünü canlı gösterir.
 *
 * <p>Tasarım fikri: kullanıcı bir ayarı değiştirdiğinde sonucun <i>hemen</i>
 * görünmesi. "32 KB'ı 64 KB yaparsam index bir bit artar" cümlesi anlatılmaz,
 * ekranda gösterilir.
 *
 * <p>Geçersiz kombinasyonlarda (örneğin associativity'nin satır sayısını aşması)
 * program çökmez; uyarı gösterilir ve son geçerli yapılandırma korunur.
 */
public class ConfigPanel extends JPanel {

    private static final Integer[] SIZE_OPTIONS = {
            1024, 2048, 4096, 8192, 16384, 32768, 65536, 131072, 262144, 524288, 1048576};
    private static final Integer[] BLOCK_OPTIONS = {8, 16, 32, 64, 128, 256, 512, 1024};
    private static final Integer[] ASSOC_OPTIONS = {1, 2, 4, 8, 16, 32, 64};

    private final SimulationModel model;

    // L1 denetimleri
    private final JComboBox<Integer> l1Size = sizeCombo();
    private final JComboBox<Integer> l1Block = blockCombo();
    private final JComboBox<Integer> l1Assoc = assocCombo();
    private final JComboBox<ReplacementPolicyType> l1Replacement =
            new JComboBox<>(ReplacementPolicyType.values());
    private final JComboBox<WritePolicy> l1Write = new JComboBox<>(WritePolicy.values());
    private final JComboBox<AllocationPolicy> l1Alloc = new JComboBox<>(AllocationPolicy.values());
    private final JComboBox<Integer> l1Latency = latencyCombo();

    // L2 denetimleri
    private final JCheckBox l2Enabled = new JCheckBox("L2 seviyesi etkin", true);
    private final JComboBox<Integer> l2Size = sizeCombo();
    private final JComboBox<Integer> l2Block = blockCombo();
    private final JComboBox<Integer> l2Assoc = assocCombo();
    private final JComboBox<Integer> l2Latency = latencyCombo();

    // Genel
    private final JComboBox<Integer> ramLatency =
            new JComboBox<>(new Integer[]{50, 100, 150, 200, 300, 400});
    private final JComboBox<PrefetcherType> prefetcher =
            new JComboBox<>(PrefetcherType.values());
    private final JCheckBox threeC = new JCheckBox("3C miss sınıflandırması (simülasyonu yavaşlatır)", true);
    private final JComboBox<BenchmarkCatalog> traceSelect =
            new JComboBox<>(BenchmarkCatalog.values());

    // Çıktılar
    private final JTextArea derivedValues = new JTextArea(14, 34);
    private final JLabel warningLabel = new JLabel(" ");
    private final JTextArea traceDescription = new JTextArea(4, 34);
    private final AddressBreakdownPanel addressBreakdown = new AddressBreakdownPanel();

    /** Denetimler programca güncellenirken olay tetiklenmesini engeller. */
    private boolean updating;

    public ConfigPanel(SimulationModel model) {
        this.model = model;
        setLayout(new BorderLayout(10, 10));
        setBorder(UiTheme.padding(10, 10, 10, 10));
        setBackground(UiTheme.PANEL_BG);

        JPanel top = new JPanel(new BorderLayout(12, 0));
        top.setOpaque(false);

        // Ayar sütunu kaydırılabilir: kartlar büyüdüğünde ya da pencere
        // küçültüldüğünde en alttaki ayar kutusu sessizce kırpılmasın.
        // Kırpılan bir ayar, sunum sırasında "o seçenek nerede?" diye
        // aranmasına yol açar.
        JScrollPane settingsScroll = new JScrollPane(buildSettingsColumn(),
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        settingsScroll.setBorder(null);
        settingsScroll.setOpaque(false);
        settingsScroll.getViewport().setOpaque(false);
        settingsScroll.getVerticalScrollBar().setUnitIncrement(18);

        top.add(settingsScroll, BorderLayout.CENTER);
        top.add(buildOutputColumn(), BorderLayout.EAST);

        add(top, BorderLayout.CENTER);
        add(addressBreakdown, BorderLayout.SOUTH);

        loadFromModel();
        attachListeners();
        refreshDerived();
    }

    // --- Arayüz kurulumu ----------------------------------------------------

    private JPanel buildSettingsColumn() {
        JPanel column = new JPanel();
        column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
        column.setOpaque(false);

        column.add(buildTracePanel());
        column.add(Box.createVerticalStrut(8));
        column.add(buildL1Panel());
        column.add(Box.createVerticalStrut(8));
        column.add(buildL2Panel());
        column.add(Box.createVerticalStrut(8));
        column.add(buildExtrasPanel());
        column.add(Box.createVerticalGlue());
        return column;
    }

    private JPanel buildTracePanel() {
        JPanel panel = new JPanel(new BorderLayout(6, 6));
        panel.setOpaque(false);
        panel.setBorder(UiTheme.titledBorder("1. Erişim Listesi (Trace)"));

        panel.add(traceSelect, BorderLayout.NORTH);

        traceDescription.setEditable(false);
        traceDescription.setLineWrap(true);
        traceDescription.setWrapStyleWord(true);
        traceDescription.setFont(UiTheme.SMALL);
        traceDescription.setForeground(UiTheme.TEXT_MUTED);
        traceDescription.setOpaque(false);
        traceDescription.setBorder(UiTheme.padding(6, 2, 2, 2));
        panel.add(traceDescription, BorderLayout.CENTER);

        return panel;
    }

    private JPanel buildL1Panel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setOpaque(false);
        panel.setBorder(UiTheme.titledBorder("2. L1 Cache (komut ve veri, aynı ayarlar)"));

        int row = 0;
        addRow(panel, row++, "Cache boyutu", l1Size, "Toplam veri kapasitesi");
        addRow(panel, row++, "Blok boyutu", l1Block, "Bir seferde getirilen bayt sayısı");
        addRow(panel, row++, "Associativity", l1Assoc, "Set başına way sayısı (1 = direct-mapped)");
        addRow(panel, row++, "Replacement", l1Replacement, "Set doluyken hangi satır atılır");
        addRow(panel, row++, "Yazma politikası", l1Write, "Write hit davranışı");
        addRow(panel, row++, "Tahsis politikası", l1Alloc, "Write miss davranışı");
        addRow(panel, row, "Gecikme (çevrim)", l1Latency, "L1 hit maliyeti");

        return panel;
    }

    private JPanel buildL2Panel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setOpaque(false);
        panel.setBorder(UiTheme.titledBorder("3. L2 Cache (birleşik)"));

        GridBagConstraints c = baseConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.gridwidth = 3;
        panel.add(l2Enabled, c);

        int row = 1;
        addRow(panel, row++, "Cache boyutu", l2Size, "L1'den büyük olmalı");
        addRow(panel, row++, "Blok boyutu", l2Block, "Genelde L1 ile aynı");
        addRow(panel, row++, "Associativity", l2Assoc, "L2'de genelde daha yüksek");
        addRow(panel, row, "Gecikme (çevrim)", l2Latency, "L2 hit maliyeti");

        return panel;
    }

    private JPanel buildExtrasPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setOpaque(false);
        panel.setBorder(UiTheme.titledBorder("4. Ana Bellek ve Ek Özellikler"));

        int row = 0;
        addRow(panel, row++, "RAM gecikmesi", ramLatency, "Ana bellek erişim süresi");
        addRow(panel, row++, "Prefetcher", prefetcher, "Blokları önceden getirme stratejisi");

        GridBagConstraints c = baseConstraints();
        c.gridx = 0;
        c.gridy = row;
        c.gridwidth = 3;
        panel.add(threeC, c);

        return panel;
    }

    private JPanel buildOutputColumn() {
        JPanel column = new JPanel(new BorderLayout(6, 6));
        column.setOpaque(false);
        column.setPreferredSize(new Dimension(330, 100));

        JPanel derived = new JPanel(new BorderLayout());
        derived.setOpaque(false);
        derived.setBorder(UiTheme.titledBorder("Türetilmiş Değerler (canlı)"));

        derivedValues.setEditable(false);
        derivedValues.setFont(UiTheme.MONO_SMALL);
        derivedValues.setBackground(Color.WHITE);
        derivedValues.setForeground(UiTheme.TEXT);
        derivedValues.setBorder(UiTheme.padding(8, 10, 8, 10));

        JScrollPane derivedScroll = new JScrollPane(derivedValues);
        derivedScroll.setBorder(javax.swing.BorderFactory.createLineBorder(UiTheme.BORDER));
        derived.add(derivedScroll, BorderLayout.CENTER);

        warningLabel.setFont(UiTheme.SMALL);
        warningLabel.setForeground(UiTheme.MISS);
        warningLabel.setBorder(UiTheme.padding(4, 4, 0, 4));
        derived.add(warningLabel, BorderLayout.SOUTH);

        column.add(derived, BorderLayout.CENTER);
        return column;
    }

    // --- Olaylar ------------------------------------------------------------

    private void attachListeners() {
        Runnable onChange = this::applyChanges;

        for (JComboBox<?> combo : new JComboBox<?>[]{
                l1Size, l1Block, l1Assoc, l1Replacement, l1Write, l1Alloc, l1Latency,
                l2Size, l2Block, l2Assoc, l2Latency, ramLatency, prefetcher}) {
            combo.addActionListener(e -> onChange.run());
        }
        l2Enabled.addActionListener(e -> onChange.run());
        threeC.addActionListener(e -> onChange.run());
        traceSelect.addActionListener(e -> applyTraceChange());

        // Hazır senaryolar yapılandırmayı dışarıdan değiştirebilir; denetimler
        // o zaman kendini modele göre tazelemelidir.
        model.onConfigChanged(this::loadFromModel);
    }

    /** Denetimlerdeki değerleri okuyup modele yazar. */
    private void applyChanges() {
        if (updating) {
            return;
        }
        try {
            HierarchyConfig newConfig = buildConfigFromControls();
            warningLabel.setText(" ");
            model.setConfig(newConfig);
        } catch (IllegalArgumentException e) {
            // Geçersiz kombinasyon: uyar, ama modeli bozma.
            warningLabel.setText("<html>UYARI: " + e.getMessage() + "</html>");
        }
        refreshDerived();
    }

    private void applyTraceChange() {
        if (updating) {
            return;
        }
        BenchmarkCatalog selected = (BenchmarkCatalog) traceSelect.getSelectedItem();
        if (selected != null) {
            model.setTrace(selected.source());
        }
        refreshDerived();
    }

    private HierarchyConfig buildConfigFromControls() {
        CacheConfig l1Data = new CacheConfig("L1-D",
                (Integer) l1Size.getSelectedItem(),
                (Integer) l1Block.getSelectedItem(),
                (Integer) l1Assoc.getSelectedItem(),
                (ReplacementPolicyType) l1Replacement.getSelectedItem(),
                (WritePolicy) l1Write.getSelectedItem(),
                (AllocationPolicy) l1Alloc.getSelectedItem(),
                (Integer) l1Latency.getSelectedItem());

        CacheConfig l1Instruction = l1Data.withName("L1-I");

        CacheConfig l2 = null;
        if (l2Enabled.isSelected()) {
            l2 = new CacheConfig("L2",
                    (Integer) l2Size.getSelectedItem(),
                    (Integer) l2Block.getSelectedItem(),
                    (Integer) l2Assoc.getSelectedItem(),
                    ReplacementPolicyType.LRU,
                    WritePolicy.WRITE_BACK,
                    AllocationPolicy.WRITE_ALLOCATE,
                    (Integer) l2Latency.getSelectedItem());
        }

        return new HierarchyConfig(l1Instruction, l1Data, l2,
                (Integer) ramLatency.getSelectedItem(),
                (PrefetcherType) prefetcher.getSelectedItem(),
                threeC.isSelected());
    }

    /** Modeldeki yapılandırmayı denetimlere yansıtır. */
    private void loadFromModel() {
        updating = true;
        try {
            HierarchyConfig config = model.config();
            CacheConfig l1 = config.l1Data();

            l1Size.setSelectedItem(l1.sizeBytes());
            l1Block.setSelectedItem(l1.blockSizeBytes());
            l1Assoc.setSelectedItem(l1.associativity());
            l1Replacement.setSelectedItem(l1.replacementType());
            l1Write.setSelectedItem(l1.writePolicy());
            l1Alloc.setSelectedItem(l1.allocationPolicy());
            l1Latency.setSelectedItem(l1.latencyCycles());

            l2Enabled.setSelected(config.hasL2());
            if (config.hasL2()) {
                l2Size.setSelectedItem(config.l2().sizeBytes());
                l2Block.setSelectedItem(config.l2().blockSizeBytes());
                l2Assoc.setSelectedItem(config.l2().associativity());
                l2Latency.setSelectedItem(config.l2().latencyCycles());
            }
            setL2ControlsEnabled(config.hasL2());

            ramLatency.setSelectedItem(config.mainMemoryLatency());
            prefetcher.setSelectedItem(config.prefetcherType());
            threeC.setSelected(config.enableThreeC());

            for (BenchmarkCatalog benchmark : BenchmarkCatalog.values()) {
                if (benchmark.source() == model.trace()) {
                    traceSelect.setSelectedItem(benchmark);
                    break;
                }
            }
        } finally {
            updating = false;
        }
        refreshDerived();
    }

    private void setL2ControlsEnabled(boolean enabled) {
        l2Size.setEnabled(enabled);
        l2Block.setEnabled(enabled);
        l2Assoc.setEnabled(enabled);
        l2Latency.setEnabled(enabled);
    }

    /** Sağdaki türetilmiş değerler kutusunu ve adres çubuğunu tazeler. */
    private void refreshDerived() {
        HierarchyConfig config = model.config();
        CacheConfig l1 = config.l1Data();

        setL2ControlsEnabled(config.hasL2());

        StringBuilder sb = new StringBuilder();
        sb.append("── L1 (her biri) ──────────────\n");
        appendCacheDetails(sb, l1);

        if (config.hasL2()) {
            sb.append("\n── L2 ────────────────────────\n");
            appendCacheDetails(sb, config.l2());
        } else {
            sb.append("\n── L2 ────────────────────────\n  (kapalı)\n");
        }

        sb.append("\n── Trace ─────────────────────\n");
        sb.append(String.format("  Erişim sayısı  : %,d%n", model.trace().size()));

        derivedValues.setText(sb.toString());
        derivedValues.setCaretPosition(0);

        traceDescription.setText(model.trace().description());
        traceDescription.setCaretPosition(0);

        addressBreakdown.setConfig(l1);
    }

    private void appendCacheDetails(StringBuilder sb, CacheConfig c) {
        sb.append(String.format("  Eşleme türü    : %s%n", c.mappingName()));
        sb.append(String.format("  Toplam satır   : %,d%n", c.lineCount()));
        sb.append(String.format("  Set sayısı     : %,d%n", c.setCount()));
        sb.append(String.format("  Offset bit     : %d%n", c.offsetBits()));
        sb.append(String.format("  Index  bit     : %d%n", c.indexBits()));
        sb.append(String.format("  Tag    bit     : %d%n", c.tagBits()));
        sb.append(String.format("  Tag belleği    : %.2f KB%n", c.tagOverheadBytes() / 1024.0));
    }

    // --- Küçük yardımcılar --------------------------------------------------

    private static JComboBox<Integer> sizeCombo() {
        JComboBox<Integer> combo = new JComboBox<>(SIZE_OPTIONS);
        combo.setRenderer(new ByteSizeRenderer());
        return combo;
    }

    private static JComboBox<Integer> blockCombo() {
        JComboBox<Integer> combo = new JComboBox<>(BLOCK_OPTIONS);
        combo.setRenderer(new ByteSizeRenderer());
        return combo;
    }

    private static JComboBox<Integer> assocCombo() {
        JComboBox<Integer> combo = new JComboBox<>(ASSOC_OPTIONS);
        combo.setRenderer(new javax.swing.DefaultListCellRenderer() {
            @Override
            public java.awt.Component getListCellRendererComponent(
                    javax.swing.JList<?> list, Object value, int index,
                    boolean selected, boolean focused) {
                Object text = value instanceof Integer v && v == 1 ? "1 (direct-mapped)" : value;
                return super.getListCellRendererComponent(list, text, index, selected, focused);
            }
        });
        return combo;
    }

    private static JComboBox<Integer> latencyCombo() {
        return new JComboBox<>(new Integer[]{1, 2, 3, 4, 6, 8, 10, 12, 16, 20, 30, 40});
    }

    private GridBagConstraints baseConstraints() {
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(3, 4, 3, 4);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        return c;
    }

    private void addRow(JPanel panel, int row, String label,
                        javax.swing.JComponent control, String hint) {
        GridBagConstraints c = baseConstraints();

        c.gridx = 0;
        c.gridy = row;
        c.weightx = 0;
        JLabel name = new JLabel(label);
        name.setFont(UiTheme.BODY);
        // Sağdaki birkaç piksel boşluk şart: etiketin tercih ettiği genişlik son
        // glifi kıl payı kırpıyordu ("Gecikme (çevrim)" → kapanış parantezi yok
        // oluyordu). Yerleşim ölçüsü ile çizim ölçüsü arasındaki bu fark yalnızca
        // ekranda görülür, derlemede belirti vermez.
        name.setBorder(UiTheme.padding(0, 0, 0, 6));
        panel.add(name, c);

        c.gridx = 1;
        c.weightx = 0.5;
        control.setToolTipText(hint);
        panel.add(control, c);

        c.gridx = 2;
        c.weightx = 1;
        JLabel hintLabel = new JLabel(hint);
        hintLabel.setFont(UiTheme.SMALL);
        hintLabel.setForeground(UiTheme.TEXT_MUTED);
        panel.add(hintLabel, c);
    }

    /** Bayt değerlerini "32 KB" gibi okunur gösteren liste çizici. */
    private static class ByteSizeRenderer extends javax.swing.DefaultListCellRenderer {
        @Override
        public java.awt.Component getListCellRendererComponent(
                javax.swing.JList<?> list, Object value, int index,
                boolean selected, boolean focused) {
            Object text = value instanceof Integer bytes
                    ? CacheConfig.formatBytes(bytes)
                    : value;
            return super.getListCellRendererComponent(list, text, index, selected, focused);
        }
    }
}
