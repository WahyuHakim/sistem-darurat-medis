package meddrop.polymorphism;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import meddrop.abstraction.LayananLogistik;
import meddrop.abstraction.PasokanBiologis;
import meddrop.encapsulation.PermintaanIGD;
import meddrop.encapsulation.ValidasiRantaiDingin;
import meddrop.util.SuratJalanGenerator;

/**
 * PILAR 4: POLYMORPHISM
 * - Overriding : stok bertipe PasokanBiologis, perilaku cekKompatibilitas()/tentukanKendaraan()/
 *                getInfoSpesifik() ditentukan subclass (KantungDarah vs SerumAntiBisa) saat runtime.
 * - Overloading: berbagai versi prosesPermintaan(...) untuk Reguler, SOS Code Red, unit pilihan, dan e-Blangko.
 */
public class SmartDispatchService implements LayananLogistik {

    private static final DateTimeFormatter JAM = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final int BATAS_LOG = 300;

    private final List<PasokanBiologis> stok = new CopyOnWriteArrayList<>();
    private final List<PermintaanIGD> daftarPermintaan = new CopyOnWriteArrayList<>();
    private final LinkedList<String> logs = new LinkedList<>();

    public SmartDispatchService(List<PasokanBiologis> stokAwal) {
        stok.addAll(stokAwal);
        log("Sistem MedDrop siap. " + stok.size() + " stok dimuat dari jaringan BDRS & UTD PMI.");
    }

    // ================= OVERLOADING prosesPermintaan =================

    /** OVERLOAD 1 - mode REGULER (otomatis). */
    @Override
    public Hasil prosesPermintaan(String rsTujuan, String kebutuhan) {
        return prosesPermintaan(new PermintaanIGD(rsTujuan, kebutuhan, false, "-", false), null);
    }

    /** OVERLOAD 2 - mode REGULER dengan unit/ID pasokan pilihan. */
    @Override
    public Hasil prosesPermintaan(String rsTujuan, String kebutuhan, String idPasokanPilihan) {
        return prosesPermintaan(new PermintaanIGD(rsTujuan, kebutuhan, false, "-", false), idPasokanPilihan);
    }

    /** OVERLOAD 3 - mode DARURAT SOS / Code Red (otomatis). */
    @Override
    public Hasil prosesPermintaan(String rsTujuan, String kebutuhan, String infoPasienKritis, boolean daruratGolDarah) {
        return prosesPermintaan(new PermintaanIGD(rsTujuan, kebutuhan, true, infoPasienKritis, daruratGolDarah), null);
    }

    /** OVERLOAD 4 - mode DARURAT SOS / Code Red dengan unit/ID pasokan pilihan. */
    @Override
    public Hasil prosesPermintaan(String rsTujuan, String kebutuhan, String infoPasienKritis,
                                  boolean daruratGolDarah, String idPasokanPilihan) {
        return prosesPermintaan(new PermintaanIGD(rsTujuan, kebutuhan, true, infoPasienKritis, daruratGolDarah), idPasokanPilihan);
    }

    /** OVERLOAD 5 - e-Blangko lengkap (otomatis). */
    @Override
    public Hasil prosesPermintaan(PermintaanIGD permintaan) {
        return prosesPermintaan(permintaan, null);
    }

    /** OVERLOAD 6 - e-Blangko lengkap dengan unit/ID pasokan pilihan. */
    @Override
    public synchronized Hasil prosesPermintaan(PermintaanIGD req, String idPasokanPilihan) {
        if (req == null) {
            return Hasil.gagal("INPUT_TIDAK_VALID", "Data e-Blangko wajib diisi");
        }
        boolean sos = req.isSos();
        boolean unknown = req.isDaruratGolDarah();
        String target = unknown ? "O-" : req.getKebutuhan();
        String idPilih = idPasokanPilihan == null ? "" : idPasokanPilihan.trim();

        if (sos) {
            log("[E-BLANGKO SOS] " + req.getIdPermintaan() + " | Pasien: " + req.getInisialPasien()
                    + " (" + req.getRuanganAsal() + ") | RS: " + req.getRsTujuan());
        } else {
            log("[E-BLANGKO REGULER] " + req.getIdPermintaan() + " dari " + req.getRsTujuan()
                    + " (" + req.getRuanganAsal() + ") untuk [" + target + "]");
        }
        if (unknown) {
            log("[PROTOKOL O-] " + req.getStatusSampel() + " -> diarahkan ke stok darurat O- yang layak pakai");
        }

        PasokanBiologis pilihan = null;
        if (!idPilih.isEmpty()) {
            Optional<PasokanBiologis> ops = cariById(idPilih);
            if (ops.isEmpty()) {
                return Hasil.gagal("TIDAK_DITEMUKAN", "Stok pilihan tidak ditemukan: " + idPilih);
            }
            PasokanBiologis p = ops.get();
            if (!p.isLayakPakai()) {
                log("  [DITOLAK SUHU] " + p.getIdPasokan() + " (" + p.getUnitPengirim() + ") suhu "
                        + p.getSuhuPenyimpanan() + " C di luar 1.0-8.0 C, diblokir");
                return Hasil.gagal("STATUS_TIDAK_VALID", "Stok " + p.getIdPasokan() + " bersuhu rusak dan diblokir");
            }
            if (!PasokanBiologis.STATUS_TERSEDIA.equals(p.getStatusLogistik())) {
                log("  [CEGAH REBUTAN STOK] " + p.getIdPasokan() + " berstatus " + p.getStatusLogistik());
                return Hasil.gagal("STATUS_TIDAK_VALID", "Stok " + p.getIdPasokan()
                        + " sudah berstatus " + p.getStatusLogistik() + " dan tidak bisa dibooking ganda");
            }
            if (!p.cekKompatibilitas(target) || (!sos && !p.getKodeKebutuhan().equalsIgnoreCase(target))) {
                return Hasil.gagal("INPUT_TIDAK_VALID", "Stok " + p.getIdPasokan() + " (" + p.getKodeKebutuhan()
                        + ") tidak cocok untuk kebutuhan " + target + (sos ? "" : " pada mode Reguler"));
            }
            pilihan = p;
            log("[UNIT PILIHAN] " + p.getIdPasokan() + " dari " + p.getUnitPengirim());
        } else {
            for (PasokanBiologis p : stok) {
                if (!p.getKodeKebutuhan().equalsIgnoreCase(target)) {
                    continue;
                }
                if (!p.isLayakPakai()) {
                    log("  [DITOLAK SUHU] " + p.getIdPasokan() + " (" + p.getUnitPengirim() + ") suhu "
                            + p.getSuhuPenyimpanan() + " C di luar 1.0-8.0 C, diblokir");
                } else if (!PasokanBiologis.STATUS_TERSEDIA.equals(p.getStatusLogistik())) {
                    log("  [CEGAH REBUTAN STOK] " + p.getIdPasokan() + " berstatus " + p.getStatusLogistik());
                } else if (pilihan == null && p.cekKompatibilitas(target)) {
                    pilihan = p;
                }
            }
            if (pilihan == null && sos && target.matches("^(A|B|AB|O)[+-]$")) {
                for (PasokanBiologis p : stok) {
                    if (p.siapDikirim() && p.cekKompatibilitas(target)) {
                        pilihan = p;
                        log("[DONOR UNIVERSAL O-] Stok " + target + " tidak tersedia, memilih O- darurat: " + p.getIdPasokan());
                        break;
                    }
                }
            }
        }

        if (pilihan == null) {
            log("[PERINGATAN] Tidak ada stok aman & TERSEDIA untuk " + target);
            return Hasil.gagal("TIDAK_ADA_STOK", "Tidak ada stok aman dan tersedia untuk " + target
                    + (sos ? "" : ". Gunakan mode SOS bila kondisi darurat."));
        }

        pilihan.tandaiDibooking(req.getIdPermintaan(), req.getRsTujuan(), sos, req.getInisialPasien());
        req.ikatPasokan(pilihan);
        daftarPermintaan.add(req);
        log("[DIBOOKING] " + pilihan.getIdPasokan() + " dikunci untuk " + req.getIdPermintaan()
                + " -> menunggu konfirmasi PMI/BDRS (" + pilihan.getUnitPengirim() + ")");
        return Hasil.sukses(
                "e-Blangko " + req.getIdPermintaan() + " diajukan; stok " + pilihan.getIdPasokan()
                        + " dikunci (DIBOOKING) menunggu konfirmasi PMI/BDRS",
                pilihan, req, null);
    }

    // ================= Alur dua arah PMI/BDRS & RS/Lab =================

    @Override
    public synchronized Hasil setujuiPermintaan(String idPermintaan) {
        return setujuiPermintaan(idPermintaan, null);
    }

    @Override
    public synchronized Hasil setujuiPermintaan(String idPermintaan, String unitPetugas) {
        Optional<PermintaanIGD> ops = cariPermintaanById(idPermintaan);
        if (ops.isEmpty()) {
            return Hasil.gagal("TIDAK_DITEMUKAN", "e-Blangko tidak ditemukan: " + idPermintaan);
        }
        PermintaanIGD req = ops.get();
        Hasil cekUnit = validasiKepemilikanUnit(req, unitPetugas);
        if (cekUnit != null) {
            return cekUnit;
        }
        if (!PermintaanIGD.STATUS_MENUNGGU.equals(req.getStatusPermintaan())) {
            return Hasil.gagal("STATUS_TIDAK_VALID", "e-Blangko " + req.getIdPermintaan()
                    + " berstatus " + req.getStatusPermintaan());
        }
        PasokanBiologis p = cariById(req.getIdPasokan()).orElse(null);
        if (p == null) {
            return Hasil.gagal("TIDAK_DITEMUKAN", "Stok terkait tidak ditemukan: " + req.getIdPasokan());
        }
        if (!PasokanBiologis.STATUS_DIBOOKING.equals(p.getStatusLogistik()) || !p.isLayakPakai()) {
            return Hasil.gagal("STATUS_TIDAK_VALID", "Stok " + p.getIdPasokan() + " tidak dalam status DIBOOKING aman");
        }

        // Polimorfisme tentukanKendaraan() berdasarkan subclass & mode SOS
        String armada = p.tentukanKendaraan(req.isSos());
        p.tandaiDikirim(armada);
        req.setujui(armada);
        String file = simpanSuratJalan(p, req);

        log("[DISETUJUI PMI/BDRS] " + req.getIdPermintaan() + " | " + p.getIdPasokan()
                + " (" + p.getInfoSpesifik() + ") -> " + req.getRsTujuan());
        log("  Armada: " + armada + " | Status: " + p.getStatusLogistik());
        return Hasil.sukses(
                "Permintaan " + req.getIdPermintaan() + " disetujui; " + p.getIdPasokan() + " sedang dalam pengiriman",
                p, req, file);
    }

    @Override
    public synchronized Hasil tolakPermintaan(String idPermintaan, String alasan) {
        return tolakPermintaan(idPermintaan, alasan, null);
    }

    @Override
    public synchronized Hasil tolakPermintaan(String idPermintaan, String alasan, String unitPetugas) {
        Optional<PermintaanIGD> ops = cariPermintaanById(idPermintaan);
        if (ops.isEmpty()) {
            return Hasil.gagal("TIDAK_DITEMUKAN", "e-Blangko tidak ditemukan: " + idPermintaan);
        }
        PermintaanIGD req = ops.get();
        Hasil cekUnit = validasiKepemilikanUnit(req, unitPetugas);
        if (cekUnit != null) {
            return cekUnit;
        }
        if (!PermintaanIGD.STATUS_MENUNGGU.equals(req.getStatusPermintaan())) {
            return Hasil.gagal("STATUS_TIDAK_VALID", "e-Blangko " + req.getIdPermintaan()
                    + " berstatus " + req.getStatusPermintaan());
        }
        req.tolak(alasan);
        PasokanBiologis p = cariById(req.getIdPasokan()).orElse(null);
        if (p != null) {
            p.lepasBooking();
        }
        log("[DITOLAK PMI/BDRS] " + req.getIdPermintaan() + " ditolak (" + req.getAlasanPenolakan()
                + "). Stok " + req.getIdPasokan() + " dilepas kembali ke TERSEDIA");
        return Hasil.sukses(
                "Permintaan " + req.getIdPermintaan() + " ditolak; stok " + req.getIdPasokan() + " kembali TERSEDIA",
                p, req, null);
    }

    private Hasil validasiKepemilikanUnit(PermintaanIGD req, String unitPetugas) {
        if (unitPetugas == null || unitPetugas.isBlank()) {
            return null;
        }
        String unitAkun = unitPetugas.trim();
        String unitTarget = req.getUnitPengirim() == null ? "" : req.getUnitPengirim().trim();
        if (!unitTarget.equalsIgnoreCase(unitAkun)) {
            log("[AKSES DITOLAK] " + req.getIdPermintaan() + " ditujukan ke " + unitTarget + ", bukan " + unitAkun);
            return Hasil.gagal("AKSES_DITOLAK",
                    "Akses ditolak: permintaan ini ditujukan ke " + unitTarget + ", bukan unit Anda (" + unitAkun + ").");
        }
        return null;
    }

    @Override
    public synchronized Hasil konfirmasiPenerimaan(String idPasokanAtauPermintaan, double suhuSaatTiba) {
        if (Double.isNaN(suhuSaatTiba) || Double.isInfinite(suhuSaatTiba)) {
            return Hasil.gagal("INPUT_TIDAK_VALID", "Suhu saat tiba harus berupa angka");
        }
        String key = idPasokanAtauPermintaan == null ? "" : idPasokanAtauPermintaan.trim();
        PasokanBiologis item = cariById(key).orElse(null);
        PermintaanIGD req = null;
        if (item == null) {
            req = cariPermintaanById(key).orElse(null);
            if (req != null) {
                item = cariById(req.getIdPasokan()).orElse(null);
            }
        }
        if (item == null) {
            return Hasil.gagal("TIDAK_DITEMUKAN", "Pasokan atau e-Blangko tidak ditemukan: " + key);
        }
        if (!PasokanBiologis.STATUS_DIKIRIM.equals(item.getStatusLogistik())) {
            return Hasil.gagal("STATUS_TIDAK_VALID", "Pasokan berstatus " + item.getStatusLogistik()
                    + "; hanya yang SEDANG DALAM PENGIRIMAN bisa dikonfirmasi");
        }
        if (req == null) {
            req = cariPermintaanById(item.getIdPermintaanAktif()).orElse(null);
        }

        boolean aman = ValidasiRantaiDingin.isAman(suhuSaatTiba);
        item.tandaiDiterima(suhuSaatTiba);
        if (req != null && PermintaanIGD.STATUS_DIKIRIM.equals(req.getStatusPermintaan())) {
            req.konfirmasiTiba(suhuSaatTiba, aman);
        }
        String file = simpanSuratJalan(item, req);

        if (aman) {
            log("[DITERIMA RS] " + item.getIdPasokan() + " tiba di " + item.getRsTujuan()
                    + " dengan suhu aman " + suhuSaatTiba + " C");
            return Hasil.sukses(
                    "Pasokan " + item.getIdPasokan() + " diterima RS " + item.getRsTujuan()
                            + " (suhu tiba " + suhuSaatTiba + " C aman)",
                    item, req, file);
        }
        log("[RANTAI PUTUS DI JALAN] " + item.getIdPasokan() + " tiba di " + item.getRsTujuan()
                + " dengan suhu " + suhuSaatTiba + " C (di luar 1.0-8.0 C) -> TIDAK LAYAK TRANSFUSI");
        return Hasil.sukses(
                "PERINGATAN: Suhu tiba " + suhuSaatTiba + " C di luar 1.0-8.0 C! "
                        + item.getIdPasokan() + " ditandai RANTAI DINGIN PUTUS DI JALAN",
                item, req, file);
    }

    private String simpanSuratJalan(PasokanBiologis p, PermintaanIGD req) {
        try {
            return SuratJalanGenerator.simpan(p, req);
        } catch (RuntimeException e) {
            log("[PERINGATAN] Surat jalan gagal disimpan: " + e.getMessage());
            return null;
        }
    }

    // ================= Query stok & e-Blangko =================

    public synchronized void tambahStok(PasokanBiologis p) {
        if (cariById(p.getIdPasokan()).isPresent()) {
            throw new IllegalStateException("ID pasokan sudah ada: " + p.getIdPasokan());
        }
        stok.add(p);
        log("[STOK BARU] " + p.getIdPasokan() + " - " + p.getInfoSpesifik() + " dari " + p.getUnitPengirim()
                + (p.isLayakPakai() ? "" : " | SUHU RUSAK " + p.getSuhuPenyimpanan() + " C, diblokir"));
    }

    public Optional<PasokanBiologis> cariById(String id) {
        if (id == null) {
            return Optional.empty();
        }
        for (PasokanBiologis p : stok) {
            if (p.getIdPasokan().equalsIgnoreCase(id.trim())) {
                return Optional.of(p);
            }
        }
        return Optional.empty();
    }

    public Optional<PermintaanIGD> cariPermintaanById(String idPermintaan) {
        if (idPermintaan == null) {
            return Optional.empty();
        }
        for (PermintaanIGD r : daftarPermintaan) {
            if (r.getIdPermintaan().equalsIgnoreCase(idPermintaan.trim())) {
                return Optional.of(r);
            }
        }
        return Optional.empty();
    }

    /** Urutkan: MENUNGGU KONFIRMASI di atas, SOS_CODE_RED di atas REGULER, lalu terbaru. */
    public List<PermintaanIGD> daftarPermintaanTerurut() {
        List<PermintaanIGD> list = new ArrayList<>(daftarPermintaan);
        list.sort((a, b) -> {
            int p = Integer.compare(prioritasPermintaan(a), prioritasPermintaan(b));
            if (p != 0) {
                return p;
            }
            int s = Boolean.compare(b.isSos(), a.isSos());
            if (s != 0) {
                return s;
            }
            return b.getWaktuPengajuan().compareTo(a.getWaktuPengajuan());
        });
        return list;
    }

    private int prioritasPermintaan(PermintaanIGD r) {
        switch (r.getStatusPermintaan()) {
            case PermintaanIGD.STATUS_MENUNGGU:
                return 0;
            case PermintaanIGD.STATUS_DIKIRIM:
                return 1;
            case PermintaanIGD.STATUS_DITERIMA:
            case PermintaanIGD.STATUS_RANTAI_PUTUS:
                return 2;
            default:
                return 3;
        }
    }

    /** Filter instan. status: SEMUA | READY | DIBOOKING | DITOLAK | DALAM_KIRIM | DITERIMA | RANTAI_PUTUS. */
    public List<PasokanBiologis> filter(String q, String jenis, String status) {
        String kata = q == null ? "" : q.trim().toLowerCase();
        String j = jenis == null ? "" : jenis.trim().toUpperCase();
        String st = status == null ? "SEMUA" : status.trim().toUpperCase();
        List<PasokanBiologis> hasil = new ArrayList<>();
        for (PasokanBiologis p : stok) {
            String teks = (p.getIdPasokan() + " " + p.getUnitPengirim() + " " + p.getKontakPengirim() + " "
                    + p.getInfoSpesifik() + " " + p.getKodeKebutuhan() + " " + p.getStatusLogistik() + " "
                    + p.getRsTujuan() + " " + p.getIdPermintaanAktif()).toLowerCase();
            boolean cocokKata = kata.isEmpty() || teks.contains(kata);
            boolean cocokJenis = j.isEmpty() || j.equals("SEMUA") || p.getJenis().equals(j);
            boolean cocokStatus;
            switch (st) {
                case "READY":
                    cocokStatus = p.siapDikirim();
                    break;
                case "DIBOOKING":
                    cocokStatus = PasokanBiologis.STATUS_DIBOOKING.equals(p.getStatusLogistik());
                    break;
                case "DITOLAK":
                    cocokStatus = !p.isLayakPakai();
                    break;
                case "DALAM_KIRIM":
                    cocokStatus = PasokanBiologis.STATUS_DIKIRIM.equals(p.getStatusLogistik());
                    break;
                case "DITERIMA":
                    cocokStatus = PasokanBiologis.STATUS_DITERIMA.equals(p.getStatusLogistik());
                    break;
                case "RANTAI_PUTUS":
                    cocokStatus = PasokanBiologis.STATUS_RANTAI_PUTUS.equals(p.getStatusLogistik());
                    break;
                default:
                    cocokStatus = true;
                    break;
            }
            if (cocokKata && cocokJenis && cocokStatus) {
                hasil.add(p);
            }
        }
        return hasil;
    }

    public Map<String, Object> ringkasan() {
        int ready = 0;
        int dibooking = 0;
        int ditolak = 0;
        int dikirim = 0;
        int diterima = 0;
        int rantaiPutus = 0;
        for (PasokanBiologis p : stok) {
            if (!p.isLayakPakai()) {
                ditolak++;
            }
            if (p.siapDikirim()) {
                ready++;
            }
            switch (p.getStatusLogistik()) {
                case PasokanBiologis.STATUS_DIBOOKING:
                    dibooking++;
                    break;
                case PasokanBiologis.STATUS_DIKIRIM:
                    dikirim++;
                    break;
                case PasokanBiologis.STATUS_DITERIMA:
                    diterima++;
                    break;
                case PasokanBiologis.STATUS_RANTAI_PUTUS:
                    rantaiPutus++;
                    break;
                default:
                    break;
            }
        }
        int menunggu = 0;
        for (PermintaanIGD r : daftarPermintaan) {
            if (PermintaanIGD.STATUS_MENUNGGU.equals(r.getStatusPermintaan())) {
                menunggu++;
            }
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("total", stok.size());
        m.put("ready", ready);
        m.put("dibooking", dibooking);
        m.put("ditolak", ditolak);
        m.put("dalamKirim", dikirim);
        m.put("diterima", diterima);
        m.put("rantaiPutus", rantaiPutus);
        m.put("menungguKonfirmasi", menunggu);
        return m;
    }

    // ================= Log radar =================

    public final void log(String pesan) {
        synchronized (logs) {
            logs.add("[" + LocalTime.now().format(JAM) + "] " + pesan);
            while (logs.size() > BATAS_LOG) {
                logs.removeFirst();
            }
        }
    }

    public List<String> getLogs() {
        synchronized (logs) {
            return new ArrayList<>(logs);
        }
    }

    public void clearLogs() {
        synchronized (logs) {
            logs.clear();
        }
    }
}
