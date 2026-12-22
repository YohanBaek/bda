package com.ibc.bda.document;

import java.util.Map;

/** Stable machine codes stay in the prefix; product messages are Korean and contain no SQL/row data. */
public final class TemplateReviewMessages {
    private TemplateReviewMessages() { }
    private static final Map<String,String> TEXT = Map.ofEntries(
        Map.entry("TEMPLATE_GROUP_MAPPING_CONFLICT", "동일 표식에 다른 연결이 이미 확정되어 있습니다. 매핑 수정에서 변경 사유를 입력해 주세요."),
        Map.entry("TEMPLATE_MAPPING_VERSION_CONFLICT", "다른 사용자가 연결 또는 발생 위치를 수정했습니다. 입력을 유지한 채 최신 상태를 확인해 주세요."),
        Map.entry("TEMPLATE_GROUP_SOURCE_MISMATCH", "발생 위치마다 원천 또는 역할이 달라 함께 확정할 수 없습니다. 위치별 연결을 검토해 주세요."),
        Map.entry("TEMPLATE_MAPPING_REVIEW_REQUIRED", "아직 연결을 확정하지 않은 입력 표식이 있습니다. 매핑 항목에서 확인해 주세요."),
        Map.entry("TEMPLATE_APPROVAL_READ_ONLY", "검토가 잠겼거나 승인된 템플릿입니다. 초안 개정에서 작업해 주세요."),
        Map.entry("FEATURE_MISSING", "선택한 항목의 검증된 원천 연결 기능이 아직 준비되지 않았습니다. 확인 필요로 유지해 주세요."),
        Map.entry("TEMPLATE_SOURCE_HASH_MISMATCH", "등록된 원본과 현재 파일이 다릅니다. 원본 및 버전을 확인해 주세요."),
        Map.entry("TEMPLATE_SOURCE_OCCURRENCE_CHANGED", "선택한 표식의 원본 위치가 달라졌습니다. 구조를 다시 확인해 주세요."),
        Map.entry("TEMPLATE_FINDING_CHANGED", "확인할 문구의 원본 위치가 변경되었습니다. 목록을 다시 조회해 주세요."),
        Map.entry("TEMPLATE_BINDING_CHANGED", "연결 정보가 변경되었습니다. 해당 항목을 다시 검토해 주세요."),
        Map.entry("TEMPLATE_SOURCE_ADAPTER_CHANGED", "원천 또는 역할 조건이 변경되었습니다. 연결을 다시 검토해 주세요."),
        Map.entry("FIELD_CATALOG_STALE", "선택한 입력 항목의 정의가 변경되었습니다. 최신 항목으로 다시 검토해 주세요."),
        Map.entry("FIELD_NOT_REGISTERED", "등록된 입력 항목을 선택해 주세요."),
        Map.entry("FIELD_CATALOG_NOT_FOUND", "선택한 필드 사전 버전을 찾을 수 없습니다. 목록을 다시 조회해 주세요."),
        Map.entry("FIELD_CATALOG_HASH_MISMATCH", "필드 사전의 무결성 확인에 실패했습니다. 관리자에게 확인을 요청해 주세요."),
        Map.entry("TEMPLATE_BINDING_HASH_MISMATCH", "저장된 연결 정보의 무결성 확인에 실패했습니다. 관리자에게 확인을 요청해 주세요."),
        Map.entry("TEMPLATE_COMPILE_HASH_MISMATCH", "컴파일본 또는 매핑 기록의 무결성 확인에 실패했습니다. 다운로드를 중단했습니다."),
        Map.entry("BUSINESS_APPROVAL_REQUIRED", "고정 문구 승인 및 해결 처리는 별도의 업무 검토와 승인 근거가 필요합니다."),
        Map.entry("COLLECTION_SELECTOR_INVALID", "반복 표의 역할·열과 선택한 입력 항목이 맞지 않습니다."),
        Map.entry("PERSON_SELECTOR_INVALID", "담당자 역할과 선택한 항목이 맞지 않습니다."),
        Map.entry("ORGANIZATION_SELECTOR_INVALID", "기관 역할과 선택한 항목이 맞지 않습니다."),
        Map.entry("SCHEDULE_SELECTOR_INVALID", "일정 구분 및 계획일·실제일을 확인해 주세요."),
        Map.entry("SOURCE_COLUMN_MISMATCH", "원본 표식과 선택한 항목의 원천이 다릅니다."),
        Map.entry("DISPLAY_COLUMN_MISMATCH", "선택한 표시 항목이 원본 표식의 참조 대상과 다릅니다."),
        Map.entry("CODE_OUTPUT_COLUMN_INVALID", "이 표식에 사용할 수 있는 코드명 또는 출력 문구를 선택하세요."),
        Map.entry("SOURCE_COLUMN_NOT_FOUND", "선택한 원천 항목을 현재 데이터 구조에서 확인할 수 없습니다."),
        Map.entry("SOURCE_RELATION_NOT_FOUND", "원천 간 연결 관계를 확인할 수 없습니다. 관리자 검토가 필요합니다."),
        Map.entry("INVALID_INPUT", "입력 항목과 검토 사유를 확인해 주세요."),
        Map.entry("REVISION_REQUIRED", "현재 개정 정보를 확인할 수 없습니다. 입력을 유지한 채 목록을 다시 조회해 주세요.")
    );
    public static String reason(String detail) {
        String code = detail.split(":", 2)[0];
        String message = TEXT.get(code);
        if (message != null) return code + ": " + message;
        if (detail.contains(":")) return detail;
        return code + ": 선택한 항목의 원천·역할·형식 또는 현재 상태를 확인해 주세요.";
    }
}
