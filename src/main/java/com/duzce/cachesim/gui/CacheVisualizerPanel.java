package com.duzce.cachesim.gui;

import com.duzce.cachesim.core.Cache;
import com.duzce.cachesim.core.CacheAccessResult;
import com.duzce.cachesim.core.CacheLine;
import com.duzce.cachesim.core.CacheSet;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import javax.swing.JPanel;
import javax.swing.Scrollable;
import javax.swing.Timer;

/**
 * Cache içeriğini canlı ızgara olarak çizen panel — sunumun en görsel parçası.
 *
 * <pre>
 *          way0      way1      way2      way3
 *   set86 [ 0x1F2 ][ 0x0A5 ][  ---  ][ 0x330 ]
 *   set87 [ 0x205•][ 0x118 ][ 0x442 ][  ---  ]
 *  ▶set88 [◉0x205 ][ 0x0C1 ][ 0x77E ][ 0x21A ]   ← şu an erişilen
 * </pre>
 *
 * <p>Renkler {@link UiTheme} ile tutarlıdır: yeşil hit, kırmızı miss, turuncu
 * atılan satır, mor prefetch ile gelen satır. Sağ üstteki nokta kirli (dirty)
 * satırı, sol üstteki nokta prefetch ile gelmiş satırı gösterir.
 *
 * <h2>Erişim halkası (pulse)</h2>
 * Erişilen hücrenin çevresinde yarım saniyede sönen bir halka çizilir. Sebebi
 * şu: ızgarada yüzlerce hücre vardır ve yalnızca rengi değiştirmek gözün nereye
 * bakacağını söylemez. Genişleyip solan bir halka ise çevresel görüşle bile
 * fark edilir — hoca ızgaranın neresine bakması gerektiğini kendiliğinden bilir.
 * Halka tamamen söndüğünde zamanlayıcı durur; boşuna işlemci harcanmaz.
 *
 * <h2>Büyük cache'lerde çizim</h2>
 * 512 KB'lık bir cache'te binlerce set olabilir. Hepsini her karede çizmek
 * arayüzü kilitler. Bu yüzden yalnızca <b>görünür satırlar</b> çizilir
 * ({@code getClipBounds} ile kırpma alanı okunur) ve panel erişilen sete
 * kendiliğinden kayar. Böylece cache ne kadar büyük olursa olsun çizim maliyeti
 * sabit kalır.
 */
public class CacheVisualizerPanel extends JPanel implements Scrollable {

    private static final int CELL_WIDTH = 100;
    // Satır yüksekliği bilinçli olarak dar: aynı dikey alanda ne kadar çok set
    // görünürse, çakışma senaryosunda "hep aynı satırlar yanıyor" örüntüsü o
    // kadar belirgin olur.
    private static final int CELL_HEIGHT = 27;
    private static final int HEADER_HEIGHT = 24;
    private static final int ROW_LABEL_WIDTH = 68;

    /** Erişim halkasının sönme süresi. */
    private static final int PULSE_MS = 520;

    private Cache cache;

    /** Son erişimde dokunulan set ve way — vurgulanır. */
    private int highlightSet = -1;
    private int highlightWay = -1;
    private boolean highlightHit;
    private int evictedWay = -1;

    /** Halkanın başladığı an; 0 ise halka yok. */
    private long pulseStart;
    private final Timer pulseTimer;

    public CacheVisualizerPanel() {
        setBackground(UiTheme.CARD_BG);
        setOpaque(true);

        pulseTimer = new Timer(16, null);
        pulseTimer.addActionListener(e -> {
            if (pulseProgress() >= 1.0) {
                pulseStart = 0;
                pulseTimer.stop();
            }
            repaint();
        });
    }

    /** Gösterilecek cache'i ayarlar. */
    public void setCache(Cache cache) {
        this.cache = cache;
        clearHighlight();
        revalidate();
        repaint();
    }

    /** Son erişim sonucuna göre vurguyu günceller ve o sete kaydırır. */
    public void showAccess(CacheAccessResult result) {
        if (cache == null || result == null) {
            return;
        }
        highlightSet = result.decoded().setIndex();
        highlightWay = result.wayIndex();
        highlightHit = result.hit();
        evictedWay = result.evicted() ? result.eviction().wayIndex() : -1;

        pulseStart = System.currentTimeMillis();
        if (!pulseTimer.isRunning()) {
            pulseTimer.start();
        }

        scrollToSet(highlightSet);
        repaint();
    }

    public void clearHighlight() {
        highlightSet = -1;
        highlightWay = -1;
        evictedWay = -1;
        pulseStart = 0;
        Anim.stop(pulseTimer);
        repaint();
    }

    /** 0 = halka yeni başladı, 1 = tamamen söndü. */
    private double pulseProgress() {
        if (pulseStart == 0) {
            return 1.0;
        }
        return Math.min(1.0, (System.currentTimeMillis() - pulseStart) / (double) PULSE_MS);
    }

    /** Vurgulanan set görünür alana gelene kadar kaydırır. */
    private void scrollToSet(int setIndex) {
        int y = HEADER_HEIGHT + setIndex * CELL_HEIGHT;
        scrollRectToVisible(new Rectangle(0, Math.max(0, y - CELL_HEIGHT * 3),
                getWidth(), CELL_HEIGHT * 7));
    }

    @Override
    public Dimension getPreferredSize() {
        if (cache == null) {
            return new Dimension(400, 200);
        }
        int width = ROW_LABEL_WIDTH + cache.config().associativity() * CELL_WIDTH + 12;
        int height = HEADER_HEIGHT + cache.config().setCount() * CELL_HEIGHT + 10;
        return new Dimension(width, height);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (cache == null) {
            return;
        }

        Graphics2D g2 = UiTheme.smooth(g);

        Rectangle clip = g2.getClipBounds();
        int associativity = cache.config().associativity();
        int setCount = cache.config().setCount();

        // Yalnızca görünür satır aralığını çiz — binlerce setli cache'lerde
        // çizim maliyetini sabit tutan optimizasyon budur.
        int firstSet = Math.max(0, (clip.y - HEADER_HEIGHT) / CELL_HEIGHT);
        int lastSet = Math.min(setCount - 1,
                (clip.y + clip.height - HEADER_HEIGHT) / CELL_HEIGHT + 1);

        drawHeader(g2, associativity, clip);

        for (int setIndex = firstSet; setIndex <= lastSet; setIndex++) {
            drawSetRow(g2, cache.set(setIndex), setIndex, associativity);
        }

        g2.dispose();
    }

    private void drawHeader(Graphics2D g2, int associativity, Rectangle clip) {
        g2.setPaint(UiTheme.verticalGradient(0, HEADER_HEIGHT,
                new Color(0xF8, 0xFA, 0xFC), new Color(0xE9, 0xEE, 0xF4)));
        g2.fillRect(clip.x, 0, clip.width, HEADER_HEIGHT);

        g2.setColor(UiTheme.BORDER);
        g2.drawLine(clip.x, HEADER_HEIGHT - 1, clip.x + clip.width, HEADER_HEIGHT - 1);

        g2.setFont(UiTheme.TINY);
        g2.setColor(UiTheme.TEXT_MUTED);
        g2.drawString("set", 10, 17);

        g2.setFont(UiTheme.SMALL_BOLD);
        g2.setColor(UiTheme.TEXT);
        for (int way = 0; way < associativity; way++) {
            int x = ROW_LABEL_WIDTH + way * CELL_WIDTH;
            String label = "way " + way;
            int textWidth = g2.getFontMetrics().stringWidth(label);
            g2.drawString(label, x + (CELL_WIDTH - textWidth) / 2, 18);
        }
    }

    private void drawSetRow(Graphics2D g2, CacheSet set, int setIndex, int associativity) {
        int y = HEADER_HEIGHT + setIndex * CELL_HEIGHT;
        boolean isHighlightedSet = setIndex == highlightSet;
        int rowWidth = ROW_LABEL_WIDTH + associativity * CELL_WIDTH;

        // Vurgulanan setin arkasına ince bir bant: hangi satırda olduğumuz
        // hücrelere bakmadan da anlaşılsın.
        if (isHighlightedSet) {
            g2.setColor(new Color(0xEF, 0xF6, 0xFF));
            g2.fillRect(0, y, rowWidth, CELL_HEIGHT);
        } else if (setIndex % 2 == 1) {
            // Zebra: uzun listelerde satır takibini kolaylaştırır.
            g2.setColor(new Color(0xFB, 0xFC, 0xFE));
            g2.fillRect(0, y, rowWidth, CELL_HEIGHT);
        }

        // Sol taraftaki set etiketi
        if (isHighlightedSet) {
            g2.setColor(UiTheme.PRIMARY);
            g2.fillRect(0, y + 3, 3, CELL_HEIGHT - 6);
        }
        g2.setFont(isHighlightedSet ? UiTheme.MONO_BOLD : UiTheme.MONO_SMALL);
        g2.setColor(isHighlightedSet ? UiTheme.PRIMARY_DARK : UiTheme.TEXT_MUTED);
        g2.drawString(String.valueOf(setIndex), 10, y + CELL_HEIGHT - 10);

        for (int way = 0; way < associativity; way++) {
            drawCell(g2, set.line(way), ROW_LABEL_WIDTH + way * CELL_WIDTH, y,
                    isHighlightedSet, way);
        }
    }

    private void drawCell(Graphics2D g2, CacheLine line, int x, int y,
                          boolean inHighlightedSet, int way) {
        int cellX = x + 2;
        int cellY = y + 3;
        int cellW = CELL_WIDTH - 5;
        int cellH = CELL_HEIGHT - 6;

        boolean isTarget = inHighlightedSet && (way == highlightWay || way == evictedWay);
        Color accent = way == evictedWay && inHighlightedSet
                ? UiTheme.EVICTION
                : (highlightHit ? UiTheme.HIT : UiTheme.MISS);

        Color background = cellBackground(line, inHighlightedSet, way);

        g2.setColor(background);
        g2.fillRoundRect(cellX, cellY, cellW, cellH, 8, 8);

        g2.setColor(isTarget ? accent : UiTheme.BORDER);
        g2.setStroke(new BasicStroke(isTarget ? 2f : 1f));
        g2.drawRoundRect(cellX, cellY, cellW, cellH, 8, 8);
        g2.setStroke(new BasicStroke(1f));

        // Erişim halkası: hedef hücrenin çevresinde genişleyip sönen çerçeve.
        double progress = pulseProgress();
        if (isTarget && progress < 1.0) {
            int grow = (int) Math.round(10 * progress);
            int alphaValue = (int) Math.round(200 * (1 - progress));

            g2.setColor(UiTheme.alpha(accent, alphaValue));
            g2.setStroke(new BasicStroke(2.5f));
            g2.drawRoundRect(cellX - grow, cellY - grow,
                    cellW + 2 * grow, cellH + 2 * grow, 10, 10);
            g2.setStroke(new BasicStroke(1f));
        }

        g2.setFont(line.isValid() ? UiTheme.MONO_SMALL : UiTheme.TINY);
        g2.setColor(line.isValid() ? UiTheme.TEXT : new Color(0xB8, 0xC2, 0xCF));

        String text = line.isValid() ? String.format("0x%X", line.getTag()) : "—";
        int textWidth = g2.getFontMetrics().stringWidth(text);
        g2.drawString(text, cellX + (cellW - textWidth) / 2, cellY + cellH - 7);

        // Kirli satır işareti — sağ üst köşede kırmızı nokta
        if (line.isDirty()) {
            g2.setColor(UiTheme.DIRTY_MARK);
            g2.fillOval(cellX + cellW - 11, cellY + 4, 6, 6);
        }
        // Prefetch ile gelmiş ve henüz kullanılmamış satır — sol üstte mor nokta
        if (line.wasPrefetched()) {
            g2.setColor(UiTheme.PREFETCH);
            g2.fillOval(cellX + 5, cellY + 4, 6, 6);
        }
    }

    private Color cellBackground(CacheLine line, boolean inHighlightedSet, int way) {
        if (inHighlightedSet && way == evictedWay) {
            return UiTheme.EVICTION_LIGHT;
        }
        if (inHighlightedSet && way == highlightWay) {
            return highlightHit ? UiTheme.HIT_LIGHT : UiTheme.MISS_LIGHT;
        }
        if (!line.isValid()) {
            return UiTheme.EMPTY_LINE;
        }
        if (line.wasPrefetched()) {
            return UiTheme.PREFETCH_LIGHT;
        }
        return Color.WHITE;
    }

    // --- Scrollable: kaydırma adımları --------------------------------------

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return new Dimension(600, 340);
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
        return CELL_HEIGHT;
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
        return CELL_HEIGHT * 8;
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        return false;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        return false;
    }
}
