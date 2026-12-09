package com.ibc.bda.document;

import java.util.*;
import org.springframework.stereotype.Component;
import org.w3c.dom.*;
import static com.ibc.bda.document.FrozenWordValues.*;

/** Task-local links become exact PDF hit regions, then are removed from the saved PDF. */
@Component
public class WordPreviewLinks {
    public record Prepared(byte[] bytes,String uriPrefix,List<Map<String,Object>> targets){}
    private final DocxInspector inspector;private final WordProgramSource source;
    private static final String R="http://schemas.openxmlformats.org/officeDocument/2006/relationships";
    private static final String REL="http://schemas.openxmlformats.org/package/2006/relationships";
    public WordPreviewLinks(DocxInspector inspector,WordProgramSource source){this.inspector=inspector;this.source=source;}
    public Prepared source(byte[] original){
        var targets=new ArrayList<Map<String,Object>>();for(var row:rows(source.inspect(original),"targets"))if(!"TABLE_CELL".equals(row.get("kind")))targets.add(new TreeMap<>(row));return prepare(original,targets,false);
    }
    public Prepared working(byte[] bytes,Map<String,Object> manifest){
        inspector.inspect(bytes);var targets=new ArrayList<Map<String,Object>>();for(var mapping:rows(manifest,"maps")){
            var target=new TreeMap<String,Object>(new WordProgramStore(null).parse(str(mapping.get("locator_json"))));target.put("controlTag",WordProgramCompiler.tag(mapping));targets.add(target);
        }return prepare(bytes,targets,true);
    }
    private Prepared prepare(byte[] original,List<Map<String,Object>> targets,boolean working){
        if(targets.size()>2000)throw new IllegalArgumentException("미리보기 표식은 2,000곳 이하입니다.");
        String prefix="https://bda-preview.invalid/"+UUID.randomUUID().toString().replace("-","")+"/";
        var parts=WordProgramXml.parts(original);var doms=new TreeMap<String,Document>();var relationships=new TreeMap<String,Document>();
        for(var part:parts.entrySet())if(part.getKey().matches("word/(document|header[0-9]*|footer[0-9]*)\\.xml"))doms.put(part.getKey(),inspector.parse(part.getValue()));
        record Span(Map<String,Object> target,Element paragraph,int start,int end,boolean whole){}
        var spans=new ArrayList<Span>();
        for(var target:targets){
            target.put("locationMessage","");target.put("previewPieces",0);target.put("relatedTargets",new ArrayList<String>());
            try{
                if(Boolean.TRUE.equals(target.get("unbalanced")))throw new IllegalArgumentException();
                var d=doms.get(str(target.get("part")));if(d==null)throw new IllegalArgumentException();Element first,last,control=null;int start,end;
                if(working){
                    var found=WordProgramXml.all(d,"sdt").stream().filter(s->str(target.get("controlTag")).equals(WordProgramXml.tag(s))).toList();if(found.size()!=1)throw new IllegalArgumentException();control=found.get(0);Element owner=control;
                    var ps=WordProgramXml.all(d,"p").stream().filter(p->ancestor(p,owner)).toList();
                    if(ps.isEmpty()){first=parent(control,"p");if(first==null)throw new IllegalArgumentException();last=first;int[] range=span(first,control);start=range[0];end=range[1];}
                    else{first=ps.get(0);last=ps.get(ps.size()-1);start=0;end=WordProgramXml.text(last).length();}
                }else{first=WordProgramXml.at(d,str(target.get("startPath")));last=WordProgramXml.at(d,str(target.get("endPath")));start=((Number)target.get("start")).intValue();end=((Number)target.get("end")).intValue();}
                if("TABLE_REPEAT".equals(target.get("kind"))){
                    Element table=parent(working?control:first,"tbl");if(table==null)throw new IllegalArgumentException();var ps=table.getElementsByTagNameNS(WordProgramXml.W,"p");
                    for(int i=0;i<ps.getLength();i++)spans.add(new Span(target,(Element)ps.item(i),0,0,true));
                }else if("CONDITION".equals(target.get("kind"))){int length=str(target.get("prefix")).length();spans.add(new Span(target,first,start,Math.min(WordProgramXml.text(first).length(),start+Math.max(2,length)),false));}
                else if(first==last)spans.add(new Span(target,first,start,end,false));
                else{var ps=WordProgramXml.all(d,"p");int a=ps.indexOf(first),b=ps.indexOf(last);if(a<0||b<a)throw new IllegalArgumentException();for(int n=a;n<=b;n++)spans.add(new Span(target,ps.get(n),n==a?start:0,n==b?end:WordProgramXml.text(ps.get(n)).length(),false));}
            }catch(RuntimeException ex){target.put("locationMessage","원본 경계가 복잡하여 위치 확인이 필요합니다.");}
        }
        spans.sort(Comparator.comparing(Span::whole));var relationIds=new HashMap<String,String>();
        for(var item:spans){
            var target=item.target();String part=str(target.get("part")),relPart=part.substring(0,part.lastIndexOf('/')+1)+"_rels/"+part.substring(part.lastIndexOf('/')+1)+".rels";
            var rel=relationships.computeIfAbsent(relPart,k->inspector.parse(parts.getOrDefault(k,("<Relationships xmlns=\""+REL+"\"/>").getBytes(java.nio.charset.StandardCharsets.UTF_8))));String cache=part+":"+target.get("targetKey"),id=relationIds.get(cache);
            if(id==null){id="rIdBDApv"+UUID.randomUUID().toString().replace("-","");var relationship=rel.createElementNS(REL,"Relationship");relationship.setAttribute("Id",id);relationship.setAttribute("Type",R+"/hyperlink");relationship.setAttribute("TargetMode","External");relationship.setAttribute("Target",prefix+target.get("targetKey"));rel.getDocumentElement().appendChild(relationship);relationIds.put(cache,id);}
            try{
                if(item.whole()){
                    var runs=new ArrayList<Element>();var nodes=item.paragraph().getElementsByTagNameNS(WordProgramXml.W,"r");for(int i=0;i<nodes.getLength();i++)runs.add((Element)nodes.item(i));
                    for(var run:runs){
                        if(WordProgramXml.text(run).isEmpty())continue;Element existing=parent(run,"hyperlink");
                        if(existing!=null){String rid=existing.getAttributeNS(R,"id");for(var entry:relationIds.entrySet())if(entry.getValue().equals(rid)){String child=entry.getKey().substring(entry.getKey().lastIndexOf(':')+1);if(!child.equals(target.get("targetKey")))((List<String>)target.get("relatedTargets")).add(child);}continue;}
                        if(!Set.of("p","sdtContent").contains(run.getParentNode().getLocalName()))continue;
                        Element link=link(run.getOwnerDocument(),id);run.getParentNode().replaceChild(link,run);link.appendChild(run);increment(target);
                    }
                }else if(item.end()>item.start()){
                    Element temporary=WordProgramXml.inline(item.paragraph(),item.start(),item.end(),"BDA_TEMP_PREVIEW",1),link=link(temporary.getOwnerDocument(),id);var content=WordProgramXml.content(temporary);
                    while(content.hasChildNodes())link.appendChild(content.getFirstChild());temporary.getParentNode().replaceChild(link,temporary);increment(target);
                }
            }catch(RuntimeException ex){target.put("locationMessage","이미 연결된 영역 또는 복잡한 Word 경계입니다.");}
        }
        for(var entry:doms.entrySet())parts.put(entry.getKey(),WordProgramXml.xml(entry.getValue()));for(var entry:relationships.entrySet())parts.put(entry.getKey(),WordProgramXml.xml(entry.getValue()));
        return new Prepared(WordProgramXml.zip(parts),prefix,List.copyOf(targets));
    }
    private static void increment(Map<String,Object> target){target.put("previewPieces",((Number)target.get("previewPieces")).intValue()+1);}
    private static Element link(Document d,String id){var link=d.createElementNS(WordProgramXml.W,"w:hyperlink");link.setAttributeNS(R,"r:id",id);return link;}
    private static Element parent(Node node,String local){for(Node p=node.getParentNode();p instanceof Element e;p=p.getParentNode())if(local.equals(e.getLocalName()))return e;return null;}
    private static boolean ancestor(Node node,Node parent){for(Node p=node.getParentNode();p!=null;p=p.getParentNode())if(p==parent)return true;return false;}
    private static int[] span(Element paragraph,Element control){int position=0,start=-1,end=-1;var ts=paragraph.getElementsByTagNameNS(WordProgramXml.W,"t");for(int i=0;i<ts.getLength();i++){
        var t=(Element)ts.item(i);if(ancestor(t,control)){if(start<0)start=position;end=position+t.getTextContent().length();}position+=t.getTextContent().length();
    }if(start<0)throw new IllegalArgumentException("빈 출력 영역");return new int[]{start,end};}
}
