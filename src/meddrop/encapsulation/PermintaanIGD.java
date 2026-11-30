package meddrop.encapsulation;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import meddrop.abstraction.PasokanBiologis;

/**
 * PILAR 2: ENCAPSULATION - e-Blangko permintaan transfusi/serum dari RS/Lab.
 * Seluruh atribut private dengan validasi setter dan transisi status dua arah.
 */
public class PermintaanIGD {

    public static final String MODE_REGULER = "REGULER";
    public static final String MODE_SOS = "SOS_CODE_RED";

    public static final String RUANGAN_IGD = "IGD";
    public static final String RUANGAN_OK = "Ruang Operasi (OK)";
    public static final String RUANGAN_RANAP = "Rawat Inap";
    public static final String RUANGAN_ICU = "ICU";

    public static final String SAMPEL_SIAP = "Sampel Siap (Crossmatch)";
    public static final String SAMPEL_DARURAT_O_NEG = "Darurat Tanpa Sampel (O-)";

    public static final String STATUS_MENUNGGU = "MENUNGGU KONFIRMASI PMI/BDRS";
    public static final String STATUS_DIKIRIM = "SEDANG DALAM PENGIRIMAN";
    public static final String STATUS_DITOLAK = "DITOLAK PMI/BDRS";
    public static final String STATUS_DITERIMA = "DITERIMA RS";
    public static final String STATUS_RANTAI_PUTUS = "RANTAI DINGIN PUTUS DI JALAN";

    private static final AtomicInteger URUTAN = new AtomicInteger();
    private static final DateTimeFormatter WAKTU = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss");

    private final String idPermintaan;
    private final String modeUrgensi;
    private final boolean sos;
    private final boolean daruratGolDarah;
    private final LocalDateTime waktuPengajuan = LocalDateTime.now();

    private String rsTujuan;
    private String ruanganAsal;
    private String noRmPasien;
    private String inisialPasien;
    private String dokterPeminta;
    private String diagnosis;
    private String statusSampel;
    private String kebutuhan;

    private volatile String idPasokan = "-";
    private volatile String infoPasokan = "-";
    private volatile String unitPengirim = "-";
    private volatile String kontakPengirim = "-";
    private volatile String armada = "-";
    private volatile String statusPermintaan = STATUS_MENUNGGU;
    private volatile String alasanPenolakan = "-";
    private volatile Double suhuSaatTiba;
    private volatile LocalDateTime waktuDisetujui;
    private volatile LocalDateTime waktuDiterima;

    public PermintaanIGD(String rsTujuan, String kebutuhan, boolean sos, String infoPasien, boolean daruratGolDarah) {
        this(rsTujuan, RUANGAN_IGD, "-", infoPasien, "Dokter Jaga RS",
                sos ? "Kegawatdaruratan Medis" : "Kebutuhan Transfusi / Serum",
                (sos && daruratGolDarah) ? SAMPEL_DARURAT_O_NEG : SAMPEL_SIAP,
                kebutuhan, sos, daruratGolDarah);
    }

    public PermintaanIGD(String rsTujuan, String ruanganAsal, String noRmPasien, String inisialPasien,
                         String dokterPeminta, String diagnosis, String statusSampel,
                         String kebutuhan, boolean sos, boolean daruratGolDarah) {
        if (!sos && daruratGolDarah) {
            throw new IllegalArgumentException("Golongan darah belum diketahui hanya boleh pada mode SOS");
        }
        this.idPermintaan = String.format("EBL-%03d", URUTAN.incrementAndGet());
        this.sos = sos;
        this.modeUrgensi = sos ? MODE_SOS : MODE_REGULER;
        this.daruratGolDarah = daruratGolDarah;
        setRsTujuan(rsTujuan);
        setRuanganAsal(ruanganAsal);
        setNoRmPasien(noRmPasien);
        setInisialPasien(inisialPasien);
        setDokterPeminta(dokterPeminta);
        setDiagnosis(diagnosis);
        setStatusSampel(statusSampel);
        setKebutuhan(kebutuhan);
    }

    public final void setRsTujuan(String rsTujuan) {
        if (rsTujuan == null || rsTujuan.isBlank()) {
            throw new IllegalArgumentException("RS tujuan wajib diisi");
        }
        this.rsTujuan = rsTujuan.trim();
    }

    public final void setRuanganAsal(String ruanganAsal) {
        String r = ruanganAsal == null ? "" : ruanganAsal.trim();
        if (r.isEmpty() || r.equalsIgnoreCase("IGD")) {
            this.ruanganAsal = RUANGAN_IGD;
        } else if (r.equalsIgnoreCase(RUANGAN_OK) || r.equalsIgnoreCase("OK") || r.equalsIgnoreCase("Ruang Operasi")) {
            this.ruanganAsal = RUANGAN_OK;
        } else if (r.equalsIgnoreCase(RUANGAN_RANAP)) {
            this.ruanganAsal = RUANGAN_RANAP;
        } else if (r.equalsIgnoreCase(RUANGAN_ICU)) {
            this.ruanganAsal = RUANGAN_ICU;
        } else {
            throw new IllegalArgumentException("Ruangan asal harus IGD, Ruang Operasi (OK), Rawat Inap, atau ICU");
        }
    }

    public final void setNoRmPasien(String noRmPasien) {
        this.noRmPasien = (noRmPasien == null || noRmPasien.isBlank()) ? "-" : noRmPasien.trim();
    }

    public final void setInisialPasien(String inisialPasien) {
        if (inisialPasien == null || inisialPasien.isBlank()) {
            this.inisialPasien = sos ? "Pasien Kritis (Anonim)" : "-";
        } else {
            this.inisialPasien = inisialPasien.trim();
        }
    }

    public final void setDokterPeminta(String dokterPeminta) {
        this.dokterPeminta = (dokterPeminta == null || dokterPeminta.isBlank())
                ? "Dokter Jaga RS" : dokterPeminta.trim();
    }

    public final void setDiagnosis(String diagnosis) {
        this.diagnosis = (diagnosis == null || diagnosis.isBlank())
                ? (sos ? "Kegawatdaruratan Medis" : "Kebutuhan Transfusi / Serum")
                : diagnosis.trim();
    }

    public final void setStatusSampel(String statusSampel) {
        String s = statusSampel == null ? "" : statusSampel.trim();
        if (s.isEmpty()) {
            this.statusSampel = (sos && daruratGolDarah) ? SAMPEL_DARURAT_O_NEG : SAMPEL_SIAP;
            return;
        }
        if (s.equalsIgnoreCase(SAMPEL_SIAP) || s.toLowerCase().contains("crossmatch")) {
            this.statusSampel = SAMPEL_SIAP;
        } else if (s.equalsIgnoreCase(SAMPEL_DARURAT_O_NEG) || s.toLowerCase().contains("tanpa sampel")) {
            if (!sos) {
                throw new IllegalArgumentException("Darurat Tanpa Sampel (O-) hanya berlaku pada mode SOS");
            }
            this.statusSampel = SAMPEL_DARURAT_O_NEG;
        } else {
            throw new IllegalArgumentException("Status sampel tidak valid");
        }
    }

    public final void setKebutuhan(String kebutuhan) {
        String k = kebutuhan == null ? "" : kebutuhan.trim();
        if (k.isEmpty() && (daruratGolDarah || SAMPEL_DARURAT_O_NEG.equals(statusSampel))) {
            k = "UNKNOWN";
        }
        if (k.isEmpty()) {
            throw new IllegalArgumentException("Kebutuhan darah/serum wajib diisi");
        }
        if (k.equalsIgnoreCase("UNKNOWN") && !sos) {
            throw new IllegalArgumentException("Golongan darah belum diketahui hanya boleh pada mode SOS");
        }
        this.kebutuhan = k;
    }

    public void ikatPasokan(PasokanBiologis p) {
        this.idPasokan = p.getIdPasokan();
        this.infoPasokan = p.getInfoSpesifik();
        this.unitPengirim = p.getUnitPengirim();
        this.kontakPengirim = p.getKontakPengirim();
    }

    public void setujui(String armada) {
        if (!STATUS_MENUNGGU.equals(statusPermintaan)) {
            throw new IllegalStateException("Permintaan berstatus " + statusPermintaan + ", tidak dapat disetujui");
        }
        this.armada = armada;
        this.statusPermintaan = STATUS_DIKIRIM;
        this.waktuDisetujui = LocalDateTime.now();
    }

    public void tolak(String alasan) {
        if (!STATUS_MENUNGGU.equals(statusPermintaan)) {
            throw new IllegalStateException("Permintaan berstatus " + statusPermintaan + ", tidak dapat ditolak");
        }
        if (alasan == null || alasan.isBlank()) {
            throw new IllegalArgumentException("Alasan penolakan wajib diisi");
        }
        this.alasanPenolakan = alasan.trim();
        this.statusPermintaan = STATUS_DITOLAK;
    }

    public void konfirmasiTiba(double suhuSaatTiba, boolean suhuAman) {
        if (!STATUS_DIKIRIM.equals(statusPermintaan)) {
            throw new IllegalStateException("Permintaan berstatus " + statusPermintaan + ", belum dalam pengiriman");
        }
        this.suhuSaatTiba = suhuSaatTiba;
        this.statusPermintaan = suhuAman ? STATUS_DITERIMA : STATUS_RANTAI_PUTUS;
        this.waktuDiterima = LocalDateTime.now();
    }

    public String getIdPermintaan() { return idPermintaan; }
    public LocalDateTime getWaktu() { return waktuPengajuan; }
    public LocalDateTime getWaktuPengajuan() { return waktuPengajuan; }
    public LocalDateTime getWaktuDisetujui() { return waktuDisetujui; }
    public LocalDateTime getWaktuDiterima() { return waktuDiterima; }
    public boolean isSos() { return sos; }
    public String getModeUrgensi() { return modeUrgensi; }
    public boolean isDaruratGolDarah() {
        return daruratGolDarah || "UNKNOWN".equalsIgnoreCase(kebutuhan) || SAMPEL_DARURAT_O_NEG.equals(statusSampel);
    }
    public String getRsTujuan() { return rsTujuan; }
    public String getRuanganAsal() { return ruanganAsal; }
    public String getNoRmPasien() { return noRmPasien; }
    public String getInisialPasien() { return inisialPasien; }
    public String getInfoPasien() { return inisialPasien; }
    public String getDokterPeminta() { return dokterPeminta; }
    public String getDiagnosis() { return diagnosis; }
    public String getStatusSampel() { return statusSampel; }
    public String getKebutuhan() { return kebutuhan; }
    public String getIdPasokan() { return idPasokan; }
    public String getInfoPasokan() { return infoPasokan; }
    public String getUnitPengirim() { return unitPengirim; }
    public String getKontakPengirim() { return kontakPengirim; }
    public String getArmada() { return armada; }
    public String getStatusPermintaan() { return statusPermintaan; }
    public String getAlasanPenolakan() { return alasanPenolakan; }
    public Double getSuhuSaatTiba() { return suhuSaatTiba; }

    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("idPermintaan", idPermintaan);
        m.put("rsTujuan", rsTujuan);
        m.put("ruanganAsal", ruanganAsal);
        m.put("noRmPasien", noRmPasien);
        m.put("inisialPasien", inisialPasien);
        m.put("dokterPeminta", dokterPeminta);
        m.put("diagnosis", diagnosis);
        m.put("statusSampel", statusSampel);
        m.put("modeUrgensi", modeUrgensi);
        m.put("sos", sos);
        m.put("kebutuhan", kebutuhan);
        m.put("daruratGolDarah", isDaruratGolDarah());
        m.put("idPasokan", idPasokan);
        m.put("infoPasokan", infoPasokan);
        m.put("unitPengirim", unitPengirim);
        m.put("kontakPengirim", kontakPengirim);
        m.put("armada", armada);
        m.put("statusPermintaan", statusPermintaan);
        m.put("alasanPenolakan", alasanPenolakan);
        m.put("suhuSaatTiba", suhuSaatTiba);
        m.put("waktuPengajuan", waktuPengajuan.format(WAKTU));
        m.put("waktuDisetujui", waktuDisetujui == null ? null : waktuDisetujui.format(WAKTU));
        m.put("waktuDiterima", waktuDiterima == null ? null : waktuDiterima.format(WAKTU));
        return m;
    }
}
