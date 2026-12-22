package com.ibc.bda.document;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.regex.Pattern;
import java.util.zip.*;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.springframework.stereotype.Component;
import org.w3c.dom.*;

/** Read-only OOXML inspection. Never renders, executes fields, follows links, or rewrites the original. */
@Component
public class DocxInspector {
    public static final int MAX_FILE=2*1024*1024, MAX_EXPANDED=16*1024*1024;
    private static final String W="http://schemas.openxmlformats.org/wordprocessingml/2006/main";
    private static final Pattern TOKEN=Pattern.compile("Analyte|Draft\\d*|TBD|yyyy[/.-]mm[/.-]dd|\\[[^]\\r\\n]{0,100}]|\\*{3,}",Pattern.CASE_INSENSITIVE);
    public record Inspection(Map<String,Object> summary,List<Map<String,Object>> paragraphs,List<Map<String,Object>> assets) {}
    public static String hash(byte[] bytes) {
        try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));}
        catch(Exception e){throw new IllegalStateException(e);}
    }
    public Inspection inspect(byte[] bytes) {
        if(bytes.length==0||bytes.length>MAX_FILE)throw new IllegalArgumentException("DOCX는 2MB 이하로 등록하세요.");
        var parts=new LinkedHashMap<String,byte[]>();int expanded=0;
        try(var zip=new ZipInputStream(new ByteArrayInputStream(bytes),StandardCharsets.UTF_8)) {
            for(ZipEntry e;(e=zip.getNextEntry())!=null;) {
                String n=e.getName();
                if(parts.size()>=512||n.length()>250||n.contains("\\")||n.startsWith("/")||Arrays.asList(n.split("/")).contains("..")||parts.containsKey(n))throw new IllegalArgumentException("안전하지 않은 DOCX 패키지입니다.");
                if(e.isDirectory())continue;
                if(n.toLowerCase(Locale.ROOT).matches(".*(vbaproject|activex|embeddings).*"))throw new IllegalArgumentException("실행/삽입 개체가 포함된 파일은 등록할 수 없습니다.");
                byte[] data=zip.readNBytes(8*1024*1024+1);expanded+=data.length;
                if(data.length>8*1024*1024||expanded>MAX_EXPANDED||expanded>bytes.length*200L)throw new IllegalArgumentException("DOCX 압축 해제 한도를 초과했습니다.");
                parts.put(n,data);
            }
        }catch(IOException e){throw new IllegalArgumentException("DOCX 압축 파일을 읽을 수 없습니다.");}
        if(!parts.keySet().containsAll(Set.of("[Content_Types].xml","_rels/.rels","word/document.xml")))throw new IllegalArgumentException("Word DOCX 필수 부품이 없습니다.");
        var paragraphs=new ArrayList<Map<String,Object>>();var assets=new ArrayList<Map<String,Object>>();
        int bodyTables=0,allTables=0,sections=0,headers=0,footers=0,tokens=0,sdt=0,bookmarks=0,externalHyperlinks=0,unsafeHyperlinks=0;
        var fieldCodes=new TreeSet<String>();var metadata=new StringBuilder();var footerMetadata=new StringBuilder();
        for(var part:parts.entrySet()) {
            String name=part.getKey();
            if(name.endsWith(".xml")||name.endsWith(".rels")) {
                Document dom=parse(part.getValue());
                if(name.equals("[Content_Types].xml")) {
                    String types=new String(part.getValue(),StandardCharsets.UTF_8);
                    if(!types.contains("application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml")||types.toLowerCase(Locale.ROOT).contains("macroenabled"))throw new IllegalArgumentException("일반 DOCX 양식만 지원합니다.");
                }
                if(name.endsWith(".rels")) {
                    NodeList rs=dom.getElementsByTagNameNS("*","Relationship");
                    for(int i=0;i<rs.getLength();i++){
                        Element relation=(Element)rs.item(i);
                        if("External".equalsIgnoreCase(relation.getAttribute("TargetMode"))){
                            // Preserve originals with file hyperlinks in quarantine. No link is ever dereferenced.
                            String type=relation.getAttribute("Type"),target=relation.getAttribute("Target");boolean safe=false,quarantine=false;
                            if(type.equals("http://schemas.openxmlformats.org/officeDocument/2006/relationships/hyperlink")){
                                try{var uri=java.net.URI.create(target);safe=Set.of("http","https").contains(uri.getScheme())&&uri.getHost()!=null&&uri.getUserInfo()==null;quarantine="file".equalsIgnoreCase(uri.getScheme());}catch(IllegalArgumentException ignored){}
                                // Word also writes file: targets with backslashes that are not valid RFC URIs.
                                if(target.regionMatches(true,0,"file:",0,5)||target.startsWith("\\\\"))quarantine=true;
                            }
                            if(!safe&&!quarantine)throw new IllegalArgumentException("외부 이미지·파일·실행 참조가 포함된 DOCX는 등록할 수 없습니다.");externalHyperlinks++;if(quarantine)unsafeHyperlinks++;
                        }
                    }
                }
                if(name.matches("word/(document|header[^/]*|footer[^/]*)\\.xml")) {
                    boolean body=name.equals("word/document.xml");if(name.startsWith("word/header"))headers++;if(name.startsWith("word/footer"))footers++;
                    if(body){allTables=dom.getElementsByTagNameNS(W,"tbl").getLength();sections=dom.getElementsByTagNameNS(W,"sectPr").getLength();
                        NodeList bs=dom.getElementsByTagNameNS(W,"body");if(bs.getLength()!=1)throw new IllegalArgumentException("본문 구조를 확인하세요.");
                        for(Node n=bs.item(0).getFirstChild();n!=null;n=n.getNextSibling())if(n instanceof Element el&&W.equals(el.getNamespaceURI())&&"tbl".equals(el.getLocalName()))bodyTables++;
                    }
                    sdt+=dom.getElementsByTagNameNS(W,"sdt").getLength();bookmarks+=dom.getElementsByTagNameNS(W,"bookmarkStart").getLength();
                    collectFields(dom,fieldCodes);
                    NodeList simple=dom.getElementsByTagNameNS(W,"fldSimple");for(int i=0;i<simple.getLength();i++)fieldCodes.add(((Element)simple.item(i)).getAttributeNS(W,"instr").trim());
                    NodeList ps=dom.getElementsByTagNameNS(W,"p");
                    for(int i=0;i<ps.getLength();i++) {
                        String text=text((Element)ps.item(i));if(text.isBlank())continue;
                        metadata.append(text).append('\n');if(name.startsWith("word/footer"))footerMetadata.append(text).append('\n');var matcher=TOKEN.matcher(text);var found=new ArrayList<String>();while(matcher.find()){tokens++;if(found.size()<8)found.add(matcher.group());}
                        if(paragraphs.size()<240)paragraphs.add(Map.of("part",name,"paragraph",i,"text",text.substring(0,Math.min(500,text.length())),"tokens",found));
                    }
                }
            }else if(name.startsWith("word/media/"))assets.add(Map.of("part",name,"sha256",hash(part.getValue()),"bytes",part.getValue().length));
        }
        for(String field:fieldCodes)if(field.matches("(?is)^\\s*(DDEAUTO|DDE|INCLUDETEXT|INCLUDEPICTURE|LINK|DATABASE|MACROBUTTON)\\b.*"))throw new IllegalArgumentException("실행 또는 외부 내용 참조 Word 필드가 포함되어 있습니다.");
        var summary=new LinkedHashMap<String,Object>();summary.put("bodyTables",bodyTables);summary.put("allTables",allTables);summary.put("sections",sections);
        summary.put("headers",headers);summary.put("footers",footers);summary.put("sdtCount",sdt);summary.put("bookmarkCount",bookmarks);summary.put("candidateTokenOccurrences",tokens);
        summary.put("fieldCodes",fieldCodes);summary.put("images",assets.size());summary.put("expandedBytes",expanded);summary.put("externalHyperlinks",externalHyperlinks);summary.put("unsafeHyperlinks",unsafeHyperlinks);
        var forms=new TreeSet<String>();var formMatcher=Pattern.compile("BPF/ANA/D/[0-9]{3}_[0-9]{2}").matcher(metadata);while(formMatcher.find())forms.add(formMatcher.group());
        var dates=effectiveDates(footerMetadata.toString());if(dates.isEmpty())dates=effectiveDates(metadata.toString());
        summary.put("formNumbers",forms);summary.put("effectiveDates",dates);summary.put("effectiveDateObserved",!dates.isEmpty());
        summary.put("paragraphsTruncated",paragraphs.size()>=240);
        return new Inspection(summary,paragraphs,assets);
    }
    /** Labeled effective dates or a form/date metadata line; ordinary study/analysis dates are not metadata. */
    private static SortedSet<String> effectiveDates(String text){
        String date="(?<![0-9])([0-9]{4})\\s*(?:[/.-]|년)\\s*([0-9]{1,2})\\s*(?:[/.-]|월)\\s*([0-9]{1,2})(?:\\s*일)?(?![0-9])";
        var result=new TreeSet<String>();
        for(String prefix:List.of("(?:Effective\\s*Date|발효일|시행일)\\s*[:：]?\\s*","BPF/ANA/D/[0-9]{3}_[0-9]{2}[ \\t]+")){
            var matcher=Pattern.compile(prefix+date,Pattern.CASE_INSENSITIVE).matcher(text);
            while(matcher.find())try{int year=Integer.parseInt(matcher.group(1));if(year>0)result.add(java.time.LocalDate.of(year,Integer.parseInt(matcher.group(2)),Integer.parseInt(matcher.group(3))).toString());}catch(java.time.DateTimeException ignored){}
        }
        return result;
    }
    Document parse(byte[] bytes) {
        try {
            var factory=DocumentBuilderFactory.newInstance();factory.setNamespaceAware(true);factory.setXIncludeAware(false);factory.setExpandEntityReferences(false);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities",false);factory.setFeature("http://xml.org/sax/features/external-parameter-entities",false);
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING,true);factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD,"");factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA,"");
            var builder=factory.newDocumentBuilder();builder.setErrorHandler(new org.xml.sax.helpers.DefaultHandler(){@Override public void fatalError(org.xml.sax.SAXParseException e)throws org.xml.sax.SAXException{throw e;}});
            return builder.parse(new ByteArrayInputStream(bytes));
        }catch(Exception e){throw new IllegalArgumentException("XML 구조가 올바르지 않거나 금지된 DTD/외부 엔티티가 있습니다.");}
    }
    private String text(Element element) {
        var out=new StringBuilder();NodeList ts=element.getElementsByTagNameNS(W,"t");for(int i=0;i<ts.getLength();i++)out.append(ts.item(i).getTextContent());return out.toString();
    }
    private void collectFields(Document dom,Set<String> fields){
        var stack=new ArrayDeque<StringBuilder>();NodeList nodes=dom.getElementsByTagNameNS(W,"*");
        for(int i=0;i<nodes.getLength();i++){
            Element n=(Element)nodes.item(i);String local=n.getLocalName();
            if(local.equals("fldChar")){
                String type=n.getAttributeNS(W,"fldCharType");if(type.equals("begin"))stack.push(new StringBuilder());
                else if(type.equals("end")&&!stack.isEmpty())fields.add(stack.pop().toString().trim());
            }else if(local.equals("instrText")){if(stack.isEmpty())fields.add(n.getTextContent().trim());else stack.peek().append(n.getTextContent());}
        }
        while(!stack.isEmpty())fields.add(stack.pop().toString().trim());
    }
}
