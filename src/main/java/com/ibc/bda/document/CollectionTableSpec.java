package com.ibc.bda.document;

import java.util.*;
import java.nio.charset.StandardCharsets;
import org.w3c.dom.*;
import static com.ibc.bda.document.FrozenWordValues.*;

/** The only collection roles allowed by the standalone 0.3.2 policy. Not a directive parser. */
public final class CollectionTableSpec {
 public static final String POLICY="MVP_COLLECTION_032";
 public static final List<String> ROLES=List.of("REAGENT","EQUIPMENT");
 private CollectionTableSpec(){}
 public static List<String> keys(String role){return switch(role){case "REAGENT"->List.of("name","cas_no","specification","manufacturer");case "EQUIPMENT"->List.of("name","model","manufacturer","country");default->throw error("COLLECTION_BINDING_UNSUPPORTED","이 표는 자동 행 출력 대상이 아닙니다.");};}
 public static List<String> headers(String role){return role.equals("REAGENT")?List.of("Name","CAS No.","Specification","Manufacturer"):role.equals("EQUIPMENT")?List.of("Name","Model","Manufacturer","Country"):List.of();}
 public static List<String> labels(String role){return role.equals("REAGENT")?List.of("시약명","CAS 번호","규격","제조사"):List.of("기기명","모델","제조사","제조국");}
 public static String block(String role){keys(role);return "MVP.BLK."+role+"_TABLE";}
 public static String section(String role){keys(role);return "MVP.SEC."+(role.equals("REAGENT")?"REAGENTS":"EQUIPMENT");}
 public static String collection(String role){keys(role);return "study."+(role.equals("REAGENT")?"reagent":"equipment")+"_usages";}
 public static String field(String role,String key){if(!keys(role).contains(key))throw error("COLLECTION_BINDING_UNSUPPORTED","등록된 출력 열을 선택하세요.");return "collection."+role.toLowerCase(Locale.ROOT)+"."+key;}
 private static String normalize(String value){return value.replaceAll("\\s+","").toLowerCase(Locale.ROOT);}
 public static String fingerprint(List<String> headers){return DocxInspector.hash(String.join("\n",headers.stream().map(CollectionTableSpec::normalize).toList()).getBytes(StandardCharsets.UTF_8));}
 public static Map<String,Object> describe(byte[] original,Map<String,Object> target,DocxInspector inspector){
  if(!"TABLE_REPEAT".equals(target.get("kind"))||!"word/document.xml".equals(target.get("part"))||!Boolean.TRUE.equals(target.get("inPhase")))throw error("COLLECTION_BINDING_UNSUPPORTED","MVP의 시약·기기 표만 연결할 수 있습니다.");
  @SuppressWarnings("unchecked")var header=(List<String>)target.get("headers");String role=ROLES.stream().filter(r->headers(r).stream().map(CollectionTableSpec::normalize).toList().equals(header.stream().map(CollectionTableSpec::normalize).toList())).findFirst().orElseThrow(()->error("COLLECTION_BINDING_UNSUPPORTED","표의 4개 열 제목을 확인하세요."));
  var dom=inspector.parse(WordProgramXml.parts(original).get("word/document.xml"));Element table=WordProgramXml.at(dom,str(target.get("tablePath")));Node node=table.getPreviousSibling();String heading="";
  while(node!=null){if(node instanceof Element e&&"p".equals(e.getLocalName())){String text=WordProgramXml.text(e).trim();if(text.matches("(?i)(?:\\d+[.．]?\\s*){0,4}(?:시약|기기|Reagents?|Equipments?|Instruments?)\\s*[.．]?")){heading=text;break;}if(!text.isBlank()&&text.matches("^\\d+[.．].*"))break;}node=node.getPreviousSibling();}
  if(heading.isBlank()||role.equals("REAGENT")&&!heading.matches("(?is).*(시약|reagent).*" )||role.equals("EQUIPMENT")&&!heading.matches("(?is).*(기기|equipment|instrument).*"))throw error("COLLECTION_BINDING_UNSUPPORTED","표의 의미 구역(시약/기기)이 일치하지 않습니다.");
  var out=new TreeMap<String,Object>();out.put("role",role);out.put("block_key",block(role));out.put("section_key",section(role));out.put("source_collection_key",collection(role));out.put("headers",header);out.put("header_fingerprint",fingerprint(header));out.put("ooxml_path",target.get("tablePath"));out.put("source_locator",target.get("source"));out.put("source_hash",DocxInspector.hash(original));out.put("render_strategy","TABLE_BODY_ROWS");out.put("state","SUPPORTED_COLLECTION_TABLE");return out;
 }
 public static CollectionError error(String code,String message){return new CollectionError(code,message);}
 public static final class CollectionError extends org.springframework.web.server.ResponseStatusException {
  private final String code;public CollectionError(String code,String message){super(org.springframework.http.HttpStatus.UNPROCESSABLE_CONTENT,code+": "+message);this.code=code;}public String code(){return code;}
 }
}
