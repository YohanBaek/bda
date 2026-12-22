package com.ibc.bda.document;

import java.text.Normalizer;
import java.util.*;
import java.util.regex.Pattern;

/** v0.7.1 syntax only. A valid marker is never evidence that its data source is verified. */
public final class TemplateMarkerSyntax {
    public static final String VERSION = "BDA_V071_GRAMMAR_1";
    private static final String IDENTIFIER = "[A-Za-z_][A-Za-z0-9_]*";
    private static final String COLUMN = IDENTIFIER + "\\." + IDENTIFIER;
    private static final Pattern REFERENCE = Pattern.compile(COLUMN + "(?::" + COLUMN + ")?");
    private static final Pattern ALIAS = Pattern.compile("[A-Za-z\\p{IsHangul}][A-Za-z0-9_\\p{IsHangul}]*");

    private TemplateMarkerSyntax() { }

    public record Marker(String kind, String mapping, String mappingType, String sourceColumn,
                         String displayColumn, boolean valid, String errorCode) { }

    public static Marker parse(String raw) {
        if (raw == null || raw.length() > 2000) return invalid("INVALID_FIELD_MARKER");
        var condition=TemplateConditionSyntax.parse(raw);
        if(condition.isPresent())return new Marker(condition.get().kind(),"분석구분","ALIAS","","",true,"");
        String kind, value;
        if (raw.startsWith("$$") && raw.endsWith("$$") && raw.length() >= 5) {
            kind = "SCALAR"; value = raw.substring(2, raw.length() - 2);
        } else if (raw.startsWith("{%repeat=") && raw.endsWith("%}")) {
            kind = "REPEAT_CELL"; value = raw.substring(9, raw.length() - 2);
        } else if (raw.startsWith("{$") && raw.endsWith("$}")) {
            kind = "COMPOUND"; value = raw.substring(2, raw.length() - 2);
        } else return invalid(raw.startsWith("{%") ? "UNSUPPORTED_TEMPLATE_DIRECTIVE" : "INVALID_FIELD_MARKER");
        value = Normalizer.normalize(value, Normalizer.Form.NFC);
        if (value.isEmpty() || value.length() > 500) return invalid("INVALID_FIELD_MARKER");
        if (REFERENCE.matcher(value).matches()) {
            String[] columns = value.split(":", -1);
            return new Marker(kind, value, columns.length == 2 ? "REFERENCE" : "COLUMN", columns[0], columns.length == 2 ? columns[1] : "", true, "");
        }
        if (ALIAS.matcher(value).matches()) return new Marker(kind, value, "ALIAS", "", "", true, "");
        return invalid("INVALID_FIELD_MARKER");
    }

    /** Exact normalized lookup against a supplied allowlist; no SQL, fallback, or first-match choice. */
    public static String lookup(Marker marker, Map<String, ? extends Collection<String>> catalog) {
        if (!marker.valid()) throw new IllegalArgumentException(marker.errorCode());
        Set<String> ids = new LinkedHashSet<>();
        catalog.forEach((key, values) -> {
            if (Normalizer.normalize(key, Normalizer.Form.NFC).equals(marker.mapping())) ids.addAll(values);
        });
        if (ids.isEmpty()) throw new IllegalArgumentException("UNKNOWN_FIELD_ALIAS");
        if (ids.size() != 1) throw new IllegalArgumentException("AMBIGUOUS_FIELD_ALIAS");
        return ids.iterator().next();
    }

    private static Marker invalid(String code) { return new Marker("INVALID", "", "", "", "", false, code); }
}
