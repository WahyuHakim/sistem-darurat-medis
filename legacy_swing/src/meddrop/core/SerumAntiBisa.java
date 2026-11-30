package meddrop.core;

/**
 * PILAR 3: INHERITANCE
 * Subclass SerumAntiBisa mewarisi PasokanBiologis dengan spesialisasi jenis toksin.
 */
public class SerumAntiBisa extends PasokanBiologis {

    private String jenisToksin;

    public SerumAntiBisa(String idPasokan, String unitPengirim, String kontakPengirim,
                         double suhuPenyimpanan, String jenisToksin) {
        super(idPasokan, unitPengirim, kontakPengirim, suhuPenyimpanan);
        this.jenisToksin = jenisToksin;
    }

    public String getJenisToksin() {
        return jenisToksin;
    }

    // PILAR 4: POLYMORPHISM (Overriding) - Validasi toksin & prioritas armada lebih tinggi
    @Override
    public boolean cekKompatibilitas(String kebutuhan) {
        if (!isLayakPakai() || kebutuhan == null) {
            return false;
        }
        return this.jenisToksin.equalsIgnoreCase(kebutuhan.trim());
    }

    @Override
    public String tentukanKendaraan(boolean isDaruratSOS) {
        return isDaruratSOS
                ? "Helikopter Medis / Ambulans VVIP Kawalan (Est. 5 Menit)"
                : "Ambulans Standar Instansi Farmasi (Est. 15 Menit)";
    }

    @Override
    public String getInfoSpesifik() {
        return "Serum Anti-Bisa [" + jenisToksin + "]";
    }
}
