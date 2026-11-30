package meddrop.core;

/**
 * PILAR 3: INHERITANCE
 * Subclass KantungDarah mewarisi atribut serta perilaku PasokanBiologis.
 */
public class KantungDarah extends PasokanBiologis {

    private String golonganDarah;
    private String rhesus;

    public KantungDarah(String idPasokan, String unitPengirim, String kontakPengirim,
                        double suhuPenyimpanan, String golonganDarah, String rhesus) {
        super(idPasokan, unitPengirim, kontakPengirim, suhuPenyimpanan);
        this.golonganDarah = golonganDarah;
        this.rhesus = rhesus;
    }

    public String getGolonganDarah() {
        return golonganDarah;
    }

    public String getRhesus() {
        return rhesus;
    }

    public String getKodeDarahLengkap() {
        return golonganDarah + rhesus;
    }

    public boolean cocokPersis(String kebutuhan) {
        return isLayakPakai() && getKodeDarahLengkap().equalsIgnoreCase(kebutuhan);
    }

    private boolean isKebutuhanDarah(String kebutuhan) {
        if (kebutuhan == null) {
            return false;
        }
        String k = kebutuhan.trim().toUpperCase();
        return k.matches("^(A|B|AB|O)[+-]$") || k.contains("DARURAT") || k.contains("O-");
    }

    // PILAR 4: POLYMORPHISM (Overriding) - Mendukung cocok persis & donor darurat O-
    @Override
    public boolean cekKompatibilitas(String kebutuhan) {
        if (!isLayakPakai()) {
            return false;
        }
        if (cocokPersis(kebutuhan)) {
            return true;
        }
        return "O-".equalsIgnoreCase(getKodeDarahLengkap()) && isKebutuhanDarah(kebutuhan);
    }

    @Override
    public String tentukanKendaraan(boolean isDaruratSOS) {
        return isDaruratSOS
                ? "Ambulans Prioritas Sirine Aktif (Est. 8 Menit)"
                : "Kurir Medis Box Pendingin (Est. 25 Menit)";
    }

    @Override
    public String getInfoSpesifik() {
        return "Kantung Darah [Gol: " + getKodeDarahLengkap() + "]";
    }
}
