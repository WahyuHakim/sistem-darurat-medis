package meddrop.abstraction;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.regex.Pattern;
import meddrop.encapsulation.ValidasiRantaiDingin;

/**
 * PILAR 1: ABSTRACTION
 * Cetak biru semua pasokan biologis. Tidak bisa di-new langsung; subclass wajib
 * mengisi kontrak method abstrak di bagian bawah.
 */
public abstract class PasokanBiologis {

    public static final String STATUS_TERSEDIA = "TERSEDIA";
    public static final String STATUS_DIBOOKING = "DIBOOKING";
    public static final String STATUS_DIKIRIM = "SEDANG DALAM PENGIRIMAN";
    public static final String STATUS_DITERIMA = "DITERIMA RS";
    public static final String STATUS_RANTAI_PUTUS = "RANTAI DINGIN PUTUS DI JALAN";

    private static final Pattern POLA_ID = Pattern.compile("^[A-Za-z0-9-]{3,20}$");

    // PILAR 2: ENCAPSULATION - semua atribut private
    private final String idPasokan;
    private String unitPengirim;
    private String kontakPengirim;
    private double suhuPenyimpanan;
    private boolean layakPakai;

    private volatile String statusLogistik = STATUS_TERSEDIA;
    private volatile String idPermintaanAktif = "-";
    private volatile String rsTujuan = "-";
    private volatile String armada = "-";
    private volatile String infoPasien = "-";
    private volatile boolean sos;
    private volatile Double suhuSaatTiba;
    private volatile LocalDateTime waktuKirim;
    private volatile LocalDateTime waktuTerima;

    protected PasokanBiologis(String idPasokan, String unitPengirim, String kontakPengirim, double suhuPenyimpanan) {
        if (idPasokan == null || !POLA_ID.matcher(idPasokan.trim()).matches()) {
            throw new IllegalArgumentException("ID pasokan harus 3-20 karakter huruf/angka/tanda hubung");
        }
        this.idPasokan = idPasokan.trim().toUpperCase();
        setUnitPengirim(unitPengirim);
        setKontakPengirim(kontakPengirim);
        setSuhuPenyimpanan(suhuPenyimpanan);
    }

    // ---------- Setter dengan validasi ----------

    public final void setUnitPengirim(String unitPengirim) {
        if (unitPengirim == null || unitPengirim.isBlank()) {
            throw new IllegalArgumentException("Unit pengirim (BDRS/UTD PMI) wajib diisi");
        }
        this.unitPengirim = unitPengirim.trim();
    }

    public final void setKontakPengirim(String kontakPengirim) {
        if (kontakPengirim == null || kontakPengirim.replaceAll("\\D", "").length() < 6) {
            throw new IllegalArgumentException("Kontak pengirim harus memuat nomor telepon yang valid");
        }
        this.kontakPengirim = kontakPengirim.trim();
    }

    /** Suhu di luar 1.0-8.0 C otomatis menandai pasokan tidak layak pakai. */
    public final void setSuhuPenyimpanan(double suhuPenyimpanan) {
        if (Double.isNaN(suhuPenyimpanan) || Double.isInfinite(suhuPenyimpanan)) {
            throw new IllegalArgumentException("Suhu penyimpanan harus berupa angka");
        }
        this.suhuPenyimpanan = suhuPenyimpanan;
        this.layakPakai = ValidasiRantaiDingin.isAman(suhuPenyimpanan);
    }

    /** Alur logistik terenkapsulasi: TERSEDIA <-> DIBOOKING -> DIKIRIM -> DITERIMA RS / RANTAI PUTUS. */
    public final void setStatusLogistik(String statusBaru) {
        boolean booking = STATUS_DIBOOKING.equals(statusBaru) && STATUS_TERSEDIA.equals(statusLogistik);
        boolean lepas = STATUS_TERSEDIA.equals(statusBaru) && STATUS_DIBOOKING.equals(statusLogistik);
        boolean kirim = STATUS_DIKIRIM.equals(statusBaru) && STATUS_DIBOOKING.equals(statusLogistik);
        boolean terima = (STATUS_DITERIMA.equals(statusBaru) || STATUS_RANTAI_PUTUS.equals(statusBaru))
                && STATUS_DIKIRIM.equals(statusLogistik);
        if (!booking && !lepas && !kirim && !terima) {
            throw new IllegalStateException("Transisi status tidak valid: " + statusLogistik + " -> " + statusBaru);
        }
        if ((booking || kirim) && !layakPakai) {
            throw new IllegalStateException("Pasokan rusak (suhu tidak valid) diblokir dari distribusi");
        }
        this.statusLogistik = statusBaru;
    }

    // ---------- Alur logistik dua arah ----------

    public boolean siapDikirim() {
        return layakPakai && STATUS_TERSEDIA.equals(statusLogistik);
    }

    public boolean tandaiDibooking(String idPermintaan, String rsTujuan, boolean sos, String infoPasien) {
        if (!siapDikirim()) {
            return false;
        }
        setStatusLogistik(STATUS_DIBOOKING);
        this.idPermintaanAktif = (idPermintaan == null || idPermintaan.isBlank()) ? "-" : idPermintaan.trim();
        this.rsTujuan = rsTujuan;
        this.sos = sos;
        this.infoPasien = (infoPasien == null || infoPasien.isBlank()) ? "-" : infoPasien;
        return true;
    }

    public boolean lepasBooking() {
        if (!STATUS_DIBOOKING.equals(statusLogistik)) {
            return false;
        }
        setStatusLogistik(STATUS_TERSEDIA);
        this.idPermintaanAktif = "-";
        this.rsTujuan = "-";
        this.armada = "-";
        this.sos = false;
        this.infoPasien = "-";
        return true;
    }

    public boolean tandaiDikirim(String armada) {
        if (!STATUS_DIBOOKING.equals(statusLogistik) || !layakPakai) {
            return false;
        }
        setStatusLogistik(STATUS_DIKIRIM);
        this.armada = armada;
        this.waktuKirim = LocalDateTime.now();
        return true;
    }

    public boolean tandaiDiterima(double suhuSaatTiba) {
        if (!STATUS_DIKIRIM.equals(statusLogistik)) {
            return false;
        }
        if (Double.isNaN(suhuSaatTiba) || Double.isInfinite(suhuSaatTiba)) {
            throw new IllegalArgumentException("Suhu saat tiba harus berupa angka");
        }
        this.suhuSaatTiba = suhuSaatTiba;
        boolean aman = ValidasiRantaiDingin.isAman(suhuSaatTiba);
        if (aman) {
            setStatusLogistik(STATUS_DITERIMA);
        } else {
            this.layakPakai = false;
            setStatusLogistik(STATUS_RANTAI_PUTUS);
        }
        this.waktuTerima = LocalDateTime.now();
        return true;
    }

    // ---------- Getter ----------

    public String getIdPasokan() { return idPasokan; }
    public String getUnitPengirim() { return unitPengirim; }
    public String getKontakPengirim() { return kontakPengirim; }
    public double getSuhuPenyimpanan() { return suhuPenyimpanan; }
    public boolean isLayakPakai() { return layakPakai; }
    public String getStatusLogistik() { return statusLogistik; }
    public String getIdPermintaanAktif() { return idPermintaanAktif; }
    public String getRsTujuan() { return rsTujuan; }
    public String getArmada() { return armada; }
    public String getInfoPasien() { return infoPasien; }
    public boolean isSos() { return sos; }
    public Double getSuhuSaatTiba() { return suhuSaatTiba; }
    public LocalDateTime getWaktuKirim() { return waktuKirim; }
    public LocalDateTime getWaktuTerima() { return waktuTerima; }

    // ---------- Kontrak abstrak (wajib di-override subclass) ----------

    public abstract boolean cekKompatibilitas(String kebutuhan);

    public abstract String tentukanKendaraan(boolean isDaruratSOS);

    public abstract String getInfoSpesifik();

    /** "DARAH" atau "SERUM". */
    public abstract String getJenis();

    /** Kode yang dicocokkan dengan kebutuhan IGD, mis. "O-" atau "Neurotoksin". */
    public abstract String getKodeKebutuhan();

    /** Atribut khusus subclass untuk ditampilkan di detail. */
    public abstract Map<String, Object> getAtributKhusus();
}
