package meddrop.util;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import meddrop.abstraction.PasokanBiologis;
import meddrop.encapsulation.PermintaanIGD;
import meddrop.encapsulation.ValidasiRantaiDingin;

/**
 * Membuat dan menyimpan surat jalan distribusi (.txt) lengkap dengan detail
 * e-Blangko.
 */
public final class SuratJalanGenerator {

    private static final DateTimeFormatter WAKTU = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss");
    private static final String GARIS = "========================================================\n";

    private SuratJalanGenerator() {
    }

    public static String namaFile(PasokanBiologis p) {
        return "SuratJalan_" + p.getIdPasokan() + ".txt";
    }

    public static String buatIsi(PasokanBiologis p) {
        return buatIsi(p, null);
    }

    public static String buatIsi(PasokanBiologis p, PermintaanIGD req) {
        String st = p.getStatusLogistik();
        if (PasokanBiologis.STATUS_TERSEDIA.equals(st) || PasokanBiologis.STATUS_DIBOOKING.equals(st)) {
            throw new IllegalStateException("Pasokan " + p.getIdPasokan()
                    + " belum disetujui PMI/BDRS, surat jalan belum tersedia");
        }
        StringBuilder sb = new StringBuilder();
        sb.append(GARIS);
        sb.append("        SURAT JALAN DISTRIBUSI MEDIS DARURAT\n");
        sb.append(GARIS);
        sb.append("Waktu Cetak    : ").append(LocalDateTime.now().format(WAKTU)).append('\n');
        sb.append("Status Urgensi : ").append(p.isSos() ? "KRITIS (CODE RED - SOS)" : "REGULER").append('\n');
        if (req != null) {
            sb.append("No. e-Blangko  : ").append(req.getIdPermintaan()).append('\n');
            sb.append("Ruangan Asal   : ").append(req.getRuanganAsal()).append('\n');
            sb.append("No. RM Pasien  : ").append(req.getNoRmPasien()).append('\n');
            sb.append("Inisial Pasien : ").append(req.getInisialPasien()).append('\n');
            sb.append("Dokter Peminta : ").append(req.getDokterPeminta()).append('\n');
            sb.append("Diagnosis      : ").append(req.getDiagnosis()).append('\n');
            sb.append("Status Sampel  : ").append(req.getStatusSampel()).append('\n');
            sb.append("Waktu Pengajuan: ").append(formatWaktu(req.getWaktuPengajuan())).append('\n');
            sb.append("Waktu Disetujui: ").append(formatWaktu(req.getWaktuDisetujui())).append('\n');
        } else if (p.isSos()) {
            sb.append("Pasien Kritis  : ").append(p.getInfoPasien()).append('\n');
        }
        sb.append("--------------------------------------------------------\n");
        sb.append("ID Pasokan     : ").append(p.getIdPasokan()).append('\n');
        sb.append("Detail Pasokan : ").append(p.getInfoSpesifik()).append('\n');
        sb.append("Suhu Awal Unit : ").append(p.getSuhuPenyimpanan()).append(" C (TERVERIFIKASI AMAN 1.0-8.0 C)\n");
        sb.append("Unit Pengirim  : ").append(p.getUnitPengirim()).append('\n');
        sb.append("Kontak Pengirim: ").append(p.getKontakPengirim()).append('\n');
        sb.append("RS Tujuan      : ").append(p.getRsTujuan()).append('\n');
        sb.append("Armada Kirim   : ").append(p.getArmada()).append('\n');
        sb.append("Waktu Kirim    : ").append(formatWaktu(p.getWaktuKirim())).append('\n');
        sb.append("Status Kirim   : ").append(p.getStatusLogistik()).append('\n');
        if (p.getWaktuTerima() != null) {
            sb.append("Waktu Diterima : ").append(formatWaktu(p.getWaktuTerima())).append('\n');
        }
        if (p.getSuhuSaatTiba() != null) {
            boolean aman = ValidasiRantaiDingin.isAman(p.getSuhuSaatTiba());
            sb.append("Suhu Saat Tiba : ").append(p.getSuhuSaatTiba()).append(" C (")
                    .append(aman ? "TERVERIFIKASI AMAN 1.0-8.0 C" : "RANTAI DINGIN PUTUS - TIDAK LAYAK TRANSFUSI")
                    .append(")\n");
        }
        sb.append(GARIS);
        sb.append("      DOKUMEN SAH OTORITAS MEDIS TERPUSAT\n");
        sb.append(GARIS);
        return sb.toString();
    }

    public static String simpan(PasokanBiologis p) {
        return simpan(p, null);
    }

    /**
     * Menyimpan ke SuratJalan_[ID].txt (UTF-8) di direktori kerja; mengembalikan
     * nama file.
     */
    public static String simpan(PasokanBiologis p, PermintaanIGD req) {
        String isi = buatIsi(p, req);
        Path file = Path.of(namaFile(p));
        try {
            Files.writeString(file, isi, StandardCharsets.UTF_8);
            return file.getFileName().toString();
        } catch (IOException e) {
            throw new UncheckedIOException("Gagal menulis " + file + ": " + e.getMessage(), e);
        }
    }

    private static String formatWaktu(LocalDateTime w) {
        return w == null ? "-" : w.format(WAKTU);
    }
}
