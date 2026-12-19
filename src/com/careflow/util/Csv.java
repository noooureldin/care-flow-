package com.careflow.util;

import java.util.ArrayList;
import java.util.List;

/**
 * Minimal, dependency-free CSV codec.
 *
 * <p>Every logical record stays on one physical line: line breaks and
 * backslashes inside a field are escaped, so a field can never break the
 * file structure. Fields containing commas or quotes are quoted (RFC 4180).
 */
public final class Csv {

    private Csv() {
    }

    public static String formatLine(String... fields) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) {
                out.append(',');
            }
            out.append(encodeField(fields[i]));
        }
        return out.toString();
    }

    public static String[] parseLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (quoted) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"');
                        i++;
                    } else {
                        quoted = false;
                    }
                } else {
                    current.append(c);
                }
            } else if (c == '"') {
                quoted = true;
            } else if (c == ',') {
                fields.add(unescape(current.toString()));
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        if (quoted) {
            throw new IllegalArgumentException("Unterminated quoted field");
        }
        fields.add(unescape(current.toString()));
        return fields.toArray(new String[0]);
    }

    /**
     * Packs several records into one field value. The inner lines are joined
     * with real line breaks; the outer {@link #formatLine} escapes them, so
     * nesting needs no special separator characters.
     */
    public static String packRecords(List<String[]> records) {
        List<String> lines = new ArrayList<>();
        for (String[] record : records) {
            lines.add(formatLine(record));
        }
        return String.join("\n", lines);
    }

    public static List<String[]> unpackRecords(String packed) {
        List<String[]> records = new ArrayList<>();
        if (packed == null || packed.isEmpty()) {
            return records;
        }
        for (String line : packed.split("\n", -1)) {
            if (!line.isEmpty()) {
                records.add(parseLine(line));
            }
        }
        return records;
    }

    private static String encodeField(String raw) {
        String s = raw == null ? "" : raw;
        StringBuilder escaped = new StringBuilder(s.length() + 8);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '\\' -> escaped.append("\\\\");
                case '\n' -> escaped.append("\\n");
                case '\r' -> escaped.append("\\r");
                default -> {
                    if (c >= 0x20 || c == '\t') {
                        escaped.append(c);
                    }
                }
            }
        }
        String text = escaped.toString();
        if (text.indexOf(',') >= 0 || text.indexOf('"') >= 0) {
            return '"' + text.replace("\"", "\"\"") + '"';
        }
        return text;
    }

    private static String unescape(String s) {
        if (s.indexOf('\\') < 0) {
            return s;
        }
        StringBuilder out = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char next = s.charAt(++i);
                switch (next) {
                    case 'n' -> out.append('\n');
                    case 'r' -> out.append('\r');
                    default -> out.append(next);
                }
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }
}
