package com.duzce.cachesim.gui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import javax.swing.JPanel;
import javax.swing.Timer;

/**
 * Son erişimin sonucunu gösteren büyük rozet: <b>HIT</b> mi <b>MISS</b> mi?
 *
 * <pre>
 *   ╭─────────────────────────────────────────────╮
 *   │ ✔ L1 HIT · 4 çevrim                         │   yeşil
 *   ╰─────────────────────────────────────────────╯
 *   ╭─────────────────────────────────────────────╮
 *   │ ✘ L1 MISS → L2 karşıladı · çakışma · 16 çv  │   kırmızı
 *   ╰─────────────────────────────────────────────╯
 * </pre>
 *
 * <h2>Neden ayrı bir bileşen?</h2>
 * Sonuç daha önce renkli bir etiket metniydi. Sunumda projeksiyonla bakan biri
 * için renkli metin ile düz metin arasındaki fark zayıftır. Dolgulu bir rozet
 * uzaktan da okunur ve <b>her yeni sonuçta bir kez parlar</b>: rozetin çevresinde
 * kısa bir halka belirip söner. Böylece "Tek Adım"a basıldığında ekranda bir şey
 * olduğu belli olur — sayılar değişmiş olsa bile hareket görülmeden fark edilmez.
 */
public class OutcomeBadge extends JPanel {

    private static final int FLASH_MS = 380;

    private String text = "Simülasyon başlatılmadı";
    private Color accent = UiTheme.TEXT_MUTED;
    private boolean neutral = true;
    private boolean hit;

    private long flashStart;
    private final Timer flashTimer;

    public OutcomeBadge() {
        setOpaque(false);
        setPreferredSize(new Dimension(360, 38));

        flashTimer = new Timer(16, null);
        flashTimer.addActionListener(e -> {
            if (flashProgress() >= 1.0) {
                flashStart = 0;
                flashTimer.stop();
            }
            repaint();
        });
    }

    /**
     * Rozeti yeni sonuca göre günceller ve bir kez parlatır.
     *
     * @param text   rozetin üstünde yazacak metin
     * @param accent HIT için yeşil, MISS için kırmızı
     * @param hit    baştaki simge tik mi (hit) çarpı mı (miss) olsun
     */
    public void setOutcome(String text, Color accent, boolean hit) {
        this.text = text;
        this.accent = accent;
        this.hit = hit;
        this.neutral = false;

        flashStart = System.currentTimeMillis();
        if (!flashTimer.isRunning()) {
            flashTimer.start();
        }
        repaint();
    }

    /** Sonuç yokken gösterilen sakin hâl. */
    public void clear(String message) {
        this.text = message;
        this.accent = UiTheme.TEXT_MUTED;
        this.neutral = true;
        this.flashStart = 0;
        Anim.stop(flashTimer);
        repaint();
    }

    private double flashProgress() {
        if (flashStart == 0) {
            return 1.0;
        }
        return Math.min(1.0, (System.currentTimeMillis() - flashStart) / (double) FLASH_MS);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = UiTheme.smooth(g);

        int width = getWidth();
        int height = getHeight();
        int arc = height;

        double progress = flashProgress();

        if (neutral) {
            g2.setColor(new Color(0xF1, 0xF5, 0xF9));
            g2.fillRoundRect(0, 0, width - 1, height - 1, arc, arc);
            g2.setColor(UiTheme.BORDER);
            g2.drawRoundRect(0, 0, width - 1, height - 1, arc, arc);

            g2.setFont(UiTheme.SMALL);
            g2.setColor(UiTheme.TEXT_MUTED);
            g2.drawString(text, 16, height / 2 + 5);
            g2.dispose();
            return;
        }

        // Parlama: rozetin dışına doğru genişleyip sönen bir halka.
        if (progress < 1.0) {
            int grow = (int) Math.round(7 * progress);
            g2.setColor(UiTheme.alpha(accent, (int) Math.round(150 * (1 - progress))));
            g2.setStroke(new BasicStroke(2.5f));
            g2.drawRoundRect(-grow, -grow, width - 1 + 2 * grow, height - 1 + 2 * grow, arc, arc);
            g2.setStroke(new BasicStroke(1f));
        }

        // Dolgu: parlamanın başında biraz açık, sonunda tam renk.
        Color fill = UiTheme.lerp(UiTheme.lerp(accent, Color.WHITE, 0.35), accent,
                Anim.easeOutCubic(progress));
        g2.setPaint(UiTheme.verticalGradient(0, height,
                UiTheme.lerp(fill, Color.WHITE, 0.14), fill));
        g2.fillRoundRect(0, 0, width - 1, height - 1, arc, arc);

        g2.setColor(UiTheme.lerp(accent, Color.BLACK, 0.15));
        g2.drawRoundRect(0, 0, width - 1, height - 1, arc, arc);

        drawIcon(g2, 16, height / 2);

        g2.setFont(UiTheme.SUBTITLE);
        g2.setColor(Color.WHITE);
        g2.drawString(text, 40, height / 2 + 5);

        g2.dispose();
    }

    /**
     * Baştaki tik / çarpı simgesini çizer.
     *
     * <p>Simge bir <b>yazı tipi karakteri değil</b>, iki üç çizgiyle çizilmiş bir
     * şekildir. Sebebi somut: "✔" ve "✘" karakterleri Segoe UI'de yoktur ve
     * ekranda boş kutu olarak çıkarlar. Çizilen şekil hangi yazı tipi kurulu
     * olursa olsun aynı görünür — sunum bilgisayarı ne olursa olsun bozulmaz.
     */
    private void drawIcon(Graphics2D g2, int centerX, int centerY) {
        g2.setColor(UiTheme.alpha(Color.WHITE, 235));
        g2.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        if (hit) {
            // Tik: kısa aşağı iniş, uzun yukarı çıkış.
            g2.drawLine(centerX - 6, centerY, centerX - 2, centerY + 5);
            g2.drawLine(centerX - 2, centerY + 5, centerX + 7, centerY - 6);
        } else {
            g2.drawLine(centerX - 6, centerY - 6, centerX + 6, centerY + 6);
            g2.drawLine(centerX + 6, centerY - 6, centerX - 6, centerY + 6);
        }

        g2.setStroke(new BasicStroke(1f));
    }
}
