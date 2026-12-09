package com.ibc.bda.document;

import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;

/** One server policy for source eligibility. A status string or filename is never approval evidence. */
@Service
public class ApprovedPlanEligibility {
 public record Decision(boolean eligible,String code,String message,String mode){
  public Map<String,Object> model(){return Map.of("eligible",eligible,"code",code,"message",message,"mode",mode,"legacyEnabled",false,"legacyStatus","PENDING_QA_POLICY","releaseAllowed",false);}
 }
 private final PlanSourceService sources;private final MvWorkspaceService workspaces;
 public ApprovedPlanEligibility(PlanSourceService s,MvWorkspaceService w){sources=s;workspaces=w;}
 public boolean isEligibleApprovedPlanSource(String actor,String source,String study,String reportType,Instant effectiveAt){return evaluate(actor,source,study,reportType,"OPERATIONAL",effectiveAt).eligible();}
 public Decision evaluate(String actor,String id,String study,String reportType,String mode,Instant effectiveAt){
  workspaces.mv(actor,study);
  if(!"METHOD_VALIDATION_REPORT".equals(reportType))return deny("REPORT_TYPE_UNSUPPORTED","현재 단계는 같은 MV의 MVR만 지원합니다.",mode);
  if(!Set.of("TEST_ONLY","OPERATIONAL").contains(mode))return deny("IMPORT_MODE_INVALID","가져오기 용도를 확인하세요.",mode);
  if(id==null||id.isBlank())return deny("MVP_APPROVAL_REQUIRED","같은 MV의 전체 승인 계획서와 승인 증적 연결이 필요합니다. 현재는 보고서 작성 준비와 시험용 부분 승계만 가능합니다.",mode);
  var row=sources.source(actor,id);
  if(!study.equals(row.get("study_id")))return deny("PLAN_STUDY_MISMATCH","다른 MV의 계획서 원천은 연결할 수 없습니다.",mode);
  if(sources.invalidated(id))return deny("PLAN_SOURCE_INVALIDATED","무효화된 계획서 원천입니다. 기존 기록은 보존하며 새 가져오기는 차단합니다.",mode);
  if(!sources.inspected(row))return deny("PLAN_SOURCE_QUARANTINED","계획서 원본 검사가 보류되어 새 가져오기를 차단합니다.",mode);
  if(!PlanSourceService.POLICY.equals(row.get("policy_revision")))return deny("PLAN_POLICY_REVISION_INVALID","내부 확정 정책 버전을 확인하세요.",mode);
  Instant confirmed=PlanEvidenceTime.instant(row.get("confirmed_at"));
  if(effectiveAt==null||confirmed.isAfter(effectiveAt))return deny("PLAN_NOT_EFFECTIVE","확정 시점 이전의 원천은 사용할 수 없습니다.",mode);
  if("OPERATIONAL".equals(mode))return deny("MVP_APPROVAL_REQUIRED","P1 부분 내부 확정은 시험용입니다. 전체 문서 승인·전자서명 증적을 대신할 수 없습니다.",mode);
  if(!"P1_DATA_CONFIRMED".equals(row.get("source_kind"))||!"TEST_ONLY".equals(row.get("purpose")))return deny("PLAN_SOURCE_KIND_INVALID","시험용 내부 확정 원천을 선택하세요.",mode);
  return new Decision(true,"P1_TEST_SOURCE_ELIGIBLE","선택한 항목의 시험용 승계만 가능합니다. 공식 승인·서명·발행에는 사용할 수 없습니다.",mode);
 }
 private Decision deny(String code,String message,String mode){return new Decision(false,code,message,mode);}
}
