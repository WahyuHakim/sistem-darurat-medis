package meddrop.inheritance;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import meddrop.abstraction.PasokanBiologis;

/**
 * PILAR 3: INHERITANCE - SerumAntiBisa mewarisi PasokanBiologis.
 */
public class SerumAntiBisa extends PasokanBiologis {

    private static final Set<String> TOKSIN = Set.of("NEUROTOKSIN", "HEMOTOKSIN");

    private String jenisToksin;
    private String namaSerum;
    private int dosisVial;

    public SerumAntiBisa(String idPasokan, String unitPengirim, String kontakPengirim, double suhu,
                         String jenisToksin, String namaSerum, int dosisVial) {
        super(idPasokan, unitPengirim, kontakPengirim, suhu);
        setJenisToksin(jenisToksin);
        setNamaSerum(namaSerum);
        setDosisVial(dosisVial);
    }

    public final void setJenisToksin(String jenisToksin) {
        String t = jenisToksin == null ? "" : jenisToksin.trim();
        if (!TOKSIN.contains(t.toUpperCase())) {
            throw new IllegalArgumentException("Jenis toksin harus Neurotoksin atau Hemotoksin");
        }
        this.jenisToksin = t.substring(0, 1).toUpperCase() + t.substring(1).toLowerCase();
    }

    public final void setNamaSerum(String namaSerum) {
        this.namaSerum = (namaSerum == null || namaSerum.isBlank()) ? "Serum Anti Bisa Ular Polivalen" : namaSerum.trim();
    }

    public final void setDosisVial(int dosisVial) {
        if (dosisVial < 1 || dosisVial > 100) {
            throw new IllegalArgumentException("Dosis serum harus 1-100 vial");
        }
        this.dosisVial = dosisVial;
    }

    public String getJenisToksin() { return jenisToksin; }
    public String getNamaSerum() { return namaSerum; }
    public int getDosisVial() { return dosisVial; }

    // PILAR 4: POLYMORPHISM (Overriding)
    @Override
    public boolean cekKompatibilitas(String kebutuhan) {
        return isLayakPakai() && kebutuhan != null && jenisToksin.equalsIgnoreCase(kebutuhan.trim());
    }

    @Override
    public String tentukanKendaraan(boolean isDaruratSOS) {
        return isDaruratSOS
                ? "Helikopter Medis / Ambulans VVIP Kawalan (Est. 5 Menit)"
                : "Ambulans Standar Instansi Farmasi (Est. 15 Menit)";
    }

    @Override
    public String getInfoSpesifik() {
        return "Serum Anti-Bisa [" + jenisToksin + "] " + namaSerum + ", " + dosisVial + " vial";
    }

    @Override
    public String getJenis() {
        return "SERUM";
    }

    @Override
    public String getKodeKebutuhan() {
        return jenisToksin;
    }

    @Override
    public Map<String, Object> getAtributKhusus() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("jenisToksin", jenisToksin);
        m.put("namaSerum", namaSerum);
        m.put("dosisVial", dosisVial);
        return m;
    }
}
