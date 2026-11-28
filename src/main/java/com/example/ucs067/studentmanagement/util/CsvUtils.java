package com.example.ucs067.studentmanagement.util;

public final class CsvUtils {

    private CsvUtils() {
    }

    /**
     * Escapes a cell for RFC 4180 CSV and mitigates spreadsheet formula injection
     * (CWE-1236) by prefixing dangerous leading characters with a single quote.
     */
    public static String escapeCell(Object value) {
        if (value == null) {
            return "";
        }
        String raw = String.valueOf(value);
        if (!raw.isEmpty()) {
            char first = raw.charAt(0);
            if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t' || first == '\r') {
                raw = "'" + raw;
            }
        }
        boolean needsQuotes = raw.contains(",") || raw.contains("\"") || raw.contains("\n") || raw.contains("\r");
        if (needsQuotes) {
            return "\"" + raw.replace("\"", "\"\"") + "\"";
        }
        return raw;
    }
}
