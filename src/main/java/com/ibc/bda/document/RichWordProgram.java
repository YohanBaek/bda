package com.ibc.bda.document;

import java.nio.charset.StandardCharsets;import java.util.*;import org.w3c.dom.*;import tools.jackson.databind.json.JsonMapper;
import static com.ibc.bda.document.FrozenWordValues.*;

/** V3 adds pinned rich slots; the V1/V2 compilers and historical manifests remain reproducible. */
final class RichWordProgram {
 static final String VERSION="MVP_MARKER_SDT_V3",OUTPUT_VERSION="MVP_WORD_PROGRAM_OUTPUT_V3";
 static final String SLOT="{$bda_document_field_value.value_text$}";
 static final String PART="customXml/bdaRichBindingsV1.xml",NAMESPACE="urn:bda:word-rich-bindings:v1";
 private static final JsonMapper JSON=JsonMapper.builder().build();
 private RichWordProgram(){}

 static Set<String> allowedSections(List<DocxOutlineExtractor.Section> sections){
  int end=DocxMarkerInventory.phaseEnd(sections);boolean biological=false;int depth=0;var allowed=new HashSet<String>();
  for(var section:sections){
   if(!section.scope().equals("BODY")){allowed.add(section.key());continue;}
   if(biological&&section.depth()<=depth)biological=false;
   String title=section.title().replaceAll("\\s+","").toLowerCase(Locale.ROOT);
   if(title.contains("생체시료")||title.contains("biologicalsample")){biological=true;depth=section.depth();}
   if(!biological&&!section.key().endsWith(".CONTENTS")&&DocxMarkerInventory.index(section.locator())<end)allowed.add(section.key());
  }
  return allowed;
 }
 static String suggested(Element paragraph){
  var found=new HashSet<String>();var names=Map.of("BDA_MVP_PURPOSE_FULL","mvp.purpose.full","BDA_MVP_PURPOSE_PART","mvp.purpose.partial","BDA_MVP_METHOD_FULL","mvp.method.description.full","BDA_MVP_METHOD_PART","mvp.method.description.partial");
  var starts=paragraph.getElementsByTagNameNS(WordProgramXml.W,"bookmarkStart");for(int i=0;i<starts.getLength();i++){String value=names.get(((Element)starts.item(i)).getAttributeNS(WordProgramXml.W,"name"));if(value!=null)found.add(value);}
  // Word permits a bookmark around a block SDT, outside its paragraph. Resolve the active range at its first text.
  var texts=paragraph.getElementsByTagNameNS(WordProgramXml.W,"t");if(texts.getLength()>0){
   Node first=texts.item(0);var active=new HashMap<String,String>();var all=paragraph.getOwnerDocument().getElementsByTagNameNS(WordProgramXml.W,"*");
   for(int i=0;i<all.getLength();i++){var element=(Element)all.item(i);if(element==first){found.addAll(active.values());break;}if(element.getLocalName().equals("bookmarkStart")){String value=names.get(element.getAttributeNS(WordProgramXml.W,"name"));if(value!=null)active.put(element.getAttributeNS(WordProgramXml.W,"id"),value);}else if(element.getLocalName().equals("bookmarkEnd"))active.remove(element.getAttributeNS(WordProgramXml.W,"id"));}
  }
  return found.size()==1?found.iterator().next():"";
 }
 static String label(String field){
  return Map.of("mvp.purpose.full","밸리데이션 목적 · 전체","mvp.purpose.partial","밸리데이션 목적 · 부분","mvp.method.description.full","분석방법 설명 · 전체","mvp.method.description.partial","분석방법 설명 · 부분").getOrDefault(field,"문안 구분 직접 선택");
 }
 static void requireSlot(Map<String,Object> target,String field){
  if(!"RICH_TEXT_BLOCK".equals(target.get("kind"))||!SLOT.equals(target.get("raw"))||Boolean.TRUE.equals(target.get("unbalanced"))||!Boolean.TRUE.equals(target.get("inPhase")))bad("문안 슬롯의 표식·1차 범위를 확인하세요.");
  if(!RichDocumentTextService.TARGETS.contains(field))bad("전체·부분 목적 또는 분석방법 문안 4개 중에서 선택하세요.");
  String suggested=str(target.get("suggestedFieldKey"));if(!suggested.isBlank()&&!suggested.equals(field))bad("Word 책갈피의 문안 구분과 선택한 항목이 다릅니다.");
 }
 static byte[] compile(byte[] original,Map<String,Object> manifest,DocxInspector inspector,WordProgramSource source,WordProgramCompiler compiler){
  if(!VERSION.equals(manifest.get("compilerVersion"))||!DocxInspector.hash(original).equals(manifest.get("sourceHash")))bad("문안 작업본의 원본 해시·컴파일러 버전이 다릅니다.");
  var report=source.inspect(original);var targets=new HashMap<String,Map<String,Object>>();for(var t:rows(report,"targets"))targets.put(str(t.get("targetKey")),t);
  var rich=rows(manifest,"maps").stream().filter(m->"RICH_TEXT_BLOCK".equals(m.get("format_code"))).toList();if(rich.isEmpty())bad("연결된 문안 슬롯이 없습니다.");
  var richKeys=new HashSet<String>();for(var map:rich){
   var target=targets.get(str(map.get("target_key")));if(target==null||!richKeys.add(str(map.get("target_key"))))bad("원본에 없는 문안 슬롯 또는 중복 연결입니다.");
   requireSlot(target,str(map.get("field_key")));var field=rows(manifest,"fields").stream().filter(f->Objects.equals(f.get("field_key"),map.get("field_key"))).findFirst().orElseThrow(()->new IllegalArgumentException("문안 항목 정의가 없습니다."));
   if(!"RICH_TEXT_BLOCK".equals(field.get("value_type"))||!"RICH_TEXT_SNAPSHOT".equals(field.get("read_adapter_id"))||!Objects.equals(map.get("field_definition_id"),field.get("field_definition_id"))||str(map.get("field_definition_id")).isBlank()||str(map.get("catalog_revision_id")).isBlank())bad("문안의 불변 Field ID·필드 사전 개정을 확인하세요.");
   try{UUID.fromString(str(map.get("field_definition_id")));UUID.fromString(str(map.get("catalog_revision_id")));}catch(IllegalArgumentException e){bad("문안 식별자는 등록된 UUID여야 합니다.");}
   var saved=JSON.readValue(str(map.get("locator_json")),Map.class);for(String key:List.of("part","startPath","endPath","start","end","kind","raw"))if(!Objects.toString(target.get(key),"").equals(Objects.toString(saved.get(key),"")))bad("문안의 저장 위치가 원본과 다릅니다.");
   var dom=inspector.parse(WordProgramXml.parts(original).get(str(target.get("part"))));Element p=WordProgramXml.at(dom,str(target.get("startPath")));
   for(String forbidden:List.of("fldChar","instrText","fldSimple","ins","del","moveFrom","moveTo"))if(p.getElementsByTagNameNS(WordProgramXml.W,forbidden).getLength()>0)bad("Word 필드·변경 추적이 있는 문안 위치는 연결할 수 없습니다.");
  }
  // Partial scalar setup may be reviewed; a rich authoring marker is never silently left unbound.
  for(var target:targets.values())if("RICH_TEXT_BLOCK".equals(target.get("kind"))&&Boolean.TRUE.equals(target.get("inPhase"))&&!richKeys.contains(target.get("targetKey")))bad("1차 범위의 문안 슬롯을 모두 연결한 뒤 작업본을 만드세요.");
  for(var map:rows(manifest,"maps"))if(!"RICH_TEXT_BLOCK".equals(map.get("format_code"))&&rows(manifest,"fields").stream().anyMatch(f->Objects.equals(map.get("field_key"),f.get("field_key"))&&"RICH_TEXT_BLOCK".equals(f.get("value_type"))))bad("문안 항목은 문안 슬롯 형식으로만 출력할 수 있습니다.");
  // Reuse the deterministic structural compiler with a temporary scalar descriptor, then annotate rich SDTs.
  var normalized=new TreeMap<>(manifest);normalized.put("compilerVersion",WordProgramCompiler.VERSION);
  normalized.put("maps",rows(manifest,"maps").stream().map(m->{var copy=new TreeMap<>(m);if("RICH_TEXT_BLOCK".equals(copy.get("format_code")))copy.put("format_code","TEXT");return copy;}).toList());
  normalized.put("fields",rows(manifest,"fields").stream().map(f->{var copy=new TreeMap<>(f);if("RICH_TEXT_BLOCK".equals(copy.get("value_type")))copy.put("value_type","TEXT");return copy;}).toList());
  var parts=WordProgramXml.parts(compiler.compile(original,normalized));if(parts.containsKey(PART))bad("이미 컴파일된 문안 작업본은 새 원본으로 사용할 수 없습니다.");
  var doms=new TreeMap<String,Document>();for(var part:parts.entrySet())if(part.getKey().matches("word/(document|header[0-9]*|footer[0-9]*)\\.xml"))doms.put(part.getKey(),inspector.parse(part.getValue()));
  var generatedTags=new HashSet<String>();for(var map:rows(manifest,"maps"))generatedTags.add(WordProgramCompiler.tag(map));
  var controls=new HashMap<String,Element>();for(var dom:doms.values())for(var sdt:WordProgramXml.all(dom,"sdt"))if(generatedTags.contains(WordProgramXml.tag(sdt))&&controls.put(WordProgramXml.tag(sdt),sdt)!=null)bad("Word 고유 이름이 중복되었습니다.");
  var bindings=new ArrayList<Map<String,Object>>();for(var map:rich){
   String tag=WordProgramCompiler.tag(map);Element control=controls.get(tag);if(control==null)bad("컴파일된 문안 영역을 찾을 수 없습니다.");Element content=WordProgramXml.content(control);
   for(String special:List.of("bookmarkStart","bookmarkEnd","commentRangeStart","commentRangeEnd","commentReference","drawing","footnoteReference","endnoteReference","br","tab"))if(content.getElementsByTagNameNS(WordProgramXml.W,special).getLength()>0)bad("문안 표식 안의 책갈피·주석·특수 경계를 먼저 정리하세요.");
   unwrapSingleSourceControl(control,generatedTags);
   var field=rows(manifest,"fields").stream().filter(f->Objects.equals(f.get("field_key"),map.get("field_key"))).findFirst().orElseThrow();
   Element properties=DocxOutlineExtractor.direct(control,"sdtPr"),alias=control.getOwnerDocument().createElementNS(WordProgramXml.W,"w:alias");alias.setAttributeNS(WordProgramXml.W,"w:val",str(field.get("label")));properties.appendChild(alias);
   WordProgramXml.plain(content,"["+field.get("label")+"]");
   var binding=new TreeMap<String,Object>();binding.put("binding_key",tag);binding.put("map_id",map.get("map_id"));binding.put("content_kind","RICH_TEXT_BLOCK");binding.put("field_key",map.get("field_key"));binding.put("field_definition_id",map.get("field_definition_id"));binding.put("catalog_revision_id",map.get("catalog_revision_id"));binding.put("mapping_revision",manifest.get("programRevision"));bindings.add(binding);
  }
  for(var part:doms.entrySet())parts.put(part.getKey(),WordProgramXml.xml(part.getValue()));
  var metadata=new TreeMap<String,Object>();metadata.put("format","BDA_WORD_RICH_BINDINGS_V1");metadata.put("compiler_version",VERSION);metadata.put("template_id",manifest.get("templateId"));metadata.put("source_hash",manifest.get("sourceHash"));metadata.put("mapping_revision",manifest.get("programRevision"));metadata.put("manifest_sha256",AnalysisCodeIntegrity.hash(JSON.writeValueAsString(manifest)));metadata.put("bindings",bindings);
  embed(parts,metadata,inspector);byte[] result=WordProgramXml.zip(parts);inspector.inspect(result);return result;
 }
 private static void unwrapSingleSourceControl(Element control,Set<String> generatedTags){
  while(true){
   Element outer=null;for(Node node=control.getParentNode();node instanceof Element element;node=node.getParentNode())if(element.getLocalName().equals("sdt")){outer=element;break;}
   if(outer==null||generatedTags.contains(WordProgramXml.tag(outer)))return; // Keep compiled FULL/PARTIAL conditions.
   Element parent=WordProgramXml.content(outer);if(parent==null||!WordProgramXml.text(parent).trim().equals(WordProgramXml.text(control).trim())||parent.getElementsByTagNameNS(WordProgramXml.W,"sdt").getLength()!=1)bad("문안 슬롯의 상위 Word 영역이 다른 내용을 함께 포함합니다.");
   Element properties=DocxOutlineExtractor.direct(outer,"sdtPr");if(properties!=null)for(String name:List.of("dataBinding","repeatingSection","comboBox","dropDownList"))if(properties.getElementsByTagNameNS(WordProgramXml.W,name).getLength()>0)bad("외부 데이터·반복에 연결된 Word 영역은 문안 슬롯으로 사용할 수 없습니다.");
   Node owner=outer.getParentNode();while(parent.hasChildNodes())owner.insertBefore(parent.getFirstChild(),outer);owner.removeChild(outer);
  }
 }
 private static void embed(Map<String,byte[]> parts,Map<String,Object> metadata,DocxInspector inspector){
  String raw=JSON.writeValueAsString(metadata);if(raw.getBytes(StandardCharsets.UTF_8).length>512_000)bad("문안 연결 명세의 크기 한도를 초과했습니다.");
  var dom=inspector.parse(("<bda:wordBindings xmlns:bda=\""+NAMESPACE+"\"/>").getBytes(StandardCharsets.UTF_8));var element=dom.createElementNS(NAMESPACE,"bda:manifest");element.setTextContent(raw);dom.getDocumentElement().setAttribute("sha256",AnalysisCodeIntegrity.hash(raw));dom.getDocumentElement().appendChild(element);parts.put(PART,WordProgramXml.xml(dom));
  String relationships="word/_rels/document.xml.rels",ns="http://schemas.openxmlformats.org/package/2006/relationships";var rel=inspector.parse(parts.getOrDefault(relationships,("<Relationships xmlns=\""+ns+"\"/>").getBytes(StandardCharsets.UTF_8)));
  var ids=new HashSet<String>();for(var child:WordProgramXml.children(rel.getDocumentElement()))ids.add(child.getAttribute("Id"));String id="rIdBdaRich";int suffix=0;while(ids.contains(id))id="rIdBdaRich"+(++suffix);
  var link=rel.createElementNS(ns,"Relationship");link.setAttribute("Id",id);link.setAttribute("Type","http://schemas.openxmlformats.org/officeDocument/2006/relationships/customXml");link.setAttribute("Target","../"+PART);rel.getDocumentElement().appendChild(link);parts.put(relationships,WordProgramXml.xml(rel));
  var types=inspector.parse(parts.get("[Content_Types].xml"));var override=types.createElementNS("http://schemas.openxmlformats.org/package/2006/content-types","Override");override.setAttribute("PartName","/"+PART);override.setAttribute("ContentType","application/xml");types.getDocumentElement().appendChild(override);parts.put("[Content_Types].xml",WordProgramXml.xml(types));
 }
 static byte[] residualPackage(Map<String,byte[]> parts,Map<String,Object> manifest,List<Map<String,Object>> results,DocxInspector inspector){
  var tags=new HashSet<String>();for(var map:rows(manifest,"maps"))if("RICH_TEXT_BLOCK".equals(map.get("format_code"))&&results.stream().anyMatch(r->Objects.equals(r.get("bindingId"),map.get("map_id"))&&"READY".equals(r.get("status"))))tags.add(WordProgramCompiler.tag(map));
  if(tags.isEmpty())return WordProgramXml.zip(parts);var copy=new TreeMap<>(parts);
  for(var part:parts.entrySet())if(part.getKey().matches("word/(document|header[0-9]*|footer[0-9]*)\\.xml")){
   var dom=inspector.parse(part.getValue());for(var sdt:WordProgramXml.all(dom,"sdt"))if(tags.contains(WordProgramXml.tag(sdt))){var texts=sdt.getElementsByTagNameNS(WordProgramXml.W,"t");for(int i=0;i<texts.getLength();i++)texts.item(i).setTextContent("BDA_RESOLVED_RICH_TEXT");}copy.put(part.getKey(),WordProgramXml.xml(dom));
  }
  return WordProgramXml.zip(copy);
 }
 private static void bad(String message){throw new IllegalArgumentException(message);}
}
