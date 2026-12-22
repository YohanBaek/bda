package com.ibc.bda.document;

import java.nio.charset.StandardCharsets;
import java.util.*;
import org.w3c.dom.*;

/** Separate in-memory working copy. Persisted semantic review is a prerequisite, not this class's output. */
public final class TemplateV071SdtCompiler {
    public static final String LEGACY_VERSION="BDA_V071_SDT_COMPILER_1";
    public static final String VERSION="BDA_V071_SDT_COMPILER_2";
    public static final String FOLLOWUP_PREVIEW_VERSION="BDA_V071_SDT_COMPILER_3";
    public static String version(TemplateV071Inventory.Report report) { return version(report, false); }

    static String version(TemplateV071Inventory.Report report, boolean followup) {
        if (followup) return FOLLOWUP_PREVIEW_VERSION;
        return report.occurrences().stream().anyMatch(o -> TemplateConditionSyntax.kind(o.kind())) ? VERSION : LEGACY_VERSION;
    }
    private final DocxInspector inspector;
    private final TemplateV071Inventory inventory;
    public TemplateV071SdtCompiler(DocxInspector inspector, TemplateV071Inventory inventory) {
        this.inspector = inspector; this.inventory = inventory;
    }
    public record Binding(String fieldId, String catalogRevisionId, String label, String selectorKey,
                          String readAdapterId, boolean technicallyVerified) { }
    public record Compiled(byte[] content, Map<String, Object> manifest) { }
    private record Target(TemplateV071Inventory.Occurrence occurrence, Binding binding, Element paragraph, Element sdt) { }

    public Compiled compile(byte[] original, Map<String, Binding> bindings) {
        return compile(original, bindings, false);
    }

    Compiled compile(byte[] original, Map<String, Binding> bindings, boolean includeFollowup) {
        var report = inventory.inspect(original);
        if (((Number) report.summary().get("duplicateSdtTags")).intValue() > 0 || ((Number) report.summary().get("duplicateSdtIds")).intValue() > 0)
            throw new IllegalArgumentException("EXISTING_SDT_COLLISION_REVIEW_REQUIRED");
        var known = new LinkedHashMap<String, TemplateV071Inventory.Occurrence>();
        for (var o : report.occurrences()) known.put(o.id(), o);
        if (!known.keySet().containsAll(bindings.keySet())) throw new IllegalArgumentException("TEMPLATE_SOURCE_OCCURRENCE_CHANGED");
        var required = new HashSet<String>();
        var followup = new HashSet<String>();
        boolean useFollowup = includeFollowup && Boolean.TRUE.equals(report.summary().get("phaseScopeLocated"));
        for (var o : report.occurrences()) {
            if (o.scope().equals("P1")) required.add(o.id());
            else if (useFollowup && TemplateV071Inventory.followupPreview(o) && bindings.containsKey(o.id())) followup.add(o.id());
        }
        if (required.isEmpty() || !bindings.keySet().containsAll(required) || bindings.size() != required.size() + followup.size())
            throw new IllegalArgumentException("TEMPLATE_MAPPING_REVIEW_REQUIRED");

        var parts = WordProgramXml.parts(original); var doms = new TreeMap<String, Document>();
        var usedTags = new HashSet<String>(); var usedIds = new HashSet<Integer>();
        for (var part : parts.entrySet()) if (part.getKey().matches("word/(document|header[0-9]*|footer[0-9]*)\\.xml")) {
            var dom = inspector.parse(part.getValue()); doms.put(part.getKey(), dom);
            for (var sdt : WordProgramXml.all(dom, "sdt")) {
                usedTags.add(WordProgramXml.tag(sdt));
                try { usedIds.add(Integer.parseInt(TemplateV071Inventory.property(sdt, "id"))); }
                catch (NumberFormatException e) { throw new IllegalArgumentException("EXISTING_SDT_ID_REVIEW_REQUIRED"); }
            }
        }
        var selected = new ArrayList<Target>();
        for (var item : bindings.entrySet()) {
            var o = known.get(item.getKey()); var binding = item.getValue();
            if (!o.grammarValid() || !o.safetyCode().isEmpty() || !doms.containsKey(o.part())) throw new IllegalArgumentException("TEMPLATE_MAPPING_REVIEW_REQUIRED");
            if (!binding.technicallyVerified() || binding.label() == null || binding.label().isBlank() || binding.label().length() > 150
                    || binding.selectorKey() == null || binding.selectorKey().isBlank()
                    || binding.readAdapterId() == null || !binding.readAdapterId().matches("[A-Z_]{1,40}"))
                throw new IllegalArgumentException("TEMPLATE_SOURCE_ADAPTER_UNVERIFIED");
            UUID.fromString(binding.fieldId()); UUID.fromString(binding.catalogRevisionId());
            WordProgramXml.safeChars(binding.label());
            Document dom = doms.get(o.part()); Element paragraph = WordProgramXml.at(dom, o.paragraphPath());
            Element sdt = o.existingSdt() ? WordProgramXml.at(dom, o.sdtPath()) : null;
            if (sdt != null && (!o.sdtTag().matches("bda\\.binding\\.(?:[0-9a-fA-F]{32}|[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12})") || !o.aliasMatches()))
                throw new IllegalArgumentException("EXISTING_SDT_REVIEW_REQUIRED");
            selected.add(new Target(o, binding, paragraph, sdt));
        }
        for(var t:selected)if(TemplateConditionSyntax.kind(t.occurrence().kind())){
            Node table=t.paragraph();while(table instanceof Element e&&!e.getLocalName().equals("tbl"))table=table.getParentNode();
            if(table instanceof Element){final Node conditionalTable=table;for(var repeat:selected)if(!repeat.occurrence().collectionKey().isBlank()){
                Node parent=repeat.paragraph();while(parent instanceof Element e&&!e.getLocalName().equals("tbl"))parent=parent.getParentNode();
                if(parent==conditionalTable)throw new IllegalArgumentException("CONDITION_REPEAT_OVERLAP_NOT_SUPPORTED: 반복 표의 셀 안에 조건을 넣을 수 없습니다.");
            }}
        }
        selected.sort(Comparator.comparing((Target t) -> t.occurrence().part()).thenComparingInt(t -> t.occurrence().paragraphIndex())
                .thenComparing(Comparator.comparingInt((Target t) -> t.occurrence().start()).reversed()));
        int next = 1, retained = 0, generated = 0; var manifestBindings = new ArrayList<Map<String, Object>>();
        for (var target : selected) {
            var o = target.occurrence(); var b = target.binding(); Element control = target.sdt(); String tag;
            if (control != null) { tag = o.sdtTag(); retained++; }
            else {
                tag = "bda.binding." + UUID.nameUUIDFromBytes(o.id().getBytes(StandardCharsets.UTF_8));
                if (!usedTags.add(tag)) throw new IllegalArgumentException("COMPILED_SDT_TAG_COLLISION");
                while (usedIds.contains(next)) next++;
                usedIds.add(next);
                control = WordProgramXml.inline(target.paragraph(), o.start(), o.end(), tag, next++); generated++;
            }
            Element pr = DocxOutlineExtractor.direct(control, "sdtPr");
            Element alias = DocxOutlineExtractor.direct(pr, "alias");
            if (alias == null) { alias = control.getOwnerDocument().createElementNS(WordProgramXml.W, "w:alias"); pr.appendChild(alias); }
            alias.setAttributeNS(WordProgramXml.W, "w:val", b.label());
            WordProgramXml.plain(WordProgramXml.content(control), "[" + b.label() + "]");
            var row = new LinkedHashMap<String, Object>();
            row.put("occurrenceId", o.id()); row.put("fingerprint", o.fingerprint()); row.put("part", o.part()); row.put("sdtTag", tag);
            row.put("fieldId", b.fieldId()); row.put("catalogRevisionId", b.catalogRevisionId()); row.put("selectorKey", b.selectorKey());
            row.put("readAdapterId", b.readAdapterId()); row.put("collectionKey", o.collectionKey()); row.put("rowIdentity", o.rowIdentity()); row.put("cellIndex", o.cellIndex());
            if(TemplateConditionSyntax.kind(o.kind())){
                if(!TemplateConditionSyntax.ADAPTER.equals(b.readAdapterId())||!o.collectionKey().isBlank())throw new IllegalArgumentException("TEMPLATE_CONDITION_SOURCE_UNVERIFIED");
                var directive=TemplateConditionSyntax.parse(o.raw()).orElseThrow();row.put("directiveKind",directive.kind());row.put("expectedValue",directive.expected());
            }
            manifestBindings.add(Collections.unmodifiableMap(row));
        }
        TemplateConditionalProgram.validate(doms.values(),manifestBindings);
        for (var part : doms.entrySet()) parts.put(part.getKey(), WordProgramXml.xml(part.getValue()));
        byte[] compiled = WordProgramXml.zip(parts); inspector.inspect(compiled);
        var manifest = new LinkedHashMap<String, Object>();
        String version = version(report, !followup.isEmpty());
        manifest.put("compilerVersion", version);
        if (!LEGACY_VERSION.equals(version)) manifest.put("conditionGrammarVersion",TemplateConditionSyntax.VERSION);
        if (!followup.isEmpty()) manifest.put("followupPreviewBindingCount", followup.size());
        manifest.put("sourceHash", report.sourceHash()); manifest.put("compiledHash", DocxInspector.hash(compiled));
        manifest.put("sourceOccurrenceCount", report.occurrences().size()); manifest.put("bindingCount", manifestBindings.size());
        manifest.put("retainedSdtCount", retained); manifest.put("newSdtCount", generated); manifest.put("additionalStructuralSdtCount", 0);
        manifest.put("unresolvedNonmarkerCandidates", report.findings().size()); manifest.put("outputMode", "TEST_ONLY"); manifest.put("officialReleaseAllowed", false);
        manifest.put("bindings", List.copyOf(manifestBindings));
        return new Compiled(compiled, Collections.unmodifiableMap(manifest));
    }
}
