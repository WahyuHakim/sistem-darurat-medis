package meddrop.encapsulation;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import meddrop.util.JsonHelper;

/**
 * PILAR 2: ENCAPSULATION - akun petugas RS/Lab dan UTD PMI/BDRS.
 * Password tidak pernah disimpan polos (salt + SHA-256) dan tidak punya getter.
 */
public class AkunPetugas {

    public static final String PERAN_RS_LAB = "RS_LAB";
    public static final String PERAN_PMI_BDRS = "PMI_BDRS";

    private static final Pattern POLA_USERNAME = Pattern.compile("^[a-z0-9._-]{3,20}$");
    private static final SecureRandom ACAK = new SecureRandom();

    private final String username;
    private String namaLengkap;
    private String unitRs;
    private String kontak;
    private String peran;
    private String salt;
    private String passwordHash;

    public AkunPetugas(String username, String password, String namaLengkap, String unitRs,
                       String kontak, String peran) {
        this.username = validasiUsername(username);
        setPassword(password);
        setNamaLengkap(namaLengkap);
        setUnitRs(unitRs);
        setKontak(kontak);
        setPeran(peran);
    }

    private AkunPetugas(String username, String namaLengkap, String unitRs, String kontak,
                        String peran, String salt, String passwordHash) {
        this.username = validasiUsername(username);
        if (salt == null || salt.isBlank() || passwordHash == null || passwordHash.isBlank()) {
            throw new IllegalArgumentException("Data kredensial tersimpan tidak valid");
        }
        this.salt = salt;
        this.passwordHash = passwordHash;
        setNamaLengkap(namaLengkap);
        setUnitRs(unitRs);
        setKontak(kontak);
        setPeran(peran);
    }

    private static String validasiUsername(String username) {
        String u = username == null ? "" : username.trim().toLowerCase();
        if (!POLA_USERNAME.matcher(u).matches()) {
            throw new IllegalArgumentException("Username 3-20 karakter: huruf kecil, angka, titik, minus, underscore");
        }
        return u;
    }

    public final void setPassword(String password) {
        if (password == null || password.length() < 6) {
            throw new IllegalArgumentException("Password minimal 6 karakter");
        }
        byte[] acak = new byte[16];
        ACAK.nextBytes(acak);
        this.salt = Base64.getEncoder().encodeToString(acak);
        this.passwordHash = hash(salt, password);
    }

    public final void setNamaLengkap(String namaLengkap) {
        if (namaLengkap == null || namaLengkap.trim().length() < 3) {
            throw new IllegalArgumentException("Nama lengkap minimal 3 karakter");
        }
        this.namaLengkap = namaLengkap.trim();
    }

    public final void setUnitRs(String unitRs) {
        if (unitRs == null || unitRs.trim().length() < 3) {
            throw new IllegalArgumentException("Unit RS/IGD wajib diisi (minimal 3 karakter)");
        }
        this.unitRs = unitRs.trim();
    }

    public final void setKontak(String kontak) {
        if (kontak == null || kontak.replaceAll("\\D", "").length() < 6) {
            throw new IllegalArgumentException("Kontak harus memuat nomor telepon yang valid");
        }
        this.kontak = kontak.trim();
    }

    /** Memetakan peran baru (RS_LAB / PMI_BDRS) sekaligus kompatibel dengan data peran lama. */
    public final void setPeran(String peran) {
        String p = peran == null ? "" : peran.trim().toUpperCase();
        if (p.isEmpty() || p.equals(PERAN_RS_LAB) || p.equals("PETUGAS_IGD")
                || p.equals("PETUGAS IGD") || p.equals("PETUGAS RS / LABORATORIUM")) {
            this.peran = PERAN_RS_LAB;
        } else if (p.equals(PERAN_PMI_BDRS) || p.equals("PETUGAS_BDRS")
                || p.equals("PETUGAS BDRS / UTD PMI") || p.equals("PETUGAS UTD PMI / BDRS")) {
            this.peran = PERAN_PMI_BDRS;
        } else {
            throw new IllegalArgumentException("Peran harus RS_LAB atau PMI_BDRS");
        }
    }

    public boolean cocokPassword(String password) {
        if (password == null) {
            return false;
        }
        return MessageDigest.isEqual(
                passwordHash.getBytes(StandardCharsets.UTF_8),
                hash(salt, password).getBytes(StandardCharsets.UTF_8));
    }

    public boolean isRsLab() { return PERAN_RS_LAB.equals(peran); }
    public boolean isPmiBdrs() { return PERAN_PMI_BDRS.equals(peran); }

    public String getLabelPeran() {
        return isPmiBdrs() ? "Petugas UTD PMI / BDRS" : "Petugas RS / Laboratorium";
    }

    public String getUsername() { return username; }
    public String getNamaLengkap() { return namaLengkap; }
    public String getUnitRs() { return unitRs; }
    public String getKontak() { return kontak; }
    public String getPeran() { return peran; }

    /** Profil publik (tanpa password) untuk ditampilkan di UI. */
    public Map<String, Object> getProfil() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("username", username);
        m.put("namaLengkap", namaLengkap);
        m.put("unitRs", unitRs);
        m.put("kontak", kontak);
        m.put("peran", peran);
        m.put("labelPeran", getLabelPeran());
        return m;
    }

    /** Representasi internal untuk disimpan ke berkas (hanya salt + hash SHA-256, tanpa password polos). */
    private Map<String, Object> toRecord() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("username", username);
        m.put("namaLengkap", namaLengkap);
        m.put("unitRs", unitRs);
        m.put("kontak", kontak);
        m.put("peran", peran);
        m.put("salt", salt);
        m.put("passwordHash", passwordHash);
        return m;
    }

    private static String hash(String salt, String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] h = md.digest((salt + password).getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : h) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 tidak tersedia", e);
        }
    }

    /** Registrasi akun + manajemen sesi (token acak di memori) + persistensi berkas lokal. */
    public static final class Registri {
        private final Map<String, AkunPetugas> akun = new ConcurrentHashMap<>();
        private final Map<String, String> sesi = new ConcurrentHashMap<>();
        private final Path filePenyimpanan;
        private final Object kunciFile = new Object();
        private volatile String usernameDemoRs;
        private volatile String usernameDemoPmi;

        public Registri() {
            this(null);
        }

        public Registri(Path filePenyimpanan) {
            this.filePenyimpanan = filePenyimpanan;
            muatDariFile();
        }

        public AkunPetugas daftar(String username, String password, String namaLengkap,
                                  String unitRs, String kontak, String peran) {
            synchronized (kunciFile) {
                AkunPetugas baru = new AkunPetugas(username, password, namaLengkap, unitRs, kontak, peran);
                if (akun.putIfAbsent(baru.getUsername(), baru) != null) {
                    throw new IllegalStateException("Username sudah terdaftar");
                }
                try {
                    simpanKeFile();
                } catch (RuntimeException e) {
                    akun.remove(baru.getUsername());
                    throw e;
                }
                return baru;
            }
        }

        public AkunPetugas daftarJikaBelumAda(String username, String password, String namaLengkap,
                                              String unitRs, String kontak, String peran) {
            synchronized (kunciFile) {
                String kunci = validasiUsername(username);
                AkunPetugas ada = akun.get(kunci);
                if (ada != null) {
                    return ada;
                }
                return daftar(kunci, password, namaLengkap, unitRs, kontak, peran);
            }
        }

        public void tetapkanAkunDemo(String usernameDemoRs) {
            this.usernameDemoRs = usernameDemoRs;
        }

        public void tetapkanAkunDemo(String usernameDemoRs, String usernameDemoPmi) {
            this.usernameDemoRs = usernameDemoRs;
            this.usernameDemoPmi = usernameDemoPmi;
        }

        /** Memperbarui profil petugas dan langsung menyimpan permanen ke berkas lokal. */
        public AkunPetugas perbaruiProfil(String username, String namaLengkap, String kontak,
                                          String unitRs, String passwordLama, String passwordBaru) {
            synchronized (kunciFile) {
                if (username == null || username.isBlank()) {
                    throw new IllegalArgumentException("Username tidak valid");
                }
                AkunPetugas target = akun.get(username.trim().toLowerCase());
                if (target == null) {
                    throw new IllegalArgumentException("Akun tidak ditemukan");
                }
                String namaBersih = namaLengkap == null ? "" : namaLengkap.trim();
                if (namaBersih.isEmpty()) {
                    throw new IllegalArgumentException("Nama lengkap tidak boleh kosong");
                }
                String kontakBersih = kontak == null ? "" : kontak.trim();
                if (kontakBersih.isEmpty()) {
                    throw new IllegalArgumentException("Nomor telepon / kontak tidak boleh kosong");
                }
                if (!kontakBersih.matches("^[0-9+()\\s-]+$") || kontakBersih.replaceAll("\\D", "").length() < 8) {
                    throw new IllegalArgumentException("Nomor telepon minimal 8 digit angka yang valid");
                }

                String namaLama = target.namaLengkap;
                String kontakLama = target.kontak;
                String unitLama = target.unitRs;
                String saltLama = target.salt;
                String hashLama = target.passwordHash;

                try {
                    target.setNamaLengkap(namaBersih);
                    target.setKontak(kontakBersih);
                    if (target.isRsLab() && unitRs != null && !unitRs.isBlank()) {
                        target.setUnitRs(unitRs.trim());
                    }
                    String passBaru = passwordBaru == null ? "" : passwordBaru;
                    if (!passBaru.isBlank()) {
                        String passLama = passwordLama == null ? "" : passwordLama;
                        if (passLama.isEmpty() || !target.cocokPassword(passLama)) {
                            throw new IllegalArgumentException("Kata sandi lama tidak cocok");
                        }
                        target.setPassword(passBaru);
                    }
                    simpanKeFile();
                    return target;
                } catch (RuntimeException e) {
                    target.namaLengkap = namaLama;
                    target.kontak = kontakLama;
                    target.unitRs = unitLama;
                    target.salt = saltLama;
                    target.passwordHash = hashLama;
                    throw e;
                }
            }
        }

        public Optional<String> login(String username, String password) {
            AkunPetugas a = username == null ? null : akun.get(username.trim().toLowerCase());
            if (a == null || !a.cocokPassword(password)) {
                return Optional.empty();
            }
            return Optional.of(bukaSesi(a));
        }

        public Optional<String> loginDemo() {
            return loginDemo(PERAN_RS_LAB);
        }

        public Optional<String> loginDemo(String peranDemo) {
            String p = peranDemo == null ? "" : peranDemo.trim().toUpperCase();
            boolean pilihPmi = p.equals(PERAN_PMI_BDRS) || p.equals("PMI") || p.equals("PETUGAS_BDRS");
            String target = pilihPmi ? usernameDemoPmi : usernameDemoRs;
            AkunPetugas a = target == null ? null : akun.get(target);
            return a == null ? Optional.empty() : Optional.of(bukaSesi(a));
        }

        public Optional<AkunPetugas> akunDariToken(String token) {
            if (token == null) {
                return Optional.empty();
            }
            String u = sesi.get(token);
            return u == null ? Optional.empty() : Optional.ofNullable(akun.get(u));
        }

        public void logout(String token) {
            if (token != null) {
                sesi.remove(token);
            }
        }

        private String bukaSesi(AkunPetugas a) {
            byte[] b = new byte[24];
            ACAK.nextBytes(b);
            String token = Base64.getUrlEncoder().withoutPadding().encodeToString(b);
            sesi.put(token, a.getUsername());
            return token;
        }

        @SuppressWarnings("unchecked")
        private void muatDariFile() {
            if (filePenyimpanan == null || !Files.isRegularFile(filePenyimpanan)) {
                return;
            }
            synchronized (kunciFile) {
                try {
                    String isi = Files.readString(filePenyimpanan, StandardCharsets.UTF_8);
                    if (isi.isBlank()) {
                        return;
                    }
                    Map<String, Object> root = JsonHelper.parseObject(isi);
                    Object daftarObj = root.get("akun");
                    if (!(daftarObj instanceof List<?>)) {
                        return;
                    }
                    for (Object item : (List<?>) daftarObj) {
                        if (!(item instanceof Map<?, ?>)) {
                            continue;
                        }
                        Map<String, Object> m = (Map<String, Object>) item;
                        AkunPetugas a = new AkunPetugas(
                                JsonHelper.getString(m, "username", ""),
                                JsonHelper.getString(m, "namaLengkap", ""),
                                JsonHelper.getString(m, "unitRs", ""),
                                JsonHelper.getString(m, "kontak", ""),
                                JsonHelper.getString(m, "peran", PERAN_RS_LAB),
                                JsonHelper.getString(m, "salt", ""),
                                JsonHelper.getString(m, "passwordHash", ""));
                        akun.put(a.getUsername(), a);
                    }
                } catch (IOException e) {
                    throw new UncheckedIOException("Gagal membaca berkas akun: " + filePenyimpanan, e);
                }
            }
        }

        private void simpanKeFile() {
            if (filePenyimpanan == null) {
                return;
            }
            try {
                Path induk = filePenyimpanan.toAbsolutePath().getParent();
                if (induk != null) {
                    Files.createDirectories(induk);
                }
                List<Map<String, Object>> records = new ArrayList<>();
                List<AkunPetugas> urut = new ArrayList<>(akun.values());
                urut.sort(Comparator.comparing(AkunPetugas::getUsername));
                for (AkunPetugas a : urut) {
                    records.add(a.toRecord());
                }
                Map<String, Object> root = new LinkedHashMap<>();
                root.put("akun", records);
                Path temp = filePenyimpanan.resolveSibling(filePenyimpanan.getFileName() + ".tmp");
                Files.writeString(temp, JsonHelper.toJson(root), StandardCharsets.UTF_8);
                Files.move(temp, filePenyimpanan, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException e) {
                throw new UncheckedIOException("Gagal menyimpan berkas akun: " + filePenyimpanan, e);
            }
        }
    }
}
