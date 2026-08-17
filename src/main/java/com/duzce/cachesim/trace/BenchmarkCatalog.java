package com.duzce.cachesim.trace;

import com.duzce.cachesim.trace.benchmark.BinarySearch;
import com.duzce.cachesim.trace.benchmark.ConflictDemo;
import com.duzce.cachesim.trace.benchmark.MatrixMultiply;
import com.duzce.cachesim.trace.benchmark.RandomAccess;
import com.duzce.cachesim.trace.benchmark.SequentialScan;
import com.duzce.cachesim.trace.benchmark.StrideAccess;
import com.duzce.cachesim.trace.benchmark.TiledMatrixMultiply;
import com.duzce.cachesim.trace.benchmark.WriteHeavy;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Arayüzdeki trace seçim listesini besleyen katalog.
 *
 * <p>Her benchmark tembel üretilir ({@link Supplier}), çünkü bazıları milyonlarca
 * erişim içerir ve program açılışında hepsini birden üretmenin anlamı yoktur.
 * Kullanıcı listeden seçince ilgili trace o an oluşturulur.
 */
public enum BenchmarkCatalog {

    SEQUENTIAL_SCAN(SequentialScan::defaultScan),
    STRIDE_ACCESS(StrideAccess::defaultStride),
    STRIDE_NO_LOCALITY(StrideAccess::noSpatialLocality),
    STRIDE_POWER_OF_TWO(StrideAccess::powerOfTwoStride),
    RANDOM_ACCESS(RandomAccess::defaultRandom),
    BINARY_SEARCH(BinarySearch::defaultSearch),
    MATRIX_NAIVE(MatrixMultiply::defaultSize),
    MATRIX_TILED(TiledMatrixMultiply::defaultSize),
    WRITE_HEAVY(WriteHeavy::defaultWriteHeavy),
    ARRAY_FILL(WriteHeavy::fillPattern),
    CONFLICT_DEMO(ConflictDemo::defaultDemo);

    private final Supplier<TraceSource> factory;

    /** Bir kez üretildikten sonra saklanır — aynı trace tekrar tekrar kullanılır. */
    private TraceSource cached;

    BenchmarkCatalog(Supplier<TraceSource> factory) {
        this.factory = factory;
    }

    /** Bu benchmark'ın trace'ini döndürür (ilk çağrıda üretir). */
    public TraceSource source() {
        if (cached == null) {
            cached = factory.get();
        }
        return cached;
    }

    /** Trace'i üretmeden adını verir — liste doldururken kullanılır. */
    public String turkishName() {
        return source().turkishName();
    }

    /** Katalogdaki tüm benchmark'lar. */
    public static List<BenchmarkCatalog> all() {
        return new ArrayList<>(List.of(values()));
    }

    @Override
    public String toString() {
        return turkishName();
    }
}
