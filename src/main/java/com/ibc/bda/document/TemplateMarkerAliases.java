package com.ibc.bda.document;

import java.util.*;

/** Role-specific authoring names. Values identify fields; aliases never become SQL column names. */
public final class TemplateMarkerAliases {
    private TemplateMarkerAliases(){}
    public static Map<String,String> all(){return ALIASES;}
    private static final Map<String,String> ALIASES=Map.ofEntries(
        Map.entry("종","project.species"),Map.entry("생체매질","project.matrix"),Map.entry("분석구분","project.validation_type"),
        Map.entry("분석물질","project.analyte_name"),Map.entry("과제번호","project.study_no"),
        Map.entry("계획서문서번호","document.protocol_no"),Map.entry("문서번호","document.protocol_no"),Map.entry("문서버전","document.version_no"),Map.entry("문서상태","document.status"),
        Map.entry("검체분석기관","organization.test_facility.name_ko"),Map.entry("검체분석기관_한글","organization.test_facility.name_ko"),Map.entry("검체분석기관_영문","organization.test_facility.name_en"),
        Map.entry("검체분석기관_주소_한글","facility.address"),Map.entry("검체분석기관_주소_영문","facility.address_en"),Map.entry("검체분석기관_전화","facility.phone"),Map.entry("검체분석기관_홈페이지","facility.website"),
        Map.entry("분석책임자","person.analysis_lead"),Map.entry("운영책임자","person.operations_lead"),Map.entry("분석담당자","person.analyst"),
        Map.entry("분석개시일","schedule.ANALYSIS_START.planned"),Map.entry("실험개시_예정일","schedule.EXPERIMENT_START.planned"),Map.entry("실험종료_예정일","schedule.EXPERIMENT_END.planned"),Map.entry("분석종료_예정일","schedule.ANALYSIS_END.planned"),
        Map.entry("항응고제","method.anticoagulant"),Map.entry("검체처리법","method.preparation_method"),Map.entry("농도단위","phase1.concentration_unit")
    );
}
