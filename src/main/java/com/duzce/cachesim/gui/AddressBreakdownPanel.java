package com.duzce.cachesim.gui;

import com.duzce.cachesim.core.CacheConfig;
import com.duzce.cachesim.core.DecodedAddress;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import javax.swing.JPanel;
import javax.swing.Timer;

/**
 * Adresin tag / index / offset parçalarını renkli bloklar hâlinde çizen panel.
 *
 * <p>Bu panel projenin en çok işe yarayan tek bileşenidir. Hocanın sunumda
 * soracağı en olası soru "index kaç bit?" ya da "tag nereden geliyor?"tur;
 * cevabı ekranda, ayarlar değiştikçe canlı güncellenerek durur.
 *
 * <pre>
 *   0x0040AB1C                                   31 ◄──── bit ────► 0
 *   ╭──────────────────────────╮╭────────────╮╭──────────╮
 *   │   TAG · 19 bit           ││ INDEX · 7  ││ OFFSET·6 │
 *   │        0x0205            ││     86     ││    28    │
 *   ╰──────────────────────────╯╰────────────╯╰──────────╯
 * </pre>
 *
 * <h2>Neden animasyonlu?</h2>
 * Blokların genişliği bit sayısıyla orantılıdır. Blok boyutu 64 → 128 yapıldığında
 * yeşil alan büyür, mavi alan küçülür. Bu değişim <b>anında</b> olsaydı göz neyin
 * değiştiğini yakalayamaz, sadece "resim başkalaştı" derdi. Genişlikler hedefe
 * yaklaşık üçte bir saniyede <b>kayarak</b> gittiği için gözün takip ettiği şey
 * doğrudan sebep-sonuç ilişkisi olur: "offset bir bit büyüdü, index bir bit
 * küçüldü". Sunumda anlatılacak cümle ekranda kendiliğinden canlanır.
 */
public class AddressBreakdownPanel extends JPanel {

    private static final int BAR_HEIGHT = 52;
    private static final int ADDRESS_ROW = 22;
    private static final int RULER_GAP = 14;
    private static final int EXPLANATION_ROWS = 36;

    private CacheConfig config;
    private DecodedAddress decoded;

    /** Ekranda görünen bit payları — gerçek değerlere doğru animasyonla gider. */
    private double shownTagBits;
    private double shownIndexBits;
    private double shownOffsetBits;

    private Timer animator;

    public AddressBreakdownPanel() {
        setBackground(UiTheme.CARD_BG);
        setOpaque(true);
        setBorder(UiTheme.titledBorder("Adres Ayrıştırma (32 bit)"));
    }

    /**
     * Yükseklik, çerçevenin kendi boşluklarıyla birlikte hesaplanır.
     *
     * <p>Sabit bir {@code setPreferredSize} çağrısı kullanılmıyor: kart çerçevesinin
     * üst boşluğu değiştiğinde alttaki açıklama satırı sessizce kırpılırdı.
     */
    @Override
    public Dimension getPreferredSize() {
        Insets insets = getInsets();
        int height = insets.top + insets.bottom
                + ADDRESS_ROW + RULER_GAP + BAR_HEIGHT + EXPLANATION_ROWS;
        return new Dimension(620, height);
    }

    /** Gösterilecek yapılandırmayı ayarlar (adres henüz yoksa örnek adres kullanılır). */
    public void setConfig(CacheConfig config) {
        boolean first = this.config == null;
        this.config = config;

        if (first) {
            shownTagBits = config.tagBits();
            shownIndexBits = config.indexBits();
            shownOffsetBits = config.offsetBits();
            repaint();
        } else {
            animateTo(config);
        }
    }

    /** İşlenmekte olan adresi gösterir. */
    public void setDecodedAddress(DecodedAddress decoded) {
        this.decoded = decoded;
        repaint();
    }

    /** Bit paylarını yeni yapılandırmaya doğru yumuşatarak taşır. */
    private void animateTo(CacheConfig target) {
        Anim.stop(animator);

        double fromTag = shownTagBits;
        double fromIndex = shownIndexBits;
        double fromOffset = shownOffsetBits;

        animator = Anim.tween(320, progress -> {
            shownTagBits = fromTag + (target.tagBits() - fromTag) * progress;
            shownIndexBits = fromIndex + (target.indexBits() - fromIndex) * progress;
            shownOffsetBits = fromOffset + (target.offsetBits() - fromOffset) * progress;
            repaint();
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (config == null) {
            return;
        }

        Graphics2D g2 = UiTheme.smooth(g);

        Insets insets = getInsets();
        int x0 = insets.left;
        int width = getWidth() - insets.left - insets.right;
        int barY = insets.top + ADDRESS_ROW + RULER_GAP;

        drawAddressLabel(g2, x0, insets.top);
        drawRuler(g2, x0, insets.top + ADDRESS_ROW + 2, width);

        double totalBits = shownTagBits + shownIndexBits + shownOffsetBits;
        if (totalBits <= 0) {
            g2.dispose();
            return;
        }

        // Bloklar bit genişlikleriyle orantılı; ama çok dar bloklar okunamaz olduğu
        // için her birine asgari genişlik verilir ve fazlalık en geniş bloktan
        // (tag) kısılır.
        int gap = 4;
        int usable = width - 2 * gap;
        int minWidth = 66;

        int tagWidth = Math.max(minWidth, (int) Math.round(usable * shownTagBits / totalBits));
        int indexWidth = Math.max(minWidth, (int) Math.round(usable * shownIndexBits / totalBits));
        int offsetWidth = Math.max(minWidth, (int) Math.round(usable * shownOffsetBits / totalBits));

        int overflow = tagWidth + indexWidth + offsetWidth - usable;
        if (overflow > 0) {
            tagWidth = Math.max(minWidth / 2, tagWidth - overflow);
        }

        int x = x0;
        x = drawSegment(g2, x, barY, tagWidth, "TAG", config.tagBits(),
                decoded == null ? null : String.format("0x%X", decoded.tag()), UiTheme.TAG_COLOR);
        x += gap;
        x = drawSegment(g2, x, barY, indexWidth, "INDEX", config.indexBits(),
                decoded == null ? null : Integer.toString(decoded.setIndex()), UiTheme.INDEX_COLOR);
        x += gap;
        drawSegment(g2, x, barY, offsetWidth, "OFFSET", config.offsetBits(),
                decoded == null ? null : Integer.toString(decoded.blockOffset()), UiTheme.OFFSET_COLOR);

        drawExplanation(g2, x0, barY + BAR_HEIGHT + 17);

        g2.dispose();
    }

    /** Üstte gösterilen ham adres. */
    private void drawAddressLabel(Graphics2D g2, int x, int y) {
        g2.setFont(UiTheme.MONO_BOLD);
        g2.setColor(decoded == null ? UiTheme.TEXT_MUTED : UiTheme.TEXT);
        String text = decoded == null
                ? "(adres bekleniyor)"
                : String.format("0x%08X", decoded.address());
        g2.drawString(text, x, y + 16);

        if (decoded != null) {
            // İkilik gösterim: hocanın "bu bitler nerede?" sorusuna doğrudan cevap.
            g2.setFont(UiTheme.MONO_SMALL);
            g2.setColor(UiTheme.TEXT_MUTED);
            g2.drawString(groupBinary(decoded.address()), x + 112, y + 16);
        }
    }

    /** 32 biti dörtlü gruplar hâlinde yazar — gözle saymayı kolaylaştırır. */
    private static String groupBinary(long address) {
        String bits = String.format("%32s", Long.toBinaryString(address & 0xFFFFFFFFL))
                .replace(' ', '0');
        StringBuilder sb = new StringBuilder(40);
        for (int i = 0; i < 32; i += 4) {
            if (i > 0) {
                sb.append(' ');
            }
            sb.append(bits, i, i + 4);
        }
        return sb.toString();
    }

    /** Bit numarası cetveli — soldaki bit 31, sağdaki bit 0. */
    private void drawRuler(Graphics2D g2, int x, int y, int width) {
        g2.setFont(UiTheme.TINY);
        g2.setColor(UiTheme.TEXT_MUTED);
        g2.drawString("bit 31", x, y + 9);

        String right = "bit 0";
        int rightWidth = g2.getFontMetrics().stringWidth(right);
        g2.drawString(right, x + width - rightWidth, y + 9);

        g2.setColor(UiTheme.BORDER);
        g2.drawLine(x + 40, y + 5, x + width - rightWidth - 8, y + 5);
    }

    /**
     * Tek bir alanı çizer.
     *
     * @return bir sonraki alanın başlayacağı x konumu
     */
    private int drawSegment(Graphics2D g2, int x, int y, int width,
                            String name, int bits, String value, Color color) {
        if (width <= 0) {
            return x;
        }

        // Hafif dikey gradyan: düz renkten daha derin görünür ama okunurluğu bozmaz.
        g2.setPaint(UiTheme.verticalGradient(y, BAR_HEIGHT,
                UiTheme.lerp(color, Color.WHITE, 0.12), color));
        g2.fillRoundRect(x, y, width, BAR_HEIGHT, 10, 10);

        g2.setColor(UiTheme.lerp(color, Color.BLACK, 0.2));
        g2.drawRoundRect(x, y, width, BAR_HEIGHT, 10, 10);

        Color textColor = UiTheme.readableTextOn(color);

        // Üst satır: alan adı ve bit sayısı
        g2.setColor(UiTheme.alpha(textColor, 210));
        g2.setFont(UiTheme.TINY);
        drawCentered(g2, name + " · " + bits + " bit", x, y + 19, width);

        // Alt satır: o anki değer
        if (value != null) {
            g2.setColor(textColor);
            g2.setFont(UiTheme.MONO_BOLD);
            drawCentered(g2, value, x, y + 41, width);
        }

        return x + width;
    }

    /** Alt açıklama satırı — hangi alanın ne işe yaradığı. */
    private void drawExplanation(Graphics2D g2, int x, int y) {
        g2.setFont(UiTheme.SMALL);
        g2.setColor(UiTheme.TEXT_MUTED);
        g2.drawString("TAG: sette doğru blok mu?     "
                + "INDEX: hangi set?     "
                + "OFFSET: blok içinde kaçıncı bayt?", x, y);

        if (config != null) {
            g2.setFont(UiTheme.SMALL);
            g2.setColor(UiTheme.TEXT);
            g2.drawString(String.format(
                            "%,d set × %d way = %,d satır   ·   tag belleği yükü: %.2f KB",
                            config.setCount(), config.associativity(), config.lineCount(),
                            config.tagOverheadBytes() / 1024.0),
                    x, y + 17);
        }
    }

    private void drawCentered(Graphics2D g2, String text, int x, int baselineY, int width) {
        int textWidth = g2.getFontMetrics().stringWidth(text);
        if (textWidth > width - 6) {
            return; // sığmıyorsa hiç yazma, taşma olmasın
        }
        g2.drawString(text, x + (width - textWidth) / 2, baselineY);
    }
}
