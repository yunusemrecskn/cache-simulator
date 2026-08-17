package com.duzce.cachesim.gui;

import com.duzce.cachesim.core.AccessResult;
import com.duzce.cachesim.core.HierarchyConfig;
import com.duzce.cachesim.core.Simulator;
import com.duzce.cachesim.trace.BenchmarkCatalog;
import com.duzce.cachesim.trace.TraceSource;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Arayüzün paylaşılan durumu — hangi yapılandırma, hangi trace, nerede kalındı.
 *
 * <p>Paneller birbirini tanımaz; hepsi bu modele bakar ve bu modeli dinler.
 * Yapılandırma sekmesinde bir ayar değiştiğinde model haber verir, simülasyon
 * ve istatistik sekmeleri kendilerini tazeler. Böylece paneller arasında
 * doğrudan bağ kurulmaz ve her biri tek başına anlaşılabilir kalır.
 *
 * <p>Bu, motorun {@link Simulator} dinleyici mekanizmasının arayüz tarafındaki
 * karşılığıdır: aşağıdan yukarı akan olaylar {@code stepListener}'lara,
 * yukarıdan aşağı inen ayar değişiklikleri {@code configListener}'lara gider.
 */
public class SimulationModel {

    private HierarchyConfig config = HierarchyConfig.defaultConfig();
    private TraceSource trace = BenchmarkCatalog.SEQUENTIAL_SCAN.source();
    private Simulator simulator;

    /** Yapılandırma veya trace değiştiğinde tetiklenir. */
    private final List<Runnable> configListeners = new ArrayList<>();

    /** Her simülasyon adımında tetiklenir. */
    private final List<Consumer<AccessResult>> stepListeners = new ArrayList<>();

    /** Simülasyon sıfırlandığında tetiklenir. */
    private final List<Runnable> resetListeners = new ArrayList<>();

    public SimulationModel() {
        rebuildSimulator();
    }

    // --- Yapılandırma -------------------------------------------------------

    public HierarchyConfig config() {
        return config;
    }

    /** Yapılandırmayı değiştirir ve simülasyonu baştan kurar. */
    public void setConfig(HierarchyConfig newConfig) {
        this.config = newConfig;
        rebuildSimulator();
        configListeners.forEach(Runnable::run);
    }

    public TraceSource trace() {
        return trace;
    }

    /** Trace'i değiştirir ve simülasyonu baştan kurar. */
    public void setTrace(TraceSource newTrace) {
        this.trace = newTrace;
        rebuildSimulator();
        configListeners.forEach(Runnable::run);
    }

    /** Yapılandırma ve trace'i tek seferde değiştirir — hazır senaryolar bunu kullanır. */
    public void setScenario(HierarchyConfig newConfig, TraceSource newTrace) {
        this.config = newConfig;
        this.trace = newTrace;
        rebuildSimulator();
        configListeners.forEach(Runnable::run);
    }

    // --- Simülasyon ---------------------------------------------------------

    public Simulator simulator() {
        return simulator;
    }

    /** Simülasyonu başa sarar. */
    public void reset() {
        rebuildSimulator();
        resetListeners.forEach(Runnable::run);
    }

    private void rebuildSimulator() {
        simulator = new Simulator(config, trace);
        simulator.addListener(result -> stepListeners.forEach(l -> l.accept(result)));
    }

    // --- Dinleyiciler -------------------------------------------------------

    /** Yapılandırma veya trace değişimini dinler. */
    public void onConfigChanged(Runnable listener) {
        configListeners.add(listener);
    }

    /** Her simülasyon adımını dinler. */
    public void onStep(Consumer<AccessResult> listener) {
        stepListeners.add(listener);
    }

    /** Sıfırlamayı dinler. */
    public void onReset(Runnable listener) {
        resetListeners.add(listener);
    }
}
