package voltexpress.app.web;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pembantu serialisasi dan parsing JSON ringan tanpa dependensi eksternal.
 */
final class JsonLite {
    private static final Pattern PASANGAN_JSON = Pattern.compile(
            "\"((?:\\\\.|[^\"])*)\"\\s*:\\s*(?:\"((?:\\\\.|[^\"])*)\"|(-?\\d+(?:\\.\\d+)?)|true|false|null)");

    private JsonLite() {
    }

    static Map<String, String> parseObjekDatar(String body) {
        Map<String, String> hasil = new LinkedHashMap<>();
        if (body == null || body.isBlank()) {
            return hasil;
        }
        Matcher m = PASANGAN_JSON.matcher(body);
        while (m.find()) {
            String key = unescape(m.group(1));
            String val = m.group(2) != null ? unescape(m.group(2)) : (m.group(3) != null ? m.group(3) : "");
            hasil.put(key, val);
        }
        return hasil;
    }

    static String str(String s) {
        if (s == null) {
            return "null";
        }
        StringBuilder sb = new StringBuilder("\"");
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> sb.append(c);
            }
        }
        sb.append('"');
        return sb.toString();
    }

    static String num(BigDecimal n) {
        return n == null ? "null" : n.toPlainString();
    }

    private static String unescape(String s) {
        return s.replace("\\\"", "\"")
                .replace("\\\\", "\\")
                .replace("\\n", "\n")
                .replace("\\r", "\r")
                .replace("\\t", "\t");
    }
}
