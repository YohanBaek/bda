package com.ibc.bda.document;

import java.io.*;import java.nio.charset.StandardCharsets;import java.text.Normalizer;import java.util.*;import java.util.zip.*;
import org.springframework.stereotype.Component;import org.w3c.dom.*;

/** Source evidence only. Comment text never becomes executable code or approved business rules. */
@Component
public class DocxCommentInventory {
    private static final String W=DocxOutlineExtractor.W;
    private final DocxInspector inspector;
    public DocxCommentInventory(DocxInspector inspector){this.inspector=inspector;}
    public record Report(List<Map<String,Object>> comments,Map<String,Object> summary,byte[] commentXml){}
    public Report inspect(byte[] original,Map<String,Map<String,Object>> classifications){
        inspector.inspect(original);var parts=new TreeMap<String,byte[]>();
        try(var zip=new ZipInputStream(new ByteArrayInputStream(original))){for(ZipEntry e;(e=zip.getNextEntry())!=null;)if(!e.isDirectory())parts.put(e.getName(),zip.readAllBytes());}catch(IOException e){throw new IllegalArgumentException("원본 주석을 읽을 수 없습니다.");}
        byte[] xml=parts.get("word/comments.xml");if(xml==null)return new Report(List.of(),Map.of("total",0,"classified",0,"unclassified",0,"warnings",List.of()),new byte[0]);
        var comments=new LinkedHashMap<String,Map<String,Object>>();var warnings=new ArrayList<String>();
        var nodes=inspector.parse(xml).getElementsByTagNameNS(W,"comment");if(nodes.getLength()>2000)throw new IllegalArgumentException("주석 조사 한도를 초과했습니다.");
        for(int n=0;n<nodes.getLength();n++){Element comment=(Element)nodes.item(n);String id=comment.getAttributeNS(W,"id");if(id.isBlank()||id.length()>30||comments.containsKey(id))throw new IllegalArgumentException("중복되거나 유효하지 않은 주석 ID입니다.");
            var row=new LinkedHashMap<String,Object>();String text=text(comment);if(text.getBytes(StandardCharsets.UTF_8).length>60000)throw new IllegalArgumentException("주석 텍스트 보존 한도를 초과했습니다.");var candidate=classifications.get(id);String category="UNCLASSIFIED",basis="추가 분류 검토 필요";
            if(candidate!=null&&normalized(text).equals(normalized(String.valueOf(candidate.get("text"))))){category=Objects.toString(candidate.get("category"),"UNCLASSIFIED");basis=Objects.toString(candidate.get("basis"),"명세의 예비 분류");}else if(candidate!=null)warnings.add("주석 "+id+": 분류안과 원문 텍스트 불일치");
            if(!Set.of("COMMENT_CODE_CANDIDATE","COMMENT_CONDITION","COMMENT_EDIT","COMMENT_BUSINESS_NOTE","UNCLASSIFIED").contains(category))throw new IllegalArgumentException("지원하지 않는 주석 분류입니다.");
            row.put("commentId",id);row.put("text",text);row.put("category",category);row.put("basis",basis);row.put("approvalStatus","DRAFT");row.put("locations",new ArrayList<Map<String,Object>>());row.put("sourceText","");comments.put(id,row);
        }
        var counts=new HashMap<String,Integer>();
        for(var part:parts.entrySet())if(part.getKey().matches("word/(document|header[0-9]+|footer[0-9]+|footnotes|endnotes)\\.xml")){
            var active=new LinkedHashSet<String>();var source=new HashMap<String,StringBuilder>();walk(inspector.parse(part.getValue()).getDocumentElement(),part.getKey(),"",comments,active,source,counts,warnings,0);
            for(String id:active)warnings.add("주석 "+id+": 닫히지 않은 범위");
            for(var entry:source.entrySet())if(comments.containsKey(entry.getKey())){String value=entry.getValue().toString();comments.get(entry.getKey()).put("sourceText",value.substring(0,Math.min(8000,value.length())));comments.get(entry.getKey()).put("sourceTextSha256",DocxInspector.hash(value.getBytes(StandardCharsets.UTF_8)));}
        }
        for(var row:comments.values()){@SuppressWarnings("unchecked") var locations=(List<Map<String,Object>>)row.get("locations");String id=row.get("commentId").toString();long starts=locations.stream().filter(l->l.get("kind").equals("commentRangeStart")).count(),ends=locations.stream().filter(l->l.get("kind").equals("commentRangeEnd")).count(),refs=locations.stream().filter(l->l.get("kind").equals("commentReference")).count();if(starts!=ends||refs!=1||starts>1)warnings.add("주석 "+id+": 범위/참조 수 확인 필요 ("+starts+"/"+ends+"/"+refs+")");if(locations.isEmpty())warnings.add("주석 "+id+": 원문 참조 없음");}
        for(String id:classifications.keySet())if(!comments.containsKey(id))warnings.add("분류안에만 존재하는 주석 "+id);
        var summary=new LinkedHashMap<String,Object>();summary.put("total",comments.size());long unclassified=comments.values().stream().filter(r->r.get("category").equals("UNCLASSIFIED")).count();summary.put("classified",comments.size()-unclassified);summary.put("unclassified",unclassified);summary.put("rangeStarts",counts.getOrDefault("commentRangeStart",0));summary.put("rangeEnds",counts.getOrDefault("commentRangeEnd",0));summary.put("references",counts.getOrDefault("commentReference",0));summary.put("warnings",warnings);summary.put("originalSha256",DocxInspector.hash(original));summary.put("commentXmlSha256",DocxInspector.hash(xml));summary.put("approved",false);
        return new Report(new ArrayList<>(comments.values()),summary,xml);
    }
    private void walk(Element element,String part,String path,Map<String,Map<String,Object>> comments,Set<String> active,Map<String,StringBuilder> source,Map<String,Integer> counts,List<String> warnings,int depth){
        if(depth>128)throw new IllegalArgumentException("주석 XML 구조 깊이 한도를 초과했습니다.");
        String local=element.getLocalName();
        if(W.equals(element.getNamespaceURI())&&Set.of("commentRangeStart","commentRangeEnd","commentReference").contains(local)){
            counts.merge(local,1,Integer::sum);String id=element.getAttributeNS(W,"id");if(!comments.containsKey(id))warnings.add("존재하지 않는 주석 참조 "+id+" · "+part+path);
            else{@SuppressWarnings("unchecked") var locations=(List<Map<String,Object>>)comments.get(id).get("locations");locations.add(Map.of("part",part,"path",path,"kind",local));}
            if(local.equals("commentRangeStart")){active.add(id);source.computeIfAbsent(id,k->new StringBuilder());}if(local.equals("commentRangeEnd"))active.remove(id);
        }
        if(W.equals(element.getNamespaceURI())&&local.equals("t"))for(String id:active)source.computeIfAbsent(id,k->new StringBuilder()).append(element.getTextContent());
        int child=0;for(Node n=element.getFirstChild();n!=null;n=n.getNextSibling())if(n instanceof Element e)walk(e,part,path+"/"+local+"/"+child++,comments,active,source,counts,warnings,depth+1);
    }
    private String normalized(String text){return Normalizer.normalize(text,Normalizer.Form.NFKC).replaceAll("\\s+","").toLowerCase(Locale.ROOT);}
    private String text(Element element){var texts=element.getElementsByTagNameNS(W,"t");var value=new StringBuilder();for(int i=0;i<texts.getLength();i++)value.append(texts.item(i).getTextContent());return value.toString();}
}
