package com.ibc.bda.document;

import java.io.*;
import java.util.*;
import java.util.zip.*;
import org.springframework.stereotype.Component;
import org.w3c.dom.*;
import tools.jackson.databind.json.JsonMapper;

/** Safe structural preview of the preserved original. It does not generate or modify Word. */
@Component
public class MappingPositionPreview {
    private static final String W=DocxOutlineExtractor.W;
    private final TemplateCatalog templates;private final DocxInspector inspector;private final DocumentUi ui;
    private final JsonMapper json=JsonMapper.builder().build();
    public MappingPositionPreview(TemplateCatalog templates,DocxInspector inspector,DocumentUi ui){this.templates=templates;this.inspector=inspector;this.ui=ui;}
    public Map<String,Object> preview(String template,Map<String,Object> block,List<Map<String,Object>> bindings){
        if(!MappingCoverage.physical(block))return Map.of("available",false,"message","공통 항목 관리용 그룹입니다. 원문 문단·표를 선택하면 실제 위치를 확인할 수 있습니다.");
        Element element=original(template,String.valueOf(block.get("source_locator")));var cells=new ArrayList<Map<String,Object>>();var rows=new ArrayList<List<Map<String,Object>>>();
        boolean table=element.getLocalName().equals("tbl");boolean truncated=false;
        if(table){var sourceRows=children(element,"tr");truncated=sourceRows.size()>200;for(int r=0;r<Math.min(200,sourceRows.size());r++){var row=new ArrayList<Map<String,Object>>();var sourceCells=children(sourceRows.get(r),"tc");truncated|=sourceCells.size()>40;for(int c=0;c<Math.min(40,sourceCells.size());c++){var cell=cell(sourceCells.get(c),r+1,c+1);row.add(cell);cells.add(cell);}rows.add(row);}}
        else cells.add(cell(element,0,0));
        var results=new ArrayList<Map<String,Object>>();
        for(var binding:bindings){
            var result=new LinkedHashMap<String,Object>(binding);String type=String.valueOf(binding.get("target_locator_type")),raw=String.valueOf(binding.get("target_locator"));
            result.put("display_label",ui.field(binding.get("field_key"),binding.getOrDefault("field_label",binding.get("field_key"))));
            boolean found=false;String message="";
            if(Set.of("SDT_TAG","BOOKMARK").contains(type)){message="Word 작업 사본의 태그·책갈피 존재 여부는 별도 검증이 필요합니다.";}
            else try{
                var target=json.readTree(raw);int row=target.path("row").asInt(0),col=target.path("cell").asInt(0),headers=Math.max(0,target.path("headerRows").asInt(0));String token=target.path("token").asString("");boolean wholeTable=table&&!target.has("row")&&!target.has("cell");
                boolean same=target.has("source")?String.valueOf(block.get("source_locator")).equals(target.path("source").asString()):sameOriginal(element,block,target);
                // A repeat table remains a valid location when it has only header rows and no records yet.
                if(same&&wholeTable&&token.isBlank())found=true;
                boolean labeled=false;
                for(var cell:cells)if(same&&(!table||(wholeTable?((Number)cell.get("row")).intValue()>headers:(row==((Number)cell.get("row")).intValue()&&col==((Number)cell.get("column")).intValue())))){
                    String text=String.valueOf(cell.get("full_text")),displayToken=token;
                    if(!token.isBlank()&&!text.contains(token)){
                        int index="SOURCE_REFERENCE_V1".equals(binding.get("format_code"))?indexIgnoringCase(text,token):-1;
                        if(index<0)continue;displayToken=text.substring(index,index+token.length());
                    }
                    @SuppressWarnings("unchecked") var marks=(List<Map<String,Object>>)cell.get("markers");marks.add(Map.of("id",binding.get("binding_id"),"label",result.get("display_label"),"token",displayToken,"show_label",!wholeTable||!labeled));labeled=true;found=true;
                }
                message="원문 위치 또는 찾을 문구가 일치하지 않습니다. 다시 지정하세요.";
                if(found)message=wholeTable?"표 전체의 반복 영역 (제목 "+headers+"행 이후). 실제 반복 행 생성은 출력 검증 단계입니다.":"원본의 "+(table?row+"행 "+col+"열":"문단")+(token.isBlank()?" 전체":" · 문구 ‘"+token+"’")+"에 표시됩니다.";
            }catch(RuntimeException e){message="구조 위치 정보가 없어 미리보기에 표시할 수 없습니다.";}
            result.put("preview_matched",found);result.put("preview_message",message);results.add(result);
        }
        for(var cell:cells){String full=String.valueOf(cell.remove("full_text"));truncated|=full.length()>12000;cell.put("text",full.substring(0,Math.min(12000,full.length())));}
        return Map.of("available",true,"table",table,"rows",rows,"paragraph",table?Map.of():cells.get(0),"bindings",results,"truncated",truncated);
    }
    public String position(String template,Map<String,Object> block,Map<String,String> form){
        if(!MappingCoverage.physical(block))throw new IllegalArgumentException("원문 문단·표를 먼저 선택하세요. 공통 관리 그룹에는 출력 위치를 지정할 수 없습니다.");
        Element element=original(template,block.get("source_locator").toString());var target=new TreeMap<String,Object>();target.put("source",block.get("source_locator"));target.put("templateHash",DocxInspector.hash(templates.original(template)));
        if(element.getLocalName().equals("tbl")){int row=positive(form.get("targetRow")),col=positive(form.get("targetCell"));var rows=children(element,"tr");if(row>rows.size())throw new IllegalArgumentException("원문 표의 행을 선택하세요.");var cells=children(rows.get(row-1),"tc");if(col>cells.size())throw new IllegalArgumentException("원문 표의 셀을 선택하세요.");element=cells.get(col-1);target.put("row",row);target.put("cell",col);}
        String token=form.getOrDefault("targetText","").trim();if(token.length()>150)throw new IllegalArgumentException("찾을 문구는 150자 이하로 입력하세요.");String text=text(element);
        if(!token.isBlank()){int first=text.indexOf(token);if(first<0||text.indexOf(token,first+token.length())>=0)throw new IllegalArgumentException("선택한 원문 영역에서 한 번만 나오는 정확한 문구를 입력하세요.");target.put("token",token);}
        String locator=json.writeValueAsString(target);if(locator.length()>500)throw new IllegalArgumentException("출력 위치 정보가 너무 깁니다.");return locator;
    }
    private int positive(String raw){try{int n=Integer.parseInt(raw);if(n<1)throw new NumberFormatException();return n;}catch(Exception e){throw new IllegalArgumentException("원문 표에서 1 이상의 행·셀 번호를 선택하세요.");}}
    private int indexIgnoringCase(String text,String token){for(int i=0;i<=text.length()-token.length();i++)if(text.regionMatches(true,i,token,0,token.length()))return i;return -1;}
    private boolean sameOriginal(Element element,Map<String,Object> block,tools.jackson.databind.JsonNode target){
        String locator=String.valueOf(block.get("source_locator"));String part=target.path("part").asString("");if(!locator.startsWith(part+"#"))return false;
        if(target.has("body"))return locator.equals(part+"#body/"+target.path("body").asInt());
        if(!target.has("node"))return false;var siblings=children((Element)element.getParentNode(),null);return siblings.indexOf(element)==target.path("node").asInt();
    }
    private Map<String,Object> cell(Element element,int row,int column){var value=new LinkedHashMap<String,Object>();value.put("row",row);value.put("column",column);value.put("full_text",text(element));value.put("markers",new ArrayList<Map<String,Object>>());int span=1;var tcPr=children(element,"tcPr");if(!tcPr.isEmpty()){var grid=children(tcPr.get(0),"gridSpan");if(!grid.isEmpty())try{span=Math.max(1,Math.min(40,Integer.parseInt(grid.get(0).getAttributeNS(W,"val"))));}catch(NumberFormatException ignored){}}value.put("colspan",span);return value;}
    private Element original(String template,String locator){
        var match=java.util.regex.Pattern.compile("^(word/(?:document|header[0-9]+|footer[0-9]+)\\.xml)#(body|node)/(\\d+)$").matcher(locator);if(!match.matches())throw new IllegalArgumentException("미리보기 가능한 원문 위치가 아닙니다.");
        byte[] content=templates.original(template);inspector.inspect(content);byte[] xml=null;try(var zip=new ZipInputStream(new ByteArrayInputStream(content))){for(ZipEntry entry;(entry=zip.getNextEntry())!=null;)if(entry.getName().equals(match.group(1))){xml=zip.readAllBytes();break;}}catch(IOException e){throw new IllegalArgumentException("원문을 읽을 수 없습니다.");}
        if(xml==null)throw new IllegalArgumentException("원문 부품을 찾을 수 없습니다.");Element root=inspector.parse(xml).getDocumentElement();Element parent=match.group(2).equals("body")?(Element)root.getElementsByTagNameNS(W,"body").item(0):root;
        var nodes=children(parent,null);if(match.group(2).equals("node"))nodes=nodes.stream().filter(e->Set.of("p","tbl","sdt").contains(e.getLocalName())&&(!text(e).isBlank()||e.getElementsByTagNameNS(W,"drawing").getLength()>0)).toList();
        int index=Integer.parseInt(match.group(3));if(index>=nodes.size())throw new IllegalArgumentException("원문 위치가 범위를 벗어났습니다.");return nodes.get(index);
    }
    private List<Element> children(Element parent,String name){var result=new ArrayList<Element>();if(parent==null)return result;for(Node n=parent.getFirstChild();n!=null;n=n.getNextSibling())if(n instanceof Element e&&(name==null||name.equals(e.getLocalName())))result.add(e);return result;}
    private String text(Element element){var values=element.getElementsByTagNameNS(W,"t");var out=new StringBuilder();for(int n=0;n<values.getLength();n++)out.append(values.item(n).getTextContent());return out.toString().trim();}
}
