package com.duzce.cachesim.gui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import javax.swing.BorderFactory;
import javax.swing.UIManager;
import javax.swing.border.Border;

/**
 * Arayüzün ortak renk, yazı tipi ve kenarlık tanımları — projenin tasarım sistemi.
 *
 * <p>Tek yerde toplanmasının sebebi tutarlılık: aynı kavram arayüzün her yerinde
 * aynı renkle gösterilirse, hoca beş dakikalık sunumda renkleri öğrenmek zorunda
 * kalmaz — yeşil hep hit, kırmızı hep miss demektir.
 *
 * <h2>Neden bu palet?</h2>
 * Renkler bir projeksiyon perdesinde okunacak varsayımıyla seçildi:
 * <ul>
 *   <li><b>Açık zemin.</b> Koyu temalar ekranda şık durur ama aydınlık bir
 *       sınıfta projeksiyonla soluklaşır. Zemin açık, vurgular koyu.</li>
 *   <li><b>Anlam renkleri doygun.</b> Yeşil/kırmızı/turuncu/mor birbirinden
 *       uzak tonlarda; renk körlüğü olan biri için de parlaklıkları farklı.</li>
 *   <li><b>Tek vurgu rengi.</b> Lacivert-mavi ({@link #PRIMARY}) yalnızca
 *       "burası önemli" demek için kullanılır; her yerde kullanılan bir renk
 *       hiçbir şeyi vurgulamaz.</li>
 * </ul>
 */
public final class UiTheme {

    private UiTheme() {
    }

    // --- Marka renkleri -----------------------------------------------------

    /** Ana vurgu rengi — seçili sekme, birincil buton, başlık şeridi. */
    public static final Color PRIMARY = new Color(0x25, 0x63, 0xEB);
    public static final Color PRIMARY_DARK = new Color(0x1E, 0x40, 0xAF);
    public static final Color PRIMARY_LIGHT = new Color(0xDB, 0xEA, 0xFE);

    /** Başlık şeridinin gradyanı: koyu lacivertten indigoya. */
    public static final Color HEADER_FROM = new Color(0x0F, 0x17, 0x2A);
    public static final Color HEADER_TO = new Color(0x1E, 0x3A, 0x8A);

    // --- Sonuç renkleri (her yerde aynı anlam) ------------------------------

    /** Hit — yeşil. */
    public static final Color HIT = new Color(0x15, 0x80, 0x3D);
    public static final Color HIT_LIGHT = new Color(0xDC, 0xFC, 0xE7);

    /** Miss — kırmızı. */
    public static final Color MISS = new Color(0xB9, 0x1C, 0x1C);
    public static final Color MISS_LIGHT = new Color(0xFE, 0xE2, 0xE2);

    /** Atılan satır — turuncu. */
    public static final Color EVICTION = new Color(0xC2, 0x41, 0x0C);
    public static final Color EVICTION_LIGHT = new Color(0xFF, 0xED, 0xD5);

    /** Prefetch ile gelen satır — mor. */
    public static final Color PREFETCH = new Color(0x6D, 0x28, 0xD9);
    public static final Color PREFETCH_LIGHT = new Color(0xED, 0xE9, 0xFE);

    // --- Adres ayrıştırma çubuğu renkleri -----------------------------------

    public static final Color TAG_COLOR = new Color(0x1D, 0x4E, 0xD8);
    public static final Color INDEX_COLOR = new Color(0xC2, 0x41, 0x0C);
    public static final Color OFFSET_COLOR = new Color(0x15, 0x80, 0x3D);

    // --- Genel yüzeyler -----------------------------------------------------

    /** Pencerenin zemini — kartlar bunun üstünde yüzer. */
    public static final Color PANEL_BG = new Color(0xF1, 0xF5, 0xF9);
    /** Kart yüzeyi. */
    public static final Color CARD_BG = Color.WHITE;
    /** Kart çerçevesi ve ayırıcı çizgiler. */
    public static final Color BORDER = new Color(0xE2, 0xE8, 0xF0);
    public static final Color GRID_LINE = new Color(0xCB, 0xD5, 0xE1);
    public static final Color EMPTY_LINE = new Color(0xF1, 0xF5, 0xF9);
    public static final Color TEXT = new Color(0x0F, 0x17, 0x2A);
    public static final Color TEXT_MUTED = new Color(0x64, 0x74, 0x8B);
    public static final Color DIRTY_MARK = new Color(0xD8, 0x43, 0x15);

    // --- Yazı tipleri -------------------------------------------------------

    /**
     * Arayüz yazı tipi ailesi.
     *
     * <p>Windows'ta Segoe UI kullanılır; başka bir sistemde kurulu değilse
     * Swing'in genel sans-serif ailesine düşülür. Sabit bir isim yazıp
     * "kurulu değilse" durumunu düşünmemek, yazının başka makinede bozuk
     * görünmesine yol açardı.
     */
    private static final String UI_FAMILY = pickFamily("Segoe UI", "Inter", "Roboto");
    private static final String MONO_FAMILY = pickFamily("Cascadia Mono", "Consolas", Font.MONOSPACED);

    public static final Font DISPLAY = new Font(UI_FAMILY, Font.BOLD, 20);
    public static final Font TITLE = new Font(UI_FAMILY, Font.BOLD, 15);
    public static final Font SUBTITLE = new Font(UI_FAMILY, Font.BOLD, 13);
    public static final Font BODY = new Font(UI_FAMILY, Font.PLAIN, 13);
    public static final Font SMALL = new Font(UI_FAMILY, Font.PLAIN, 12);
    public static final Font SMALL_BOLD = new Font(UI_FAMILY, Font.BOLD, 12);
    public static final Font TINY = new Font(UI_FAMILY, Font.PLAIN, 11);

    /**
     * Büyük harfli küçük başlıklar için harf aralığı açılmış yazı tipi.
     *
     * <p>"HIT ORANI" gibi tümü büyük harf yazılan etiketler 11 punto normal
     * aralıkla sıkışık görünür; kelimeler arasındaki boşluk neredeyse kaybolur
     * ("HITORANI" gibi okunur). Harf aralığını biraz açmak hem bu sorunu
     * çözer hem de küçük başlıkların gövde metninden ayrışmasını sağlar.
     */
    public static final Font CAPTION = TINY.deriveFont(
            java.util.Map.of(java.awt.font.TextAttribute.TRACKING, 0.09f));

    /** Adres, etiket ve sayılar için eşit genişlikli yazı tipi. */
    public static final Font MONO = new Font(MONO_FAMILY, Font.PLAIN, 13);
    public static final Font MONO_SMALL = new Font(MONO_FAMILY, Font.PLAIN, 12);
    public static final Font MONO_BOLD = new Font(MONO_FAMILY, Font.BOLD, 14);
    public static final Font BIG_NUMBER = new Font(UI_FAMILY, Font.BOLD, 28);
    /** KPI kartlarındaki dev rakam. */
    public static final Font KPI_NUMBER = new Font(UI_FAMILY, Font.BOLD, 26);

    private static String pickFamily(String... candidates) {
        java.util.Set<String> installed = new java.util.HashSet<>(java.util.Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String candidate : candidates) {
            if (installed.contains(candidate)) {
                return candidate;
            }
        }
        return candidates[candidates.length - 1];
    }

    // --- Look and Feel ------------------------------------------------------

    /**
     * Swing'in genel görünüm ayarlarını projenin paletine çeker.
     *
     * <p>FlatLaf kurulduktan <b>sonra</b> çağrılmalıdır: buradaki anahtarların
     * bir kısmı (yuvarlatma yarıçapları, sekme yüksekliği) yalnızca FlatLaf
     * tarafından okunur, diğer görünümlerde sessizce yok sayılır. Bu yüzden
     * FlatLaf yüklenemese bile bu metodun çağrılması zararsızdır.
     */
    public static void installDefaults() {
        UIManager.put("Component.arc", 10);
        UIManager.put("Button.arc", 18);
        UIManager.put("ProgressBar.arc", 10);
        UIManager.put("TextComponent.arc", 8);
        UIManager.put("ScrollBar.thumbArc", 10);
        UIManager.put("ScrollBar.thumbInsets", new Insets(2, 2, 2, 2));
        UIManager.put("ScrollBar.width", 12);

        UIManager.put("Component.focusWidth", 1);
        UIManager.put("Component.innerFocusWidth", 1);
        UIManager.put("Component.focusColor", PRIMARY);
        UIManager.put("Component.borderColor", GRID_LINE);

        UIManager.put("Panel.background", PANEL_BG);
        UIManager.put("Table.background", CARD_BG);
        UIManager.put("Table.gridColor", BORDER);
        UIManager.put("TableHeader.background", new Color(0xF8, 0xFA, 0xFC));
        UIManager.put("TableHeader.separatorColor", BORDER);
        UIManager.put("TableHeader.bottomSeparatorColor", GRID_LINE);

        // Sekmeler: alt çizgi vurgulu, yüksek ve okunur.
        UIManager.put("TabbedPane.tabHeight", 40);
        UIManager.put("TabbedPane.selectedBackground", CARD_BG);
        UIManager.put("TabbedPane.underlineColor", PRIMARY);
        UIManager.put("TabbedPane.inactiveUnderlineColor", PRIMARY_LIGHT);
        UIManager.put("TabbedPane.tabSelectionHeight", 3);
        UIManager.put("TabbedPane.contentAreaColor", BORDER);
        UIManager.put("TabbedPane.showTabSeparators", Boolean.FALSE);
        // Sekme yazı tipi de ezilmiyor — yukarıdaki kırpılma gerekçesinin
        // aynısı sekme başlıkları için de geçerli.

        // Standart Swing bileşenlerinin yazı tipine KASTEN dokunulmuyor.
        //
        // Denendi ve geri alındı: "defaultFont" (ya da "Button.font",
        // "CheckBox.font" gibi tek tek anahtarlar) ayarlandığında bileşenler
        // yerleşim ölçüsünü bir yazı tipiyle, çizimi başka bir yazı tipiyle
        // yapıyor ve metnin son harfi kırpılıyordu:
        //   "Sadece MISS'lerde dur"    → "Sadece MISS'lerde du"
        //   "Değiştirilecek değişken:" → "Değiştirilecek değişke"
        // FlatLaf'ın kendi yazı tipi (Segoe UI) zaten modern ve tutarlı; onu
        // olduğu gibi bırakmak bu hata sınıfını tamamen ortadan kaldırıyor.
        //
        // UiTheme'deki yazı tipleri ise kendi çizdiğimiz bileşenlerde (KpiCard,
        // HeaderBar, OutcomeBadge, ızgara, adres çubuğu) kullanılır — orada
        // ölçüyü de çizimi de biz yaptığımız için böyle bir uyumsuzluk oluşmaz.
        UIManager.put("ToolTip.font", SMALL);

        UIManager.put("ProgressBar.selectionForeground", Color.WHITE);
        UIManager.put("ProgressBar.foreground", PRIMARY);
    }

    // --- Kenarlıklar --------------------------------------------------------

    /**
     * Başlıklı kart çerçevesi — panelleri gruplamak için.
     *
     * <p>İsmi geriye dönük uyumluluk için korundu; artık klasik Swing
     * "titled border"ı yerine yuvarlak köşeli bir kart çizer.
     */
    public static Border titledBorder(String title) {
        return new CardBorder(title);
    }

    /** Başlıksız kart çerçevesi. */
    public static Border card() {
        return new CardBorder(null);
    }

    /** İçeriden boşluk veren sade çerçeve. */
    public static Border padding(int top, int left, int bottom, int right) {
        return BorderFactory.createEmptyBorder(top, left, bottom, right);
    }

    /**
     * Yuvarlak köşeli kart çerçevesi.
     *
     * <h2>Zemini kim boyuyor?</h2>
     * Çerçeve, bileşen <b>saydamsa</b> ({@code isOpaque() == false}) kartın beyaz
     * zeminini kendisi doldurur. Bileşen zaten opaksa dolgu yapılmaz — çünkü
     * o bileşen kendi zeminini (ve bazen kendi çizimini) zaten boyamıştır;
     * üstüne beyaz basmak çizimi silerdi. Swing çizim sırası bunu mümkün kılar:
     * {@code paintComponent → paintBorder → paintChildren}, yani burada
     * doldurulan zemin alt bileşenlerin <i>altında</i> kalır.
     */
    private static final class CardBorder implements Border {

        private static final int RADIUS = 12;
        private static final int TITLE_HEIGHT = 30;

        private final String title;

        CardBorder(String title) {
            this.title = title;
        }

        @Override
        public Insets getBorderInsets(Component c) {
            int top = title == null ? 12 : TITLE_HEIGHT;
            return new Insets(top, 12, 11, 12);
        }

        @Override
        public boolean isBorderOpaque() {
            return false;
        }

        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            RoundRectangle2D shape = new RoundRectangle2D.Float(
                    x + 0.5f, y + 0.5f, width - 1f, height - 1f, RADIUS, RADIUS);

            if (!c.isOpaque()) {
                g2.setColor(CARD_BG);
                g2.fill(shape);
            }

            g2.setColor(BORDER);
            g2.draw(shape);

            if (title != null) {
                // Başlığın solundaki kısa renkli çubuk: kartı bir başlıkla
                // etiketlemek yerine "burada bir bölüm başlıyor" hissi verir.
                g2.setColor(PRIMARY);
                g2.fillRoundRect(x + 12, y + 9, 3, 13, 3, 3);

                g2.setFont(SUBTITLE);
                g2.setColor(TEXT);
                g2.drawString(title, x + 21, y + 20);
            }

            g2.dispose();
        }
    }

    // --- Çizim yardımcıları -------------------------------------------------

    /** Bir rengin okunabilir metin rengini seçer (koyu zeminde beyaz, açıkta siyah). */
    public static Color readableTextOn(Color background) {
        double luminance = (0.299 * background.getRed()
                + 0.587 * background.getGreen()
                + 0.114 * background.getBlue()) / 255.0;
        return luminance > 0.6 ? Color.BLACK : Color.WHITE;
    }

    /** İki renk arasında {@code t} oranında karışım (0 → from, 1 → to). */
    public static Color lerp(Color from, Color to, double t) {
        double k = Math.max(0, Math.min(1, t));
        return new Color(
                (int) Math.round(from.getRed() + (to.getRed() - from.getRed()) * k),
                (int) Math.round(from.getGreen() + (to.getGreen() - from.getGreen()) * k),
                (int) Math.round(from.getBlue() + (to.getBlue() - from.getBlue()) * k));
    }

    /** Rengin saydamlaştırılmış hâli (0–255). */
    public static Color alpha(Color color, int value) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(),
                Math.max(0, Math.min(255, value)));
    }

    /** Dikey gradyan boyası — başlık şeridi ve rozetlerde kullanılır. */
    public static GradientPaint verticalGradient(int y, int height, Color from, Color to) {
        return new GradientPaint(0, y, from, 0, y + height, to);
    }

    /** Yatay gradyan boyası. */
    public static GradientPaint horizontalGradient(int x, int width, Color from, Color to) {
        return new GradientPaint(x, 0, from, x + width, 0, to);
    }

    /** Antialiasing açık bir Graphics2D kopyası döndürür (çağıran dispose etmeli). */
    public static Graphics2D smooth(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g2;
    }
}
