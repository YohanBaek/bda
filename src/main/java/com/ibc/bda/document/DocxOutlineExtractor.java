package com.ibc.bda.document;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.*;
import org.springframework.stereotype.Component;
import org.w3c.dom.*;

/** Actual template-version outline candidates. No TOC-cache or _Toc bookmark becomes a permanent identifier. */
@Component
public class DocxOutlineExtractor {
    static final String W="http://schemas.openxmlformats.org/wordprocessingml/2006/main";
    public record Block(String key,String type,String label,String locator,String hash,Map<String,Object> preview){}
    public record Section(String key,String parentKey,String scope,String number,String title,int depth,int order,String locator,String hash,List<Block> blocks){}
    private final DocxInspector inspector;
    public DocxOutlineExtractor(DocxInspector inspector){this.inspector=inspector;}
    public List<Section> extract(byte[] bytes,String documentType){
        inspector.inspect(bytes);var parts=new TreeMap<String,byte[]>();
        try(var zip=new ZipInputStream(new ByteArrayInputStream(bytes))){for(ZipEntry e;(e=zip.getNextEntry())!=null;){if(!e.isDirectory())parts.put(e.getName(),zip.readAllBytes());}}
        catch(IOException e){throw new IllegalArgumentException("검증된 DOCX를 읽을 수 없습니다.");}
        String prefix=switch(documentType){case "METHOD_VALIDATION_PROTOCOL"->"MVP";case "METHOD_VALIDATION_REPORT"->"MVR";case "SAMPLE_ANALYSIS_PROTOCOL"->"SAP";case "SAMPLE_ANALYSIS_REPORT"->"SAR";default->throw new IllegalArgumentException("문서 유형을 확인하세요.");};
        var styles=new HashMap<String,Element>();if(parts.containsKey("word/styles.xml")){NodeList ss=inspector.parse(parts.get("word/styles.xml")).getElementsByTagNameNS(W,"style");for(int i=0;i<ss.getLength();i++){Element s=(Element)ss.item(i);styles.put(s.getAttributeNS(W,"styleId"),s);}}
        var numbering=new Numbering(parts.containsKey("word/numbering.xml")?inspector.parse(parts.get("word/numbering.xml")):null,styles);
        var result=new ArrayList<Section>();var cover=new ArrayList<Block>();
        result.add(new Section(prefix+".SCOPE.COVER","","COVER","","표지 설정(매핑)",0,0,"word/document.xml#cover","",cover));
        var dom=inspector.parse(parts.get("word/document.xml"));var body=(Element)dom.getElementsByTagNameNS(W,"body").item(0);
        var parents=new ArrayList<String>();Section current=result.get(0);int index=0,sort=1;var duplicate=new HashMap<String,Integer>();
        for(Element element:children(body)){
            String locator="word/document.xml#body/"+index++;String local=element.getLocalName();if(!Set.of("p","tbl","sdt").contains(local))continue;
            String text=text(element).trim(),style=val(element,"pPr","pStyle");String styleName=styleName(styles.get(style));
            if(styleName.toLowerCase(Locale.ROOT).matches("toc.*|table of contents.*"))continue;
            String number=local.equals("p")?numbering.next(element):"";
            int level=local.equals("p")?outline(element,styles,new HashSet<>()):-1;
            if(level>=0&&level<9&&!text.isBlank()){
                String label=text;var literal=java.util.regex.Pattern.compile("^\\s*(\\d+(?:\\.\\d+)*)(?:[.)]|\\s)\\s*(.+)$").matcher(text);
                if(literal.matches()){if(number.isBlank())number=literal.group(1);label=literal.group(2).trim();}
                while(parents.size()>level)parents.remove(parents.size()-1);
                String parent=parents.isEmpty()?"":parents.get(parents.size()-1);String key=semanticKey(prefix,parent,label);
                int occurrence=duplicate.merge(key,1,Integer::sum);if(occurrence>1)key=key+".VARIANT_"+occurrence;
                var blocks=new ArrayList<Block>();current=new Section(key,parent,"BODY",number,label,level,sort++,locator,hash(text),blocks);result.add(current);
                if(parents.size()==level)parents.add(key);else {parents.clear();parents.add(key);}
                continue;
            }
            if(text.isBlank()&&element.getElementsByTagNameNS(W,"drawing").getLength()==0)continue;
            String type=local.equals("tbl")?"TABLE":(element.getElementsByTagNameNS(W,"drawing").getLength()>0?"IMAGE":(!number.isBlank()&&text.length()<140&&!text.endsWith(".")?"SUBHEADING":"PARAGRAPH"));
            current.blocks().add(block(current.key(),type,element,locator,current.blocks().size()));
        }
        for(String scope:List.of("HEADER","FOOTER")){
            var blocks=new ArrayList<Block>();String marker=scope.equals("HEADER")?"header":"footer";
            for(var part:parts.entrySet())if(part.getKey().matches("word/"+marker+"[^/]*\\.xml")){
                Element root=inspector.parse(part.getValue()).getDocumentElement();int n=0;for(Element element:children(root))if(Set.of("p","tbl","sdt").contains(element.getLocalName())&&(!text(element).isBlank()||element.getElementsByTagNameNS(W,"drawing").getLength()>0))blocks.add(block(prefix+".SCOPE."+scope,element.getLocalName().equals("tbl")?"TABLE":"PARAGRAPH",element,part.getKey()+"#node/"+n++,blocks.size()));
            }
            result.add(new Section(prefix+".SCOPE."+scope,"",scope,"",scope.equals("HEADER")?"머리글 공통 매핑":"바닥글 공통 매핑",0,sort++,"","",blocks));
        }
        if(result.size()>250||result.stream().mapToInt(s->s.blocks().size()).sum()>2000)throw new IllegalArgumentException("목차/블록 조사 한도를 초과했습니다.");
        return result;
    }
    private Block block(String section,String type,Element element,String locator,int order){
        String content=text(element).trim(),label=content.isBlank()?"그림/로고":content.substring(0,Math.min(content.length(),100));
        var preview=new LinkedHashMap<String,Object>();preview.put("text",content.substring(0,Math.min(8000,content.length())));preview.put("part",locator.split("#")[0]);
        if(type.equals("TABLE")){
            var rows=new ArrayList<List<String>>();int cells=0;for(Element row:children(element))if(row.getLocalName().equals("tr")){
                var values=new ArrayList<String>();for(Element cell:children(row))if(cell.getLocalName().equals("tc")){String value=text(cell);values.add(value.substring(0,Math.min(300,value.length())));cells++;}if(rows.size()<12)rows.add(values);
            }
            preview.put("rows",rows);preview.put("rowCount",children(element).stream().filter(e->e.getLocalName().equals("tr")).count());preview.put("cellCount",cells);preview.put("nestedTables",element.getElementsByTagNameNS(W,"tbl").getLength());
            label="표 · "+label;
        }
        preview.put("candidateOnly",true);return new Block(section+".BLK."+type+"_"+hash(content).substring(0,12)+"_"+order,type,label,locator,hash(content),preview);
    }
    private int outline(Element p,Map<String,Element> styles,Set<String> seen){
        String level=val(p,"pPr","outlineLvl");if(!level.isBlank())return integer(level,-1);
        String style=val(p,"pPr","pStyle");return styleOutline(style,styles,seen);
    }
    private int styleOutline(String id,Map<String,Element> styles,Set<String> seen){
        if(id.isBlank()||!seen.add(id)||seen.size()>16)return -1;Element s=styles.get(id);if(s==null)return -1;
        String level=val(s,"pPr","outlineLvl");if(!level.isBlank())return integer(level,-1);
        String name=styleName(s);if(name.matches("(?i)heading ?[1-9]"))return Integer.parseInt(name.replaceAll("\\D",""))-1;
        Element based=direct(s,"basedOn");return based==null?-1:styleOutline(based.getAttributeNS(W,"val"),styles,seen);
    }
    private String semanticKey(String prefix,String parent,String label){
        String clean=label.replaceAll("\\s+","").toLowerCase(Locale.ROOT);
        var meanings=Map.ofEntries(Map.entry("서명","SIGNATURES"),Map.entry("개요","OVERVIEW"),Map.entry("목차","CONTENTS"),Map.entry("서술적인제목","DESCRIPTIVE_TITLE"),Map.entry("밸리데이션목적","PURPOSE"),Map.entry("분석관련자","PERSONNEL"),Map.entry("분석일정","SCHEDULE"),Map.entry("분석법밸리데이션분석방법","METHOD_SUMMARY"),Map.entry("분석재료","MATERIALS"),Map.entry("기기","INSTRUMENTS"),Map.entry("분석방법","METHOD"),Map.entry("시약조제","REAGENT_PREP"),Map.entry("표준원액및표준용액조제","SOLUTION_PREP"),Map.entry("검량표준시료및품질관리시료","CALIB_QC_PREP"),Map.entry("표준원액및표준용액안정성평가시료","STABILITY_PREP"),Map.entry("크로마토그래피조건","LC_MS_CONDITIONS"),Map.entry("기록","RECORDS"),Map.entry("적합기준","ACCEPTANCE"),Map.entry("references","REFERENCES"),Map.entry("첨부자료","ATTACHMENTS"),Map.entry("안정성(stability)","STABILITY"));
        return prefix+".SEC."+meanings.getOrDefault(clean,"TEXT_"+hash(parent+"|"+clean).substring(0,16));
    }
    private static String hash(String text){return DocxInspector.hash(text.getBytes(StandardCharsets.UTF_8));}
    static List<Element> children(Element root){var result=new ArrayList<Element>();for(Node n=root.getFirstChild();n!=null;n=n.getNextSibling())if(n instanceof Element e)result.add(e);return result;}
    static Element direct(Element root,String name){if(root==null)return null;for(Element e:children(root))if(W.equals(e.getNamespaceURI())&&name.equals(e.getLocalName()))return e;return null;}
    static String val(Element p,String parent,String child){Element a=direct(p,parent),b=direct(a,child);return b==null?"":b.getAttributeNS(W,"val");}
    static int integer(String x,int fallback){try{return Integer.parseInt(x);}catch(Exception e){return fallback;}}
    static String text(Element e){var out=new StringBuilder();NodeList nodes=e.getElementsByTagNameNS(W,"t");for(int i=0;i<nodes.getLength();i++)out.append(nodes.item(i).getTextContent());return out.toString();}
    private String styleName(Element style){Element name=direct(style,"name");return name==null?"":name.getAttributeNS(W,"val");}
    private static class Numbering {
        private final Map<String,Element> abstracts=new HashMap<>(),nums=new HashMap<>();private final Map<String,int[]> counters=new HashMap<>();private final Map<String,Element> styles;
        Numbering(Document dom,Map<String,Element> styles){this.styles=styles;if(dom==null)return;NodeList abs=dom.getElementsByTagNameNS(W,"abstractNum"),ns=dom.getElementsByTagNameNS(W,"num");for(int i=0;i<abs.getLength();i++){Element e=(Element)abs.item(i);abstracts.put(e.getAttributeNS(W,"abstractNumId"),e);}for(int i=0;i<ns.getLength();i++){Element e=(Element)ns.item(i);nums.put(e.getAttributeNS(W,"numId"),e);}}
        String next(Element p){Element pr=direct(direct(p,"pPr"),"numPr"),id=direct(pr,"numId"),il=direct(pr,"ilvl");String style=val(p,"pPr","pStyle");var seen=new HashSet<String>();while(id==null&&!style.isBlank()&&seen.add(style)&&seen.size()<16){Element s=styles.get(style);if(s==null)break;Element inherited=direct(direct(s,"pPr"),"numPr");id=direct(inherited,"numId");if(il==null)il=direct(inherited,"ilvl");Element based=direct(s,"basedOn");style=based==null?"":based.getAttributeNS(W,"val");}if(id==null)return "";String nid=id.getAttributeNS(W,"val");int level=il==null?0:integer(il.getAttributeNS(W,"val"),0);if(level<0||level>8)return "";Element num=nums.get(nid),aid=direct(num,"abstractNumId"),abs=aid==null?null:abstracts.get(aid.getAttributeNS(W,"val"));if(abs==null)return "";
            Element def=children(abs).stream().filter(e->e.getLocalName().equals("lvl")&&e.getAttributeNS(W,"ilvl").equals(String.valueOf(level))).findFirst().orElse(null);if(def==null)return "";
            Element fmt=direct(def,"numFmt"),text=direct(def,"lvlText"),start=direct(def,"start");if(fmt==null||!fmt.getAttributeNS(W,"val").equals("decimal")||text==null)return "";
            int first=startAt(num,abs,level);
            int[] count=counters.computeIfAbsent(nid,k->new int[9]);
            // A child list can precede its first explicit parent paragraph. Its ancestor counter is already consumed.
            for(int n=0;n<level;n++)if(count[n]==0)count[n]=startAt(num,abs,n);
            count[level]=count[level]==0?first:count[level]+1;for(int n=level+1;n<9;n++)count[n]=0;
            String rendered=text.getAttributeNS(W,"val");for(int n=0;n<9;n++)rendered=rendered.replace("%"+(n+1),String.valueOf(count[n]==0?1:count[n]));return rendered.replaceAll("[.\\s]+$","");
        }
        int startAt(Element num,Element abs,int level){Element def=children(abs).stream().filter(e->e.getLocalName().equals("lvl")&&e.getAttributeNS(W,"ilvl").equals(String.valueOf(level))).findFirst().orElse(null);Element start=direct(def,"start");int first=start==null?1:integer(start.getAttributeNS(W,"val"),1);for(Element override:children(num))if(override.getLocalName().equals("lvlOverride")&&override.getAttributeNS(W,"ilvl").equals(String.valueOf(level))){Element so=direct(override,"startOverride"),nested=direct(direct(override,"lvl"),"start");if(nested!=null)first=integer(nested.getAttributeNS(W,"val"),first);if(so!=null)first=integer(so.getAttributeNS(W,"val"),first);}return first;}
    }
}
