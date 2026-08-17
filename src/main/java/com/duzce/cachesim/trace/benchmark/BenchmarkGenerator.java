package com.duzce.cachesim.trace.benchmark;

import com.duzce.cachesim.core.MemoryAccess;
import com.duzce.cachesim.trace.TraceSource;
import java.util.ArrayList;
import java.util.List;

/**
 * Bilinen bir algoritmanın bellek erişim desenini üreten temel sınıf.
 *
 * <p>Gerçek bir programı çalıştırıp izlemek yerine, o programın <b>hangi adreslere
 * hangi sırayla dokunacağını</b> hesaplayıp doğrudan üretiriz. Örneğin bir matris
 * çarpımı için gereken tek şey, hangi dizi elemanının hangi adreste durduğunu bilmektir:
 *
 * <pre>
 *   A[i][j] adresi = tabanA + (i * N + j) * elemanBoyutu
 * </pre>
 *
 * <p>Bu yaklaşım hem çok hızlıdır hem de erişim desenini tam olarak kontrol
 * etmemizi sağlar — demoda göstermek istediğimiz davranışı birebir üretebiliriz.
 *
 * <p>Alt sınıflar {@link #generate(List)} metodunu doldurur; erişimler yalnızca
 * ilk istendiğinde üretilir ve sonra saklanır (tembel üretim), çünkü arayüz
 * listeyi birden çok kez okur.
 */
public abstract class BenchmarkGenerator implements TraceSource {

    /** Varsayılan eleman boyutu: 4 bayt (int / float). */
    protected static final int ELEMENT_SIZE = 4;

    private List<MemoryAccess> cached;

    /**
     * Erişimleri üretir ve verilen listeye ekler.
     * Alt sınıflar algoritmanın erişim desenini burada yazar.
     */
    protected abstract void generate(List<MemoryAccess> out);

    @Override
    public final List<MemoryAccess> accesses() {
        if (cached == null) {
            List<MemoryAccess> list = new ArrayList<>();
            generate(list);
            cached = List.copyOf(list);
        }
        return cached;
    }

    // --- Alt sınıflar için kısayollar ---------------------------------------

    /** {@code base} tabanlı bir dizinin {@code index}. elemanının adresi. */
    protected static long elementAddress(long base, long index) {
        return base + index * ELEMENT_SIZE;
    }

    /** İki boyutlu {@code [rows][cols]} dizisinin {@code [row][col]} elemanının adresi. */
    protected static long matrixAddress(long base, int row, int col, int cols) {
        return base + ((long) row * cols + col) * ELEMENT_SIZE;
    }

    protected static void read(List<MemoryAccess> out, long address) {
        out.add(new MemoryAccess(address, com.duzce.cachesim.core.AccessType.READ, ELEMENT_SIZE));
    }

    protected static void write(List<MemoryAccess> out, long address) {
        out.add(new MemoryAccess(address, com.duzce.cachesim.core.AccessType.WRITE, ELEMENT_SIZE));
    }

    @Override
    public String toString() {
        return turkishName();
    }
}
