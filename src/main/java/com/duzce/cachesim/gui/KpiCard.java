package com.duzce.cachesim.gui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.util.function.DoubleFunction;
import javax.swing.JPanel;
import javax.swing.Timer;

/**
 * Tek bir sayıyı büyük ve okunur gösteren gösterge kartı.
 *
 * <pre>
 *   ╭──────────────────╮
 *   │ ▔▔▔▔ (renk şeridi)
 *   │ HIT ORANI        │  ← küçük başlık
 *   │ %94,20           │  ← büyük rakam (sayarak değişir)
 *   │ 12.847 erişim    │  ← isteğe bağlı alt not
 *   ╰──────────────────╯
 * </pre>
 *
 * <h2>Neden rakam "sayarak" değişiyor?</h2>
 * Değer bir anda %0'dan %94'e sıçrarsa göz değişimi kaçırır; ekranda sadece
 * farklı bir sayı belirir. Rakam hedefe doğru sayarak gittiğinde ise değişimin
 * <i>kendisi</i> görünür hâle gelir. "Sonuna Kadar" düğmesine basıldığında
 * simülasyon anında biter ama göstergeler yaklaşık yarım saniye sayar; sunumda
 * anlatılan cümlenin ekrandaki karşılığı budur.
 *
 * <p>Animasyon yalnızca gösterimi ilgilendirir — kartın gösterdiği sayı her
 * zaman simülasyondan gelen gerçek değerdir, geçiş bitince tam olarak ona oturur.
 */
public class KpiCard extends JPanel {

    private final String caption;
    private final Color accent;
    private final DoubleFunction<String> formatter;

    private double shownValue;
    private double targetValue;
    private String note = "";

    private Timer animator;

    /**
     * @param caption   üstteki küçük başlık
     * @param accent    kartın kimlik rengi (üst şerit ve rakam)
     * @param formatter sayıyı ekrana yazılacak metne çevirir
     */
    public KpiCard(String caption, Color accent, DoubleFunction<String> formatter) {
        this.caption = caption;
        this.accent = accent;
        this.formatter = formatter;

        setOpaque(false);
        setPreferredSize(new Dimension(132, 82));
    }

    /** Sayıyı yeni değere doğru sayarak günceller. */
    public void setValue(double value) {
        if (Math.abs(value - targetValue) < 1e-9) {
            return;
        }
        targetValue = value;

        Anim.stop(animator);
        double from = shownValue;
        animator = Anim.tween(420, progress -> {
            shownValue = from + (targetValue - from) * progress;
            repaint();
        });
    }

    /** Sayıyı animasyonsuz ayarlar — sıfırlamalarda kullanılır. */
    public void setValueImmediately(double value) {
        Anim.stop(animator);
        targetValue = value;
        shownValue = value;
        repaint();
    }

    /** Rakamın altındaki küçük açıklama satırı. */
    public void setNote(String note) {
        this.note = note == null ? "" : note;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = UiTheme.smooth(g);

        int width = getWidth();
        int height = getHeight();

        g2.setColor(UiTheme.CARD_BG);
        g2.fillRoundRect(0, 0, width - 1, height - 1, 12, 12);
        g2.setColor(UiTheme.BORDER);
        g2.drawRoundRect(0, 0, width - 1, height - 1, 12, 12);

        // Üstteki renk şeridi kartı bir bakışta tanıtır.
        g2.setColor(accent);
        g2.fillRoundRect(10, 9, Math.max(18, width / 4), 4, 4, 4);

        g2.setFont(UiTheme.CAPTION);
        g2.setColor(UiTheme.TEXT_MUTED);
        g2.drawString(caption, 10, 32);

        g2.setFont(UiTheme.KPI_NUMBER);
        g2.setColor(accent);
        String text = formatter.apply(shownValue);
        g2.drawString(text, 10, 62);

        if (!note.isEmpty()) {
            g2.setFont(UiTheme.TINY);
            g2.setColor(UiTheme.TEXT_MUTED);
            g2.drawString(note, 10, 76);
        }

        g2.dispose();
    }
}
