package com.ibc.bda.document;

import java.util.Map;
import org.springframework.stereotype.Component;

/** Presentation labels only. Persisted codes and snapshot schemas remain unchanged. */
@Component("documentUi")
public class DocumentUi {
    public String version(Map<String,?> document){return DocumentVersions.label(document);}
    public String evidenceTime(Object value){return PlanEvidenceTime.kst(value);}
    public boolean editableDraft(Map<String,?> document){return DocumentApprovalPolicy.editableDraft(document);}
    public String reviewAction(Map<String,?> event) {
        return switch (String.valueOf(event.get("action"))) {
            case "SUBMIT" -> "REVIEW".equals(event.get("from_status")) ? "재제출" : "검토 요청";
            case "REJECT" -> "반려";
            case "WITHDRAW" -> "검토 요청 회수";
            case "APPROVE" -> "승인";
            case "SUPERSEDE" -> "새 버전으로 대체";
            default -> label(event.get("action"));
        };
    }
    private static final Map<String, String> LABELS = Map.ofEntries(
        Map.entry("DRAFT", "초안"), Map.entry("REVIEW", "검토 중"), Map.entry("WITHDRAWN", "회수됨"),
        Map.entry("IN_REVIEW", "검토 요청됨"), Map.entry("PROPOSED", "검토 전"),
        Map.entry("IN_PROGRESS", "입력 중"), Map.entry("CONFIRMED", "입력 확인 완료"),
        Map.entry("RECHECK_REQUIRED", "변경 사항 재확인"), Map.entry("APPROVED", "승인됨"),
        Map.entry("RELEASED", "발행됨"), Map.entry("RETIRED", "사용 종료"),
        Map.entry("SUPERSEDED", "이전 버전"), Map.entry("ACTIVE", "진행 중"),
        Map.entry("CLEARED", "파일 검사 통과"), Map.entry("QUARANTINED", "격리 · 사용 불가"),
        Map.entry("COVER", "표지"), Map.entry("BODY", "본문"),
        Map.entry("HEADER", "머리글"), Map.entry("FOOTER", "바닥글"),
        Map.entry("TABLE", "표"), Map.entry("CELL", "표 안의 칸"),
        Map.entry("PARAGRAPH", "문단"), Map.entry("SUBHEADING", "하위 제목"),
        Map.entry("IMAGE", "그림"), Map.entry("ALT_TEXT", "그림 설명"),
        Map.entry("TEXT", "문자"), Map.entry("DATE", "날짜"),
        Map.entry("RICH_TEXT_BLOCK", "변수 포함 문안"),Map.entry("RICH_TEXT_FIELD_SAVE", "목적·분석방법 문안 저장"),
        Map.entry("DECIMAL", "숫자"), Map.entry("TIME", "시간"), Map.entry("UNIT", "단위"),
        Map.entry("UNSET", "미입력"), Map.entry("VALUE", "값 입력"),
        Map.entry("NOT_APPLICABLE", "해당 없음"), Map.entry("DELETE","삭제 지침"),Map.entry("DEFINITION","정의"),Map.entry("FORMAT","서식"),Map.entry("EXAMPLE","예시"),Map.entry("GUIDANCE","작성 지침"),
        Map.entry("ANALYSIS_CODE_ACTIVATE","코드 사용 재개"),Map.entry("ANALYSIS_CODE_DEACTIVATE","코드 사용 중지"),Map.entry("ANALYSIS_CODE_DELETE","미사용 코드 삭제"),Map.entry("ANALYSIS_CODE_DELETE_REJECTED","사용 코드 삭제 거부"),Map.entry("ANALYSIS_GROUP_ACTIVATE","그룹 사용 재개"),Map.entry("ANALYSIS_GROUP_DEACTIVATE","그룹 사용 중지"),Map.entry("ANALYSIS_GROUP_DELETE","미사용 그룹 삭제"),Map.entry("ANALYSIS_GROUP_DELETE_REJECTED","사용 그룹 삭제 거부"),
        Map.entry("STUDY", "과제 기본정보"), Map.entry("CLINICAL", "임상시험 정보"),
        Map.entry("PROJECT", "최초 과제 등록정보"), Map.entry("DOCUMENT", "문서 기본정보"), Map.entry("DOCUMENT_PAYLOAD", "이 문서의 입력값"),
        Map.entry("STUDY_FIELD", "이 문서의 추가 입력값"),
        Map.entry("ORGANIZATION_SNAPSHOT", "과제에 보존된 기관 정보"),
        Map.entry("PERSON_SNAPSHOT", "과제에 보존된 담당자 정보"),
        Map.entry("TEMPLATE_META", "선택한 양식 정보"), Map.entry("DERIVED", "다른 항목에 따른 표시값"),
        Map.entry("SDT_TAG", "Word 입력 영역 태그"), Map.entry("BOOKMARK", "Word 책갈피"),
        Map.entry("TEXT_ANCHOR", "문구로 찾는 위치"), Map.entry("TABLE_ANCHOR", "표로 찾는 위치"),
        Map.entry("SECTION_METADATA_CHANGE", "목차 표시 변경"), Map.entry("SHARED_FIELD_LINK", "공통 항목 연결"),
        Map.entry("BLOCK_FIELD_CHANGE", "입력값 변경"), Map.entry("SECTION_DATA_CONFIRM", "목차 입력 확인"),
        Map.entry("FIELD_DEPENDENCY_ADD", "항목 간 영향 관계 추가"),
        Map.entry("BINDING_CANDIDATE_ADD", "출력 위치 후보 등록"),
        Map.entry("SHARED_FIELD_CHANGE", "과제 공통값 변경"), Map.entry("DOCUMENT_FIELD_CHANGE", "문서 입력값 변경"),
        Map.entry("UNIT_COMMON_CODE_CHANGE", "이전 공통 단위 변경"), Map.entry("UNIT_ANALYSIS_CODE_CHANGE", "과제 코드 단위 변경"),Map.entry("UNIT_CATALOG_MIGRATION","UNIT 과제 코드 이전"),
        Map.entry("OUTLINE_CANDIDATES_IMPORT", "원본 목차 일괄 등록"),
        Map.entry("OUTLINE_NUMBER_EXTRACTION_FIX", "자동 목차 번호 교정"),
        Map.entry("REFERENCE_MAPPING_IMPORT", "첨부 자료 기반 매핑 등록"),
        Map.entry("UNCLASSIFIED", "내용 구분 미확인"), Map.entry("FIXED", "고정 내용"),
        Map.entry("CONDITION_IF","조건 시작"),Map.entry("CONDITION_ELSEIF","다음 조건"),Map.entry("CONDITION_END","조건 끝"),Map.entry("SKIPPED","선택하지 않은 조건"),Map.entry("INPUT", "직접 입력"), Map.entry("SELECT", "선택·원천 연결"), Map.entry("MIXED", "고정·선택·입력 혼합"),
        Map.entry("BLOCK_CONTENT_POLICY", "문단·표 내용 구분"), Map.entry("ANALYSIS_CODE", "분석 조건 코드"),
        Map.entry("COMMENT_CODE_CANDIDATE", "코드 선택 후보"), Map.entry("COMMENT_CONDITION", "조건·표현 후보"),
        Map.entry("COMMENT_EDIT", "편집 지시"), Map.entry("COMMENT_BUSINESS_NOTE", "업무 설명·마스터"),
        Map.entry("ANALYSIS_CODE_TEST_SEED", "분석 조건 시험 코드 등록"), Map.entry("COMMENT_CANDIDATES_IMPORT", "Word 주석 분류 제안 등록"),
        Map.entry("ANALYSIS_CONDITION_TRIAL_SAVE", "분석 조건 시험 선택 저장"),
        Map.entry("WORD_MARKER_SAVE","표식 연결 저장"),Map.entry("WORD_MARKER_REMOVE","표식 연결 해제"),Map.entry("WORD_RULE_SAVE","조건 규칙 저장"),Map.entry("WORD_COMMENT_CLASSIFY","작업본 주석 분류"),Map.entry("WORD_PROGRAM_COMPILE","표식·조건 작업본 생성"),Map.entry("SNAPSHOT_WORD_DRAFT","입력 기준 Word 초안 생성"),Map.entry("ANALYSIS_WORD_TEST_COPY","Word 검증 사본 생성"),Map.entry("ANALYSIS_GROUP_SAVE","분석 조건 그룹 저장"),Map.entry("ANALYSIS_ITEM_REVISION","코드 내용 개정 저장"),
        Map.entry("ANALYSIS_GROUP_SUBMIT","그룹 검토 요청"),Map.entry("ANALYSIS_GROUP_APPROVE","그룹 승인"),Map.entry("ANALYSIS_GROUP_REJECT","그룹 반려"),Map.entry("ANALYSIS_GROUP_RETIRE","그룹 사용 종료"),
        Map.entry("ANALYSIS_REVISION_SUBMIT","코드 내용 검토 요청"),Map.entry("ANALYSIS_REVISION_APPROVE","코드 내용 승인"),Map.entry("ANALYSIS_REVISION_REJECT","코드 내용 반려"),Map.entry("ANALYSIS_REVISION_RETIRE","코드 사용 종료"),
        Map.entry("ANALYSIS_PROJECT_ASSIGN","과제 분석 조건 선택"),Map.entry("ANALYSIS_DOCUMENT_APPLY","문서 분석 조건 적용"),Map.entry("ANALYSIS_DOCUMENT_DETACH","문서 분석 조건 적용 해제")
    );
    private static final Map<String, String> FIELDS = Map.ofEntries(
        Map.entry("study.study_no", "과제번호 (Study No.)"), Map.entry("study.title", "과제명"),
        Map.entry("study.clinical_study_no", "임상시험번호"), Map.entry("study.clinical_study_title", "임상시험 제목"),
        Map.entry("document.protocol_no", "계획서 번호"), Map.entry("document.version_no", "문서 버전"),
        Map.entry("method.analyte_display_name", "분석물질명"), Map.entry("document.purpose", "분석 목적"),
        Map.entry("document.validation_scope", "검증 범위"), Map.entry("method.validation_type","밸리데이션 구분 (전체·부분)"), Map.entry("facility.name_ko", "시험기관 국문명"),
        Map.entry("facility.name_en", "시험기관 영문명"), Map.entry("sponsor.name_ko", "의뢰기관 국문명"),
        Map.entry("person.analysis_lead", "분석책임자"), Map.entry("person.operations_lead", "운영책임자"),
        Map.entry("template.form_no", "양식번호"), Map.entry("template.effective_date", "시행일"),
        Map.entry("method.summary", "분석방법 요약"), Map.entry("study.specimen_test_no", "검체 시험번호"),
        Map.entry("study.service_code", "용역코드"), Map.entry("study.analysis_start", "분석 개시일"),
        Map.entry("study.experiment_start", "실험 개시일"), Map.entry("study.experiment_end", "실험 종료일"),
        Map.entry("study.analysis_end", "분석 종료일"), Map.entry("records.retention_duration", "기록 보관기간"),
        Map.entry("records.retention_note", "기록 보관 정책 메모")
    );
    public String label(Object code) { return code == null ? "" : LABELS.getOrDefault(code.toString(), code.toString()); }
    public String field(Object key, Object fallback) { return FIELDS.getOrDefault(String.valueOf(key), label(fallback)); }
    public String fieldGroup(Map<String,Object> definition){
        String key=String.valueOf(definition.get("field_key")),authority=String.valueOf(definition.get("authority_type"));
        return switch(authority){
            case "STUDY","CLINICAL" -> key.matches("study\\.(analysis|experiment)_(start|end)")?"과제·계획서 > 분석 일정":"과제·계획서 > 과제 식별정보";
            case "PERSON_SNAPSHOT" -> "과제·계획서 > 기관·과제 담당자";
            case "PROJECT" -> "과제 등록 > 공통 분석정보 및 기관";
            case "ORGANIZATION_SNAPSHOT" -> "기관 관리 > 기관 기본정보";
            case "DOCUMENT" -> "과제·계획서 > 문서 등록";
            case "DOCUMENT_PAYLOAD" -> "과제·계획서 > 문서 기본정보";
            case "TEMPLATE_META" -> "문서 템플릿 > 양식 정보";
            case "RESOURCE_SNAPSHOT" -> "과제·계획서 > 분석재료·기기·농도 입력";
            case "DERIVED" -> "문서 입력 > 다른 항목에 따른 표시";
            default -> "과제·계획서 > 목차별 문서 입력 > "+fieldCategory(key);
        };
    }
    private String fieldCategory(String key){
        if(key.startsWith("standard.")||key.startsWith("reference_standard."))return "표준물질";
        if(key.startsWith("istd.")||key.startsWith("internal_standard."))return "내부표준물질";
        if(key.startsWith("calibration.")||key.startsWith("qc."))return "검량·품질관리";
        if(key.startsWith("lc.")||key.startsWith("ms.")||key.startsWith("instrument."))return "분석 장비·조건";
        if(key.startsWith("reagent."))return "시약";
        if(key.startsWith("records."))return "기록 보관";
        return "분석방법·추가 항목";
    }
    public String resourceRole(String role){return DocumentResources.label(role);}
    public String resourceProperty(String key){return ResourceData.property(key);}
    public String resourceValue(String key,Object value){return switch(key){case "standard_type"->ResourceData.choiceLabel("standardType",value);case "lot_label"->ResourceData.choiceLabel("lotLabel",value);case "quality_label"->ResourceData.choiceLabel("qualityLabel",value);default->String.valueOf(value);};}
    public String fieldPath(Map<String,Object> definition){return fieldGroup(definition)+" > "+field(definition.get("field_key"),definition.get("label"));}
    public String fieldHelp(Map<String,Object> definition){
        return switch(String.valueOf(definition.get("authority_type"))){
            case "ORGANIZATION_SNAPSHOT" -> "기관 관리에서 등록한 기관을 과제의 ‘기관·과제 담당자’에서 선택한 시점의 정보입니다.";
            case "PERSON_SNAPSHOT" -> "사용자 관리에 등록된 사람을 과제의 ‘기관·과제 담당자’에서 선택한 시점의 정보입니다. 서명과는 별개입니다.";
            default -> sourceHelp(definition.get("authority_type"));
        };
    }
    public String locator(Object value){
        String raw=String.valueOf(value);if(!raw.startsWith("{"))return raw;
        try{var target=new tools.jackson.databind.json.JsonMapper().readTree(raw);String part=target.path("part").asString();String area=part.contains("header")?"머리글":part.contains("footer")?"바닥글":"본문";
            String result=area+" 원문 위치 "+(1+(target.has("body")?target.path("body").asInt():target.path("node").asInt()));
            if(target.has("source")){String source=target.path("source").asString();area=source.contains("header")?"머리글":source.contains("footer")?"바닥글":"본문";var found=java.util.regex.Pattern.compile("/(\\d+)$").matcher(source);result=area+" 선택한 문단·표";if(found.find())result=area+" 원문 위치 "+(Integer.parseInt(found.group(1))+1);}
            if(target.has("row"))result+=" · "+target.path("row").asInt()+"행 "+target.path("cell").asInt()+"열";
            if(target.has("token"))result+=" · "+target.path("token").asString();return result;
        }catch(RuntimeException ignored){return raw;}
    }
    public String sourceHelp(Object authority) {
        return switch (String.valueOf(authority)) {
            case "RESOURCE_SNAPSHOT" -> "문서의 분석재료·기기·농도 입력에서 선택 당시 정보를 보존합니다. 마스터 변경은 직접 갱신할 때만 반영합니다.";
            case "ANALYSIS_CODE" -> "이 문서에 적용한 과제 분석 조건 기록입니다. 과제에서 선택을 바꾼 뒤 문서에 직접 적용해야 반영됩니다.";
            case "STUDY", "CLINICAL", "ORGANIZATION_SNAPSHOT", "PERSON_SNAPSHOT" -> "과제 기본정보에서 관리합니다. 기관·담당자 정보는 과제에 선택한 시점의 정보를 보존합니다.";
            case "DOCUMENT" -> "문서 등록 시 정한 정보입니다. 이 화면에서는 조회합니다.";
            case "TEMPLATE_META" -> "선택한 문서 양식에서 가져옵니다. 다른 양식은 새 문서에서 선택하세요.";
            case "DERIVED" -> "연결된 항목의 변경 영향을 받습니다. 현재 자동 계산·문장 생성은 제공하지 않습니다.";
            default -> "이 화면에서 입력하고 항목별로 저장합니다. 같은 항목의 다른 사용 위치에도 반영됩니다.";
        };
    }
}
