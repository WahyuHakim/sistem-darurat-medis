package meddrop.server;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.Executors;
import meddrop.abstraction.LayananLogistik;
import meddrop.abstraction.LayananLogistik.Hasil;
import meddrop.abstraction.PasokanBiologis;
import meddrop.encapsulation.AkunPetugas;
import meddrop.encapsulation.PermintaanIGD;
import meddrop.encapsulation.ValidasiRantaiDingin;
import meddrop.inheritance.KantungDarah;
import meddrop.inheritance.SerumAntiBisa;
import meddrop.polymorphism.SmartDispatchService;
import meddrop.util.JsonHelper;
import meddrop.util.SuratJalanGenerator;

/**
 * Server HTTP lokal (com.sun.net.httpserver) + REST API dua arah MedDrop.
 * Hanya mendengarkan di loopback (localhost).
 */
public class MedDropServer {

    private static final String COOKIE = "MEDDROP_SESSION";
    private static final int MAKS_BODY = 64 * 1024;

    private static final Set<String> BUTUH_LOGIN = Set.of(
            "POST /api/stok", "POST /api/stok/konfirmasi",
            "POST /api/dispatch/reguler", "POST /api/dispatch/sos",
            "GET /api/permintaan", "POST /api/permintaan/setujui", "POST /api/permintaan/tolak",
            "POST /api/auth/profile",
            "POST /api/logs/clear", "GET /api/surat-jalan");
    private static final Set<String> PATH_API = Set.of(
            "/api/stok", "/api/stok/konfirmasi",
            "/api/dispatch/reguler", "/api/dispatch/sos",
            "/api/permintaan", "/api/permintaan/setujui", "/api/permintaan/tolak",
            "/api/auth/login", "/api/auth/register", "/api/auth/logout", "/api/auth/me", "/api/auth/profile",
            "/api/logs", "/api/logs/clear", "/api/surat-jalan");
    private static final Map<String, String> MIME = Map.ofEntries(
            Map.entry("html", "text/html; charset=utf-8"), Map.entry("css", "text/css; charset=utf-8"),
            Map.entry("js", "text/javascript; charset=utf-8"), Map.entry("json", "application/json; charset=utf-8"),
            Map.entry("svg", "image/svg+xml"), Map.entry("png", "image/png"), Map.entry("jpg", "image/jpeg"),
            Map.entry("ico", "image/x-icon"), Map.entry("txt", "text/plain; charset=utf-8"));

    private final int port;
    private final Path webRoot;
    private final SmartDispatchService layanan;
    private final AkunPetugas.Registri registri;
    private HttpServer server;

    public MedDropServer(int port, Path webRoot, SmartDispatchService layanan, AkunPetugas.Registri registri) {
        this.port = port;
        this.webRoot = webRoot.toAbsolutePath().normalize();
        this.layanan = layanan;
        this.registri = registri;
    }

    public void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 0);
        server.createContext("/", this::tangani);
        server.setExecutor(Executors.newFixedThreadPool(8));
        server.start();
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    // ================= Routing =================

    private void tangani(HttpExchange ex) throws IOException {
        try {
            String path = ex.getRequestURI().getPath();
            if (path.startsWith("/api/")) {
                api(ex, path);
            } else {
                statis(ex, path);
            }
        } catch (IllegalArgumentException e) {
            kirimJson(ex, 400, pesanError(e.getMessage()));
        } catch (IllegalStateException e) {
            kirimJson(ex, 409, pesanError(e.getMessage()));
        } catch (Exception e) {
            kirimJson(ex, 500, pesanError("Kesalahan server: " + e.getMessage()));
        } finally {
            ex.close();
        }
    }

    private void api(HttpExchange ex, String path) throws IOException {
        String kunci = ex.getRequestMethod() + " " + path;
        AkunPetugas akun = akunAktif(ex).orElse(null);
        if (BUTUH_LOGIN.contains(kunci) && akun == null) {
            kirimJson(ex, 401, pesanError("Login sebagai petugas diperlukan"));
            return;
        }
        switch (kunci) {
            case "GET /api/stok":
                daftarStok(ex);
                break;
            case "POST /api/stok":
                if (!izinkan(ex, akun.isPmiBdrs(), "Hanya petugas UTD PMI / BDRS (PMI_BDRS) yang boleh menambah stok")) {
                    return;
                }
                tambahStok(ex, akun);
                break;
            case "POST /api/stok/konfirmasi":
                if (!izinkan(ex, akun.isRsLab(), "Hanya petugas RS / Laboratorium (RS_LAB) yang boleh mengonfirmasi kedatangan")) {
                    return;
                }
                konfirmasi(ex);
                break;
            case "POST /api/dispatch/reguler":
                if (!izinkan(ex, akun.isRsLab(), "Hanya petugas RS / Laboratorium (RS_LAB) yang boleh mengajukan e-Blangko")) {
                    return;
                }
                dispatch(ex, akun, false);
                break;
            case "POST /api/dispatch/sos":
                if (!izinkan(ex, akun.isRsLab(), "Hanya petugas RS / Laboratorium (RS_LAB) yang boleh mengajukan e-Blangko SOS")) {
                    return;
                }
                dispatch(ex, akun, true);
                break;
            case "GET /api/permintaan":
                daftarPermintaan(ex);
                break;
            case "POST /api/permintaan/setujui":
                if (!izinkan(ex, akun.isPmiBdrs(), "Hanya petugas UTD PMI / BDRS (PMI_BDRS) yang boleh menyetujui permintaan")) {
                    return;
                }
                setujuiPermintaan(ex, akun);
                break;
            case "POST /api/permintaan/tolak":
                if (!izinkan(ex, akun.isPmiBdrs(), "Hanya petugas UTD PMI / BDRS (PMI_BDRS) yang boleh menolak permintaan")) {
                    return;
                }
                tolakPermintaan(ex, akun);
                break;
            case "POST /api/auth/login":
                login(ex);
                break;
            case "POST /api/auth/register":
                register(ex);
                break;
            case "POST /api/auth/logout":
                logout(ex);
                break;
            case "GET /api/auth/me":
                me(ex, akun);
                break;
            case "POST /api/auth/profile":
                perbaruiProfil(ex, akun);
                break;
            case "GET /api/logs":
                kirimJson(ex, 200, peta("logs", layanan.getLogs()));
                break;
            case "POST /api/logs/clear":
                layanan.clearLogs();
                layanan.log("Log dibersihkan oleh " + akun.getUsername());
                kirimJson(ex, 200, peta("berhasil", true));
                break;
            case "GET /api/surat-jalan":
                suratJalan(ex);
                break;
            default:
                if (PATH_API.contains(path)) {
                    kirimJson(ex, 405, pesanError("Method tidak didukung untuk " + path));
                } else {
                    kirimJson(ex, 404, pesanError("Endpoint tidak ditemukan: " + path));
                }
                break;
        }
    }

    private boolean izinkan(HttpExchange ex, boolean boleh, String pesan) throws IOException {
        if (!boleh) {
            kirimJson(ex, 403, pesanError(pesan));
            return false;
        }
        return true;
    }

    // ================= Stok =================

    private void daftarStok(HttpExchange ex) throws IOException {
        Map<String, String> q = query(ex);
        List<Object> data = new ArrayList<>();
        for (PasokanBiologis p : layanan.filter(q.get("q"), q.get("jenis"), q.get("status"))) {
            data.add(ringkas(p));
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("jumlah", data.size());
        out.put("ringkasan", layanan.ringkasan());
        out.put("data", data);
        kirimJson(ex, 200, out);
    }

    private void tambahStok(HttpExchange ex, AkunPetugas akun) throws IOException {
        Map<String, Object> b = body(ex);
        Double suhu = JsonHelper.getNumber(b, "suhu");
        if (suhu == null) {
            throw new IllegalArgumentException("Suhu wajib berupa angka");
        }
        String jenis = JsonHelper.getString(b, "jenis", "").toUpperCase();
        String unit = akun.getUnitRs();
        String kontak = JsonHelper.getString(b, "kontak", akun.getKontak());
        PasokanBiologis p;
        if (jenis.equals("DARAH")) {
            p = new KantungDarah(idBaru(b, "BLD-", 147), unit, kontak, suhu,
                    JsonHelper.getString(b, "golonganDarah", ""), JsonHelper.getString(b, "rhesus", ""),
                    angkaBulat(b, "volumeMl", 350), JsonHelper.getString(b, "komponen", "Whole Blood"));
        } else if (jenis.equals("SERUM")) {
            p = new SerumAntiBisa(idBaru(b, "SRM-", 213), unit, kontak, suhu,
                    JsonHelper.getString(b, "jenisToksin", ""), JsonHelper.getString(b, "namaSerum", ""),
                    angkaBulat(b, "dosisVial", 10));
        } else {
            throw new IllegalArgumentException("Jenis harus DARAH atau SERUM");
        }
        layanan.tambahStok(p);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("berhasil", true);
        out.put("data", ringkas(p));
        out.put("peringatan", p.isLayakPakai() ? null : ValidasiRantaiDingin.keterangan(p.getSuhuPenyimpanan()));
        kirimJson(ex, 201, out);
    }

    private String idBaru(Map<String, Object> b, String prefix, int mulai) {
        String id = JsonHelper.getString(b, "id", "");
        if (!id.isEmpty()) {
            return id;
        }
        int n = mulai;
        while (layanan.cariById(prefix + n).isPresent()) {
            n++;
        }
        return prefix + n;
    }

    private int angkaBulat(Map<String, Object> b, String key, int def) {
        Double d = JsonHelper.getNumber(b, key);
        if (b.get(key) != null && d == null) {
            throw new IllegalArgumentException(key + " harus berupa angka");
        }
        return d == null ? def : (int) Math.round(d);
    }

    private void konfirmasi(HttpExchange ex) throws IOException {
        Map<String, Object> b = body(ex);
        String idTarget = JsonHelper.getString(b, "idPasokan",
                JsonHelper.getString(b, "id", JsonHelper.getString(b, "idPermintaan", "")));
        Double suhuSaatTiba = JsonHelper.getNumber(b, "suhuSaatTiba");
        if (suhuSaatTiba == null) {
            throw new IllegalArgumentException("Suhu saat tiba wajib diisi berupa angka");
        }
        Hasil h = layanan.konfirmasiPenerimaan(idTarget, suhuSaatTiba);
        Map<String, Object> ekstra = new LinkedHashMap<>();
        boolean aman = ValidasiRantaiDingin.isAman(suhuSaatTiba);
        ekstra.put("suhuSaatTiba", suhuSaatTiba);
        ekstra.put("suhuAman", aman);
        ekstra.put("peringatan", aman ? null : ValidasiRantaiDingin.keterangan(suhuSaatTiba));
        kirimHasil(ex, h, null, ekstra);
    }

    // ================= e-Blangko & Smart Dispatch =================

    private void dispatch(HttpExchange ex, AkunPetugas akun, boolean sos) throws IOException {
        Map<String, Object> b = body(ex);
        boolean daruratGol = sos && JsonHelper.getBoolean(b, "daruratGolDarah", false);
        String inisial = JsonHelper.getString(b, "inisialPasien", JsonHelper.getString(b, "infoPasien", ""));
        String dokter = JsonHelper.getString(b, "dokterPeminta", akun.getNamaLengkap());
        PermintaanIGD req = new PermintaanIGD(
                JsonHelper.getString(b, "rsTujuan", akun.getUnitRs()),
                JsonHelper.getString(b, "ruanganAsal", PermintaanIGD.RUANGAN_IGD),
                JsonHelper.getString(b, "noRmPasien", "-"),
                inisial,
                dokter,
                JsonHelper.getString(b, "diagnosis", ""),
                JsonHelper.getString(b, "statusSampel", ""),
                JsonHelper.getString(b, "kebutuhan", ""),
                sos,
                daruratGol);
        String idPasokan = JsonHelper.getString(b, "idPasokan", "");

        LayananLogistik jalur = layanan;
        Hasil hasil = idPasokan.isEmpty()
                ? jalur.prosesPermintaan(req)
                : jalur.prosesPermintaan(req, idPasokan);

        Map<String, Object> reqMap = req.toMap();
        reqMap.put("idPasokanPilihan", idPasokan.isEmpty() ? "OTOMATIS" : idPasokan);
        kirimHasil(ex, hasil, reqMap, null);
    }

    private void daftarPermintaan(HttpExchange ex) throws IOException {
        List<Object> data = new ArrayList<>();
        for (PermintaanIGD r : layanan.daftarPermintaanTerurut()) {
            data.add(r.toMap());
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("jumlah", data.size());
        out.put("ringkasan", layanan.ringkasan());
        out.put("data", data);
        kirimJson(ex, 200, out);
    }

    private void setujuiPermintaan(HttpExchange ex, AkunPetugas akun) throws IOException {
        Map<String, Object> b = body(ex);
        String idPermintaan = JsonHelper.getString(b, "idPermintaan", JsonHelper.getString(b, "id", ""));
        Hasil h = layanan.setujuiPermintaan(idPermintaan, akun.getUnitRs());
        kirimHasil(ex, h, h.getPermintaan() == null ? null : h.getPermintaan().toMap(), null);
    }

    private void tolakPermintaan(HttpExchange ex, AkunPetugas akun) throws IOException {
        Map<String, Object> b = body(ex);
        String idPermintaan = JsonHelper.getString(b, "idPermintaan", JsonHelper.getString(b, "id", ""));
        String alasan = JsonHelper.getString(b, "alasan", "");
        Hasil h = layanan.tolakPermintaan(idPermintaan, alasan, akun.getUnitRs());
        kirimHasil(ex, h, h.getPermintaan() == null ? null : h.getPermintaan().toMap(), null);
    }

    private void kirimHasil(HttpExchange ex, Hasil h, Map<String, Object> permintaan,
                            Map<String, Object> ekstra) throws IOException {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("berhasil", h.isBerhasil());
        out.put("kode", h.getKode());
        out.put("pesan", h.getPesan());
        if (!h.isBerhasil()) {
            out.put("error", h.getPesan());
        }
        out.put("pasokan", h.getPasokan() == null ? null : ringkas(h.getPasokan()));
        out.put("suratJalan", h.getSuratJalan());
        if (permintaan != null) {
            out.put("permintaan", permintaan);
        } else if (h.getPermintaan() != null) {
            out.put("permintaan", h.getPermintaan().toMap());
        }
        if (ekstra != null) {
            out.putAll(ekstra);
        }
        int status;
        switch (h.getKode()) {
            case "OK":
                status = 200;
                break;
            case "AKSES_DITOLAK":
                status = 403;
                break;
            case "TIDAK_ADA_STOK":
            case "TIDAK_DITEMUKAN":
                status = 404;
                break;
            case "STATUS_TIDAK_VALID":
                status = 409;
                break;
            default:
                status = 400;
                break;
        }
        kirimJson(ex, status, out);
    }

    private void suratJalan(HttpExchange ex) throws IOException {
        String id = query(ex).get("id");
        Optional<PasokanBiologis> p = layanan.cariById(id);
        PermintaanIGD req = null;
        if (p.isEmpty()) {
            req = layanan.cariPermintaanById(id).orElse(null);
            if (req != null) {
                p = layanan.cariById(req.getIdPasokan());
            }
        }
        if (p.isEmpty()) {
            kirimJson(ex, 404, pesanError("Pasokan tidak ditemukan: " + id));
            return;
        }
        if (req == null) {
            req = layanan.cariPermintaanById(p.get().getIdPermintaanAktif()).orElse(null);
        }
        String isi = SuratJalanGenerator.buatIsi(p.get(), req);
        String file = SuratJalanGenerator.simpan(p.get(), req);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", p.get().getIdPasokan());
        out.put("idPermintaan", req == null ? p.get().getIdPermintaanAktif() : req.getIdPermintaan());
        out.put("file", file);
        out.put("isi", isi);
        kirimJson(ex, 200, out);
    }

    // ================= Auth =================

    private void login(HttpExchange ex) throws IOException {
        Map<String, Object> b = body(ex);
        Object demoVal = b.get("demo");
        Optional<String> token;
        if (demoVal instanceof Boolean && ((Boolean) demoVal).booleanValue()) {
            String peran = JsonHelper.getString(b, "peran", AkunPetugas.PERAN_RS_LAB);
            token = registri.loginDemo(peran);
        } else if (demoVal instanceof String && !((String) demoVal).isBlank() && !"false".equalsIgnoreCase((String) demoVal)) {
            String sDemo = (String) demoVal;
            String peran = "true".equalsIgnoreCase(sDemo)
                    ? JsonHelper.getString(b, "peran", AkunPetugas.PERAN_RS_LAB)
                    : sDemo;
            token = registri.loginDemo(peran);
        } else {
            token = registri.login(JsonHelper.getString(b, "username", ""), JsonHelper.getString(b, "password", ""));
        }
        if (token.isEmpty()) {
            kirimJson(ex, 401, pesanError("Username atau password salah"));
            return;
        }
        pasangCookie(ex, token.get(), -1);
        kirimJson(ex, 200, profilResponse(registri.akunDariToken(token.get()).orElseThrow(), token.get()));
    }

    private void register(HttpExchange ex) throws IOException {
        Map<String, Object> b = body(ex);
        String username = JsonHelper.getString(b, "username", "");
        String password = JsonHelper.getString(b, "password", "");
        registri.daftar(username, password,
                JsonHelper.getString(b, "namaLengkap", ""), JsonHelper.getString(b, "unitRs", ""),
                JsonHelper.getString(b, "kontak", ""), JsonHelper.getString(b, "peran", AkunPetugas.PERAN_RS_LAB));
        String token = registri.login(username, password).orElseThrow();
        pasangCookie(ex, token, -1);
        kirimJson(ex, 201, profilResponse(registri.akunDariToken(token).orElseThrow(), token));
    }

    private void logout(HttpExchange ex) throws IOException {
        String bearer = tokenBearer(ex);
        String cookie = tokenCookie(ex);
        String tok = bearer != null ? bearer : cookie;
        registri.logout(tok);
        if (bearer == null || bearer.equals(cookie)) {
            pasangCookie(ex, "", 0);
        }
        kirimJson(ex, 200, peta("berhasil", true));
    }

    private void me(HttpExchange ex, AkunPetugas akun) throws IOException {
        if (akun == null) {
            kirimJson(ex, 200, peta("loggedIn", false));
        } else {
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("loggedIn", true);
            out.put("akun", akun.getProfil());
            kirimJson(ex, 200, out);
        }
    }

    private void perbaruiProfil(HttpExchange ex, AkunPetugas akun) throws IOException {
        Map<String, Object> b = body(ex);
        AkunPetugas terbaru = registri.perbaruiProfil(
                akun.getUsername(),
                JsonHelper.getString(b, "namaLengkap", ""),
                JsonHelper.getString(b, "kontak", ""),
                JsonHelper.getString(b, "unitRs", ""),
                JsonHelper.getString(b, "passwordLama", ""),
                JsonHelper.getString(b, "passwordBaru", ""));
        layanan.log("[PROFIL DIPERBARUI] " + terbaru.getUsername() + " (" + terbaru.getNamaLengkap() + " - " + terbaru.getUnitRs() + ")");
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("berhasil", true);
        out.put("akun", terbaru.getProfil());
        kirimJson(ex, 200, out);
    }

    private Map<String, Object> profilResponse(AkunPetugas akun, String token) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("berhasil", true);
        out.put("token", token);
        out.put("akun", akun.getProfil());
        return out;
    }

    private Optional<AkunPetugas> akunAktif(HttpExchange ex) {
        return registri.akunDariToken(tokenAutentikasi(ex));
    }

    private String tokenAutentikasi(HttpExchange ex) {
        String bearer = tokenBearer(ex);
        return bearer != null ? bearer : tokenCookie(ex);
    }

    private String tokenBearer(HttpExchange ex) {
        String auth = ex.getRequestHeaders().getFirst("Authorization");
        if (auth == null) {
            return null;
        }
        String trimmed = auth.trim();
        if (trimmed.length() > 7 && trimmed.regionMatches(true, 0, "Bearer ", 0, 7)) {
            String tok = trimmed.substring(7).trim();
            return tok.isEmpty() ? null : tok;
        }
        return null;
    }

    private String tokenCookie(HttpExchange ex) {
        List<String> header = ex.getRequestHeaders().get("Cookie");
        if (header == null) {
            return null;
        }
        for (String baris : header) {
            for (String bagian : baris.split(";")) {
                String[] kv = bagian.trim().split("=", 2);
                if (kv.length == 2 && kv[0].equals(COOKIE)) {
                    return kv[1];
                }
            }
        }
        return null;
    }

    private void pasangCookie(HttpExchange ex, String nilai, int maxAge) {
        String atribut = "; Path=/; HttpOnly; SameSite=Lax" + (maxAge >= 0 ? "; Max-Age=" + maxAge : "");
        ex.getResponseHeaders().add("Set-Cookie", COOKIE + "=" + nilai + atribut);
    }

    // ================= File statis =================

    private void statis(HttpExchange ex, String path) throws IOException {
        String metode = ex.getRequestMethod();
        if (!metode.equals("GET") && !metode.equals("HEAD")) {
            kirimTeks(ex, 405, "Method tidak didukung");
            return;
        }
        String relatif = path.equals("/") ? "index.html" : path.substring(1);
        Path file = webRoot.resolve(relatif).normalize();
        if (!file.startsWith(webRoot) || !Files.isRegularFile(file)) {
            kirimTeks(ex, 404, "Tidak ditemukan");
            return;
        }
        String nama = file.getFileName().toString();
        String ext = nama.contains(".") ? nama.substring(nama.lastIndexOf('.') + 1).toLowerCase() : "";
        byte[] isi = Files.readAllBytes(file);
        Headers h = ex.getResponseHeaders();
        h.set("Content-Type", MIME.getOrDefault(ext, "application/octet-stream"));
        h.set("Cache-Control", "no-cache");
        if (metode.equals("HEAD")) {
            ex.sendResponseHeaders(200, -1);
            return;
        }
        ex.sendResponseHeaders(200, isi.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(isi);
        }
    }

    // ================= Helper =================

    private Map<String, Object> ringkas(PasokanBiologis p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", p.getIdPasokan());
        m.put("jenis", p.getJenis());
        m.put("kode", p.getKodeKebutuhan());
        m.put("info", p.getInfoSpesifik());
        m.put("unitPengirim", p.getUnitPengirim());
        m.put("kontak", p.getKontakPengirim());
        m.put("suhu", p.getSuhuPenyimpanan());
        m.put("suhuSaatTiba", p.getSuhuSaatTiba());
        m.put("layakPakai", p.isLayakPakai());
        m.put("statusSuhu", p.isLayakPakai() ? "AMAN" : "RUSAK");
        m.put("statusLogistik", p.getStatusLogistik());
        m.put("idPermintaanAktif", p.getIdPermintaanAktif());
        m.put("rsTujuan", p.getRsTujuan());
        m.put("armada", p.getArmada());
        m.put("sos", p.isSos());
        m.put("infoPasien", p.getInfoPasien());
        m.put("atribut", p.getAtributKhusus());
        return m;
    }

    private Map<String, Object> body(HttpExchange ex) throws IOException {
        byte[] data = ex.getRequestBody().readNBytes(MAKS_BODY + 1);
        if (data.length > MAKS_BODY) {
            throw new IllegalArgumentException("Body terlalu besar (maks 64 KB)");
        }
        return JsonHelper.parseObject(new String(data, StandardCharsets.UTF_8));
    }

    private Map<String, String> query(HttpExchange ex) {
        Map<String, String> m = new LinkedHashMap<>();
        String raw = ex.getRequestURI().getRawQuery();
        if (raw == null || raw.isEmpty()) {
            return m;
        }
        for (String pasang : raw.split("&")) {
            String[] kv = pasang.split("=", 2);
            m.put(URLDecoder.decode(kv[0], StandardCharsets.UTF_8),
                    kv.length > 1 ? URLDecoder.decode(kv[1], StandardCharsets.UTF_8) : "");
        }
        return m;
    }

    private Map<String, Object> peta(String key, Object value) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put(key, value);
        return m;
    }

    private Map<String, Object> pesanError(String pesan) {
        return peta("error", pesan);
    }

    private void kirimJson(HttpExchange ex, int status, Object isi) throws IOException {
        byte[] data = JsonHelper.toJson(isi).getBytes(StandardCharsets.UTF_8);
        Headers h = ex.getResponseHeaders();
        h.set("Content-Type", "application/json; charset=utf-8");
        h.set("Cache-Control", "no-store");
        ex.sendResponseHeaders(status, data.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(data);
        }
    }

    private void kirimTeks(HttpExchange ex, int status, String teks) throws IOException {
        byte[] data = teks.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
        ex.sendResponseHeaders(status, data.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(data);
        }
    }
}
