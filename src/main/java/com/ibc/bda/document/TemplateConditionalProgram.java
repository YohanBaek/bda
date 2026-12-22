package com.ibc.bda.document;

import static com.ibc.bda.document.FrozenWordValues.*;
import java.util.*;
import org.w3c.dom.*;

/** Verified SDT conditions over a frozen code selection. Flow boundaries and inactive content are explicit. */
final class TemplateConditionalProgram {
    private static final String W=WordProgramXml.W;
    private static final int MAX_DEPTH=16;
    private TemplateConditionalProgram(){}
    private static final class Frame {
        final String field;final Set<String> seen=new HashSet<>();final boolean parent;
        boolean matched,active,blocked;
        Frame(String field,boolean parent){this.field=field;this.parent=parent;}
    }
    record Result(List<TemplateV071WordRenderer.Cell> cells,Set<String> skippedTags){}
    static void validate(Collection<Document> documents,List<Map<String,Object>> bindings){
        var controls=directives(bindings);if(controls.isEmpty())return;
        var found=new HashSet<String>();for(var dom:documents)for(var sdt:WordProgramXml.all(dom,"sdt")){String tag=WordProgramXml.tag(sdt);if(controls.containsKey(tag)&&!found.add(tag))fail("조건 표식 위치가 중복됩니다.");}if(!found.equals(controls.keySet()))fail("조건 표식 위치가 원본과 다릅니다.");
        for(var dom:documents)new Walker(controls,null,null,true).walk(dom.getDocumentElement(),new ArrayDeque<>());
    }
    static Result apply(Collection<Document> documents,List<Map<String,Object>> bindings,FrozenWordValues values){
        var controls=directives(bindings);var cells=new ArrayList<TemplateV071WordRenderer.Cell>();var skipped=new HashSet<String>();
        if(controls.isEmpty())return new Result(List.of(),Set.of());
        // Validate before mutating any document, including a manually corrupted manifest.
        validate(documents,bindings);
        for(var dom:documents)new Walker(controls,values,new Result(cells,skipped),false).walk(dom.getDocumentElement(),new ArrayDeque<>());
        return new Result(List.copyOf(cells),Set.copyOf(skipped));
    }
    private static Map<String,Map<String,Object>> directives(List<Map<String,Object>> bindings){
        var controls=new HashMap<String,Map<String,Object>>();
        for(var b:bindings)if(TemplateConditionSyntax.kind(str(b.get("directiveKind")))){
            if(!TemplateConditionSyntax.ADAPTER.equals(b.get("readAdapterId"))||str(b.get("fieldId")).isBlank())fail("조건은 검증된 분석 구분 코드에 연결하세요.");
            String kind=str(b.get("directiveKind")),expected=str(b.get("expectedValue"));
            if(!kind.equals("CONDITION_END")&&!Set.of("FULL","PARTIAL").contains(expected))fail("조건 비교값은 FULL 또는 PARTIAL로 입력하세요.");
            if(controls.put(str(b.get("sdtTag")),b)!=null)fail("조건 표식의 고유 위치가 중복됩니다.");
        }return controls;
    }
    private static final class Walker {
        final Map<String,Map<String,Object>> controls;final FrozenWordValues values;final Result result;final boolean validation;
        int touched;
        Walker(Map<String,Map<String,Object>> controls,FrozenWordValues values,Result result,boolean validation){this.controls=controls;this.values=values;this.result=result;this.validation=validation;}
        void walk(Element node,Deque<Frame> stack){
            String local=node.getLocalName();
            if(!W.equals(node.getNamespaceURI())){for(var child:WordProgramXml.children(node))walk(child,stack);return;}
            boolean flow=Set.of("body","hdr","ftr","tc").contains(local);
            if(flow){if(!stack.isEmpty())fail("조건이 본문·표 셀·머리글 영역을 가로지릅니다.");stack=new ArrayDeque<>();}
            if(local.equals("tbl")&&!stack.isEmpty())fail("여러 문단 조건이 표를 가로지릅니다. 표 밖에서 조건을 닫으세요.");
            if(Set.of("pPr","rPr","tblPr","tcPr").contains(local))return;
            if(local.equals("p")&&node.getElementsByTagNameNS(W,"sectPr").getLength()>0&&!stack.isEmpty())fail("조건이 Word 구역 경계를 가로지릅니다.");
            if(local.equals("sdt")){
                var control=controls.get(WordProgramXml.tag(node));
                if(control!=null){handle(node,control,stack);return;}
            }
            // Inline content can be removed as a whole; flow containers must still be traversed to find endif.
            if(!validation&&!active(stack)&&Set.of("r","sdt","hyperlink").contains(local)&&!containsDirective(node)){
                skipBindings(node);node.getParentNode().removeChild(node);touched++;return;
            }
            int before=touched;
            for(var child:new ArrayList<>(WordProgramXml.children(node)))walk(child,stack);
            if(local.equals("p")&&node.getElementsByTagNameNS(W,"sectPr").getLength()>0&&!stack.isEmpty())fail("조건이 Word 구역 경계를 가로지릅니다.");
            if(flow&&!stack.isEmpty())fail("{%endif %}가 없거나 조건 범위가 잘못되었습니다.");
            if(!validation&&local.equals("p")&&touched>before&&noInk(node)&&node.getElementsByTagNameNS(W,"sectPr").getLength()==0){
                var parent=node.getParentNode();parent.removeChild(node);
                if(parent instanceof Element p&&p.getLocalName().equals("tc")&&WordProgramXml.children(p).stream().noneMatch(e->e.getLocalName().equals("p")))p.appendChild(p.getOwnerDocument().createElementNS(W,"w:p"));
            }
        }
        void handle(Element node,Map<String,Object> b,Deque<Frame> stack){
            String kind=str(b.get("directiveKind")),field=str(b.get("fieldId")),expected=str(b.get("expectedValue"));Frame frame;
            String state="VALUE",message="";boolean keep=false;
            if(kind.equals("CONDITION_IF")){
                if(stack.size()>=MAX_DEPTH)fail("조건 중첩은 16단계 이내로 작성하세요.");
                frame=new Frame(field,active(stack));stack.push(frame);
            }else{
                if(stack.isEmpty())fail("{%if ...%} 없이 elseif 또는 endif를 사용할 수 없습니다.");frame=stack.peek();
                if(!field.equals(frame.field))fail("같은 조건 묶음은 동일한 분석 구분 Field ID를 사용해야 합니다.");
            }
            if(kind.equals("CONDITION_END")){
                if(!validation&&frame.parent&&!frame.matched&&!frame.blocked){state="BLOCKED";message="분석 구분에 맞는 조건이 없습니다.";keep=true;}
                stack.pop();
            }else{
                if(!frame.seen.add(expected))fail("한 조건 묶음에 같은 비교값을 중복 작성할 수 없습니다.");
                if(!validation){
                    if(!frame.parent||frame.matched||frame.blocked){frame.active=false;state="SKIPPED";}
                    else{
                        var value=values.analysisDivision();
                        if(!value.state().equals("VALUE")){frame.blocked=true;frame.active=false;state=value.state();message="분석 구분 코드를 선택하고 입력 기준을 다시 생성하세요.";keep=true;}
                        else{frame.active=expected.equals(value.text());frame.matched=frame.active;}
                    }
                }
            }
            if(!validation){
                result.cells().add(new TemplateV071WordRenderer.Cell(str(b.get("occurrenceId")),str(b.get("fieldKey")),str(b.get("readAdapterId")),state,"",message));
                if(keep)WordProgramXml.plain(WordProgramXml.content(node),"[분석 구분 확인 필요]");else node.getParentNode().removeChild(node);
                touched++;
            }
        }
        boolean containsDirective(Element node){for(var sdt:descendants(node,"sdt"))if(controls.containsKey(WordProgramXml.tag(sdt)))return true;return false;}
        void skipBindings(Element node){
            if(node.getLocalName().equals("sdt")&&WordProgramXml.tag(node).startsWith("bda.binding."))result.skippedTags().add(WordProgramXml.tag(node));
            for(var e:descendants(node,"sdt"))if(WordProgramXml.tag(e).startsWith("bda.binding."))result.skippedTags().add(WordProgramXml.tag(e));
        }
    }
    private static List<Element> descendants(Element node,String name){var list=new ArrayList<Element>();var nodes=node.getElementsByTagNameNS(W,name);for(int n=0;n<nodes.getLength();n++)list.add((Element)nodes.item(n));return list;}
    private static boolean active(Deque<Frame> stack){return stack.isEmpty()||stack.peek().active;}
    private static boolean noInk(Element p){return WordProgramXml.text(p).isBlank()&&p.getElementsByTagNameNS(W,"drawing").getLength()==0&&p.getElementsByTagNameNS(W,"pict").getLength()==0&&p.getElementsByTagNameNS(W,"fldChar").getLength()==0;}
    private static void fail(String text){throw new IllegalArgumentException("TEMPLATE_CONDITION_INVALID: "+text);}
}
