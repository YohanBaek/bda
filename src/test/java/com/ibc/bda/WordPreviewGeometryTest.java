package com.ibc.bda;

import com.ibc.bda.document.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.interactive.action.PDActionURI;
import org.apache.pdfbox.pdmodel.interactive.annotation.PDAnnotationLink;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class WordPreviewGeometryTest {
 @TempDir Path temp;
 org.w3c.dom.Document parse(byte[] bytes)throws Exception{var f=javax.xml.parsers.DocumentBuilderFactory.newInstance();f.setNamespaceAware(true);f.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);return f.newDocumentBuilder().parse(new java.io.ByteArrayInputStream(bytes));}
 final String key="a".repeat(64),prefix="https://bda-preview.invalid/test/";
 WordPreviewLinks.Prepared prepared(List<Map<String,Object>> targets){return new WordPreviewLinks.Prepared(new byte[0],prefix,targets);}
 void link(PDPage p,String uri,PDRectangle rect,float[] quad)throws Exception{var link=new PDAnnotationLink();link.setRectangle(rect);if(quad!=null)link.setQuadPoints(quad);var action=new PDActionURI();action.setURI(uri);link.setAction(action);p.getAnnotations().add(link);}
 Path pdf(int rotation,boolean unknown)throws Exception{Path file=temp.resolve("test.pdf");try(var doc=new PDDocument()){for(int i=0;i<2;i++){var p=new PDPage(new PDRectangle(200,300));p.setCropBox(new PDRectangle(10,20,100,200));p.setRotation(rotation);doc.addPage(p);link(p,prefix+(unknown?"b".repeat(64):key),new PDRectangle(20,180,30,20),null);link(p,"https://example.test/normal",new PDRectangle(20,100,20,10),null);}doc.save(file.toFile());}return file;}
 @Test void repeatedHeaderKeepsTruePageRegionsAndRemovesOnlyTemporaryLinks()throws Exception{
  var result=new WordPreviewPdf().read(pdf(0,false),prepared(List.of(Map.of("targetKey",key))),2,n->{});
  assertEquals(2,result.pages().size());assertEquals(2,result.boxes().size());assertEquals(List.of(0,1),result.boxes().stream().map(WordPreviewPdf.Box::page).toList());var b=result.boxes().get(0);assertEquals(.1,b.x(),1e-6);assertEquals(.1,b.y(),1e-6);assertEquals(.3,b.width(),1e-6);assertEquals(.1,b.height(),1e-6);
  try(var clean=Loader.loadPDF(result.pdf())){assertEquals(1,clean.getPage(0).getAnnotations().size());assertEquals("https://example.test/normal",((PDActionURI)((PDAnnotationLink)clean.getPage(0).getAnnotations().get(0)).getAction()).getURI());}
 }
 @Test void rotatedCroppedPagesUseDisplayedCoordinateSystem()throws Exception{
  var expected=Map.of(90,new double[]{.8,.1,.1,.3},180,new double[]{.6,.8,.3,.1},270,new double[]{.1,.6,.1,.3});
  for(int r:List.of(90,180,270)){var result=new WordPreviewPdf().read(pdf(r,false),prepared(List.of(Map.of("targetKey",key))),2,n->{});var b=result.boxes().get(0);var e=expected.get(r);assertEquals(e[0],b.x(),1e-6);assertEquals(e[1],b.y(),1e-6);assertEquals(e[2],b.width(),1e-6);assertEquals(e[3],b.height(),1e-6);assertTrue(result.pages().get(0).width()>0);}
 }
 @Test void wrappedQuadRegionsAndRepeatGroupAreBothSelectable()throws Exception{
  Path file=temp.resolve("quads.pdf");try(var doc=new PDDocument()){var p=new PDPage(new PDRectangle(200,300));doc.addPage(p);link(p,prefix+key,new PDRectangle(20,180,60,30),new float[]{20,210,80,210,20,200,80,200,20,190,50,190,20,180,50,180});doc.save(file.toFile());}
  String group="c".repeat(64);var result=new WordPreviewPdf().read(file,prepared(List.of(Map.of("targetKey",key),Map.of("targetKey",group,"relatedTargets",List.of(key)))),1,n->{});assertEquals(4,result.boxes().size());assertEquals(2,result.boxes().stream().filter(b->b.targetKey().equals(group)).count());
 }
 @Test void malformedOrUnownedRegionsNeverBecomeTrustedCoordinates()throws Exception{
  assertThrows(IllegalArgumentException.class,()->new WordPreviewPdf().read(pdf(0,true),prepared(List.of(Map.of("targetKey",key))),2,n->{}));
  assertThrows(IllegalArgumentException.class,()->new WordPreviewPdf().read(pdf(0,false),prepared(List.of(Map.of("targetKey",key))),99,n->{}));
 }
 @Test void sourceLinksPreserveSplitRunsStylesAndIndependentSameTextOccurrences()throws Exception{
  var i=new DocxInspector();var o=new DocxOutlineExtractor(i);var source=new WordProgramSource(i,o,new DocxMarkerInventory(i,o,new DocxCommentInventory(i)));var parts=AnalysisConditionTest.unzip(DocumentAutomationTest.docx("023_05",false,"_TocPreview"));String xml=new String(parts.get("word/document.xml"),StandardCharsets.UTF_8).replace("<w:body>","<w:body><w:p><w:r><w:rPr><w:b/><w:color w:val='FF0000'/></w:rPr><w:t>$$project.</w:t></w:r><w:r><w:t>study_no$$</w:t></w:r></w:p>"+DocumentAutomationTest.paragraph("$$[성명]$$")+DocumentAutomationTest.paragraph("$$[성명]$$"));parts.put("word/document.xml",xml.getBytes(StandardCharsets.UTF_8));byte[] original=DocxMarkerInventoryTest.zip(parts),before=original.clone();var result=new WordPreviewLinks(i,source).source(original);assertArrayEquals(before,original);var rendered=parse(AnalysisConditionTest.unzip(result.bytes()).get("word/document.xml"));var input=parse(parts.get("word/document.xml"));assertEquals(input.getDocumentElement().getTextContent(),rendered.getDocumentElement().getTextContent());assertEquals(1,rendered.getElementsByTagNameNS("http://schemas.openxmlformats.org/wordprocessingml/2006/main","b").getLength());assertEquals(3,result.targets().size());assertEquals(3,result.targets().stream().map(t->t.get("targetKey")).distinct().count());assertTrue(result.targets().stream().allMatch(t->((Number)t.get("previewPieces")).intValue()>0));
 }
}
