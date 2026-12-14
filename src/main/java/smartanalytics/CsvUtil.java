package smartanalytics;

import java.util.ArrayList;
import java.util.List;

/** Tiny helper to write/read one CSV line (values wrapped in quotes). */
final class CsvUtil {
    private CsvUtil() {}

    static String row(String... values) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            if (i > 0) b.append(',');
            String v = values[i] == null ? "" : values[i].replaceAll("[\\r\\n]+", " ");
            b.append('"').append(v.replace("\"", "\"\"")).append('"');
        }
        return b.toString();
    }

    static String[] parse(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder b = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                if (quoted && i + 1 < line.length() && line.charAt(i + 1) == '"') { b.append('"'); i++; }
                else quoted = !quoted;
            } else if (c == ',' && !quoted) { out.add(b.toString()); b.setLength(0); }
            else b.append(c);
        }
        out.add(b.toString());
        return out.toArray(String[]::new);
    }
}