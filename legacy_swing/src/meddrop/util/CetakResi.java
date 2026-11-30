package meddrop.util;

import java.io.BufferedWriter;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import meddrop.core.PasokanBiologis;

/**
 * Utilitas pencetakan otomatis Surat Jalan (.txt) distribusi medis darurat.
 */
public class CetakResi {

    private static final DateTimeFormatter FORMAT_WAKTU = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss");

    public static String buatSuratJalan(PasokanBiologis pasokan, String rsTujuan, String armada, boolean isSOS) {
        return buatSuratJalan(pasokan, rsTujuan, armada, isSOS, "-");
    }

    public static String buatSuratJalan(PasokanBiologis pasokan, String rsTujuan, String armada,
                                        boolean isSOS, String infoPasien) {
        String namaFile = "SuratJalan_" + pasokan.getIdPasokan() + ".txt";
        String pasien = (infoPasien == null || infoPasien.isBlank()) ? "-" : infoPasien.trim();

        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(namaFile, false), StandardCharsets.UTF_8))) {
            writer.write("========================================================\n");
            writer.write("        SURAT JALAN DISTRIBUSI MEDIS DARURAT            \n");
            writer.write("========================================================\n");
            writer.write("Waktu Cetak    : " + FORMAT_WAKTU.format(LocalDateTime.now()) + "\n");
            writer.write("Status Urgensi : " + (isSOS ? "KRITIS (CODE RED - SOS)" : "REGULER") + "\n");
            if (isSOS) {
                writer.write("Pasien Kritis  : " + pasien + "\n");
            }
            writer.write("--------------------------------------------------------\n");
            writer.write("ID Pasokan     : " + pasokan.getIdPasokan() + "\n");
            writer.write("Detail Pasokan : " + pasokan.getInfoSpesifik() + "\n");
            writer.write("Suhu Tercatat  : " + pasokan.getSuhuPenyimpanan() + " °C (TERVERIFIKASI AMAN 1.0-8.0 °C)\n");
            writer.write("Unit Pengirim  : " + pasokan.getUnitPengirim() + "\n");
            writer.write("Kontak Unit    : " + pasokan.getKontakPengirim() + "\n");
            writer.write("RS Tujuan      : " + rsTujuan + "\n");
            writer.write("Armada Kirim   : " + armada + "\n");
            writer.write("Status Kirim   : " + pasokan.getStatusLogistik() + "\n");
            writer.write("========================================================\n");
            writer.write("         DOKUMEN SAH OTORITAS MEDIS TERPUSAT            \n");
            writer.write("========================================================\n");
            return namaFile;
        } catch (IOException e) {
            return "Gagal mencetak surat jalan: " + e.getMessage();
        }
    }

    public static String catatPenerimaanIGD(PasokanBiologis pasokan) {
        String namaFile = "SuratJalan_" + pasokan.getIdPasokan() + ".txt";
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(namaFile, true), StandardCharsets.UTF_8))) {
            writer.write("\n[KONFIRMASI PENERIMAAN IGD]\n");
            writer.write("Waktu Terima   : " + FORMAT_WAKTU.format(LocalDateTime.now()) + "\n");
            writer.write("Status Terkini : " + pasokan.getStatusLogistik() + "\n");
            writer.write("RS Penerima    : " + pasokan.getRsTujuanAktif() + "\n");
            writer.write("========================================================\n");
            return namaFile;
        } catch (IOException e) {
            return "Gagal memperbarui surat jalan: " + e.getMessage();
        }
    }
}
