package com.ibc.bda.database;
import com.ibc.bda.document.*;import java.nio.file.*;import tools.jackson.databind.json.JsonMapper;
/** Local read-only source inspection. Never connects to a database or activates a template. */
public class TemplateMarkerInspectMain {
 public static void main(String[]args)throws Exception{if(args.length!=2)throw new IllegalArgumentException("Expected source DOCX and report JSON paths");var inspector=new DocxInspector();var report=new DocxMarkerInventory(inspector,new DocxOutlineExtractor(inspector),new DocxCommentInventory(inspector)).inspect(Files.readAllBytes(Path.of(args[0])));Files.writeString(Path.of(args[1]),JsonMapper.builder().build().writerWithDefaultPrettyPrinter().writeValueAsString(report));System.out.println("DOCX marker inventory: total="+report.get("totalMarkers")+"; phase="+report.get("phaseMarkerCount")+"; comments="+report.get("phaseComments")+"; source hash="+report.get("templateHash"));}
}
