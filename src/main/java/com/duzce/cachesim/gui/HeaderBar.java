package com.duzce.cachesim.gui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import javax.swing.JPanel;
import javax.swing.Timer;

/**
 * Pencerenin en üstündeki marka şeridi ve canlı gösterge paneli.
 *
 * <pre>
 *  ┌──────────────────────────────────────────────────────────────────────┐
 *  │ ▣  GELİŞMİŞ CACHE SİMÜLATÖRÜ      ┌ L1 HIT ┐ ┌ AMAT ┐ ┌ İLERLEME ┐   │
 *  │    Düzce Üniversitesi · Bilg.Org. │ %94,20 │ │ 7,61 │ │ 12.847   │   │
 *  │▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░│
 *  └──────────────────────────────────────────────────────────────────────┘
 * </pre>
 *
 * <h2>Neden var?</h2>
 * Sunumda hoca ekrana baktığı ilk iki saniyede "bu ne programı?" sorusuna cevap
 * bulmalı. Ayrıca en çok sorulan iki sayı — <b>hit oranı</b> ve <b>AMAT</b> —
 * hangi sekmede olunursa olunsun sürekli görünür durur; bunlar için sekme
 * değiştirmek gerekmez.
 *
 * <h2>Alttaki çubuk</h2>
 * Trace'in ne kadarının işlendiğini gösterir ve hedef değerine <b>yumuşayarak</b>
 * ilerler. Sıçrayarak değil akarak dolması, "Sonuna Kadar" gibi tek hamlede biten
 * koşumlarda bile gözün hareketi yakalamasını sağlar.
 */
public class HeaderBar extends JPanel {

    private static final int HEIGHT = 74;
    private static final int PROGRESS_HEIGHT = 4;

    private double hitRate;
    private double amat;
    private long position;
    private long total;
    private String scenarioName = "";

    /** Ekranda görünen ilerleme — gerçek değere doğru her karede yaklaşır. */
    private double shownProgress;
    private double targetProgress;

    private final Timer progressAnimator;

    public HeaderBar() {
        setPreferredSize(new Dimension(100, HEIGHT));
        setOpaque(true);

        // Yumuşatma: her karede kalan mesafenin beşte biri kapatılır. Bu basit
        // kural sabit hızlı animasyondan daha doğal görünür — hızlı başlar,
        // hedefe yaklaşırken yavaşlar — ve süre hesabı tutmayı gerektirmez.
        //
        // Zamanlayıcı önce boş kurulup dinleyicisi sonra ekleniyor: dinleyicinin
        // içinden kendisini durdurabilmesi için değişkenin o satırda atanmış
        // olması gerekir.
        progressAnimator = new Timer(16, null);
        progressAnimator.addActionListener(e -> {
            double distance = targetProgress - shownProgress;
            if (Math.abs(distance) < 0.0005) {
                shownProgress = targetProgress;
                progressAnimator.stop();
            } else {
                shownProgress += distance * 0.2;
            }
            repaint();
        });
    }

    /**
     * Canlı göstergeleri günceller.
     *
     * <p>Değer gerçekten değişmediyse hiçbir şey yapılmaz: bu metot düzenli
     * aralıklarla çağrıldığı için, boşta beklerken saniyede on kez gereksiz
     * yeniden çizim istenmesini bu kontrol engeller.
     */
    public void setStats(double hitRate, double amat, long position, long total) {
        if (position == this.position && total == this.total
                && hitRate == this.hitRate && amat == this.amat) {
            return;
        }

        this.hitRate = hitRate;
        this.amat = amat;
        this.position = position;
        this.total = total;

        targetProgress = total > 0 ? Math.min(1.0, position / (double) total) : 0;
        if (!progressAnimator.isRunning() && Math.abs(targetProgress - shownProgress) > 0.0005) {
            progressAnimator.start();
        }
        repaint();
    }

    /** Seçili senaryonun adını gösterir (boş olabilir). */
    public void setScenarioName(String name) {
        this.scenarioName = name == null ? "" : name;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = UiTheme.smooth(g);

        int width = getWidth();
        int height = getHeight();

        g2.setPaint(UiTheme.horizontalGradient(0, width, UiTheme.HEADER_FROM, UiTheme.HEADER_TO));
        g2.fillRect(0, 0, width, height);

        drawLogo(g2, 16, 15);
        drawTitles(g2, 62);
        drawChips(g2, width);
        drawProgress(g2, width, height);

        g2.dispose();
    }

    /** Sol üstteki küçük amblem: üst üste binmiş üç cache satırı. */
    private void drawLogo(Graphics2D g2, int x, int y) {
        g2.setColor(UiTheme.alpha(Color.WHITE, 28));
        g2.fillRoundRect(x, y, 34, 34, 10, 10);

        g2.setColor(new Color(0x60, 0xA5, 0xFA));
        g2.fillRoundRect(x + 7, y + 8, 20, 5, 3, 3);
        g2.setColor(new Color(0x93, 0xC5, 0xFD));
        g2.fillRoundRect(x + 7, y + 15, 20, 5, 3, 3);
        g2.setColor(UiTheme.alpha(Color.WHITE, 120));
        g2.fillRoundRect(x + 7, y + 22, 12, 5, 3, 3);
    }

    private void drawTitles(Graphics2D g2, int x) {
        g2.setFont(UiTheme.DISPLAY);
        g2.setColor(Color.WHITE);
        g2.drawString("Gelişmiş Cache Simülatörü", x, 33);

        g2.setFont(UiTheme.SMALL);
        g2.setColor(new Color(0x93, 0xC5, 0xFD));
        String subtitle = "Düzce Üniversitesi · Bilgisayar Organizasyonu";
        if (!scenarioName.isEmpty()) {
            subtitle += "   ·   Senaryo: " + scenarioName;
        }
        g2.drawString(subtitle, x, 52);
    }

    /**
     * Sağdaki canlı rozetler.
     *
     * <p>Sağdan sola dizilir: pencere daraldığında en soldaki rozet kırpılır,
     * en önemli sayı (hit oranı) en sağda kalır.
     */
    private void drawChips(Graphics2D g2, int width) {
        int x = width - 16;

        x = drawChip(g2, x, "L1 HIT ORANI", String.format("%%%.2f", hitRate * 100),
                new Color(0x4A, 0xDE, 0x80));
        x = drawChip(g2, x, "AMAT", String.format("%.2f çv", amat),
                new Color(0x93, 0xC5, 0xFD));
        drawChip(g2, x, "ERİŞİM", String.format("%,d / %,d", position, total),
                new Color(0xFD, 0xBA, 0x74));
    }

    /**
     * Tek bir rozeti sağa yaslayarak çizer.
     *
     * @return bir sonraki rozetin sağ kenarı
     */
    private int drawChip(Graphics2D g2, int rightEdge, String caption, String value, Color valueColor) {
        g2.setFont(UiTheme.MONO_BOLD);
        FontMetrics valueMetrics = g2.getFontMetrics();
        int valueWidth = valueMetrics.stringWidth(value);

        g2.setFont(UiTheme.CAPTION);
        int captionWidth = g2.getFontMetrics().stringWidth(caption);

        int chipWidth = Math.max(valueWidth, captionWidth) + 24;
        int chipHeight = 46;
        int x = rightEdge - chipWidth;
        int y = 14;

        g2.setColor(UiTheme.alpha(Color.WHITE, 22));
        g2.fillRoundRect(x, y, chipWidth, chipHeight, 10, 10);
        g2.setColor(UiTheme.alpha(Color.WHITE, 40));
        g2.drawRoundRect(x, y, chipWidth, chipHeight, 10, 10);

        g2.setFont(UiTheme.CAPTION);
        g2.setColor(new Color(0xCB, 0xD5, 0xE1));
        g2.drawString(caption, x + (chipWidth - captionWidth) / 2, y + 16);

        g2.setFont(UiTheme.MONO_BOLD);
        g2.setColor(valueColor);
        g2.drawString(value, x + (chipWidth - valueWidth) / 2, y + 36);

        return x - 8;
    }

    /** En alttaki ince ilerleme çubuğu. */
    private void drawProgress(Graphics2D g2, int width, int height) {
        int y = height - PROGRESS_HEIGHT;

        g2.setColor(UiTheme.alpha(Color.WHITE, 25));
        g2.fillRect(0, y, width, PROGRESS_HEIGHT);

        int filled = (int) Math.round(width * shownProgress);
        if (filled > 0) {
            g2.setPaint(UiTheme.horizontalGradient(0, Math.max(filled, 1),
                    new Color(0x38, 0xBD, 0xF8), new Color(0x4A, 0xDE, 0x80)));
            g2.fillRect(0, y, filled, PROGRESS_HEIGHT);
        }
    }
}
