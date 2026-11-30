package meddrop.util;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Helper JSON sederhana tanpa library eksternal.
 * Parser menghasilkan Map / List / String / Double / Boolean / null.
 */
public final class JsonHelper {

    private static final int MAKS_KEDALAMAN = 32;

    private JsonHelper() {
    }

    // ================= Menulis =================

    public static String toJson(Object nilai) {
        StringBuilder sb = new StringBuilder();
        tulis(sb, nilai);
        return sb.toString();
    }

    private static void tulis(StringBuilder sb, Object v) {
        if (v == null) {
            sb.append("null");
        } else if (v instanceof Boolean) {
            sb.append(v);
        } else if (v instanceof Number) {
            double d = ((Number) v).doubleValue();
            if (Double.isNaN(d) || Double.isInfinite(d)) {
                sb.append("null");
            } else {
                sb.append(v);
            }
        } else if (v instanceof Map) {
            sb.append('{');
            boolean awal = true;
            for (Map.Entry<?, ?> e : ((Map<?, ?>) v).entrySet()) {
                if (!awal) {
                    sb.append(',');
                }
                awal = false;
                kutip(sb, String.valueOf(e.getKey()));
                sb.append(':');
                tulis(sb, e.getValue());
            }
            sb.append('}');
        } else if (v instanceof Collection) {
            sb.append('[');
            boolean awal = true;
            for (Object o : (Collection<?>) v) {
                if (!awal) {
                    sb.append(',');
                }
                awal = false;
                tulis(sb, o);
            }
            sb.append(']');
        } else {
            kutip(sb, String.valueOf(v));
        }
    }

    private static void kutip(StringBuilder sb, String s) {
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"':
                    sb.append("\\\"");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                    break;
            }
        }
        sb.append('"');
    }

    // ================= Membaca =================

    @SuppressWarnings("unchecked")
    public static Map<String, Object> parseObject(String json) {
        if (json == null || json.isBlank()) {
            return new LinkedHashMap<>();
        }
        Object hasil = new Parser(json).parseDokumen();
        if (!(hasil instanceof Map)) {
            throw new IllegalArgumentException("Body JSON harus berupa objek { ... }");
        }
        return (Map<String, Object>) hasil;
    }

    public static String getString(Map<String, Object> m, String key, String def) {
        Object v = m.get(key);
        return (v == null || String.valueOf(v).isBlank()) ? def : String.valueOf(v).trim();
    }

    public static boolean getBoolean(Map<String, Object> m, String key, boolean def) {
        Object v = m.get(key);
        if (v instanceof Boolean) {
            return (Boolean) v;
        }
        return v == null ? def : Boolean.parseBoolean(String.valueOf(v));
    }

    /** Angka dari number atau string numerik; null bila tidak ada atau tidak valid. */
    public static Double getNumber(Map<String, Object> m, String key) {
        Object v = m.get(key);
        if (v instanceof Number) {
            return ((Number) v).doubleValue();
        }
        if (v instanceof String) {
            try {
                return Double.parseDouble(((String) v).trim().replace(',', '.'));
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }

    private static final class Parser {
        private final String s;
        private int i;

        Parser(String s) {
            this.s = s;
        }

        Object parseDokumen() {
            Object v = nilai(0);
            spasi();
            if (i != s.length()) {
                throw galat("karakter berlebih setelah JSON");
            }
            return v;
        }

        private Object nilai(int dalam) {
            if (dalam > MAKS_KEDALAMAN) {
                throw galat("JSON terlalu dalam");
            }
            spasi();
            if (i >= s.length()) {
                throw galat("JSON berakhir tiba-tiba");
            }
            char c = s.charAt(i);
            switch (c) {
                case '{': return objek(dalam);
                case '[': return larik(dalam);
                case '"': return teks();
                case 't': return literal("true", Boolean.TRUE);
                case 'f': return literal("false", Boolean.FALSE);
                case 'n': return literal("null", null);
                default: return angka();
            }
        }

        private Map<String, Object> objek(int dalam) {
            Map<String, Object> m = new LinkedHashMap<>();
            i++;
            spasi();
            if (peek() == '}') {
                i++;
                return m;
            }
            while (true) {
                spasi();
                if (peek() != '"') {
                    throw galat("kunci objek harus berupa string");
                }
                String key = teks();
                spasi();
                harap(':');
                m.put(key, nilai(dalam + 1));
                spasi();
                char c = peek();
                i++;
                if (c == '}') {
                    return m;
                }
                if (c != ',') {
                    throw galat("diharapkan ',' atau '}'");
                }
            }
        }

        private List<Object> larik(int dalam) {
            List<Object> l = new ArrayList<>();
            i++;
            spasi();
            if (peek() == ']') {
                i++;
                return l;
            }
            while (true) {
                l.add(nilai(dalam + 1));
                spasi();
                char c = peek();
                i++;
                if (c == ']') {
                    return l;
                }
                if (c != ',') {
                    throw galat("diharapkan ',' atau ']'");
                }
            }
        }

        private String teks() {
            i++;
            StringBuilder sb = new StringBuilder();
            while (i < s.length()) {
                char c = s.charAt(i++);
                if (c == '"') {
                    return sb.toString();
                }
                if (c != '\\') {
                    sb.append(c);
                    continue;
                }
                if (i >= s.length()) {
                    break;
                }
                char e = s.charAt(i++);
                switch (e) {
                    case 'n':
                        sb.append('\n');
                        break;
                    case 'r':
                        sb.append('\r');
                        break;
                    case 't':
                        sb.append('\t');
                        break;
                    case 'b':
                        sb.append('\b');
                        break;
                    case 'f':
                        sb.append('\f');
                        break;
                    case 'u':
                        if (i + 4 > s.length()) {
                            throw galat("escape unicode tidak lengkap");
                        }
                        try {
                            sb.append((char) Integer.parseInt(s.substring(i, i + 4), 16));
                        } catch (NumberFormatException ex) {
                            throw galat("escape unicode tidak valid");
                        }
                        i += 4;
                        break;
                    default:
                        sb.append(e);
                        break;
                }
            }
            throw galat("string tidak ditutup");
        }

        private Double angka() {
            int awal = i;
            while (i < s.length() && "+-0123456789.eE".indexOf(s.charAt(i)) >= 0) {
                i++;
            }
            if (awal == i) {
                throw galat("nilai JSON tidak dikenali");
            }
            try {
                return Double.parseDouble(s.substring(awal, i));
            } catch (NumberFormatException e) {
                throw galat("angka tidak valid");
            }
        }

        private Object literal(String kata, Object nilai) {
            if (!s.startsWith(kata, i)) {
                throw galat("nilai JSON tidak dikenali");
            }
            i += kata.length();
            return nilai;
        }

        private void spasi() {
            while (i < s.length() && Character.isWhitespace(s.charAt(i))) {
                i++;
            }
        }

        private char peek() {
            if (i >= s.length()) {
                throw galat("JSON berakhir tiba-tiba");
            }
            return s.charAt(i);
        }

        private void harap(char c) {
            if (peek() != c) {
                throw galat("diharapkan '" + c + "'");
            }
            i++;
        }

        private IllegalArgumentException galat(String pesan) {
            return new IllegalArgumentException("JSON tidak valid (posisi " + i + "): " + pesan);
        }
    }
}
