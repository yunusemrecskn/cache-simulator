package com.duzce.cachesim.trace.benchmark;

import com.duzce.cachesim.core.MemoryAccess;
import java.util.List;

/**
 * Klasik (naive) matris çarpımı — {@code C = A × B}.
 *
 * <pre>
 *   for (i = 0; i &lt; N; i++)
 *     for (j = 0; j &lt; N; j++)
 *       for (k = 0; k &lt; N; k++)
 *         C[i][j] += A[i][k] * B[k][j];
 * </pre>
 *
 * <h2>Neden cache açısından kötü?</h2>
 * İç döngüde {@code k} artarken üç diziye şöyle dokunulur:
 * <pre>
 *   A[i][k] → k artıyor  → adresler 4 bayt ilerliyor   → aynı blok, HIT
 *   B[k][j] → k artıyor  → adresler N×4 bayt sıçrıyor  → her seferinde YENİ BLOK
 *   C[i][j] → sabit                                     → hep aynı blok, HIT
 * </pre>
 *
 * <p>Sorun <b>B matrisidir</b>: satır satır saklanan (row-major) bir dizide
 * <i>sütun</i> boyunca gezilir. Varsayılan N=128'de her adım 512 bayt sıçrar —
 * 64 baytlık blokların hiçbiri tekrar kullanılmaz. Getirilen her bloğun 64
 * baytından yalnızca 4'ü işe yarar, kalan %94 boşa gider.
 *
 * <p>Üstelik B'nin tamamı bir sonraki {@code j} turunda yeniden gerekir; ama
 * matris cache'e sığmadığı için o zamana kadar tamamen atılmış olur.
 *
 * <p><b>Miss'lerin türü şaşırtıcıdır.</b> Sezgi "sığmıyor, demek ki kapasite" der;
 * 3C sınıflandırıcısı ise miss'lerin ezici çoğunluğunu <b>ÇAKIŞMA</b> olarak
 * etiketler (ölçülen: 1.982.728 çakışmaya karşı 130.048 kapasite). Sebep, satır
 * adımının 128 × 4 = <b>512 bayt</b>, yani tam ikinin kuvveti olmasıdır: sütun
 * boyunca gezerken adresin index bitleri hep aynı birkaç değeri alır ve erişimler
 * bir avuç sete yığılır. Bu, {@link StrideAccess#powerOfTwoStride()} patolojisinin
 * gerçek bir programdaki hâlidir — ve iki etki (sığmama + çakışma) üst üste binince
 * naive çarpım bu kadar kötü çalışır.
 *
 * @see TiledMatrixMultiply aynı matematik, cache dostu sırayla
 */
public class MatrixMultiply extends BenchmarkGenerator {

    /** Üç matrisin başlangıç adresleri — birbirine karışmayacak kadar uzak. */
    protected static final long BASE_A = 0x100000;
    protected static final long BASE_B = 0x200000;
    protected static final long BASE_C = 0x300000;

    protected final int size;

    /**
     * @param size matris kenar uzunluğu (N)
     */
    public MatrixMultiply(int size) {
        if (size < 1) {
            throw new IllegalArgumentException("Matris boyutu en az 1 olmalı: " + size);
        }
        this.size = size;
    }

    /**
     * Varsayılan: 128×128.
     *
     * <p><b>Boyut neden 128?</b> Naive versiyonda iç döngü, sabit bir {@code i} için
     * B matrisinin <i>tamamını</i> tarar. Etki görünsün diye B'nin tek başına cache'e
     * sığmaması gerekir. N=128'de B = 128×128×4 = 64 KB olur ve tipik 32 KB'lık bir
     * L1'in iki katıdır — bloklar tekrar kullanılamadan atılır.
     *
     * <p>Daha küçük seçilseydi (örneğin N=64'te B yalnızca 16 KB'dır) B tamamen
     * cache'e sığar, naive versiyon da tiled kadar iyi çalışır ve demo hiçbir şey
     * göstermez.
     */
    public static MatrixMultiply defaultSize() {
        return new MatrixMultiply(128);
    }

    @Override
    protected void generate(List<MemoryAccess> out) {
        for (int i = 0; i < size; i++) {
            for (int j = 0; j < size; j++) {
                for (int k = 0; k < size; k++) {
                    // C[i][j] += A[i][k] * B[k][j]
                    read(out, matrixAddress(BASE_C, i, j, size));
                    read(out, matrixAddress(BASE_A, i, k, size));
                    read(out, matrixAddress(BASE_B, k, j, size));
                    write(out, matrixAddress(BASE_C, i, j, size));
                }
            }
        }
    }

    @Override
    public String turkishName() {
        return String.format("Matris Çarpımı %d×%d (naive)", size, size);
    }

    @Override
    public String description() {
        return String.format(
                "Klasik üç döngülü matris çarpımı (%d×%d). B matrisi sütun boyunca gezildiği için "
                        + "her erişim yeni bir blok ister ve getirilen blokların büyük kısmı boşa gider. "
                        + "Üç matris toplam %d KB tutar; L1'e sığmadığı için bloklar tekrar kullanılamadan atılır.",
                size, size, (3L * size * size * ELEMENT_SIZE) / 1024);
    }

    /**
     * Matris kenar uzunluğu.
     *
     * <p>Kasten {@code size()} değil: {@link com.duzce.cachesim.trace.TraceSource#size()}
     * erişim sayısını döndürür ve aynı adı kullanmak onu ezerdi.
     */
    public int matrixSize() {
        return size;
    }
}
