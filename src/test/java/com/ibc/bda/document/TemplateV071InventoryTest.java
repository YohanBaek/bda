package com.ibc.bda.document;

import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.*;
import java.io.*;
import java.util.zip.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TemplateV071InventoryTest {
    private final DocxInspector inspector = new DocxInspector();
    private final TemplateV071Inventory inventory = new TemplateV071Inventory(inspector, new DocxOutlineExtractor(inspector));
    private static final String W = WordProgramXml.W;
    static String paragraph(String value) { return "<w:p><w:r><w:t>" + value + "</w:t></w:r></w:p>"; }
    static String heading(String value) { return "<w:p><w:pPr><w:outlineLvl w:val='0'/></w:pPr><w:r><w:t>" + value + "</w:t></w:r></w:p>"; }
    static byte[] docx(String body, Map<String, String> extra) throws IOException {
        var parts = new TreeMap<String, String>();
        parts.put("[Content_Types].xml", "<Types xmlns='http://schemas.openxmlformats.org/package/2006/content-types'><Default Extension='xml' ContentType='application/xml'/><Override PartName='/word/document.xml' ContentType='application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml'/></Types>");
        parts.put("_rels/.rels", "<Relationships xmlns='http://schemas.openxmlformats.org/package/2006/relationships'><Relationship Id='r1' Type='http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument' Target='word/document.xml'/></Relationships>");
        parts.put("word/document.xml", "<w:document xmlns:w='" + W + "'><w:body>" + body + heading("후속 검토") + "<w:sectPr/></w:body></w:document>");
        parts.putAll(extra);
        var out = new ByteArrayOutputStream();
        try (var zip = new ZipOutputStream(out)) { for (var part : parts.entrySet()) { zip.putNextEntry(new ZipEntry(part.getKey())); zip.write(part.getValue().getBytes(StandardCharsets.UTF_8)); zip.closeEntry(); } }
        return out.toByteArray();
    }

    @Test void grammarIsExactNormalizedAndNeverChoosesAmbiguousAlias() {
        for (String token : List.of("$$종$$", "$$bda_project.study_no$$", "$$assignment.user_id:users.user_name$$", "{%repeat=시약명%}", "{$목적_문안$}"))
            assertTrue(TemplateMarkerSyntax.parse(token).valid(), token);
        for (String token : List.of("$$ 종 $$", "$$x.y.z$$", "$$x.y:users.name:extra.name$$", "$$sql(select)$$", "$$x;DROP_TABLE$$", "{%if a=b%}", "{% repeat=시약명 %}", "##old##", "{{old}}", "$$미완료"))
            assertFalse(TemplateMarkerSyntax.parse(token).valid(), token);
        String nfd = Normalizer.normalize("생체매질", Normalizer.Form.NFD);
        var marker = TemplateMarkerSyntax.parse("$$" + nfd + "$$");
        assertEquals("FIELD-1", TemplateMarkerSyntax.lookup(marker, Map.of("생체매질", List.of("FIELD-1"))));
        assertEquals("AMBIGUOUS_FIELD_ALIAS", assertThrows(IllegalArgumentException.class,
                () -> TemplateMarkerSyntax.lookup(marker, Map.of("생체매질", List.of("FIELD-1", "FIELD-2")))).getMessage());
        assertThrows(IllegalArgumentException.class, () -> TemplateMarkerSyntax.lookup(TemplateMarkerSyntax.parse("$$users.password$$"), Map.of()));
    }

    @Test void splitRunsExistingSdtAndHeaderFooterAreCountedWithoutDuplicatingOccurrences() throws Exception {
        String tag = "bda.binding." + "1".repeat(32);
        String control = "<w:p><w:sdt><w:sdtPr><w:tag w:val='" + tag + "'/><w:id w:val='10'/><w:alias w:val='$$종$$'/></w:sdtPr><w:sdtContent><w:r><w:rPr><w:b/></w:rPr><w:t>$$</w:t></w:r><w:r><w:t>종$$</w:t></w:r></w:sdtContent></w:sdt></w:p>";
        byte[] original = docx(control + paragraph("$$Analyte$$") + heading("기기"), Map.of(
                "word/header1.xml", "<w:hdr xmlns:w='" + W + "'>" + paragraph("$$과제번호$$") + "</w:hdr>",
                "word/footer1.xml", "<w:ftr xmlns:w='" + W + "'>" + paragraph("$$기관명$$") + "</w:ftr>"));
        byte[] before = original.clone(); var report = inventory.inspect(original);
        assertEquals(4, report.occurrences().size());
        assertEquals(1L, report.summary().get("existingSdtOccurrences")); assertEquals(3L, report.summary().get("missingSdtOccurrences"));
        assertEquals(1L, report.summary().get("splitRunOccurrences"));
        assertTrue(report.occurrences().stream().filter(TemplateV071Inventory.Occurrence::existingSdt).allMatch(o -> o.aliasMatches() && o.safetyCode().isEmpty()));
        assertArrayEquals(before, original);
    }

    @Test void compilationRetainsVerifiedExistingControlAndCreatesNoNestedControls() throws Exception {
        String tag = "bda.binding." + "2".repeat(32);
        String old = "<w:p><w:sdt><w:sdtPr><w:tag w:val='" + tag + "'/><w:id w:val='7'/><w:alias w:val='$$종$$'/></w:sdtPr><w:sdtContent><w:r><w:rPr><w:i/></w:rPr><w:t>$$종$$</w:t></w:r></w:sdtContent></w:sdt><w:r><w:t> / $$Analyte$$</w:t></w:r></w:p>";
        byte[] original = docx(old + heading("기기"), Map.of()); var report = inventory.inspect(original);
        String field = UUID.randomUUID().toString(), catalog = UUID.randomUUID().toString();
        var bindings = new LinkedHashMap<String, TemplateV071SdtCompiler.Binding>();
        for (var o : report.occurrences()) bindings.put(o.id(), new TemplateV071SdtCompiler.Binding(field, catalog, "선택 항목", "FIXTURE_SELECTOR", "PROJECT_VALUE", true));
        var compiler = new TemplateV071SdtCompiler(inspector, inventory); var output = compiler.compile(original, bindings);
        var dom = inspector.parse(WordProgramXml.parts(output.content()).get("word/document.xml"));
        var controls = WordProgramXml.all(dom, "sdt");
        assertEquals(2, controls.size()); assertEquals(2, controls.stream().map(WordProgramXml::tag).distinct().count());
        assertEquals(1, output.manifest().get("retainedSdtCount")); assertEquals(1, output.manifest().get("newSdtCount"));
        assertTrue(controls.stream().anyMatch(e -> tag.equals(WordProgramXml.tag(e))));
        for (var control : controls) assertNull(TemplateV071Inventory.ancestor(control, "sdt"));
        assertEquals(1, dom.getElementsByTagNameNS(W, "i").getLength());
        assertFalse(WordProgramXml.text(dom.getDocumentElement()).contains("$$"));
        assertEquals(Boolean.FALSE, output.manifest().get("officialReleaseAllowed"));
        assertArrayEquals(output.content(), compiler.compile(original, bindings).content());
        assertThrows(IllegalArgumentException.class, () -> compiler.compile(original, Map.of()));
    }

    @Test void fieldBoundaryDuplicateTagAndUnverifiedAdapterBlockCompilation() throws Exception {
        byte[] source = docx("<w:p><w:r><w:t>$$분석</w:t></w:r><w:r><w:fldChar w:fldCharType='begin'/></w:r><w:r><w:t>책임자$$</w:t></w:r></w:p>" + heading("기기"), Map.of());
        var report = inventory.inspect(source); assertEquals("UNSAFE_WORD_FIELD_BOUNDARY", report.occurrences().get(0).safetyCode());
        var binding = new TemplateV071SdtCompiler.Binding(UUID.randomUUID().toString(), UUID.randomUUID().toString(), "담당자", "ROLE", "PROJECT_PERSONNEL", true);
        var compiler = new TemplateV071SdtCompiler(inspector, inventory);
        assertThrows(IllegalArgumentException.class, () -> compiler.compile(source, Map.of(report.occurrences().get(0).id(), binding)));
        byte[] valid = docx(paragraph("$$분석책임자$$") + heading("기기"), Map.of());
        var validOccurrence = inventory.inspect(valid).occurrences().get(0);
        var unverified = new TemplateV071SdtCompiler.Binding(binding.fieldId(), binding.catalogRevisionId(), binding.label(), "ROLE", "PROJECT_PERSONNEL", false);
        assertThrows(IllegalArgumentException.class, () -> compiler.compile(valid, Map.of(validOccurrence.id(), unverified)));
        String duplicate = "<w:p><w:sdt><w:sdtPr><w:tag w:val='bda.binding." + "3".repeat(32) + "'/><w:id w:val='1'/><w:alias w:val='$$종$$'/></w:sdtPr><w:sdtContent><w:r><w:t>$$종$$</w:t></w:r></w:sdtContent></w:sdt></w:p>";
        byte[] collision = docx(duplicate.repeat(2) + heading("기기"), Map.of());
        assertEquals(1L, inventory.inspect(collision).summary().get("duplicateSdtTags"));
        assertThrows(IllegalArgumentException.class, () -> compiler.compile(collision, Map.of()));
    }

    @Test void expandedPreviewCompilesOnlySuppliedSafeScalarLocationsAfterThePrimarySections() throws Exception {
        byte[] original = docx(paragraph("$$과제번호$$") + heading("6. 기기") + heading("7. 분석방법")
                + paragraph("$$보관온도$$") + paragraph("$$미확정값$$") + paragraph("{%repeat=시약명%}"), Map.of());
        var report = inventory.inspect(original);
        var selected = new LinkedHashMap<String,TemplateV071SdtCompiler.Binding>();
        var binding = new TemplateV071SdtCompiler.Binding(UUID.randomUUID().toString(), UUID.randomUUID().toString(),
                "선택 항목", "{}", "PROJECT_TEMPERATURE_LABEL", true);
        for (var location : report.occurrences()) {
            if ("P1".equals(location.scope()) || "$$보관온도$$".equals(location.raw())) selected.put(location.id(), binding);
        }
        var compiler = new TemplateV071SdtCompiler(inspector, inventory);
        assertThrows(IllegalArgumentException.class, () -> compiler.compile(original, selected));
        var expanded = compiler.compile(original, selected, true);
        assertEquals(TemplateV071SdtCompiler.FOLLOWUP_PREVIEW_VERSION, expanded.manifest().get("compilerVersion"));
        assertEquals(1, expanded.manifest().get("followupPreviewBindingCount"));
        assertEquals(2, expanded.manifest().get("bindingCount"));
        var dom = inspector.parse(WordProgramXml.parts(expanded.content()).get("word/document.xml"));
        String body = WordProgramXml.text(dom.getDocumentElement());
        assertFalse(body.contains("$$보관온도$$"));
        assertTrue(body.contains("$$미확정값$$"));
        assertTrue(body.contains("{%repeat=시약명%}"));

        var repeat = report.occurrences().stream().filter(o -> o.kind().equals("REPEAT_CELL")).findFirst().orElseThrow();
        selected.put(repeat.id(), binding);
        assertThrows(IllegalArgumentException.class, () -> compiler.compile(original, selected, true));

        byte[] withoutBoundary = docx(paragraph("$$과제번호$$") + heading("분석방법") + paragraph("$$보관온도$$"), Map.of());
        var uncertain = new LinkedHashMap<String,TemplateV071SdtCompiler.Binding>();
        for (var occurrence : inventory.inspect(withoutBoundary).occurrences()) uncertain.put(occurrence.id(), binding);
        assertThrows(IllegalArgumentException.class, () -> compiler.compile(withoutBoundary, uncertain, true));
    }

    @Test void repeatCellsShareRowIdentityAndOnlyTwoApprovedTableRolesAreCandidates() throws Exception {
        String headers = "<w:tr>" + List.of("Name", "CAS No.", "Specification", "Manufacturer").stream().map(s -> "<w:tc>" + paragraph(s) + "</w:tc>").reduce("", String::concat) + "</w:tr>";
        String cells = "<w:tr>" + List.of("시약명", "시약_CASNO", "시약_사양", "시약_제조사").stream().map(s -> "<w:tc>" + paragraph("{%repeat=" + s + "%}") + "</w:tc>").reduce("", String::concat) + "</w:tr>";
        byte[] source = docx(heading("시약") + "<w:tbl>" + headers + cells + "</w:tbl>" + heading("기기"), Map.of());
        var report = inventory.inspect(source);
        assertEquals(4, report.occurrences().size()); assertEquals(1, report.occurrences().stream().map(TemplateV071Inventory.Occurrence::rowIdentity).distinct().count());
        assertEquals(Set.of(0, 1, 2, 3), new HashSet<>(report.occurrences().stream().map(TemplateV071Inventory.Occurrence::cellIndex).toList()));
        assertTrue(report.occurrences().stream().allMatch(o -> o.collectionKey().equals("study.reagent_usages") && o.safetyCode().isEmpty()));
        var rejected = inventory.inspect(docx(paragraph("{%repeat=임의목록%}") + heading("기기"), Map.of()));
        assertEquals("UNSUPPORTED_TEMPLATE_DIRECTIVE", rejected.occurrences().get(0).safetyCode());
    }

    @Test void ordinaryTextIsStaticWhileExplicitMarkersStillRequireSourceReview() throws Exception {
        var report = inventory.inspect(docx(paragraph("[입력] 20** Expected value* A or B LC/MS") + heading("기기"), Map.of(
                "word/footnotes.xml", "<w:footnotes xmlns:w='" + W + "'><w:footnote w:id='1'>" + paragraph("$$각주항목$$ [확인]") + "</w:footnote></w:footnotes>")));
        assertEquals(1, report.occurrences().size()); assertEquals("UNSUPPORTED_OUTPUT_STORY", report.occurrences().get(0).safetyCode());
        assertTrue(report.findings().isEmpty());assertEquals(0,report.summary().get("nonmarkerCandidates"));assertEquals(TemplateV071Inventory.FINDING_POLICY,report.summary().get("findingPolicy"));
        assertEquals(1L,report.summary().get("formalReviewFindings"));
        assertFalse((Boolean) report.summary().get("officialReleaseAllowed"));
    }
    @Test void datesBracketsNotesAndOrdinaryDrawingTextAreNotConfirmationCandidates()throws Exception{
        var plain="[예시] *** yyyy/mm/dd 2026/04/30 Full or Partial LC/MS/MS 주식회사 (주) !!! TBD ##일반## {{설명}}";
        var report=inventory.inspect(docx(paragraph(plain)+heading("기기"),Map.of("word/comments.xml","<w:comments xmlns:w='"+W+"'><w:comment w:id='0'>"+paragraph(plain)+"</w:comment></w:comments>","word/charts/chart1.xml","<a:root xmlns:a='http://schemas.openxmlformats.org/drawingml/2006/main'><a:t>"+plain+"</a:t></a:root>")));
        assertTrue(report.occurrences().isEmpty());assertTrue(report.findings().isEmpty());
    }
    @Test void supportedScalarRepeatCompoundAndConditionalDelimitersAreRetained()throws Exception{
        var report=inventory.inspect(docx(paragraph("$$종$$ {$문안$} {%if $$분석구분$$ == “FULL”%}본문{%elseif $$분석구분$$ == “PARTIAL”%}본문{%endif %} $$미완료")+heading("기기"),Map.of()));
        assertEquals(6,report.occurrences().size());assertTrue(report.occurrences().stream().anyMatch(o->!o.grammarValid()));assertTrue(report.occurrences().stream().anyMatch(o->o.kind().equals("CONDITION_IF")));assertTrue(report.findings().isEmpty());
    }
}
