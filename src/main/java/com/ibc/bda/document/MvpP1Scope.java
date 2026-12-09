package com.ibc.bda.document;
import java.util.*;import org.springframework.jdbc.core.JdbcTemplate;import org.springframework.http.HttpStatus;import org.springframework.web.server.ResponseStatusException;

/** v0.16 MV workspace input policy. Immutable old snapshots/engines and legacy drafts are preserved. */
public final class MvpP1Scope {
 private final JdbcTemplate db;private final WordSourceCache cache=new WordSourceCache(4,4*1024*1024,1024*1024);
 public MvpP1Scope(JdbcTemplate db){this.db=db;}
 public boolean active(String document){return !document.isBlank()&&db.queryForObject("SELECT COUNT(*) FROM bda_study_document d JOIN bda_study s ON s.study_id=d.study_id WHERE d.document_id=? AND d.document_type='METHOD_VALIDATION_PROTOCOL' AND s.analysis_kind='METHOD_VALIDATION' AND s.project_id IS NOT NULL",Integer.class,document)==1;}
 public Set<String> allowed(String document){if(!active(document))return Set.of();var row=db.queryForMap("SELECT t.sha256,o.content FROM bda_study_document d JOIN bda_document_template t ON t.template_id=d.template_id JOIN bda_storage_object o ON o.object_id=t.storage_object_id WHERE d.document_id=?",document);byte[] bytes=(byte[])row.get("content");String hash=DocxInspector.hash(bytes);if(!hash.equals(row.get("sha256")))throw new IllegalStateException("원본 해시 불일치");var report=cache.get(hash,()->{var source=new DocxOutlineExtractor(new DocxInspector()).extract(bytes,"METHOD_VALIDATION_PROTOCOL");int end=DocxMarkerInventory.phaseEnd(source);var permitted=new ArrayList<String>();boolean biological=false;int bioDepth=0;
  for(var s:source){if(!s.scope().equals("BODY")){permitted.add(s.locator());continue;}if(biological&&s.depth()<=bioDepth)biological=false;String title=s.title().replaceAll("\\s+","").toLowerCase(Locale.ROOT);if(title.contains("생체시료")||title.contains("biologicalsample")){biological=true;bioDepth=s.depth();}if(end<Integer.MAX_VALUE&&!biological&&!s.key().endsWith(".CONTENTS")&&DocxMarkerInventory.index(s.locator())<end)permitted.add(s.locator());}return Map.of("locators",permitted);});
  var permitted=new HashSet<>((List<String>)report.get("locators"));var result=new HashSet<String>();for(var s:db.queryForList("SELECT section_id,source_locator FROM bda_template_section WHERE template_id=(SELECT template_id FROM bda_study_document WHERE document_id=?)",document))if(permitted.contains(s.get("source_locator")))result.add(s.get("section_id").toString());return result;
 }
 public boolean writable(String document,String section){return !active(document)||allowed(document).contains(section);}
 /** Same source-locator policy for frozen evidence; mutable display titles never define its scope. */
 static Set<String> frozenAllowed(Map<String,Object> model,byte[] original){
  var outline=new DocxOutlineExtractor(new DocxInspector()).extract(original,"METHOD_VALIDATION_PROTOCOL");
  int end=DocxMarkerInventory.phaseEnd(outline);var locators=new HashSet<String>();boolean biological=false;int depth=0;
  for(var s:outline){
   if(!s.scope().equals("BODY")){locators.add(s.locator());continue;}
   if(biological&&s.depth()<=depth)biological=false;
   String title=s.title().replaceAll("\\s+","").toLowerCase(Locale.ROOT);
   if(title.contains("생체시료")||title.contains("biologicalsample")){biological=true;depth=s.depth();}
   if(end<Integer.MAX_VALUE&&!biological&&!s.key().endsWith(".CONTENTS")&&DocxMarkerInventory.index(s.locator())<end)locators.add(s.locator());
  }
  var ids=new HashSet<String>();for(var s:FrozenWordValues.rows(model,"sections"))if(locators.contains(s.get("source_locator")))ids.add(s.get("section_id").toString());return ids;
 }
 public void require(String document,String section){if(!writable(document,section))throw new ResponseStatusException(HttpStatus.CONFLICT,"P1_TOC_ONLY: 5.3 생체시료·7장 이후와 미확인 영역은 목차만 제공합니다. 기존 값은 보존하며 입력·확정은 후속 단계입니다.");}
 public static void requireOutputSafe(Map<String,Object> model,byte[] original){var outline=new DocxOutlineExtractor(new DocxInspector()).extract(original,"METHOD_VALIDATION_PROTOCOL");var keys=new HashSet<String>();var locators=new HashSet<String>();boolean bio=false;int depth=0;for(var s:outline){if(!s.scope().equals("BODY"))continue;if(bio&&s.depth()<=depth)bio=false;if(s.title().replaceAll("\\s+","").contains("생체시료")){bio=true;depth=s.depth();}if(bio){keys.add(s.key());locators.add(s.locator());}}var ids=new HashSet<Object>();for(var s:FrozenWordValues.rows(model,"sections"))if(locators.contains(s.get("source_locator")))ids.add(s.get("section_id"));boolean unsafe=FrozenWordValues.rows(model,"bindings").stream().anyMatch(b->ids.contains(b.get("section_id")));var program=FrozenWordValues.map(FrozenWordValues.map(model.get("wordProgram")).get("manifest"));var json=tools.jackson.databind.json.JsonMapper.builder().build();for(var m:FrozenWordValues.rows(program,"maps")){var target=json.readTree(Objects.toString(m.get("locator_json"),"{}"));if(keys.contains(target.path("sectionKey").asString()))unsafe=true;}if(unsafe)throw new ResponseStatusException(HttpStatus.CONFLICT,"P1_TOC_ONLY: 이 입력 기준에는 생체시료의 이전 출력 연결이 있습니다. 기존 기록은 유지하고 P1 범위만 연결한 새 매핑 기준으로 점검하세요.");}
}
