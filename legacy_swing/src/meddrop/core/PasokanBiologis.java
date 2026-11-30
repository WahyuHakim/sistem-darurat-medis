package meddrop.core;

/**
 * PILAR 1: ABSTRACTION
 * Blueprint abstrak untuk seluruh pasokan biologis (tidak bisa diinstansiasi langsung).
 */
public abstract class PasokanBiologis {

    public static final double SUHU_MIN = 1.0;
    public static final double SUHU_MAX = 8.0;

    public static final String STATUS_TERSEDIA = "TERSEDIA";
    public static final String STATUS_PENGIRIMAN = "SEDANG DALAM PENGIRIMAN";
    public static final String STATUS_DITERIMA = "DITERIMA IGD";

    // PILAR 2: ENCAPSULATION (Seluruh atribut inti dikunci dengan private)
    private String idPasokan;
    private String unitPengirim;
    private String kontakPengirim;
    private double suhuPenyimpanan;
    private String statusLogistik;
    private boolean layakPakai;
    private String rsTujuanAktif;
    private String armadaAktif;

    public PasokanBiologis(String idPasokan, String unitPengirim, String kontakPengirim, double suhuPenyimpanan) {
        this.idPasokan = idPasokan;
        this.unitPengirim = unitPengirim;
        this.kontakPengirim = kontakPengirim;
        this.statusLogistik = STATUS_TERSEDIA;
        this.rsTujuanAktif = "-";
        this.armadaAktif = "-";
        setSuhuPenyimpanan(suhuPenyimpanan);
    }

    // Validasi rantai dingin: hanya aman pada rentang 1.0°C - 8.0°C
    public void setSuhuPenyimpanan(double suhuPenyimpanan) {
        this.suhuPenyimpanan = suhuPenyimpanan;
        this.layakPakai = (suhuPenyimpanan >= SUHU_MIN && suhuPenyimpanan <= SUHU_MAX);
    }

    public void setStatusLogistik(String statusBaru) {
        if (STATUS_TERSEDIA.equals(statusBaru)
                || STATUS_PENGIRIMAN.equals(statusBaru)
                || STATUS_DITERIMA.equals(statusBaru)) {
            this.statusLogistik = statusBaru;
        }
    }

    // Menjaga integritas alur logistik agar tidak terjadi pengiriman ganda
    public boolean tandaiDikirim(String rsTujuan, String armada) {
        if (!siapDikirim()) {
            return false;
        }
        this.statusLogistik = STATUS_PENGIRIMAN;
        this.rsTujuanAktif = (rsTujuan == null || rsTujuan.isBlank()) ? "IGD Tujuan" : rsTujuan.trim();
        this.armadaAktif = armada;
        return true;
    }

    public boolean tandaiDiterimaIGD() {
        if (!STATUS_PENGIRIMAN.equals(this.statusLogistik)) {
            return false;
        }
        this.statusLogistik = STATUS_DITERIMA;
        return true;
    }

    public boolean siapDikirim() {
        return layakPakai && STATUS_TERSEDIA.equals(statusLogistik);
    }

    public String getIdPasokan() {
        return idPasokan;
    }

    public String getUnitPengirim() {
        return unitPengirim;
    }

    public String getKontakPengirim() {
        return kontakPengirim;
    }

    public double getSuhuPenyimpanan() {
        return suhuPenyimpanan;
    }

    public String getStatusLogistik() {
        return statusLogistik;
    }

    public boolean isLayakPakai() {
        return layakPakai;
    }

    public String getRsTujuanAktif() {
        return rsTujuanAktif;
    }

    public String getArmadaAktif() {
        return armadaAktif;
    }

    // Abstract methods wajib di-override oleh setiap subclass
    public abstract boolean cekKompatibilitas(String kebutuhan);

    public abstract String tentukanKendaraan(boolean isDaruratSOS);

    public abstract String getInfoSpesifik();
}
