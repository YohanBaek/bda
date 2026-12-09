package com.ibc.bda.document;

import java.math.BigDecimal;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MvpAuthoredTemplateTest {
    @Test void projectEnglishUsesFrozenCodeWithoutLiveLookup(){
        var project=Map.<String,Object>of("species_output","사람","species",Map.of("output_ko","사람","output_en","Human"));
        var values=new FrozenWordValues(Map.of("project",project),Map.of());
        assertEquals("사람",values.resolve("project.species").text());
        assertEquals("Human",values.englishCode("project.species"));
        assertThrows(IllegalArgumentException.class,()->values.englishCode("project.matrix"));
    }
    @Test void numberAndUnitShareOneValidatedFrozenValue(){
        var def=Map.<String,Object>of("field_key","phase1.assay_volume","value_type","DECIMAL","authority_type","STUDY_FIELD","authority_path","","dimension_code","VOLUME");
        var model=Map.<String,Object>of("fields",List.of(def),"units",List.of(Map.of("unit_code","uL","symbol","μL","dimension_code","VOLUME","definition_state","ACTIVE","is_active",true)));
        var row=Map.<String,Object>of("field_key","phase1.assay_volume","value_state","VALUE","value_decimal",new BigDecimal("100.000"),"unit_code","uL");
        var values=new FrozenWordValues(Map.of("structuredFields",List.of(row)),model);
        assertEquals("100 μL",values.resolve("phase1.assay_volume").text());
        assertEquals("100",values.decimalPart("phase1.assay_volume","DECIMAL_NUMBER"));
        assertEquals("μL",values.decimalPart("phase1.assay_volume","UNIT_SYMBOL"));
        var wrong=new HashMap<String,Object>(model);wrong.put("units",List.of(Map.of("unit_code","uL","symbol","μL","dimension_code","MASS","definition_state","ACTIVE","is_active",true)));
        assertThrows(IllegalArgumentException.class,()->new FrozenWordValues(Map.of("structuredFields",List.of(row)),wrong).decimalPart("phase1.assay_volume","UNIT_SYMBOL"));
    }
    @Test void labelsAreFrozenEvenWhenNoPersonIsAssigned(){
        var labels=new HashMap<String,Object>();labels.put("PROJECT_PERSONNEL_ROLE.ANALYSIS_DIRECTOR","분석책임자");labels.put("PROJECT_SCHEDULE_TYPE.ANALYSIS_START","분석 개시");
        var project=Map.<String,Object>of("operations",Map.of("codeLabels",labels,"personnel",List.of(),"schedule",List.of()));
        assertEquals("분석책임자",ProjectOperations.resolve(project,"role.analysis_director.label"));
        assertEquals("분석 개시",ProjectOperations.resolve(project,"schedule.ANALYSIS_START.label"));
        assertEquals("",ProjectOperations.resolve(project,"person.analysis_lead"));
    }
    @Test void repeatedAuthoringControlsDoNotCollideWithGeneratedMapNames(){
        var f=new WordProgramEngineTest();String tag="bda:ref:source-review-copy";
        String control="<w:sdt><w:sdtPr><w:tag w:val='"+tag+"'/></w:sdtPr><w:sdtContent><w:r><w:t>source note</w:t></w:r></w:sdtContent></w:sdt>";
        byte[] original=f.doc("<w:p>"+control+control+"</w:p>"+f.p("Study $$Study$$")+f.heading("기기"));
        var manifest=f.manifest(original);var result=f.engine.evaluate(original,f.input(original,""),f.model(original,manifest),true);
        assertNotNull(result.bytes());assertTrue(f.body(result.bytes()).contains("QA-001"));
    }

    @Test void richCompilationAlsoIgnoresDuplicatedSourceReviewTags(){
        var f=new RichWordProgramTest();byte[] original=f.original(false);var parts=WordProgramXml.parts(original);
        String xml=new String(parts.get("word/document.xml"),java.nio.charset.StandardCharsets.UTF_8);
        String duplicate="<w:p><w:sdt><w:sdtPr><w:tag w:val='SOURCE_PART'/></w:sdtPr><w:sdtContent><w:r><w:t>copied authoring annotation</w:t></w:r></w:sdtContent></w:sdt></w:p>";
        parts.put("word/document.xml",xml.replace("<w:body>","<w:body>"+duplicate).getBytes(java.nio.charset.StandardCharsets.UTF_8));original=WordProgramXml.zip(parts);
        var manifest=f.manifest(original);assertNotNull(f.compiler.compile(original,manifest));
    }
    @Test void slashDateFormattingAllowsOnlyDateFieldsOrAuthoritativeTemplateDate(){
        var f=new WordProgramEngineTest();byte[] original=f.doc(f.p("$$EffectiveDate$$")+f.heading("기기"));var manifest=f.manifest(original);
        var field=f.field("template.effective_date","TEXT","TEMPLATE_META","effective_date");manifest.put("fields",List.of(field));
        var mapping=FrozenWordValues.rows(manifest,"maps").get(0);mapping.put("field_key","template.effective_date");mapping.put("format_code","DATE_SLASH");
        var input=new HashMap<String,Object>(f.input(original,""));input.put("template",Map.of("sha256",DocxInspector.hash(original),"effective_date","2026-04-30"));
        var result=f.engine.evaluate(original,input,f.model(original,manifest),true);assertTrue(f.body(result.bytes()).contains("2026/04/30"));
        manifest.put("fields",List.of(f.field("template.effective_date","TEXT","STUDY_FIELD","")));
        assertThrows(IllegalArgumentException.class,()->f.compiler.compile(original,manifest));
    }
}
