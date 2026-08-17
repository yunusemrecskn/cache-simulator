package com.duzce.cachesim.core;

import com.duzce.cachesim.trace.TraceSource;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Bir erişim listesini bir bellek hiyerarşisi üzerinde çalıştıran sürücü.
 *
 * <p>İki kullanım biçimi vardır ve ikisi de aynı motoru kullanır:
 * <ul>
 *   <li><b>Adım adım</b> — {@link #step()}: arayüzdeki canlı görselleştirme
 *       her adımda ızgarayı boyar, günlüğe satır ekler</li>
 *   <li><b>Toplu</b> — {@link #runToEnd()}: karşılaştırma ve deney süpürmeleri
 *       binlerce simülasyonu arka arkaya koşturur, ara adımlarla ilgilenmez</li>
 * </ul>
 *
 * <p>Dinleyici ({@link #addListener}) mekanizması sayesinde motor arayüzü tanımaz:
 * GUI kendini dinleyici olarak kaydeder, motor sadece "şu erişim şöyle sonuçlandı"
 * diye haber verir.
 */
public class Simulator {

    private final MemoryHierarchy hierarchy;
    private final TraceSource trace;
    private final List<MemoryAccess> accesses;

    private final List<Consumer<AccessResult>> listeners = new ArrayList<>();

    /** Sıradaki erişimin indeksi. */
    private int position;

    /** En son işlenen erişimin sonucu — arayüzün "şu anki erişim" kutusu için. */
    private AccessResult lastResult;

    public Simulator(HierarchyConfig config, TraceSource trace) {
        this(new MemoryHierarchy(config), trace);
    }

    public Simulator(MemoryHierarchy hierarchy, TraceSource trace) {
        this.hierarchy = hierarchy;
        this.trace = trace;
        this.accesses = trace.accesses();
    }

    /**
     * Sıradaki tek erişimi işler.
     *
     * @return erişimin sonucu, trace bittiyse {@code null}
     */
    public AccessResult step() {
        if (!hasNext()) {
            return null;
        }
        MemoryAccess access = accesses.get(position++);
        AccessResult result = hierarchy.access(access);
        lastResult = result;

        for (Consumer<AccessResult> listener : listeners) {
            listener.accept(result);
        }
        return result;
    }

    /**
     * Bir sonraki <b>miss</b>'e kadar ilerler.
     *
     * <p>Arayüzdeki "Sadece MISS'lerde dur" seçeneği bunu kullanır: 50.000 hit'i
     * tek tek izlemek yerine doğrudan ilginç anlara atlanır.
     *
     * @return durulan miss'in sonucu, trace bittiyse {@code null}
     */
    public AccessResult stepUntilMiss() {
        AccessResult result;
        while ((result = step()) != null) {
            if (!result.isL1Hit()) {
                return result;
            }
        }
        return null;
    }

    /** Verilen sayıda erişimi işler (veya trace biterse daha az). */
    public int step(int count) {
        int done = 0;
        while (done < count && hasNext()) {
            step();
            done++;
        }
        return done;
    }

    /**
     * Trace'in tamamını işler.
     *
     * <p>Dinleyicileri de tetikler; toplu koşularda dinleyici eklenmediği için
     * bu maliyetsizdir.
     */
    public void runToEnd() {
        while (hasNext()) {
            step();
        }
    }

    /** İşlenecek erişim kaldı mı? */
    public boolean hasNext() {
        return position < accesses.size();
    }

    /** Simülasyonu başa sarar ve hiyerarşiyi temizler. */
    public void reset() {
        hierarchy.reset();
        position = 0;
        lastResult = null;
    }

    /** İlerleme oranı [0,1] — arayüzdeki durum çubuğu için. */
    public double progress() {
        return accesses.isEmpty() ? 1.0 : (double) position / accesses.size();
    }

    /** Motor sonuçlarını dinleyecek bir alıcı ekler (genellikle GUI). */
    public void addListener(Consumer<AccessResult> listener) {
        listeners.add(listener);
    }

    public void removeListener(Consumer<AccessResult> listener) {
        listeners.remove(listener);
    }

    public void clearListeners() {
        listeners.clear();
    }

    // --- Erişimciler --------------------------------------------------------

    public MemoryHierarchy hierarchy() {
        return hierarchy;
    }

    public TraceSource trace() {
        return trace;
    }

    /** İşlenmiş erişim sayısı. */
    public int position() {
        return position;
    }

    /** Trace'teki toplam erişim sayısı. */
    public int totalAccesses() {
        return accesses.size();
    }

    /** En son işlenen erişimin sonucu. */
    public AccessResult lastResult() {
        return lastResult;
    }

    /** Sıradaki erişim (henüz işlenmemiş) — arayüzde önizleme için. */
    public MemoryAccess peek() {
        return hasNext() ? accesses.get(position) : null;
    }

    /**
     * Verilen yapılandırma ve trace ile baştan sona bir simülasyon koşturur.
     *
     * <p>Karşılaştırma ve deney süpürmelerinin kullandığı kısayoldur.
     *
     * @return koşumu tamamlamış hiyerarşi (istatistikleri okunmaya hazır)
     */
    public static MemoryHierarchy runBatch(HierarchyConfig config, TraceSource trace) {
        Simulator simulator = new Simulator(config, trace);
        simulator.runToEnd();
        return simulator.hierarchy();
    }
}
