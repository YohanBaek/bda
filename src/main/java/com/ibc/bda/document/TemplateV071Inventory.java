package com.ibc.bda.document;

import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.*;
import org.springframework.stereotype.Component;
import org.w3c.dom.*;

/** Full-package, bounded source inspection. It never approves aliases, findings, or business text. */
@Component
public class TemplateV071Inventory {
    public static final String VERSION = "BDA_V071_INVENTORY_1";
    private static final String W = WordProgramXml.W;
    private static final Pattern MARKERS = Pattern.compile("\\$\\$[^\\r\\n]*?\\$\\$|\\{%[^\\r\\n]*?%}|\\{\\$[^\\r\\n]*?\\$}|\\{\\{[^\\r\\n]*?}}|##[^\\r\\n]*?##");
    private static final Pattern OPENERS = Pattern.compile("\\$\\$|\\{%|\\{\\$|\\{\\{|##");
    private static final Map<String, Pattern> CANDIDATES = new LinkedHashMap<>();
    static {
        CANDIDATES.put("BRACKET", Pattern.compile("\\[[^]\\r\\n]{1,300}]"));
        // Multiple stars are authoring wildcards. A single footnote star (Expected value*) is preserved.
        CANDIDATES.put("ASTERISK", Pattern.compile("\\*{2,}"));
        CANDIDATES.put("DATE_EXAMPLE", Pattern.compile("yyyy[./-]mm[./-]dd", Pattern.CASE_INSENSITIVE));
        CANDIDATES.put("DATE_LITERAL", Pattern.compile("\\b[12][0-9]{3}[./-][01][0-9][./-][0-3][0-9]\\b"));
        CANDIDATES.put("OR_CHOICE", Pattern.compile("\\bor\\b", Pattern.CASE_INSENSITIVE));
        CANDIDATES.put("SLASH_CONTEXT", Pattern.compile("/"));
        CANDIDATES.put("ORGANIZATION_LITERAL", Pattern.compile("㈜|주식회사|\\(주\\)"));
        CANDIDATES.put("AUTHOR_NOTE", Pattern.compile("!{3,}|\\bTBD\\b", Pattern.CASE_INSENSITIVE));
    }
    private final DocxInspector inspector;
    private final DocxOutlineExtractor outlines;
    public TemplateV071Inventory(DocxInspector inspector, DocxOutlineExtractor outlines) {
        this.inspector = inspector; this.outlines = outlines;
    }

    public record Occurrence(String id, String fingerprint, String contextHash, String part, String paragraphPath, int paragraphIndex,
            int start, int end, String raw, String mapping, String kind, boolean grammarValid,
            String sectionKey, String blockKey, String scope, String safetyCode, String sdtTag, String sdtId,
            String sdtPath, boolean existingSdt, boolean aliasMatches, int textRunCount,
            String collectionKey, String rowIdentity, int cellIndex) { }
    public record Finding(String id, String fingerprint, String type, String part, String anchor,
            String contextHash, String scope, String classification, String reasonCode, String ownerRole,
            String maskedPreview) { }
    public record Report(String sourceHash, String detectorVersion, Map<String, Object> summary,
                         List<Occurrence> occurrences, List<Finding> findings) { }

    public Report inspect(byte[] original) {
        inspector.inspect(original);
        String sourceHash = DocxInspector.hash(original);
        var parts = WordProgramXml.parts(original);
        var sections = outlines.extract(original, "METHOD_VALIDATION_PROTOCOL");
        int phaseEnd = DocxMarkerInventory.phaseEnd(sections);
        Set<String> permitted = permittedSections(sections, phaseEnd);
        var occurrences = new ArrayList<Occurrence>(); var findings = new ArrayList<Finding>();
        Map<String, Integer> tags = new HashMap<>(), ids = new HashMap<>();
        var stories = new ArrayList<Map<String, Object>>();
        int sdtTotal = 0, comments = 0;
        for (var part : parts.entrySet()) {
            String name = part.getKey();
            if (!name.matches("word/(document|header[0-9]*|footer[0-9]*|footnotes|endnotes|comments)\\.xml")) {
                if (name.matches("word/(charts|diagrams|glossary)/.*\\.xml"))
                    findings.add(finding(name, "unsupported-story", 0, name.length(), name, "UNVERIFIABLE", "UNSUPPORTED_OUTPUT_STORY", sourceHash));
                continue;
            }
            Document dom = inspector.parse(part.getValue());
            for (Element sdt : WordProgramXml.all(dom, "sdt")) {
                sdtTotal++;
                String tag = WordProgramXml.tag(sdt), id = property(sdt, "id");
                if (!tag.isEmpty()) tags.merge(tag, 1, Integer::sum);
                if (!id.isEmpty()) ids.merge(id, 1, Integer::sum);
            }
            List<Element> paragraphs = WordProgramXml.all(dom, "p");
            int markerBefore = occurrences.size(), findingBefore = findings.size();
            for (int index = 0; index < paragraphs.size(); index++) {
                Element paragraph = paragraphs.get(index);
                String text = text(paragraph), path = WordProgramXml.path(paragraph);
                String sectionKey = section(name, paragraph, sections);
                String scope = !name.equals("word/document.xml") ? "P1"
                        : sectionKey.equals("MVP.SCOPE.COVER") || permitted.contains(sectionKey) ? "P1" : "FOLLOWUP_TOC_ONLY";
                var spans = new ArrayList<int[]>();
                Matcher matcher = MARKERS.matcher(text);
                while (matcher.find()) {
                    if (occurrences.size() >= 5000) throw new IllegalArgumentException("TEMPLATE_INVENTORY_LIMIT_EXCEEDED");
                    Occurrence o = occurrence(sourceHash, name, paragraph, index, matcher.start(), matcher.end(), matcher.group(), sectionKey, scope);
                    occurrences.add(o); spans.add(new int[] { matcher.start(), matcher.end() });
                }
                Matcher orphan = OPENERS.matcher(text);
                while (orphan.find()) if (!overlap(spans, orphan.start(), orphan.end())) {
                    if (occurrences.size() >= 5000) throw new IllegalArgumentException("TEMPLATE_INVENTORY_LIMIT_EXCEEDED");
                    Occurrence o = occurrence(sourceHash, name, paragraph, index, orphan.start(), orphan.end(), orphan.group(), sectionKey, scope);
                    occurrences.add(o); spans.add(new int[] { orphan.start(), orphan.end() });
                }
                if (name.equals("word/comments.xml") && !text.isBlank()) {
                    comments++;
                    findings.add(finding(name, path, 0, text.length(), text, scope, "COMMENT", sourceHash));
                } else {
                    var dedup = new LinkedHashMap<String, Finding>();
                    for (var rule : CANDIDATES.entrySet()) {
                        Matcher candidate = rule.getValue().matcher(text);
                        while (candidate.find()) if (!overlap(spans, candidate.start(), candidate.end())) {
                            String key = candidate.start() + ":" + candidate.end();
                            Finding item = finding(name, path, candidate.start(), candidate.end(), text, scope, rule.getKey(), sourceHash);
                            if (dedup.containsKey(key)) {
                                Finding old = dedup.get(key);
                                item = new Finding(old.id(), old.fingerprint(), old.type() + "+" + item.type(), old.part(), old.anchor(), old.contextHash(), old.scope(), old.classification(), old.reasonCode(), old.ownerRole(), old.maskedPreview());
                            }
                            dedup.put(key, item);
                            if (findings.size() + dedup.size() > 10000) throw new IllegalArgumentException("TEMPLATE_INVENTORY_LIMIT_EXCEEDED");
                        }
                    }
                    findings.addAll(dedup.values());
                }
                if (ancestor(paragraph, "txbxContent") != null && !text.isBlank())
                    findings.add(finding(name, path, 0, text.length(), text, "UNVERIFIABLE", "UNSUPPORTED_TEXTBOX", sourceHash));
            }
            // DrawingML text is outside the renderer's verified source contract. Do not silently skip it.
            NodeList drawingText = dom.getElementsByTagNameNS("http://schemas.openxmlformats.org/drawingml/2006/main", "t");
            for (int n = 0; n < drawingText.getLength(); n++) if (!drawingText.item(n).getTextContent().isBlank())
                findings.add(finding(name, "drawing-text/" + n, 0, drawingText.item(n).getTextContent().length(), drawingText.item(n).getTextContent(), "UNVERIFIABLE", "UNSUPPORTED_DRAWING_TEXT", sourceHash));
            stories.add(Map.of("part", name, "paragraphCount", paragraphs.size(), "formalCount", occurrences.size() - markerBefore,
                    "findingCount", findings.size() - findingBefore, "rendererSupported", name.matches("word/(document|header[0-9]*|footer[0-9]*)\\.xml")));
        }
        if (occurrences.size() > 5000 || findings.size() > 10000) throw new IllegalArgumentException("TEMPLATE_INVENTORY_LIMIT_EXCEEDED");
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("formalOccurrences", occurrences.size());
        summary.put("uniqueTokens", occurrences.stream().map(Occurrence::raw).distinct().count());
        summary.put("existingSdtOccurrences", occurrences.stream().filter(Occurrence::existingSdt).count());
        summary.put("missingSdtOccurrences", occurrences.stream().filter(o -> !o.existingSdt()).count());
        summary.put("splitRunOccurrences", occurrences.stream().filter(o -> o.textRunCount() > 1).count());
        summary.put("invalidGrammar", occurrences.stream().filter(o -> !o.grammarValid()).count());
        summary.put("unsafeOccurrences", occurrences.stream().filter(o -> !o.safetyCode().isEmpty()).count());
        summary.put("sdtTotal", sdtTotal);
        summary.put("duplicateSdtTags", tags.values().stream().filter(n -> n > 1).count());
        summary.put("duplicateSdtIds", ids.values().stream().filter(n -> n > 1).count());
        summary.put("aliasMismatches", occurrences.stream().filter(o -> o.existingSdt() && !o.aliasMatches()).count());
        summary.put("repeatCells", occurrences.stream().filter(o -> o.kind().equals("REPEAT_CELL")).count());
        summary.put("compoundOccurrences", occurrences.stream().filter(o -> o.kind().equals("COMPOUND")).count());
        summary.put("nonmarkerCandidates", findings.size()); summary.put("comments", comments);
        var findingTypes = new TreeMap<String, Integer>(); var findingScopes = new TreeMap<String, Integer>();
        for (var f : findings) { findingTypes.merge(f.type(), 1, Integer::sum); findingScopes.merge(f.scope(), 1, Integer::sum); }
        var formalParts = new TreeMap<String, Integer>();
        for (var o : occurrences) formalParts.merge(o.part(), 1, Integer::sum);
        summary.put("findingTypeCounts", findingTypes); summary.put("findingScopeCounts", findingScopes); summary.put("formalPartCounts", formalParts);
        summary.put("phaseScopeLocated", phaseEnd < Integer.MAX_VALUE); summary.put("stories", stories);
        summary.put("mappingState", "REVIEW_REQUIRED"); summary.put("officialReleaseAllowed", false);
        summary.put("wordRenderExecuted", false); summary.put("visualReviewRequired", true);
        summary.put("notVerifiedByXmlScan", List.of("INHERITED_GRAY_STYLE_APPEARANCE", "BITMAP_TEXT", "PAGINATION"));
        summary.put("offsetUnit", "UTF16_TEXT_NODE_OFFSETS");
        return new Report(sourceHash, VERSION, Collections.unmodifiableMap(summary), List.copyOf(occurrences), List.copyOf(findings));
    }

    private Occurrence occurrence(String hash, String part, Element p, int index, int start, int end, String raw, String section, String scope) {
        TemplateMarkerSyntax.Marker parsed = TemplateMarkerSyntax.parse(raw);
        String path = WordProgramXml.path(p), allText = text(p);
        String anchor = path + "#text/" + start + ":" + end;
        String fingerprint = digest(part + ":" + anchor + ":" + raw + ":" + context(allText, start, end));
        String id = digest(hash + ":" + VERSION + ":" + fingerprint);
        List<Element> texts = textNodes(p); var matching = new ArrayList<Element>(); int at = 0;
        for (Element t : texts) { int next = at + t.getTextContent().length(); if (next > start && at < end) matching.add(t); at = next; }
        Element sdt = matching.isEmpty() ? null : ancestor(matching.get(0), "sdt");
        if (sdt != null) for (Element t : matching) if (ancestor(t, "sdt") != sdt) { sdt = null; break; }
        String safety = "";
        if (!parsed.valid()) safety = parsed.errorCode();
        if (p.getElementsByTagNameNS(W, "fldChar").getLength() > 0 || p.getElementsByTagNameNS(W, "instrText").getLength() > 0
                || matching.stream().anyMatch(t -> ancestor(t, "fldSimple") != null)) safety = "UNSAFE_WORD_FIELD_BOUNDARY";
        if (p.getElementsByTagNameNS(W, "ins").getLength() > 0 || p.getElementsByTagNameNS(W, "del").getLength() > 0) safety = "TRACKED_CHANGE_REVIEW_REQUIRED";
        if (ancestor(p, "txbxContent") != null || part.matches("word/(footnotes|endnotes|comments)\\.xml")) safety = "UNSUPPORTED_OUTPUT_STORY";
        String tag = sdt == null ? "" : WordProgramXml.tag(sdt), sdtId = sdt == null ? "" : property(sdt, "id");
        boolean aliasMatches = sdt != null && raw.equals(property(sdt, "alias"));
        if (sdt != null && (!raw.equals(WordProgramXml.text(sdt)) || !aliasMatches || ancestor(sdt, "sdt") != null)) safety = "EXISTING_SDT_REVIEW_REQUIRED";
        String collection = "", rowIdentity = ""; int cellIndex = -1;
        if (parsed.kind().equals("REPEAT_CELL")) {
            Element table = ancestor(p, "tbl"), row = ancestor(p, "tr"), cell = ancestor(p, "tc");
            String role = table == null ? "" : tableRole(table, section);
            if (table == null || row == null || cell == null || role.isEmpty() || !scope.equals("P1")) safety = "UNSUPPORTED_TEMPLATE_DIRECTIVE";
            else {
                var rows = WordProgramXml.children(table).stream().filter(e -> e.getLocalName().equals("tr")).toList();
                if (rows.size() != 2 || rows.indexOf(row) != 1) safety = "COLLECTION_PROTOTYPE_REVIEW_REQUIRED";
                collection = CollectionTableSpec.collection(role);
                rowIdentity = digest(hash + ":" + part + ":" + WordProgramXml.path(row));
                cellIndex = WordProgramXml.children(row).stream().filter(e -> e.getLocalName().equals("tc")).toList().indexOf(cell);
            }
        }
        return new Occurrence(id, fingerprint, digest(context(allText, start, end)), part, path, index, start, end, raw, parsed.mapping(), parsed.kind(), parsed.valid(), section,
                "V071." + id.substring(0, 24), scope, safety, tag, sdtId, sdt == null ? "" : WordProgramXml.path(sdt), sdt != null,
                aliasMatches, matching.size(), collection, rowIdentity, cellIndex);
    }

    static Set<String> permittedSections(List<DocxOutlineExtractor.Section> sections, int end) {
        Set<String> result = new HashSet<>(); boolean biological = false; int depth = 0;
        for (var s : sections) {
            if (biological && s.depth() <= depth) biological = false;
            if (s.title().replaceAll("\\s+", "").contains("생체시료")) { biological = true; depth = s.depth(); }
            if (!biological && end < Integer.MAX_VALUE && (!s.scope().equals("BODY") || DocxMarkerInventory.index(s.locator()) < end)) result.add(s.key());
        }
        return result;
    }

    private static String section(String part, Element p, List<DocxOutlineExtractor.Section> sections) {
        if (!part.equals("word/document.xml")) return part.contains("header") ? "MVP.SCOPE.HEADER" : part.contains("footer") ? "MVP.SCOPE.FOOTER" : "MVP.SCOPE.OTHER_STORY";
        Element top = p;
        while (top.getParentNode() instanceof Element parent && !parent.getLocalName().equals("body")) top = parent;
        if (!(top.getParentNode() instanceof Element body)) return "MVP.SCOPE.COVER";
        int index = WordProgramXml.children(body).indexOf(top);
        return sections.stream().filter(s -> s.locator().startsWith("word/document.xml#body/") && DocxMarkerInventory.index(s.locator()) <= index)
                .max(Comparator.comparingInt(s -> DocxMarkerInventory.index(s.locator()))).map(DocxOutlineExtractor.Section::key).orElse("MVP.SCOPE.COVER");
    }

    private static String tableRole(Element table, String section) {
        Element header = WordProgramXml.children(table).stream().filter(e -> e.getLocalName().equals("tr")).findFirst().orElse(null);
        if (header == null) return "";
        var labels = WordProgramXml.children(header).stream().filter(e -> e.getLocalName().equals("tc")).map(WordProgramXml::text).map(TemplateV071Inventory::normalizeHeader).toList();
        String heading = "";
        for (Node node = table.getPreviousSibling(); node != null; node = node.getPreviousSibling()) {
            if (node instanceof Element e && e.getLocalName().equals("p") && !WordProgramXml.text(e).isBlank()) {
                heading = WordProgramXml.text(e).replaceAll("^[0-9.．\\s]+", "").strip(); break;
            }
        }
        for (String role : List.of("REAGENT", "EQUIPMENT")) {
            boolean expectedSection = role.equals("REAGENT") ? heading.matches("(?i)시약|Reagents?") : heading.matches("(?i)기기|Equipments?|Instruments?");
            if (expectedSection && labels.equals(CollectionTableSpec.headers(role).stream().map(TemplateV071Inventory::normalizeHeader).toList())) return role;
        }
        return "";
    }
    private static String normalizeHeader(String value) { return value.replaceAll("\\s+", "").toLowerCase(Locale.ROOT); }
    private static Finding finding(String part, String path, int start, int end, String text, String scope, String type, String sourceHash) {
        String anchor = path + "#text/" + start + ":" + end;
        String context = digest(context(text, start, end));
        String fingerprint = digest(part + ":" + anchor + ":" + text.substring(start, end) + ":" + context);
        return new Finding(digest(sourceHash + ":" + VERSION + ":" + fingerprint), fingerprint, type, part, anchor, context, scope,
                "REVIEW_REQUIRED", "CONTEXT_CLASSIFICATION_REQUIRED", "BUSINESS_REVIEWER", "[원문 미포함: 위치·유형·해시로 원본 대조]");
    }
    private static boolean overlap(List<int[]> spans, int start, int end) { return spans.stream().anyMatch(s -> start < s[1] && end > s[0]); }
    private static String context(String text, int start, int end) { return text.substring(Math.max(0, start - 60), Math.min(text.length(), end + 60)); }
    static String digest(String text) { return DocxInspector.hash(text.getBytes(StandardCharsets.UTF_8)); }
    static String property(Element sdt, String local) {
        var pr = DocxOutlineExtractor.direct(sdt, "sdtPr"); var value = pr == null ? null : DocxOutlineExtractor.direct(pr, local);
        return value == null ? "" : value.getAttributeNS(W, "val");
    }
    static Element ancestor(Element node, String local) {
        for (Node n = node.getParentNode(); n instanceof Element e; n = n.getParentNode()) if (W.equals(e.getNamespaceURI()) && local.equals(e.getLocalName())) return e;
        return null;
    }
    private static List<Element> textNodes(Element p) {
        var result = new ArrayList<Element>(); NodeList nodes = p.getElementsByTagNameNS(W, "t");
        for (int n = 0; n < nodes.getLength(); n++) { Element t = (Element) nodes.item(n); if (ancestor(t, "p") == p) result.add(t); }
        return result;
    }
    private static String text(Element p) { StringBuilder out = new StringBuilder(); for (Element t : textNodes(p)) out.append(t.getTextContent()); return out.toString(); }
}
