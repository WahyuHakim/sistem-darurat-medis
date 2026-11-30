package meddrop.inheritance;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import meddrop.abstraction.PasokanBiologis;

/**
 * PILAR 3: INHERITANCE - KantungDarah mewarisi PasokanBiologis.
 */
public class KantungDarah extends PasokanBiologis {

    private static final Set<String> GOLONGAN = Set.of("A", "B", "AB", "O");
    private static final Set<String> RHESUS = Set.of("+", "-");

    private String golonganDarah;
    private String rhesus;
    private int volumeMl;
    private String komponen;

    public KantungDarah(String idPasokan, String unitPengirim, String kontakPengirim, double suhu,
                        String golonganDarah, String rhesus, int volumeMl, String komponen) {
        super(idPasokan, unitPengirim, kontakPengirim, suhu);
        setGolonganDarah(golonganDarah);
        setRhesus(rhesus);
        setVolumeMl(volumeMl);
        setKomponen(komponen);
    }

    public final void setGolonganDarah(String golonganDarah) {
        String g = golonganDarah == null ? "" : golonganDarah.trim().toUpperCase();
        if (!GOLONGAN.contains(g)) {
            throw new IllegalArgumentException("Golongan darah harus A, B, AB, atau O");
        }
        this.golonganDarah = g;
    }

    public final void setRhesus(String rhesus) {
        String r = rhesus == null ? "" : rhesus.trim();
        if (!RHESUS.contains(r)) {
            throw new IllegalArgumentException("Rhesus harus + atau -");
        }
        this.rhesus = r;
    }

    public final void setVolumeMl(int volumeMl) {
        if (volumeMl < 1 || volumeMl > 1000) {
            throw new IllegalArgumentException("Volume kantung darah harus 1-1000 mL");
        }
        this.volumeMl = volumeMl;
    }

    public final void setKomponen(String komponen) {
        this.komponen = (komponen == null || komponen.isBlank()) ? "Whole Blood" : komponen.trim();
    }

    public String getGolonganDarah() { return golonganDarah; }
    public String getRhesus() { return rhesus; }
    public int getVolumeMl() { return volumeMl; }
    public String getKomponen() { return komponen; }

    public String getKodeDarahLengkap() {
        return golonganDarah + rhesus;
    }

    // PILAR 4: POLYMORPHISM (Overriding)
    @Override
    public boolean cekKompatibilitas(String kebutuhan) {
        if (!isLayakPakai() || kebutuhan == null) {
            return false;
        }
        String k = kebutuhan.trim().toUpperCase();
        if (k.equals(getKodeDarahLengkap())) {
            return true;
        }
        // O- = donor universal darurat untuk golongan lain / golongan belum diketahui
        boolean donorUniversal = "O-".equals(getKodeDarahLengkap());
        return donorUniversal && (k.equals("UNKNOWN") || k.matches("^(A|B|AB|O)[+-]$"));
    }

    @Override
    public String tentukanKendaraan(boolean isDaruratSOS) {
        return isDaruratSOS
                ? "Ambulans Prioritas Sirine Aktif (Est. 8 Menit)"
                : "Kurir Medis Box Pendingin (Est. 25 Menit)";
    }

    @Override
    public String getInfoSpesifik() {
        return "Kantung Darah [Gol: " + getKodeDarahLengkap() + "] " + volumeMl + " mL " + komponen;
    }

    @Override
    public String getJenis() {
        return "DARAH";
    }

    @Override
    public String getKodeKebutuhan() {
        return getKodeDarahLengkap();
    }

    @Override
    public Map<String, Object> getAtributKhusus() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("golonganDarah", golonganDarah);
        m.put("rhesus", rhesus);
        m.put("volumeMl", volumeMl);
        m.put("komponen", komponen);
        return m;
    }
}
