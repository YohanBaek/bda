package com.ibc.bda.document;

import static org.junit.jupiter.api.Assertions.*;
import java.io.*;
import java.util.*;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.junit.jupiter.api.Test;

class TemplateConditionsTest {
    private static final String CAT=UUID.randomUUID().toString();
    private static final String IF="{%if $$분석구분$$ == “FULL”%}",ELSE="{%elseif $$분석구분$$ == \"PARTIAL\"%}",END="{%endif %}";
    private final DocxInspector inspector=new DocxInspector();
    private final TemplateV071Inventory inventory=new TemplateV071Inventory(inspector,new DocxOutlineExtractor(inspector));
    private record Program(byte[] word,Map<String,Object> manifest){}
    private byte[] source(String... paragraphs)throws Exception {
        try(var document=new XWPFDocument();var out=new ByteArrayOutputStream()){
            for(String text:paragraphs){var p=document.createParagraph();int split=text.length()/2;p.createRun().setText(text.substring(0,split));p.createRun().setText(text.substring(split));}
            document.write(out);return out.toByteArray();
        }
    }
    private Program compile(byte[] source){
        var report=inventory.inspect(source);var bindings=new LinkedHashMap<String,TemplateV071SdtCompiler.Binding>();var fields=new HashMap<String,String>();
        for(var occurrence:report.occurrences()){
            String key=switch(occurrence.mapping()){case "분석구분"->"project.validation_type";case "검체분석기관_한글"->"organization.test_facility.name_ko";case "종"->"project.species";case "생체매질"->"project.matrix";case "분석물질"->"project.analyte_name";default->"optional.value";};
            fields.put(occurrence.id(),key);bindings.put(occurrence.id(),new TemplateV071SdtCompiler.Binding(StableFieldIdentity.id(key),CAT,key,"{}",key.equals("project.validation_type")?TemplateConditionSyntax.ADAPTER:"STRING",true));
        }
        var compiled=new TemplateV071SdtCompiler(inspector,inventory).compile(source,bindings);var manifest=new LinkedHashMap<>(compiled.manifest());
        var rows=new ArrayList<Map<String,Object>>();for(var raw:FrozenWordValues.rows(manifest,"bindings")){var b=new LinkedHashMap<>(raw);b.put("fieldKey",fields.get(b.get("occurrenceId")));rows.add(b);}manifest.put("bindings",rows);
        return new Program(compiled.content(),manifest);
    }
    private Map<String,Object> input(String code,String label){
        var project=new HashMap<String,Object>(Map.of("facility_name_ko","합성 분석기관","species_output","사람","matrix_output","혈장","analyte_name","Tamsulosin"));
        if(code!=null)project.put("analysis_division",Map.of("item_revision_id",UUID.randomUUID().toString(),"item_key",code,"output_en",label));
        return Map.of("project",project,"document",Map.of("payload_json","{}"));
    }
    private TemplateV071WordRenderer.Rendered render(Program p,String code){
        var optional=Map.of("field_key","optional.value","authority_type","DOCUMENT_PAYLOAD","authority_path","optional","value_type","TEXT");
        return new TemplateV071WordRenderer(inspector).render(p.word,p.manifest,input(code,"Full"),Map.of("fields",List.of(optional)));
    }
    private String text(TemplateV071WordRenderer.Rendered rendered){return WordProgramXml.text(inspector.parse(WordProgramXml.parts(rendered.content()).get("word/document.xml")).getDocumentElement());}

    @Test void requestedSmartQuoteChainSelectsOneBranchAndPrintsReferenceLabels()throws Exception {
        var p=compile(source("머리 "+IF+"$$검체분석기관_한글$$ 개발한 $$종$$ $$생체매질$$ $$분석물질$$ 밸리데이션"+ELSE+"$$검체분석기관_한글$$ 부분 밸리데이션 $$분석물질$$"+END+" 꼬리"));
        assertEquals(TemplateV071SdtCompiler.VERSION,p.manifest.get("compilerVersion"));assertEquals(TemplateConditionSyntax.VERSION,p.manifest.get("conditionGrammarVersion"));
        var full=render(p,"full");String a=text(full);assertTrue(a.contains("개발한")&&a.contains("사람")&&a.contains("혈장")&&a.contains("Tamsulosin"));assertFalse(a.contains("부분 밸리데이션"));assertTrue(a.contains("머리")&&a.contains("꼬리"));assertFalse(a.contains("$$")||a.contains("{%"));assertTrue(ApprovalReadiness.strict(full).isEmpty());
        var partial=render(p,"partial");String b=text(partial);assertTrue(b.contains("부분 밸리데이션"));assertFalse(b.contains("개발한"));assertTrue(ApprovalReadiness.strict(partial).isEmpty());
    }
    @Test void missingCodeDoesNotDefaultToFullAndInactiveMissingInputsAreSkipped()throws Exception {
        var p=compile(source(IF+"FULL 선택"+ELSE+"PARTIAL 선택 $$선택값$$"+END));
        var full=render(p,"full");assertTrue(ApprovalReadiness.strict(full).isEmpty());assertTrue(full.cells().stream().anyMatch(c->c.fieldKey().equals("optional.value")&&c.state().equals("SKIPPED")));
        var partial=render(p,"partial");assertFalse(ApprovalReadiness.strict(partial).isEmpty());
        var missing=render(p,null);assertFalse(ApprovalReadiness.strict(missing).isEmpty());assertFalse(text(missing).contains("FULL 선택")||text(missing).contains("PARTIAL 선택"));assertTrue(text(missing).contains("분석 구분 확인 필요"));
        var unknown=render(p,"unknown");assertFalse(ApprovalReadiness.strict(unknown).isEmpty());
    }
    @Test void comparisonsUseThePinnedCodeKeyInsteadOfTheDisplayLabel()throws Exception {
        var p=compile(source(IF+"FULL 선택"+ELSE+"PARTIAL 선택"+END+" $$분석구분$$"));
        var value=new TemplateV071WordRenderer(inspector).render(p.word,p.manifest,input("full","전체 표시명"),Map.of("fields",List.of()));
        assertTrue(text(value).contains("FULL 선택")&&text(value).contains("전체 표시명"));assertFalse(text(value).contains("PARTIAL 선택"));
    }
    @Test void multipleParagraphBranchesRemoveOnlyTheInactiveParagraphs()throws Exception {
        var p=compile(source("앞 문단",IF,"FULL 문단",ELSE,"PARTIAL 문단",END,"뒤 문단"));
        String xml=text(render(p,"partial"));assertTrue(xml.contains("앞 문단")&&xml.contains("뒤 문단")&&xml.contains("PARTIAL 문단"));assertFalse(xml.contains("FULL 문단"));
        assertEquals(3,WordProgramXml.all(inspector.parse(WordProgramXml.parts(render(p,"partial").content()).get("word/document.xml")),"p").size());
    }
    @Test void nestedConditionsDoNotRequireSourcesFromAnInactiveBranch()throws Exception {
        var p=compile(source(IF+"outer "+IF+"inner"+ELSE+"inactive $$선택값$$"+END+ELSE+"other"+END));
        var full=render(p,"full");assertTrue(text(full).contains("inner"));assertFalse(text(full).contains("inactive")||text(full).contains("other"));assertTrue(ApprovalReadiness.strict(full).isEmpty());
    }
    @Test void malformedUnbalancedDuplicateAndExecutableExpressionsAreRefused()throws Exception {
        for(String input:List.of(IF+"missing",ELSE+"orphan"+END,IF+"x"+IF+"y"+END,IF+"x{%elseif $$분석구분$$ == 'FULL'%}y"+END,"{%if $$분석구분$$ != 'FULL'%}x"+END,"{%if $$분석구분$$ == 'FULL' or 1=1%}x"+END,"{%if $$종$$ == 'FULL'%}x"+END))assertThrows(IllegalArgumentException.class,()->compile(source(input)),input);
    }
    @Test void legacyScalarsKeepTheLegacyCompileVersion()throws Exception {
        var p=compile(source("$$분석물질$$"));assertEquals(TemplateV071SdtCompiler.LEGACY_VERSION,p.manifest.get("compilerVersion"));assertTrue(text(render(p,"full")).contains("Tamsulosin"));
    }
    @Test void conditionCannotCrossATableBoundary()throws Exception {
        byte[] original;
        try(var d=new XWPFDocument();var out=new ByteArrayOutputStream()){d.createParagraph().createRun().setText(IF);d.createTable(1,1).getRow(0).getCell(0).setText("표");d.createParagraph().createRun().setText(END);d.write(out);original=out.toByteArray();}
        assertThrows(IllegalArgumentException.class,()->compile(original));
    }
}
