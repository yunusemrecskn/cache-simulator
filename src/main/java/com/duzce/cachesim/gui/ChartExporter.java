package com.duzce.cachesim.gui;

import com.duzce.cachesim.experiment.CsvExporter;
import com.duzce.cachesim.experiment.SimulationSummary;
import java.awt.Component;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.filechooser.FileNameExtensionFilter;
import org.jfree.chart.ChartUtils;
import org.jfree.chart.JFreeChart;

/**
 * Grafik ve tabloları dosyaya kaydetme yardımcıları.
 *
 * <p>Rapor yazarken en çok kullanılacak özellik budur: deney sekmesinde üretilen
 * grafik PNG olarak kaydedilip doğrudan rapora yapıştırılır, sayılar da CSV olarak
 * alınıp Excel'de tabloya çevrilir.
 */
public final class ChartExporter {

    /** Kaydedilen PNG'lerin çözünürlüğü — rapora yapıştırınca bulanık durmasın. */
    private static final int PNG_WIDTH = 1200;
    private static final int PNG_HEIGHT = 700;

    private ChartExporter() {
    }

    /** Grafiği PNG olarak kaydeder; kullanıcıya dosya seçtirir. */
    public static void savePng(Component parent, JFreeChart chart, String suggestedName) {
        File file = chooseSaveFile(parent, suggestedName + ".png", "PNG resim", "png");
        if (file == null) {
            return;
        }
        try {
            ChartUtils.saveChartAsPNG(file, chart, PNG_WIDTH, PNG_HEIGHT);
            showSuccess(parent, file);
        } catch (IOException e) {
            showError(parent, e);
        }
    }

    /** Sonuçları CSV olarak kaydeder; kullanıcıya dosya seçtirir. */
    public static void saveCsv(Component parent, List<SimulationSummary> results,
                               String suggestedName) {
        if (results == null || results.isEmpty()) {
            JOptionPane.showMessageDialog(parent,
                    "Kaydedilecek sonuç yok. Önce deneyi çalıştırın.",
                    "Boş sonuç", JOptionPane.WARNING_MESSAGE);
            return;
        }
        File file = chooseSaveFile(parent, suggestedName + ".csv", "CSV tablo", "csv");
        if (file == null) {
            return;
        }
        try {
            CsvExporter.export(results, Path.of(file.getAbsolutePath()));
            showSuccess(parent, file);
        } catch (IOException e) {
            showError(parent, e);
        }
    }

    private static File chooseSaveFile(Component parent, String defaultName,
                                       String description, String extension) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Kaydet");
        chooser.setSelectedFile(new File(defaultName));
        chooser.setFileFilter(new FileNameExtensionFilter(description, extension));

        if (chooser.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return null;
        }

        File file = chooser.getSelectedFile();
        // Locale.ROOT: Türkçe locale'de I -> ı dönüşümü uzantı karşılaştırmasını
        // bozabilir. "png"/"csv" içinde I yok, ama kural olarak locale'e bağlı
        // küçültme dosya adı işlerinde kullanılmamalı.
        if (!file.getName().toLowerCase(Locale.ROOT).endsWith("." + extension)) {
            file = new File(file.getAbsolutePath() + "." + extension);
        }

        if (file.exists()) {
            int answer = JOptionPane.showConfirmDialog(parent,
                    file.getName() + " zaten var. Üzerine yazılsın mı?",
                    "Dosya mevcut", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (answer != JOptionPane.YES_OPTION) {
                return null;
            }
        }
        return file;
    }

    private static void showSuccess(Component parent, File file) {
        JOptionPane.showMessageDialog(parent,
                "Kaydedildi:\n" + file.getAbsolutePath(),
                "Tamam", JOptionPane.INFORMATION_MESSAGE);
    }

    private static void showError(Component parent, Exception e) {
        JOptionPane.showMessageDialog(parent,
                "Kaydedilemedi:\n" + e.getMessage(),
                "Hata", JOptionPane.ERROR_MESSAGE);
    }
}
