package com.ibc.bda;
import com.ibc.bda.document.*;import java.util.*;import java.nio.charset.StandardCharsets;import org.junit.jupiter.api.Test;import static org.junit.jupiter.api.Assertions.*;
class WordOccurrenceScannerTest {
 final WordOccurrenceScanner scanner=new WordOccurrenceScanner(new DocxInspector());
 byte[] source(String paragraphs){var parts=AnalysisConditionTest.unzip(DocumentAutomationTest.docx("023_05",false,"_Toc18Scanner"));String xml=new String(parts.get("word/document.xml"),StandardCharsets.UTF_8).replace("<w:sectPr/>",paragraphs+"<w:sectPr/>");parts.put("word/document.xml",xml.getBytes(StandardCharsets.UTF_8));return DocxMarkerInventoryTest.zip(parts);}
 @Test void splitRunsAreOnePhysicalOccurrence(){var rows=scanner.scan(source("<w:p><w:r><w:t>$$project.</w:t></w:r><w:r><w:t>study_no$$</w:t></w:r></w:p>"),Set.of("project.study_no"));assertEquals(1,rows.size());assertEquals("project.study_no",rows.get(0).token());assertTrue(rows.get(0).confirmed());}
 @Test void crossParagraphMarkerIsAnIssueRatherThanACombinedBinding(){var rows=scanner.scan(source(DocumentAutomationTest.paragraph("$$project.")+DocumentAutomationTest.paragraph("study_no$$")),Set.of("project.study_no"));assertEquals(2,rows.size());assertTrue(rows.stream().allMatch(r->r.unsafe()&&!r.confirmed()));assertTrue(rows.stream().allMatch(r->r.token().equals("UNBALANCED")));}
 @Test void ambiguousNamesHaveIndependentCohorts(){var rows=scanner.scan(source(DocumentAutomationTest.paragraph("$$[성명]$$")+DocumentAutomationTest.paragraph("$$[성명]$$")),Set.of("person.analyst"));assertEquals(2,rows.size());assertNotEquals(rows.get(0).cohort(),rows.get(1).cohort());assertTrue(rows.stream().noneMatch(WordOccurrenceScanner.Occurrence::confirmed));}
}
