import java.awt.Desktop;
import java.net.BindException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import meddrop.abstraction.PasokanBiologis;
import meddrop.encapsulation.AkunPetugas;
import meddrop.inheritance.KantungDarah;
import meddrop.inheritance.SerumAntiBisa;
import meddrop.polymorphism.SmartDispatchService;
import meddrop.server.MedDropServer;

/**
 * Titik masuk MedDrop Command Center (web lokal).
 * Opsi: --port=8080  --web=web  --no-browser
 */
public class App {

    public static void main(String[] args) throws Exception {
        int port = 8080;
        String web = "web";
        boolean bukaBrowser = true;
        for (String a : args) {
            if (a.equals("--no-browser")) {
                bukaBrowser = false;
            } else if (a.startsWith("--port=")) {
                port = Integer.parseInt(a.substring(7));
            } else if (a.startsWith("--web=")) {
                web = a.substring(6);
            }
        }

        Path webRoot = Path.of(web);
        if (!Files.isDirectory(webRoot)) {
            System.out.println("[PERINGATAN] Folder web tidak ditemukan: " + webRoot.toAbsolutePath());
        }

        SmartDispatchService layanan = new SmartDispatchService(dataAwal());
        AkunPetugas.Registri registri = akunAwal();
        MedDropServer server = new MedDropServer(port, webRoot, layanan, registri);
        try {
            server.start();
        } catch (BindException e) {
            System.err.println("Port " + port + " sedang dipakai. Tutup aplikasi lain atau jalankan dengan --port=8081");
            System.exit(1);
        }
        Runtime.getRuntime().addShutdownHook(new Thread(server::stop));

        String url = "http://localhost:" + port;
        System.out.println("MedDrop Command Center berjalan di " + url + " (Ctrl+C untuk berhenti)");
        System.out.println("Akun demo RS/Lab  : demo_rs / demo123");
        System.out.println("Akun demo PMI/BDRS: demo_pmi / demo123");
        if (bukaBrowser) {
            bukaDiBrowser(url);
        }
    }

    private static void bukaDiBrowser(String url) {
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(new URI(url));
                return;
            }
        } catch (Exception e) {
            // jatuh ke pesan manual di bawah
        }
        System.out.println("Buka manual di browser: " + url);
    }

    private static AkunPetugas.Registri akunAwal() {
        AkunPetugas.Registri r = new AkunPetugas.Registri(Path.of("data", "akun_petugas.json"));
        r.daftarJikaBelumAda("demo_rs", "demo123", "dr. Hakim Pratama", "IGD RS PNL Medika", "0811-9000-100", AkunPetugas.PERAN_RS_LAB);
        r.daftarJikaBelumAda("demo_pmi", "demo123", "Ns. Nadia Putri (Lab UTD)", "UTD PMI Kota Pusat", "0811-2201-101", AkunPetugas.PERAN_PMI_BDRS);
        r.tetapkanAkunDemo("demo_rs", "demo_pmi");
        return r;
    }

    private static List<PasokanBiologis> dataAwal() {
        List<PasokanBiologis> s = new ArrayList<>();
        // 46 Kantung Darah lintas 24 BDRS RSUD & UTD PMI (42 aman, 4 suhu rusak)
        s.add(new KantungDarah("BLD-101", "UTD PMI Kota Pusat", "0811-2201-101 (Kurir 24 Jam)", 4.2, "A", "+", 350, "Whole Blood"));
        s.add(new KantungDarah("BLD-102", "BDRS RSUD Cut Meutia", "0812-3302-102 (BDRS)", 11.5, "AB", "-", 350, "Whole Blood"));
        s.add(new KantungDarah("BLD-103", "BDRS RSUD Harapan Kita", "0813-4403-103 (BDRS)", 3.8, "AB", "-", 250, "Packed Red Cell"));
        s.add(new KantungDarah("BLD-104", "UTD PMI Pusat Jakarta", "0811-5504-104 (IGD Link)", 2.5, "O", "-", 350, "Whole Blood"));
        s.add(new KantungDarah("BLD-105", "BDRS RSUD Dr. Soetomo", "0812-6605-105 (BDRS)", 4.6, "B", "+", 350, "Whole Blood"));
        s.add(new KantungDarah("BLD-106", "UTD PMI Kota Bandung", "0815-7706-106 (Kurir 24 Jam)", 3.1, "A", "-", 250, "Packed Red Cell"));
        s.add(new KantungDarah("BLD-107", "BDRS RSUD Dr. Sardjito", "0813-8807-107 (BDRS)", 5.2, "B", "-", 350, "Whole Blood"));
        s.add(new KantungDarah("BLD-108", "BDRS RSUD Tarakan", "0811-1008-108 (BDRS)", 4.0, "AB", "+", 350, "Whole Blood"));
        s.add(new KantungDarah("BLD-109", "UTD PMI Kota Surabaya", "0816-1109-109 (Kurir 24 Jam)", 3.5, "O", "+", 350, "Whole Blood"));

        s.add(new KantungDarah("BLD-110", "BDRS RSUP Fatmawati", "0811-2502-111 (BDRS)", 3.9, "A", "+", 350, "Packed Red Cell"));
        s.add(new KantungDarah("BLD-111", "UTD PMI Kota Semarang", "0812-2401-110 (Kurir 24 Jam)", 4.8, "A", "+", 350, "Whole Blood"));
        s.add(new KantungDarah("BLD-112", "BDRS RSUP Dr. Hasan Sadikin", "0812-2805-114 (BDRS)", 2.9, "A", "+", 250, "Packed Red Cell"));
        s.add(new KantungDarah("BLD-113", "UTD PMI Kota Medan", "0811-2906-115 (IGD Link)", 5.5, "A", "+", 350, "Whole Blood"));
        s.add(new KantungDarah("BLD-114", "BDRS RSUP Persahabatan", "0813-2603-112 (BDRS)", 9.4, "A", "+", 350, "Whole Blood"));

        s.add(new KantungDarah("BLD-115", "UTD PMI Kota Yogyakarta", "0815-2704-113 (Kurir 24 Jam)", 3.4, "A", "-", 250, "Packed Red Cell"));
        s.add(new KantungDarah("BLD-116", "BDRS RSUP H. Adam Malik", "0813-3007-116 (BDRS)", 4.1, "A", "-", 350, "Whole Blood"));
        s.add(new KantungDarah("BLD-117", "UTD PMI Kota Makassar", "0812-3108-117 (Kurir 24 Jam)", 4.7, "A", "-", 350, "Packed Red Cell"));
        s.add(new KantungDarah("BLD-118", "BDRS RSUP Sanglah", "0813-3411-120 (BDRS)", 3.0, "A", "-", 350, "Whole Blood"));

        s.add(new KantungDarah("BLD-119", "UTD PMI Kota Denpasar", "0815-3310-119 (Kurir 24 Jam)", 3.6, "B", "+", 350, "Whole Blood"));
        s.add(new KantungDarah("BLD-120", "BDRS RSUP Dr. Wahidin", "0811-3209-118 (BDRS)", 4.4, "B", "+", 250, "Packed Red Cell"));
        s.add(new KantungDarah("BLD-121", "BDRS RSUD Dr. Zainoel Abidin", "0811-3512-121 (BDRS)", 5.1, "B", "+", 350, "Whole Blood"));
        s.add(new KantungDarah("BLD-122", "UTD PMI Pusat Jakarta", "0811-5504-104 (IGD Link)", 3.2, "B", "+", 350, "Packed Red Cell"));
        s.add(new KantungDarah("BLD-123", "BDRS RSUD Pasar Minggu", "0812-2022-202 (BDRS)", 0.3, "B", "+", 350, "Whole Blood"));

        s.add(new KantungDarah("BLD-124", "UTD PMI Kota Bandung", "0815-7706-106 (Kurir 24 Jam)", 3.7, "B", "-", 250, "Packed Red Cell"));
        s.add(new KantungDarah("BLD-125", "BDRS RSUP Dr. Kariadi", "0813-2023-203 (Farmasi)", 4.9, "B", "-", 350, "Whole Blood"));
        s.add(new KantungDarah("BLD-126", "UTD PMI Kota Surabaya", "0816-1109-109 (Kurir 24 Jam)", 2.8, "B", "-", 350, "Whole Blood"));
        s.add(new KantungDarah("BLD-127", "BDRS RSUD Harapan Kita", "0813-4403-103 (BDRS)", 5.6, "B", "-", 250, "Packed Red Cell"));

        s.add(new KantungDarah("BLD-128", "UTD PMI Kota Pusat", "0811-2201-101 (Kurir 24 Jam)", 4.3, "AB", "+", 350, "Whole Blood"));
        s.add(new KantungDarah("BLD-129", "BDRS RSUD Dr. Soetomo", "0812-6605-105 (BDRS)", 3.3, "AB", "+", 250, "Trombosit"));
        s.add(new KantungDarah("BLD-130", "UTD PMI Kota Semarang", "0812-2401-110 (Kurir 24 Jam)", 4.5, "AB", "+", 350, "Whole Blood"));
        s.add(new KantungDarah("BLD-131", "BDRS RSUP Fatmawati", "0811-2502-111 (BDRS)", 5.0, "AB", "+", 350, "Plasma"));

        s.add(new KantungDarah("BLD-132", "BDRS RSUD Dr. Sardjito", "0813-8807-107 (BDRS)", 3.6, "AB", "-", 250, "Packed Red Cell"));
        s.add(new KantungDarah("BLD-133", "UTD PMI Kota Yogyakarta", "0815-2704-113 (Kurir 24 Jam)", 4.2, "AB", "-", 350, "Whole Blood"));
        s.add(new KantungDarah("BLD-134", "BDRS RSUP Dr. Hasan Sadikin", "0812-2805-114 (BDRS)", 2.7, "AB", "-", 250, "Packed Red Cell"));
        s.add(new KantungDarah("BLD-135", "UTD PMI Kota Medan", "0811-2906-115 (IGD Link)", 4.9, "AB", "-", 350, "Whole Blood"));

        s.add(new KantungDarah("BLD-136", "BDRS RSUD Tarakan", "0811-1008-108 (BDRS)", 3.8, "O", "+", 350, "Whole Blood"));
        s.add(new KantungDarah("BLD-137", "BDRS RSUP Persahabatan", "0813-2603-112 (BDRS)", 4.4, "O", "+", 350, "Packed Red Cell"));
        s.add(new KantungDarah("BLD-138", "UTD PMI Kota Makassar", "0812-3108-117 (Kurir 24 Jam)", 5.3, "O", "+", 350, "Whole Blood"));
        s.add(new KantungDarah("BLD-139", "BDRS RSUP Sanglah", "0813-3411-120 (BDRS)", 3.1, "O", "+", 250, "Packed Red Cell"));
        s.add(new KantungDarah("BLD-146", "BDRS RSUD Dr. Zainoel Abidin", "0811-3512-121 (BDRS)", 4.0, "O", "+", 350, "Whole Blood"));

        s.add(new KantungDarah("BLD-140", "UTD PMI Kota Pusat", "0811-2201-101 (Kurir 24 Jam)", 2.8, "O", "-", 350, "Whole Blood"));
        s.add(new KantungDarah("BLD-141", "BDRS RSUD Dr. Soetomo", "0812-6605-105 (BDRS)", 3.4, "O", "-", 350, "Packed Red Cell"));
        s.add(new KantungDarah("BLD-142", "UTD PMI Kota Bandung", "0815-7706-106 (Kurir 24 Jam)", 4.1, "O", "-", 350, "Whole Blood"));
        s.add(new KantungDarah("BLD-143", "BDRS RSUP Dr. Kariadi", "0813-2023-203 (Farmasi)", 3.7, "O", "-", 250, "Packed Red Cell"));
        s.add(new KantungDarah("BLD-144", "UTD PMI Kota Denpasar", "0815-3310-119 (Kurir 24 Jam)", 4.5, "O", "-", 350, "Whole Blood"));
        s.add(new KantungDarah("BLD-145", "BDRS RSUD Cut Meutia", "0812-3302-102 (BDRS)", 9.1, "O", "-", 350, "Whole Blood"));

        // 12 Serum Anti-Bisa lintas unit (10 aman, 2 suhu rusak)
        s.add(new SerumAntiBisa("SRM-201", "BDRS & Farmasi Dinkes", "0811-2021-201 (Apoteker Jaga)", 5.0, "Neurotoksin", "Anti-Bisa Kobra (Naja sputatrix)", 10));
        s.add(new SerumAntiBisa("SRM-202", "BDRS RSUD Pasar Minggu", "0812-2022-202 (BDRS)", 0.4, "Hemotoksin", "Anti-Bisa Viper (Ular Tanah)", 8));
        s.add(new SerumAntiBisa("SRM-203", "BDRS RSUP Dr. Kariadi", "0813-2023-203 (Farmasi)", 4.5, "Hemotoksin", "ABU Polivalen (Biosave)", 12));
        s.add(new SerumAntiBisa("SRM-204", "BDRS RSUP Fatmawati", "0811-2502-111 (BDRS)", 3.7, "Neurotoksin", "Anti-Bisa Welang (Bungarus fasciatus)", 10));
        s.add(new SerumAntiBisa("SRM-205", "BDRS RSUD Dr. Soetomo", "0812-6605-105 (BDRS)", 4.1, "Hemotoksin", "Anti-Bisa Viper (Calloselasma rhodostoma)", 10));
        s.add(new SerumAntiBisa("SRM-206", "BDRS RSUP H. Adam Malik", "0813-3007-116 (BDRS)", 10.8, "Neurotoksin", "ABU Polivalen (Biosave)", 6));
        s.add(new SerumAntiBisa("SRM-207", "BDRS RSUD Dr. Sardjito", "0813-8807-107 (BDRS)", 2.9, "Neurotoksin", "Anti-Bisa Kobra (Naja sputatrix)", 12));
        s.add(new SerumAntiBisa("SRM-208", "BDRS RSUP Dr. Wahidin", "0811-3209-118 (BDRS)", 5.4, "Hemotoksin", "Anti-Bisa Ular Tanah (Polivalen)", 10));
        s.add(new SerumAntiBisa("SRM-209", "BDRS RSUP Dr. Hasan Sadikin", "0812-2805-114 (BDRS)", 4.8, "Neurotoksin", "Anti-Bisa Welang (Bungarus fasciatus)", 8));
        s.add(new SerumAntiBisa("SRM-210", "UTD PMI Kota Surabaya", "0816-1109-109 (Kurir 24 Jam)", 3.2, "Hemotoksin", "ABU Polivalen (Biosave)", 10));
        s.add(new SerumAntiBisa("SRM-211", "BDRS RSUP Sanglah", "0813-3411-120 (BDRS)", 6.1, "Neurotoksin", "ABU Polivalen (Biosave)", 10));
        s.add(new SerumAntiBisa("SRM-212", "BDRS RSUD Dr. Zainoel Abidin", "0811-3512-121 (BDRS)", 5.8, "Hemotoksin", "Anti-Bisa Viper (Calloselasma rhodostoma)", 10));
        return s;
    }
}
