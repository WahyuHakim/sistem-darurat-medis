package meddrop.encapsulation;

/**
 * PILAR 2: ENCAPSULATION
 * Aturan rantai dingin biologis. Batas suhu disimpan private dan hanya bisa dibaca lewat getter.
 */
public final class ValidasiRantaiDingin {

    private static final double SUHU_MIN = 1.0;
    private static final double SUHU_MAX = 8.0;

    private ValidasiRantaiDingin() {
    }

    public static double getSuhuMin() {
        return SUHU_MIN;
    }

    public static double getSuhuMax() {
        return SUHU_MAX;
    }

    public static boolean isAman(double suhu) {
        return suhu >= SUHU_MIN && suhu <= SUHU_MAX;
    }

    public static String keterangan(double suhu) {
        if (isAman(suhu)) {
            return "Suhu " + suhu + " C aman (" + SUHU_MIN + "-" + SUHU_MAX + " C)";
        }
        return "Suhu " + suhu + " C di luar rentang " + SUHU_MIN + "-" + SUHU_MAX
                + " C: stok ditandai RUSAK dan diblokir dari distribusi";
    }
}
