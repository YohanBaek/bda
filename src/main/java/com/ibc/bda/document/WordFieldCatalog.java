package com.ibc.bda.document;

import java.util.*;
import static com.ibc.bda.document.FrozenWordValues.str;

/** Presentation order follows the input workflow; actual field IDs and sources remain unchanged. */
final class WordFieldCatalog {
 private WordFieldCatalog(){}
 private static final LinkedHashMap<String,String> STAGES=new LinkedHashMap<>();
 static {
  STAGES.put("organization","기관 관리 · 기관 기본정보");
  STAGES.put("project","과제 등록 · 공통 분석정보 및 기관");
  STAGES.put("study","과제·계획서 · 과제 식별정보");
  STAGES.put("people","과제·계획서 · 기관·과제 담당자");
  STAGES.put("schedule","과제·계획서 · 분석 일정");
  STAGES.put("document","과제·계획서 · 문서 등록");
  STAGES.put("document-values","과제·계획서 · 문서 기본정보");
  STAGES.put("conditions","목차별 입력 · 분석방법·조건");
  STAGES.put("analyte","분석재료 입력 · 분석물질 표준품");
  STAGES.put("istd","분석재료 입력 · 내부표준물질");
  STAGES.put("resources","분석재료 입력 · 시약·기기");
  STAGES.put("levels","분석재료 입력 · 검량·QC 농도");
  STAGES.put("manual-standard","목차별 입력 · 표준물질 (직접 입력)");
  STAGES.put("manual-istd","목차별 입력 · 내부표준물질 (직접 입력)");
  STAGES.put("manual-resources","목차별 입력 · 시약·기기 (직접 입력)");
  STAGES.put("preparation","목차별 입력 · 검량·조제");
  STAGES.put("sample-preparation","목차별 입력 · 시료 전처리");
  STAGES.put("processing","목차별 입력 · 데이터 처리");
  STAGES.put("stability","목차별 입력 · 안정성 평가");
  STAGES.put("records","목차별 입력 · 기록 보관");
  STAGES.put("other","목차별 입력 · 기타 항목");
  STAGES.put("template","문서 템플릿 · 양식 정보");
 }
 static List<Map<String,Object>> group(List<Map<String,Object>> definitions){
  var ui=new DocumentUi();var groups=new LinkedHashMap<String,List<Map<String,Object>>>();
  for(String key:STAGES.keySet())groups.put(key,new ArrayList<>());
  for(var definition:definitions){var field=new LinkedHashMap<String,Object>(definition);String stage=stage(field),path=ui.fieldPath(field);field.put("path",path);field.put("picker_stage",stage);field.put("picker_help",ui.fieldHelp(field));field.put("picker_name",ui.field(field.get("field_key"),field.get("label")));groups.get(stage).add(field);}
  var result=new ArrayList<Map<String,Object>>();
  for(var entry:groups.entrySet())if(!entry.getValue().isEmpty()){
   entry.getValue().sort(Comparator.comparingInt(WordFieldCatalog::itemOrder).thenComparing(f->str(f.get("picker_name")),String.CASE_INSENSITIVE_ORDER).thenComparing(f->str(f.get("field_key"))));
   result.add(Map.of("key",entry.getKey(),"label",STAGES.get(entry.getKey()),"fields",entry.getValue()));
  }
  return result;
 }
 private static String stage(Map<String,Object> f){String authority=str(f.get("authority_type")),key=str(f.get("field_key")),path=str(f.get("authority_path"));return switch(authority){
  case "PROJECT"->"project";
  case "ORGANIZATION_SNAPSHOT"->"organization";
  case "PERSON_SNAPSHOT"->"people";
  case "STUDY","CLINICAL"->key.matches("study\\.(analysis|experiment)_(start|end)")?"schedule":"study";
  case "DOCUMENT"->"document";
  case "DOCUMENT_PAYLOAD"->"document-values";
  case "TEMPLATE_META"->"template";
  case "RESOURCE_SNAPSHOT"->path.startsWith("ANALYTE_STANDARD.")?"analyte":path.startsWith("INTERNAL_STANDARD.")?"istd":path.startsWith("REAGENT.")||path.startsWith("EQUIPMENT.")?"resources":"levels";
  default->manualStage(key);
 };}
 private static String manualStage(String key){
  String prefix=key.contains(".")?key.substring(0,key.indexOf('.')):key;
  return switch(prefix){
   case "standard","reference_standard"->"manual-standard";
   case "istd","internal_standard"->"manual-istd";
   case "reagent","reagents","instruments"->"manual-resources";
   case "calibration","qc","solutions","samples","reagent_preparation"->"preparation";
   case "preparation"->"sample-preparation";
   case "processing"->"processing";
   case "stability"->"stability";
   case "records"->"records";
   case "method","phase1","lc","ms","instrument"->"conditions";
   default->"other";
  };
 }
 private static int itemOrder(Map<String,Object> f){String key=str(f.get("field_key")),path=str(f.get("authority_path")),stage=str(f.get("picker_stage"));
  if(stage.equals("organization")){String[] p=path.split("\\.",2);int role=p[0].equals("TEST_FACILITY")?0:p[0].equals("SPONSOR")?100:200;return role+rank(p.length>1?p[1]:path,List.of("name_ko","name_en","address","address_en","phone","website"));}
  if(stage.equals("people")){String[] p=path.split("\\.",2);return (p[0].equals("ANALYSIS_DIRECTOR")?0:p[0].equals("OPERATIONS_DIRECTOR")?100:p[0].equals("ANALYST")?200:300)+rank(p.length>1?p[1]:path,List.of("user_name","email"));}
  if(stage.equals("study"))return rank(key,List.of("study.study_no","study.title","study.specimen_test_no","study.service_code","study.clinical_study_no","study.clinical_study_title"));
  if(stage.equals("schedule"))return rank(key,List.of("study.analysis_start","study.experiment_start","study.experiment_end","study.analysis_end"));
  if(stage.equals("document"))return rank(key,List.of("document.protocol_no","document.version_no"));
  if(stage.equals("document-values"))return rank(key,List.of("method.analyte_display_name","document.purpose","document.validation_scope"));
  if(stage.equals("conditions"))return rank(key,List.of("method.validation_type","method.species","method.matrix","method.anticoagulant","method.preparation_method","phase1.stabilizer","phase1.detection","phase1.assay_volume","phase1.regression","phase1.weighting","phase1.quantification"));
  if(stage.equals("analyte")||stage.equals("istd"))return rank(path.substring(path.indexOf('.')+1),List.of("name_en","display_name","cas_no","lot_label","lot_number","quality_label","quality_display","formula","molecular_weight_display","storage_display","manufacturer","coa_issuer","expiry_display"));
  if(stage.equals("resources"))return path.startsWith("REAGENT.")?0:1;
  if(stage.equals("levels"))return rank(path,List.of("calibration_display","qc_display","concentration_unit"));
  if(stage.equals("manual-standard")||stage.equals("manual-istd"))return rank(key.substring(key.indexOf('.')+1),List.of("name","management_no","cas_no","lot_no","purity","formula","molecular_weight","storage","manufacturer","coa_issuer","expiry"));
  if(stage.equals("template"))return rank(key,List.of("template.form_no","template.effective_date"));
  return 999;
 }
 private static int rank(String key,List<String> ordered){int n=ordered.indexOf(key);return n<0?90:n;}
}
