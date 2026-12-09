package com.ibc.bda.document;

import java.io.*;
import java.nio.*;
import java.nio.charset.*;
import java.util.*;
import java.util.zip.*;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFCell;
import org.apache.poi.poifs.filesystem.*;
import org.apache.poi.common.usermodel.HyperlinkType;
import org.apache.poi.hssf.record.BOFRecord;
import org.apache.poi.hssf.record.SupBookRecord;
import org.apache.poi.hssf.record.RecordInputStream;
import org.apache.poi.hssf.record.FilePassRecord;

/** Typed, bounded inventory only. No formula evaluation, link following or source rewrite. */
public final class ReportWorkbookReader {
 public static final String VERSION="RESULT_TYPED_CELLS_v1_POI6";
 public static final int MAX_FILE=2*1024*1024,MAX_CELLS=120000,MAX_ROWS=20000,MAX_COLS=128;
 private static final java.util.concurrent.Semaphore PARSER=new java.util.concurrent.Semaphore(1);
 private final DocxInspector xml=new DocxInspector();
 public Map<String,Object> read(String filename,byte[] bytes){
  if(!PARSER.tryAcquire())bad("다른 결과 원본을 읽고 있습니다. 잠시 후 다시 등록하세요.");
  try{return inspect(filename,bytes);}finally{PARSER.release();}
 }
 private Map<String,Object> inspect(String filename,byte[] bytes){
  if(bytes.length==0||bytes.length>MAX_FILE)bad("결과 파일은 2MB 이하로 선택하세요.");String ext=filename.substring(filename.lastIndexOf('.')+1).toLowerCase(Locale.ROOT);
  if(ext.equals("csv"))return csv(bytes);
  if(!Set.of("xlsx","xls").contains(ext))bad("XLSX, XLS 또는 UTF-8 CSV 파일을 선택하세요.");
  try{
   if(ext.equals("xlsx"))zipCheck(bytes);else oleCheck(bytes);
   try(Workbook workbook=WorkbookFactory.create(new ByteArrayInputStream(bytes))){
    if(workbook.getNumberOfSheets()==0||workbook.getNumberOfSheets()>64)bad("시트는 1~64개여야 합니다.");
    var sheets=new ArrayList<Map<String,Object>>();int total=0,formulas=0;long textBudget=0;
    for(Sheet sheet:workbook){if(sheet.getLastRowNum()>=MAX_ROWS)bad("시트 행 범위는 20,000행 이하로 제한합니다.");var cells=new ArrayList<Map<String,Object>>();int cols=0;
     for(Row row:sheet){if(row.getLastCellNum()>MAX_COLS)bad("시트 열 범위는 128열 이하로 제한합니다.");cols=Math.max(cols,row.getLastCellNum());for(Cell cell:row){if(++total>MAX_CELLS)bad("결과 파일의 셀 수 제한을 초과했습니다.");var link=cell.getHyperlink();if(link!=null&&link.getType()!=HyperlinkType.DOCUMENT)bad("외부 링크가 포함된 Excel은 결과 원천으로 등록할 수 없습니다.");var typed=cell(cell);for(String key:List.of("value","formula","cachedValue"))textBudget+=Objects.toString(typed.get(key),"").length();if(textBudget>4*1024*1024)bad("펼쳐진 셀 내용의 한도를 초과했습니다.");if("FORMULA".equals(typed.get("kind")))formulas++;if(!"BLANK".equals(typed.get("kind")))cells.add(typed);}}
     sheets.add(Map.of("name",sheet.getSheetName(),"rows",sheet.getLastRowNum()+1,"cols",Math.max(0,cols),"hidden",workbook.isSheetHidden(workbook.getSheetIndex(sheet))||workbook.isSheetVeryHidden(workbook.getSheetIndex(sheet)),"cells",cells));
    }
    return Map.of("parserVersion",VERSION,"fileKind",ext.toUpperCase(Locale.ROOT),"sheets",sheets,"cellCount",total,"formulaCount",formulas,"formulasEvaluated",false);
   }
  }catch(IllegalArgumentException e){throw e;}catch(Exception e){throw new IllegalArgumentException("결과 파일을 안전하게 읽지 못했습니다. 암호·손상·지원 형식을 확인하세요.");}
 }
 private Map<String,Object> cell(Cell c){var result=new LinkedHashMap<String,Object>();result.put("row",c.getRowIndex()+1);result.put("col",c.getColumnIndex()+1);result.put("address",c.getAddress().formatAsString());CellType kind=c.getCellType();result.put("kind",kind.name());
  if(kind==CellType.FORMULA){result.put("formula",bounded(c.getCellFormula()));result.put("cachedKind",c.getCachedFormulaResultType().name());result.put("cachedValue",scalar(c,c.getCachedFormulaResultType()));result.put("value","");}
  else{result.put("value",scalar(c,kind));if(kind==CellType.NUMERIC){result.put("rawNumber",c instanceof XSSFCell x?Objects.toString(x.getRawValue(),""):Double.toString(c.getNumericCellValue()));if(DateUtil.isCellDateFormatted(c)){result.put("kind","DATE");result.put("value",c.getLocalDateTimeCellValue().toString());}}}
  return result;
 }
 private String scalar(Cell c,CellType type){return bounded(switch(type){case STRING->c.getRichStringCellValue().getString();case NUMERIC->c instanceof XSSFCell x?Objects.toString(x.getRawValue(),""):Double.toString(c.getNumericCellValue());case BOOLEAN->Boolean.toString(c.getBooleanCellValue());case ERROR->FormulaError.forInt(c.getErrorCellValue()).getString();default->"";});}
 private String bounded(String s){if(s.length()>4000||s.codePoints().anyMatch(c->!(c==9||c==10||c==13||c>=32&&c<=0xd7ff||c>=0xe000&&c<=0xfffd||c>=0x10000&&c<=0x10ffff)))bad("셀의 길이·제어문자를 확인하세요.");return s;}
 private void zipCheck(byte[] bytes)throws IOException{
  int expanded=0,entries=0;var names=new HashSet<String>();boolean content=false;
  try(var zip=new ZipInputStream(new ByteArrayInputStream(bytes))){for(ZipEntry e;(e=zip.getNextEntry())!=null;){String name=e.getName();if(e.isDirectory())continue;if(++entries>2000||name.startsWith("/")||name.contains("\\")||Arrays.asList(name.split("/")).contains("..")||!names.add(name))bad("Excel ZIP 경로·중복 항목을 확인하세요.");var out=new ByteArrayOutputStream();byte[] buffer=new byte[8192];for(int n;(n=zip.read(buffer))!=-1;){expanded+=n;if(expanded>16*1024*1024||out.size()+n>8*1024*1024)bad("Excel 압축 해제 한도를 초과했습니다.");out.write(buffer,0,n);}byte[] part=out.toByteArray();String lower=name.toLowerCase(Locale.ROOT);if(lower.contains("vbaproject")||lower.contains("embeddings/")||lower.contains("externallinks/")||lower.contains("activex/")||lower.contains("macrosheets/"))bad("매크로·외부 통합문서·삽입 개체가 포함된 Excel은 사용할 수 없습니다.");if(name.endsWith(".xml")||name.endsWith(".rels")){var dom=xml.parse(part);if(name.equals("[Content_Types].xml")){String types=new String(part,StandardCharsets.UTF_8);if(!types.contains("spreadsheetml.sheet.main+xml")||(types.toLowerCase(Locale.ROOT).contains("macroenabled")||types.toLowerCase(Locale.ROOT).contains("macrosheet")))bad("일반 XLSX 통합문서만 지원합니다.");content=true;}if(name.endsWith(".rels")){var rels=dom.getElementsByTagNameNS("*","Relationship");for(int i=0;i<rels.getLength();i++)if("External".equalsIgnoreCase(((org.w3c.dom.Element)rels.item(i)).getAttribute("TargetMode")))bad("외부 참조가 포함된 Excel은 사용할 수 없습니다.");}}}}
  if(!content)bad("XLSX 파일 구조를 확인하세요.");
 }
 private void oleCheck(byte[] bytes)throws IOException{try(var fs=new POIFSFileSystem(new ByteArrayInputStream(bytes))){var root=fs.getRoot();if(!root.hasEntry("Workbook")&&!root.hasEntry("Book"))bad("일반 XLS 통합문서만 지원합니다.");walk(root,0);try(var stream=root.createDocumentInputStream(root.hasEntry("Workbook")?"Workbook":"Book")){var records=new RecordInputStream(stream);int count=0;while(records.hasNextRecord()){if(++count>200000)bad("XLS 레코드 수 제한을 초과했습니다.");records.nextRecord();if(records.getSid()==FilePassRecord.sid)bad("암호화된 XLS는 사용할 수 없습니다.");if(records.getSid()==BOFRecord.sid){var bof=new BOFRecord(records);if(bof.getType()==BOFRecord.TYPE_EXCEL_4_MACRO||bof.getType()==BOFRecord.TYPE_VB_MODULE)bad("매크로 시트가 포함된 XLS는 사용할 수 없습니다.");}else if(records.getSid()==SupBookRecord.sid){var refs=new SupBookRecord(records);if(refs.isExternalReferences()||refs.isAddInFunctions())bad("외부 통합문서·추가 기능 참조가 있는 XLS는 사용할 수 없습니다.");}else records.readRemainder();}}}}
 private void walk(DirectoryEntry dir,int depth){if(depth>8)bad("XLS 개체 중첩 한도를 초과했습니다.");for(Entry e:dir){String name=e.getName().toLowerCase(Locale.ROOT);if(name.contains("vba")||name.contains("objectpool")||name.startsWith("mbd")||name.contains("encryptedpackage")||name.contains("ole10native"))bad("암호·매크로·삽입 개체가 포함된 XLS는 사용할 수 없습니다.");if(e instanceof DirectoryEntry child)walk(child,depth+1);}}
 private Map<String,Object> csv(byte[] bytes){
  String text;try{text=StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString();}catch(CharacterCodingException e){throw new IllegalArgumentException("CSV는 UTF-8 형식으로 저장하세요.");}if(text.startsWith("\ufeff"))text=text.substring(1);
  var rows=new ArrayList<List<String>>();var row=new ArrayList<String>();var value=new StringBuilder();boolean quoted=false,closed=false;
  for(int i=0;i<text.length();i++){char c=text.charAt(i);if(quoted){if(c=='"'){if(i+1<text.length()&&text.charAt(i+1)=='"'){value.append('"');i++;}else{quoted=false;closed=true;}}else value.append(c);}else if(c=='"'&&value.length()==0&&!closed)quoted=true;else if(c==','||c=='\n'||c=='\r'){row.add(bounded(value.toString()));value.setLength(0);closed=false;if(row.size()>MAX_COLS)bad("CSV 열 수 제한을 초과했습니다.");if(c!=','){rows.add(row);row=new ArrayList<>();if(c=='\r'&&i+1<text.length()&&text.charAt(i+1)=='\n')i++;if(rows.size()>MAX_ROWS)bad("CSV 행 수 제한을 초과했습니다.");}}else{if(closed)bad("CSV 따옴표 구분을 확인하세요.");value.append(c);}if(value.length()>4000)bad("CSV 셀 길이 제한을 초과했습니다.");}
  if(quoted)bad("CSV 따옴표가 닫히지 않았습니다.");if(value.length()>0||!row.isEmpty()){row.add(bounded(value.toString()));rows.add(row);}
  var cells=new ArrayList<Map<String,Object>>();for(int r=0;r<rows.size();r++)for(int c=0;c<rows.get(r).size();c++){if(c>=MAX_COLS)bad("CSV 열 수 제한을 초과했습니다.");String v=rows.get(r).get(c);if(!v.isEmpty())cells.add(Map.of("row",r+1,"col",c+1,"address",address(r+1,c+1),"kind","STRING","value",v));if(cells.size()>MAX_CELLS)bad("CSV 셀 수 제한을 초과했습니다.");}
  return Map.of("parserVersion",VERSION,"fileKind","CSV","sheets",List.of(Map.of("name","CSV","rows",rows.size(),"cols",rows.stream().mapToInt(List::size).max().orElse(0),"hidden",false,"cells",cells)),"cellCount",cells.size(),"formulaCount",0,"formulasEvaluated",false);
 }
 public static String address(int row,int col){String name="";while(col>0){col--;name=(char)('A'+col%26)+name;col/=26;}return name+row;}
 public static int column(String name){if(!name.matches("[A-Z]{1,3}"))bad("열 이름은 A, B와 같이 입력하세요.");int n=0;for(char c:name.toCharArray())n=n*26+c-'A'+1;if(n>MAX_COLS)bad("128열 이내의 열을 선택하세요.");return n;}
 private static void bad(String s){throw new IllegalArgumentException(s);}
}
