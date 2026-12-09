package com.ibc.bda.document;

import static com.ibc.bda.document.PlanSourceService.*;
import java.math.BigDecimal;
import java.util.*;

/** Explicit profile only; no header inference, formula evaluation, conversion or acceptance calculation. */
public final class ReportDatasetValidator {
 public static final List<String> COLUMNS=List.of("batch_id","sample_id","validation_item","qc_level","repeat_no","nominal_value","measured_value","unit","qualifier");
 public static final Map<String,String> LABELS=Map.of("batch_id","배치 식별자","sample_id","시료 식별자","validation_item","검증 항목","qc_level","QC 수준","repeat_no","반복 차수","nominal_value","명목 농도","measured_value","측정 농도","unit","농도 단위","qualifier","결과 구분");
 public Map<String,Object> validate(Map<String,Object> inventory,Map<String,Object> profile,String studyNo,List<Map<String,Object>> units){
  var errors=new ArrayList<String>();var result=new ArrayList<Map<String,Object>>();String kind=str(profile.get("kind"));
  var info=indexed(sheet(inventory,str(profile.get("studySheet"))));var study=cell(info,str(profile.get("studyCell")));if(!literal(study)||!studyNo.equals(str(study.get("value")).trim()))errors.add("과제번호 원본 셀이 현재 MV의 과제번호와 일치하지 않습니다.");
  var data=indexed(sheet(inventory,str(profile.get("sheet"))));int[] area=range(str(profile.get("range")));int first=area[0],left=area[1],last=area[2],right=area[3];
  if((last-first+1L)*(right-left+1)>20000)throw new IllegalArgumentException("선택 영역은 20,000셀 이하로 지정하세요.");
  if(kind.equals("SCALAR_TEXT_V1")){
   if(first!=last||left!=right)errors.add("문자 결과는 원본의 한 셀만 연결하세요.");var value=cell(data,ReportWorkbookReader.address(first,left));if(!literal(value)||str(value.get("value")).isBlank())errors.add("문자 결과는 수식·오류·빈 셀을 사용할 수 없습니다.");
   return Map.of("kind",kind,"rows",result,"scalar",errors.isEmpty()?str(value.get("value")):"","issues",errors,"sourceStudyNo",str(study.get("value")),"calculated",false);
  }
  if(!kind.equals("OBSERVATIONS_V1"))throw new IllegalArgumentException("데이터 검사 유형을 확인하세요.");if(last-first+1>2000)throw new IllegalArgumentException("결과 행은 2,000행 이하로 지정하세요.");
  var column=map(profile.get("columns"));var indices=new LinkedHashMap<String,Integer>();for(String key:COLUMNS){String name=str(column.get(key));if(name.isBlank()&&Set.of("qc_level","qualifier").contains(key))continue;int n=ReportWorkbookReader.column(name);if(n<left||n>right)throw new IllegalArgumentException("연결 열이 선택 영역 밖에 있습니다: "+key);if(indices.containsValue(n))throw new IllegalArgumentException("서로 다른 결과 항목에 같은 열을 중복 연결할 수 없습니다.");indices.put(key,n);}
  var seen=new HashSet<String>();
  for(int r=first;r<=last;r++){
   var values=new LinkedHashMap<String,String>();var raw=new LinkedHashMap<String,Object>();boolean blank=true,valid=true;
   for(var col:indices.entrySet()){var source=cell(data,ReportWorkbookReader.address(r,col.getValue()));raw.put(col.getKey(),source);String value=str(source.get("value")).trim();values.put(col.getKey(),value);if(!value.isBlank()||"FORMULA".equals(source.get("kind")))blank=false;if(!literal(source)&&!"BLANK".equals(source.get("kind"))){issue(errors,r,LABELS.get(col.getKey())+": 수식·오류·날짜·논리값은 결과 원시값으로 확정할 수 없습니다.");valid=false;}}
   if(blank){issue(errors,r,"선택 영역에 빈 결과 행이 있습니다.");continue;}int repeat=0;
   for(String key:List.of("batch_id","sample_id","validation_item"))if(values.getOrDefault(key,"").isBlank()||values.get(key).length()>100||!"STRING".equals(map(raw.get(key)).get("kind"))){issue(errors,r,LABELS.get(key)+": 식별값은 1~100자 원본 문자 열이어야 합니다. 숫자 서식의 앞자리 0을 추정하지 않습니다.");valid=false;}
   String qc=values.getOrDefault("qc_level","");if(qc.length()>60){issue(errors,r,"QC 수준은 60자 이하여야 합니다.");valid=false;}
   try{repeat=new BigDecimal(values.getOrDefault("repeat_no","")).intValueExact();if(repeat<1||repeat>1000)throw new NumberFormatException();}catch(NumberFormatException|ArithmeticException e){issue(errors,r,"반복 차수는 원본의 1~1,000 정수여야 합니다.");valid=false;}
   String qualifier=values.getOrDefault("qualifier","").toUpperCase(Locale.ROOT),measured=values.getOrDefault("measured_value","");
   if(Set.of("ND","BLQ").contains(measured.toUpperCase(Locale.ROOT))){if(!qualifier.isBlank()&&!qualifier.equals(measured.toUpperCase(Locale.ROOT))){issue(errors,r,"측정값 표기와 결과 구분이 다릅니다.");valid=false;}qualifier=measured.toUpperCase(Locale.ROOT);measured="";}
   if(qualifier.isBlank())qualifier="VALUE";if(!Set.of("VALUE","ND","BLQ").contains(qualifier)){issue(errors,r,"결과 구분은 VALUE, ND, BLQ만 지원합니다.");valid=false;}
   String nominal="";try{nominal=decimal(values.getOrDefault("nominal_value",""));if(qualifier.equals("VALUE"))measured=decimal(measured);else if(!measured.isBlank()){issue(errors,r,"ND/BLQ에는 숫자 측정값을 함께 확정할 수 없습니다.");valid=false;}}catch(IllegalArgumentException e){issue(errors,r,e.getMessage());valid=false;}
   String unit=values.getOrDefault("unit","");var candidates=units.stream().filter(u->unit.equals(u.get("unit_code"))||unit.equals(u.get("symbol"))).toList();if(candidates.size()!=1){issue(errors,r,"원본 단위와 일치하는 활성 과제 단위 정의가 하나여야 합니다.");valid=false;}
   var normalized=new TreeMap<String,Object>();normalized.put("batch_id",values.getOrDefault("batch_id",""));normalized.put("sample_id",values.getOrDefault("sample_id",""));normalized.put("validation_item",values.getOrDefault("validation_item",""));normalized.put("qc_level",qc);normalized.put("repeat_no",repeat);normalized.put("nominal_value",nominal);normalized.put("measured_value",measured);normalized.put("qualifier",qualifier);normalized.put("source_row",r);normalized.put("raw",raw);
   if(candidates.size()==1){normalized.put("unit_code",candidates.get(0).get("unit_code"));normalized.put("unit_symbol",candidates.get(0).get("symbol"));normalized.put("unit_snapshot",candidates.get(0));}
   String identity=String.join("\u001f",values.getOrDefault("batch_id",""),values.getOrDefault("sample_id",""),values.getOrDefault("validation_item",""),qc,Integer.toString(repeat));String key=hash(identity);normalized.put("observation_key",key);if(!seen.add(key)){issue(errors,r,"같은 배치·시료·검증 항목·QC 수준·반복 차수의 중복 행입니다.");valid=false;}
   if(valid)result.add(normalized);
  }
  if(result.isEmpty())errors.add("검사 가능한 결과 행이 없습니다.");return Map.of("kind",kind,"rows",result,"scalar","","issues",errors,"sourceStudyNo",str(study.get("value")),"calculated",false);
 }
 private boolean literal(Map<String,Object> c){return Set.of("STRING","NUMERIC").contains(str(c.get("kind")));}
 private String decimal(String value){if(!value.matches("[+-]?(?:[0-9]+(?:\\.[0-9]*)?|\\.[0-9]+)(?:[eE][+-]?[0-9]{1,3})?"))throw new IllegalArgumentException("명목·측정 농도는 원본 숫자이며, 빈 값·수식·오류를 0으로 바꾸지 않습니다.");var n=new BigDecimal(value);if(n.precision()>38||Math.abs(n.scale())>30)throw new IllegalArgumentException("원본 숫자의 자릿수·크기를 확인하세요.");return n.toPlainString();}
 private void issue(List<String> errors,int row,String text){if(errors.size()<200)errors.add(row+"행: "+text);}
 public static Map<String,Object> sheet(Map<String,Object> inventory,String name){return rows(inventory,"sheets").stream().filter(s->name.equals(s.get("name"))).findFirst().orElseThrow(()->new IllegalArgumentException("원본 시트를 선택하세요."));}
 public static Map<String,Object> indexed(Map<String,Object> sheet){var out=new LinkedHashMap<>(sheet);var cells=new HashMap<String,Object>();for(var cell:rows(sheet,"cells"))cells.put(str(cell.get("address")),cell);out.put("cellIndex",cells);return out;}
 public static Map<String,Object> cell(Map<String,Object> sheet,String address){if(!address.matches("[A-Z]{1,3}[1-9][0-9]{0,4}"))throw new IllegalArgumentException("셀 주소를 확인하세요.");if(sheet.containsKey("cellIndex")){var found=map(map(sheet.get("cellIndex")).get(address));return found.isEmpty()?Map.of("kind","BLANK","value","","address",address):found;}return rows(sheet,"cells").stream().filter(c->address.equals(c.get("address"))).findFirst().orElse(Map.of("kind","BLANK","value","","address",address));}
 public static int[] range(String range){var m=java.util.regex.Pattern.compile("([A-Z]{1,3})([1-9][0-9]{0,4})(?::([A-Z]{1,3})([1-9][0-9]{0,4}))?").matcher(range);if(!m.matches())throw new IllegalArgumentException("원본 영역은 A1 또는 A1:I20 형식으로 선택하세요.");int a=Integer.parseInt(m.group(2)),b=ReportWorkbookReader.column(m.group(1)),c=m.group(4)==null?a:Integer.parseInt(m.group(4)),d=m.group(3)==null?b:ReportWorkbookReader.column(m.group(3));if(c<a||d<b||c>ReportWorkbookReader.MAX_ROWS)throw new IllegalArgumentException("원본 영역의 시작·끝을 확인하세요.");return new int[]{a,b,c,d};}
}
