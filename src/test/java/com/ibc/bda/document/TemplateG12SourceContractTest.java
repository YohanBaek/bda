package com.ibc.bda.document;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Real source geometry, synthetic field IDs only: never a business mapping confirmation. */
class TemplateG12SourceContractTest {
    @Test void actualSource95LocationsCompileIntoSeparateManifestWithoutChangingOriginal() throws Exception {
        String source = System.getenv("BDA_TEST_TEMPLATE");
        assumeTrue(source != null && !source.isBlank(), "Explicit source fixture path not provided");
        byte[] original = Files.readAllBytes(Path.of(source)), saved = original.clone();
        assertEquals(TemplateV071Service.BASELINE_HASH, DocxInspector.hash(original));
        var inspector = new DocxInspector();
        var inventory = new TemplateV071Inventory(inspector, new DocxOutlineExtractor(inspector));
        var report = inventory.inspect(original);
        assertEquals(95, report.occurrences().size());
        assertEquals(59, report.occurrences().stream().map(TemplateV071Inventory.Occurrence::mapping).distinct().count());
        assertEquals(48, report.occurrences().stream().filter(TemplateV071Inventory.Occurrence::existingSdt).count());
        assertEquals(8, report.occurrences().stream().filter(o -> o.kind().equals("REPEAT_CELL")).count());
        assertTrue(report.occurrences().stream().allMatch(o -> o.scope().equals("P1")));
        var bindings = new LinkedHashMap<String, TemplateV071SdtCompiler.Binding>();
        String catalog = UUID.nameUUIDFromBytes("SYNTHETIC_G12_CATALOG".getBytes(StandardCharsets.UTF_8)).toString();
        for (var o : report.occurrences()) {
            String field = UUID.nameUUIDFromBytes(("SYNTHETIC:" + o.mapping()).getBytes(StandardCharsets.UTF_8)).toString();
            bindings.put(o.id(), new TemplateV071SdtCompiler.Binding(field, catalog, "합성 검증 항목", "FIXTURE_ONLY", "PROJECT_VALUE", true));
        }
        var compiler = new TemplateV071SdtCompiler(inspector, inventory);
        var compiled = compiler.compile(original, bindings);
        assertArrayEquals(saved, original);
        assertNotEquals(DocxInspector.hash(original), DocxInspector.hash(compiled.content()));
        assertEquals(95, compiled.manifest().get("bindingCount"));
        assertEquals(48, compiled.manifest().get("retainedSdtCount"));
        assertEquals(47, compiled.manifest().get("newSdtCount"));
        assertEquals("TEST_ONLY", compiled.manifest().get("outputMode"));
        assertEquals(false, compiled.manifest().get("officialReleaseAllowed"));
        @SuppressWarnings("unchecked")
        var rows = (List<Map<String,Object>>) compiled.manifest().get("bindings");
        assertEquals(95, rows.stream().map(r -> r.get("occurrenceId")).distinct().count());
        assertEquals(95, rows.stream().map(r -> r.get("sdtTag")).distinct().count());
        int sdt = 0;
        for (var part : WordProgramXml.parts(compiled.content()).entrySet()) {
            if (!part.getKey().matches("word/(document|header[0-9]*|footer[0-9]*)\\.xml")) continue;
            var dom = inspector.parse(part.getValue());
            for (var control : WordProgramXml.all(dom, "sdt")) {
                assertNull(TemplateV071Inventory.ancestor(control, "sdt")); sdt++;
            }
        }
        assertEquals(95, sdt);
        assertArrayEquals(compiled.content(), compiler.compile(original, bindings).content());
    }
}
