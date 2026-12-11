package com.ibc.bda.document;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Consultation items 5 and 6 (2026-12-11): what the frozen project snapshot says for the parts of the Word template
 * that depend on the project. The template is not revised yet, so nothing calls these from the renderer; they fix the
 * rule in one place for when the conditional blocks and the shared temperature marker are added.
 */
public final class ProjectConditions {
    /** Stored code → Korean wording used in Word 4. and 9.14. */
    public static final Map<String, String> TEMPERATURES;
    static {
        var map = new LinkedHashMap<String, String>();
        map.put("ROOM_TEMPERATURE", "실온");
        map.put("REFRIGERATED", "냉장");
        TEMPERATURES = Map.copyOf(map);
    }

    public enum Inclusion { INCLUDE, EXCLUDE, UNSET }

    private ProjectConditions() { }

    /**
     * 9.14.2 "(병용약물인 경우)" is included only for a concomitant-drug project. Not entered stays UNSET: the output
     * must stop for an input rather than silently drop or keep the section.
     */
    public static Inclusion concomitantSections(Map<String, Object> project) {
        return switch (Objects.toString(project.get("concomitant_drug_state"), "UNSET")) {
            case "YES" -> Inclusion.INCLUDE;
            case "NO" -> Inclusion.EXCLUDE;
            default -> Inclusion.UNSET;
        };
    }

    /** The one temperature wording shared by Word 4. and 9.14, or blank when not entered. */
    public static String stabilityTemperature(Map<String, Object> project) {
        return TEMPERATURES.getOrDefault(Objects.toString(project.get("stability_temperature"), ""), "");
    }
}
