package com.duzce.cachesim.trace.benchmark;

import com.duzce.cachesim.core.MemoryAccess;
import java.util.List;

/**
 * Bloklanmış (tiled) matris çarpımı — <b>aynı matematik, cache dostu sıra</b>.
 *
 * <p>Bu benchmark projenin en güçlü demosudur. {@link MatrixMultiply} ile
 * <i>birebir aynı işlemleri, birebir aynı sayıda</i> yapar; tek fark
 * <b>hangi sırayla</b> yaptığıdır. Sonuç matrisi aynıdır, çarpma sayısı aynıdır,
 * erişim sayısı aynıdır — ama miss oranı kat kat düşer.
 *
 * <p>Verdiği mesaj: <i>"Donanımı değiştirmeden, sadece kodu cache'e göre yazarak
 * büyük hızlanma elde edilebilir."</i>
 *
 * <h2>Fikir</h2>
 * Naive versiyonda B matrisinin tamamı her {@code j} turunda yeniden gezilir,
 * ama matris cache'e sığmadığı için hiçbir blok tekrar kullanılamadan atılır.
 *
 * <p>Bloklama, matrisi cache'e <b>sığacak</b> T×T karelere böler:
 * <pre>
 *   for (ii = 0; ii &lt; N; ii += T)
 *     for (jj = 0; jj &lt; N; jj += T)
 *       for (kk = 0; kk &lt; N; kk += T)
 *         for (i = ii; i &lt; ii+T; i++)
 *           for (j = jj; j &lt; jj+T; j++)
 *             for (k = kk; k &lt; kk+T; k++)
 *               C[i][j] += A[i][k] * B[k][j];
 * </pre>
 *
 * <p>Artık iç üç döngü yalnızca üç küçük kareye dokunur. Bu kareler cache'e
 * sığdığı için, bir kez getirildikten sonra T³ işlem boyunca orada kalır ve
 * defalarca tekrar kullanılır. Blok boyutu T, kareler L1'e sığacak şekilde seçilir.
 *
 * <pre>
 *   Naive:  B'nin bir bloğu getirilir → 1 kez kullanılır → atılır
 *   Tiled:  B'nin bir bloğu getirilir → T kez kullanılır → sonra atılır
 * </pre>
 */
public class TiledMatrixMultiply extends MatrixMultiply {

    private final int tileSize;

    /**
     * @param size     matris kenar uzunluğu (N)
     * @param tileSize blok (tile) kenar uzunluğu (T)
     */
    public TiledMatrixMultiply(int size, int tileSize) {
        super(size);
        if (tileSize < 1) {
            throw new IllegalArgumentException("Blok boyutu en az 1 olmalı: " + tileSize);
        }
        this.tileSize = tileSize;
    }

    /**
     * Varsayılan: 128×128 matris, 16×16 blok.
     *
     * <p>T=16 seçimi keyfi değil: üç adet 16×16 kare 3×16×16×4 = 3 KB tutar ve
     * 32 KB'lık bir L1'e rahatça sığar. Naive versiyonda ise tek başına B matrisi
     * 64 KB'dır ve sığmaz — farkın kaynağı budur.
     */
    public static TiledMatrixMultiply defaultSize() {
        return new TiledMatrixMultiply(128, 16);
    }

    @Override
    protected void generate(List<MemoryAccess> out) {
        for (int ii = 0; ii < size; ii += tileSize) {
            for (int jj = 0; jj < size; jj += tileSize) {
                for (int kk = 0; kk < size; kk += tileSize) {

                    int iMax = Math.min(ii + tileSize, size);
                    int jMax = Math.min(jj + tileSize, size);
                    int kMax = Math.min(kk + tileSize, size);

                    for (int i = ii; i < iMax; i++) {
                        for (int j = jj; j < jMax; j++) {
                            for (int k = kk; k < kMax; k++) {
                                // Naive ile birebir aynı dört erişim — sadece sıra farklı.
                                read(out, matrixAddress(BASE_C, i, j, size));
                                read(out, matrixAddress(BASE_A, i, k, size));
                                read(out, matrixAddress(BASE_B, k, j, size));
                                write(out, matrixAddress(BASE_C, i, j, size));
                            }
                        }
                    }
                }
            }
        }
    }

    @Override
    public String turkishName() {
        return String.format("Matris Çarpımı %d×%d (tiled, blok=%d)", size, size, tileSize);
    }

    @Override
    public String description() {
        return String.format(
                "Bloklanmış matris çarpımı (%d×%d, %d×%d bloklar). Naive versiyonla tamamen aynı "
                        + "işlemleri aynı sayıda yapar; tek fark işlem sırasıdır. Matris cache'e sığan "
                        + "karelere bölündüğü için getirilen her blok atılmadan önce defalarca kullanılır. "
                        + "Üç blok toplam %d KB tutar ve L1'e rahatça sığar.",
                size, size, tileSize, tileSize, (3L * tileSize * tileSize * ELEMENT_SIZE) / 1024);
    }

    /** Blok (tile) kenar uzunluğu. */
    public int tileSize() {
        return tileSize;
    }
}
