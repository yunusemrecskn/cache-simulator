package com.duzce.cachesim.gui;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Timer;

/**
 * Pencerenin üstündeki hazır senaryo şeridi.
 *
 * <p>Sunum bu butonlar üzerinden yürür. Beş dakikada ayarlarla uğraşmak yerine
 * üç butona basılır ve her biri kendi hikâyesini anlatır.
 *
 * <p>Butonlar Swing'in standart butonları değil, elle çizilen "pill" biçimli
 * düğmelerdir: fare üzerine geldiğinde renk <b>yumuşayarak</b> koyulaşır.
 * Bu tür geri bildirim, tıklanabilir olanı tıklanamayandan ayırır — sunumda
 * hocanın "buraya basabilir miyim?" diye sormasına gerek kalmaz.
 */
public class ScenarioBar extends JPanel {

    public ScenarioBar(Consumer<Scenario> onScenarioSelected) {
        setLayout(new FlowLayout(FlowLayout.LEFT, 7, 9));
        setBackground(UiTheme.CARD_BG);
        setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.BORDER));

        JLabel title = new JLabel("HAZIR SENARYOLAR");
        title.setFont(UiTheme.TINY);
        title.setForeground(UiTheme.TEXT_MUTED);
        title.setBorder(UiTheme.padding(0, 6, 0, 4));
        add(title);

        for (Scenario scenario : Scenario.values()) {
            add(new ScenarioButton(scenario, onScenarioSelected));
        }
    }

    /**
     * Tek bir senaryo düğmesi.
     *
     * <p>Her senaryoya sabit bir renk atanır ve düğmenin solundaki nokta o rengi
     * taşır. Böylece hoca ikinci kez aynı senaryoya dönmek istediğinde yazıyı
     * okumadan rengi hatırlayabilir.
     */
    private static final class ScenarioButton extends JButton {

        private static final Color[] DOT_COLORS = {
                new Color(0xDC, 0x26, 0x26), // çakışma  — kırmızı
                new Color(0xEA, 0x58, 0x0C), // naive    — turuncu
                new Color(0x16, 0xA3, 0x4A), // tiled    — yeşil
                new Color(0x0E, 0xA5, 0xE9), // write    — camgöbeği
                new Color(0x7C, 0x3A, 0xED), // prefetch — mor
                new Color(0xCA, 0x8A, 0x04), // politika — hardal
                new Color(0xBE, 0x18, 0x5D), // 2^n      — fuşya
        };

        private final Color dotColor;

        /** 0 = normal, 1 = fare üzerinde. Aradaki değerler animasyon karesidir. */
        private double hover;
        private Timer hoverAnimator;
        private boolean pressed;

        ScenarioButton(Scenario scenario, Consumer<Scenario> onSelected) {
            super(scenario.shortName());

            this.dotColor = DOT_COLORS[scenario.ordinal() % DOT_COLORS.length];

            setFont(UiTheme.SMALL_BOLD);
            setFocusPainted(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText("<html><body style='width:380px'>"
                    + "<b>" + scenario.turkishName() + "</b><br><br>"
                    + scenario.explanation().replace("\n\n", "<br><br>").replace("\n", " ")
                    + "</body></html>");

            int width = getFontMetrics(UiTheme.SMALL_BOLD).stringWidth(scenario.shortName()) + 44;
            setPreferredSize(new Dimension(width, 34));

            addActionListener(e -> onSelected.accept(scenario));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    animateHoverTo(1);
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    animateHoverTo(0);
                }

                @Override
                public void mousePressed(MouseEvent e) {
                    pressed = true;
                    repaint();
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    pressed = false;
                    repaint();
                }
            });
        }

        /**
         * Vurgu değerini hedefe doğru yumuşatarak taşır.
         *
         * <p>Fare hızla birkaç düğmenin üzerinden geçtiğinde birden çok
         * zamanlayıcı birikmesin diye önceki animasyon durdurulur.
         */
        private void animateHoverTo(double target) {
            Anim.stop(hoverAnimator);
            double from = hover;
            hoverAnimator = Anim.tween(140, progress -> {
                hover = from + (target - from) * progress;
                repaint();
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = UiTheme.smooth(g);

            int width = getWidth();
            int height = getHeight();
            int arc = height;

            Color fill = UiTheme.lerp(new Color(0xF8, 0xFA, 0xFC), UiTheme.PRIMARY_LIGHT, hover);
            Color line = UiTheme.lerp(UiTheme.BORDER, UiTheme.PRIMARY, hover);
            if (pressed) {
                fill = UiTheme.lerp(fill, UiTheme.PRIMARY_LIGHT, 0.6);
            }

            g2.setColor(fill);
            g2.fillRoundRect(0, 0, width - 1, height - 1, arc, arc);
            g2.setColor(line);
            g2.drawRoundRect(0, 0, width - 1, height - 1, arc, arc);

            g2.setColor(dotColor);
            g2.fillOval(13, height / 2 - 4, 8, 8);

            g2.setFont(getFont());
            g2.setColor(UiTheme.lerp(UiTheme.TEXT, UiTheme.PRIMARY_DARK, hover));
            int textY = (height + g2.getFontMetrics().getAscent()) / 2 - 2;
            g2.drawString(getText(), 28, textY);

            g2.dispose();
        }
    }
}
