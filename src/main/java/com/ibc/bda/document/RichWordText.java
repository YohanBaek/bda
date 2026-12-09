package com.ibc.bda.document;

import java.util.*;import javax.xml.XMLConstants;import org.w3c.dom.*;import tools.jackson.databind.json.JsonMapper;
import static com.ibc.bda.document.FrozenWordValues.*;

/** Writes only the frozen, already-resolved flat AST. No live lookup or token evaluation. */
final class RichWordText {
 private static final JsonMapper JSON=JsonMapper.builder().build();
 private static final Set<String> MARKS=Set.of("BOLD","ITALIC","UNDERLINE","SUPERSCRIPT","SUBSCRIPT");
 private RichWordText(){}
 static Map<String,Object> snapshot(Map<String,Object> input,Map<String,Object> model,Map<String,Object> binding){
  String key=str(binding.get("field_key")),id=str(binding.get("field_definition_id"));
  var row=rows(input,"structuredFields").stream().filter(f->key.equals(f.get("field_key"))).findFirst().orElseThrow(()->new IllegalArgumentException("문안이 입력 기준에 없습니다. 문안을 저장하고 새 입력 기준을 만드세요."));
  if(!"VALUE".equals(row.get("value_state"))||!id.equals(row.get("field_definition_id"))||!RichTextProgram.VERSION.equals(row.get("parser_version"))||!str(row.get("source_snapshot_hash")).matches("[a-f0-9]{64}")||row.get("raw_ast_json")==null||row.get("dependency_snapshot_json")==null||row.get("catalog_revision_id")==null)bad("고정 문안의 항목 ID·파서·원천 기록을 확인하세요.");
  Object expected=map(model.get("template")).get("outline_revision");if(expected==null||row.get("template_binding_revision")==null||!expected.toString().equals(row.get("template_binding_revision").toString()))bad("문안을 저장한 뒤 출력 연결이 변경되었습니다. 문안의 원천 정보를 확인·저장하고 새 입력 기준을 만드세요.");
  var ast=JSON.readValue(str(row.get("resolved_ast_json")),Map.class);String actual=validate(ast);if(!actual.equals(row.get("resolved_text")))bad("고정된 문안 구조와 치환 내용이 다릅니다.");
  // Raw AST remains provenance. It is deliberately never parsed or evaluated by this output path.
  return ast;
 }
 static String validate(Map<String,Object> ast){
  if(!ast.keySet().equals(Set.of("format","nodes"))||!RichTextProgram.FORMAT.equals(ast.get("format"))||!(ast.get("nodes") instanceof List<?> list)||list.size()>1500)bad("고정 문안 형식을 확인하세요.");
  var text=new StringBuilder();for(Object object:(List<?>)ast.get("nodes")){
   if(!(object instanceof Map<?,?>))bad("고정 문안 구성 요소를 확인하세요.");@SuppressWarnings("unchecked")var node=(Map<String,Object>)object;String type=str(node.get("type"));
   if(type.equals("LINE_BREAK")){if(!node.keySet().equals(Set.of("type")))bad("줄바꿈 속성을 확인하세요.");text.append('\n');continue;}
   if(!type.equals("TEXT")||!Set.of("type","text","marks").containsAll(node.keySet())||!(node.get("text") instanceof String))bad("치환 후 문안에는 문자와 줄바꿈만 사용할 수 있습니다.");
   String value=str(node.get("text"));RichTextProgram.xmlText(value);marks(node);text.append(value);
  }
  if(text.codePointCount(0,text.length())>RichTextProgram.MAX_CHARACTERS)bad("고정 문안의 20,000자 한도를 초과했습니다.");return text.toString();
 }
 static void render(Element content,Map<String,Object> ast){
  validate(ast);Document dom=content.getOwnerDocument();Element prototype=null;var runs=content.getElementsByTagNameNS(WordProgramXml.W,"r");if(runs.getLength()>0)prototype=DocxOutlineExtractor.direct((Element)runs.item(0),"rPr");
  DocumentFragment fragment=dom.createDocumentFragment();for(Object object:(List<?>)ast.get("nodes")){
   @SuppressWarnings("unchecked")var node=(Map<String,Object>)object;var marks=marks(node);Element run=dom.createElementNS(WordProgramXml.W,"w:r"),properties=prototype==null?dom.createElementNS(WordProgramXml.W,"w:rPr"):(Element)prototype.cloneNode(true);
   for(String tag:List.of("b","bCs","i","iCs","u","vertAlign"))for(var child:new ArrayList<>(WordProgramXml.children(properties)))if(tag.equals(child.getLocalName()))properties.removeChild(child);
   property(dom,properties,"b",marks.contains("BOLD")?"1":"0");property(dom,properties,"bCs",marks.contains("BOLD")?"1":"0");property(dom,properties,"i",marks.contains("ITALIC")?"1":"0");property(dom,properties,"iCs",marks.contains("ITALIC")?"1":"0");property(dom,properties,"u",marks.contains("UNDERLINE")?"single":"none");property(dom,properties,"vertAlign",marks.contains("SUPERSCRIPT")?"superscript":marks.contains("SUBSCRIPT")?"subscript":"baseline");run.appendChild(properties);
   if("LINE_BREAK".equals(node.get("type")))run.appendChild(dom.createElementNS(WordProgramXml.W,"w:br"));else appendText(dom,run,str(node.get("text")));fragment.appendChild(run);
  }
  // Replace atomically after validating every node; paragraph and table properties stay outside this region.
  while(content.hasChildNodes())content.removeChild(content.getFirstChild());content.appendChild(fragment);
 }
 private static Set<String> marks(Map<String,Object> node){var result=new TreeSet<String>();Object value=node.get("marks");if(value==null)return result;if(!(value instanceof List<?>))bad("문안 서식을 확인하세요.");for(Object mark:(List<?>)value){if(!(mark instanceof String)||!MARKS.contains(mark))bad("지원하지 않는 문안 서식입니다.");result.add(mark.toString());}if(result.contains("SUPERSCRIPT")&&result.contains("SUBSCRIPT"))bad("위·아래 첨자는 함께 지정할 수 없습니다.");return result;}
 private static void property(Document dom,Element parent,String name,String value){Element child=dom.createElementNS(WordProgramXml.W,"w:"+name);child.setAttributeNS(WordProgramXml.W,"w:val",value);parent.appendChild(child);}
 private static void appendText(Document dom,Element run,String value){String normalized=value.replace("\r\n","\n").replace('\r','\n');int start=0;for(int i=0;i<=normalized.length();i++)if(i==normalized.length()||normalized.charAt(i)=='\n'||normalized.charAt(i)=='\t'){Element text=dom.createElementNS(WordProgramXml.W,"w:t");text.setAttributeNS(XMLConstants.XML_NS_URI,"xml:space","preserve");text.setTextContent(normalized.substring(start,i));run.appendChild(text);if(i<normalized.length())run.appendChild(dom.createElementNS(WordProgramXml.W,normalized.charAt(i)=='\n'?"w:br":"w:tab"));start=i+1;}}
 private static void bad(String message){throw new IllegalArgumentException(message);}
}
