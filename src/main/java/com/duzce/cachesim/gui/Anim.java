package com.duzce.cachesim.gui;

import java.util.function.DoubleConsumer;
import javax.swing.JComponent;
import javax.swing.Timer;

/**
 * Küçük animasyon yardımcısı — arayüzdeki tüm yumuşak geçişler buradan geçer.
 *
 * <h2>Neden ayrı bir sınıf?</h2>
 * Her panel kendi {@link Timer}'ını kurup kendi ilerleme hesabını yapsaydı aynı
 * kod beş yere dağılırdı. Daha önemlisi: Swing tek iş parçacıklıdır (EDT).
 * Animasyon başka bir iş parçacığından çizilirse arayüz rastgele bozulur.
 * {@code javax.swing.Timer} olayları EDT'de tetiklediği için burada tek bir
 * doğru yöntem sabitlenir ve her yerde o kullanılır.
 *
 * <h2>Animasyon neden simülasyonu yavaşlatmıyor?</h2>
 * Buradaki hiçbir şey simülasyon motorunu beklemez veya tetiklemez; yalnızca
 * çizim için kullanılan bir sayıyı 0'dan 1'e taşır. Toplu koşumlarda
 * ("Sonuna Kadar") animasyon zaten hiç başlatılmaz — o sırada arayüz
 * güncellemesi tamamen atlanır.
 */
public final class Anim {

    /** Saniyede ~60 kare. Daha sık tetiklemek gözle görülür bir fayda sağlamaz. */
    private static final int FRAME_MS = 16;

    private Anim() {
    }

    /**
     * 0'dan 1'e yumuşayan bir geçiş başlatır.
     *
     * @param durationMs geçiş süresi (ms)
     * @param onFrame    her karede çağrılır; parametre yumuşatılmış ilerleme (0–1)
     * @return çalışan zamanlayıcı — çağıran isterse erkenden durdurabilir
     */
    public static Timer tween(int durationMs, DoubleConsumer onFrame) {
        long start = System.currentTimeMillis();

        Timer timer = new Timer(FRAME_MS, null);
        timer.addActionListener(e -> {
            double raw = (System.currentTimeMillis() - start) / (double) durationMs;
            if (raw >= 1.0) {
                timer.stop();
                onFrame.accept(1.0);
            } else {
                onFrame.accept(easeOutCubic(raw));
            }
        });
        timer.setInitialDelay(0);
        timer.start();
        return timer;
    }

    /**
     * Bir bileşeni sürekli yeniden çizen zamanlayıcı kurar (çağıran durdurur).
     *
     * <p>Sürekli çalışan bir zamanlayıcı, pencere görünmese bile işlemci
     * harcar. Bu yüzden bileşen ekranda değilse kare atlanır.
     */
    public static Timer repaintLoop(JComponent component) {
        Timer timer = new Timer(FRAME_MS, e -> {
            if (component.isShowing()) {
                component.repaint();
            }
        });
        timer.start();
        return timer;
    }

    /** Sona doğru yavaşlayan yumuşatma — doğal bir "yerine oturma" hissi verir. */
    public static double easeOutCubic(double t) {
        double clamped = Math.max(0, Math.min(1, t));
        double inverse = 1 - clamped;
        return 1 - inverse * inverse * inverse;
    }

    /** Ortada hızlanıp iki uçta yavaşlayan yumuşatma. */
    public static double easeInOut(double t) {
        double clamped = Math.max(0, Math.min(1, t));
        return clamped < 0.5
                ? 4 * clamped * clamped * clamped
                : 1 - Math.pow(-2 * clamped + 2, 3) / 2;
    }

    /** Zamanlayıcıyı güvenle durdurur (null olabilir). */
    public static void stop(Timer timer) {
        if (timer != null && timer.isRunning()) {
            timer.stop();
        }
    }
}
