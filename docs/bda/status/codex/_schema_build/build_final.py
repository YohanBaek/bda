from pathlib import Path
import json,re,hashlib,collections,datetime,zlib

ROOT=Path(__file__).resolve().parents[5]
OUT=ROOT/'docs/bda/status/codex'
J=json.loads((OUT/'final_schema_evidence.json').read_text(encoding='utf-8'))
LIVE=json.loads((OUT/'live_mariadb_schema_evidence.json').read_text(encoding='utf-8'))
parts=[]
def put(s=''): parts.append(str(s)+'\n')
def esc(v):
    if v is None:return '—'
    if isinstance(v,(dict,list)):v=json.dumps(v,ensure_ascii=False,separators=(',',':'))
    return str(v).replace('&','&amp;').replace('|','&#124;').replace('<','&lt;').replace('>','&gt;').replace('\r','').replace('\n','<br>')
def table(head,rows):
    put('| '+' | '.join(head)+' |');put('| '+' | '.join(['---']*len(head))+' |')
    for row in rows:put('| '+' | '.join(esc(x) for x in row)+' |')
    put()
def link(p):return f'[{p.name}]({p.as_posix()})'
def digest(p):return hashlib.sha256(p.read_bytes()).hexdigest()

table_names='''
ba_ai_crm_mappings|CRM AI 가져오기 원천·대상 매핑
ba_ai_generation_tests|AI 생성 시험 기록
ba_ai_import_runs|CRM AI 가져오기 실행
ba_ai_model_policies|AI 모델 사용 정책
ba_ai_models|AI 모델
ba_ai_service_job_locks|AI 서비스 작업 잠금
ba_ai_services|AI 서비스
ba_ai_sync_jobs|AI 모델 동기화 작업
ba_audit_events|업무 감사 이벤트
bda_analysis_assignment_set|문서 분석 조건 배정 세트
bda_analysis_code_assignment|분석 조건 코드 배정
bda_analysis_code_group|분석 조건 코드 그룹
bda_analysis_code_item|분석 조건 코드 항목
bda_analysis_code_item_revision|분석 조건 코드 항목 개정
bda_analysis_code_rule_ref|Word 규칙의 분석 조건 코드 참조
bda_analysis_code_trial|분석 조건 시험 선택 세트
bda_analysis_code_trial_selection|분석 조건 시험 선택 항목
bda_analysis_kind|분석 유형 코드
bda_analysis_review_event|분석 조건 과거 검토 이벤트
bda_analysis_revision_review|분석 조건 과거 개정 검토
bda_analysis_revision_status|분석 조건 개정 상태 코드
bda_analysis_seed_batch|분석 조건 초기 등록 배치
bda_analysis_unit_migration|단위 코드 이관 이력
bda_analysis_word_copy|분석 조건 Word 시험 사본
bda_audit_change|감사 변경 전후 값
bda_audit_document_impact|감사 변경의 문서 영향
bda_audit_impact|감사 변경의 항목 영향
bda_binding_status|템플릿 연결 상태 코드
bda_block_content_policy|문단·표 내용 정책 코드
bda_comment_candidate_category|Word 주석 후보 분류 코드
bda_document_approval|문서 승인 불변 기록
bda_document_concentration|문서 검량·QC 농도
bda_document_resource|문서 물질·시약·기기 보존 값
bda_document_resource_history|문서 물질·시약·기기 변경 이력
bda_document_resource_state|문서별 자원 입력 상태
bda_document_review_event|문서 검토·승인 이벤트
bda_document_snapshot|문서 입력 불변 스냅샷
bda_document_status|문서 상태 코드
bda_document_template|문서 템플릿 버전
bda_document_text_request|문서 문안 확인 요청
bda_document_type|문서 유형 코드
bda_field_alias|필드 별칭
bda_field_catalog_entry|필드 카탈로그 개정별 정의
bda_field_catalog_revision|필드 카탈로그 개정
bda_field_definition|현재 필드 사전
bda_field_dependency|필드 의존 관계
bda_field_value_state|필드 값 상태 코드
bda_mapping_batch|문서 매핑 등록 배치
bda_mapping_evidence|문서 매핑 근거
bda_mapping_snapshot|문서 매핑 불변 스냅샷
bda_mapping_source|문서 매핑 원천 자료
bda_mvr_draft|검증 보고서 시험 초안
bda_mvr_draft_checkpoint|검증 보고서 시험 초안 체크포인트
bda_mvr_report_kind|검증 보고서 종류 코드
bda_organization|기관
bda_plan_import_batch|계획 원천 가져오기 배치
bda_plan_import_preview|계획 원천 가져오기 미리보기
bda_plan_source|계획 원천 시험 기록
bda_plan_source_event|계획 원천 이벤트
bda_project|프로젝트 공통 정보
bda_project_code_use|프로젝트 분석 조건 코드 사용
bda_project_organization_use|프로젝트 기관 사용
bda_project_revision|프로젝트 개정 스냅샷
bda_project_role_policy|프로젝트 담당 역할 정책
bda_project_role_separation|프로젝트 역할 직무 분리
bda_project_schedule|프로젝트 일정
bda_project_type|프로젝트 유형 코드
bda_project_user_assignment|프로젝트 사용자 역할 배정
bda_report_dataset_verification|보고서 결과 데이터셋 검증
bda_report_field|보고서 결과 필드 정의
bda_report_map_revision|보고서 매핑 개정
bda_report_mapping_layer|보고서 3층 매핑 정의
bda_report_result_apply|보고서 결과 반영 기록
bda_report_result_dataset|보고서 결과 데이터셋
bda_report_result_observation|보고서 결과 관측 값
bda_report_result_qualifier|보고서 결과 한정자 코드
bda_report_result_source|보고서 결과 원천 파일
bda_report_result_source_event|보고서 결과 원천 이벤트
bda_report_source_mode|보고서 원천 처리 방식 코드
bda_report_validation_state|보고서 검증 상태 코드
bda_report_value_type|보고서 값 자료형 코드
bda_report_word_check|보고서 Word 출력 검증
bda_report_word_output|보고서 Word 시험 출력
bda_reset_execution|기존 데이터 초기화 실행 기록
bda_resolution_event|확인 요청 처리 이벤트
bda_resolution_notification|확인 요청 알림
bda_resolution_request|확인 요청
bda_resolution_status|확인 요청 상태 코드
bda_resolution_type|확인 요청 유형 코드
bda_resource|물질·시약·기기 마스터
bda_resource_lot|물질·시약·기기 로트
bda_resource_lot_revision|물질·시약·기기 로트 개정
bda_resource_revision|물질·시약·기기 마스터 개정
bda_section_data_state|문서 목차 입력 상태
bda_section_data_status|목차 입력 상태 코드
bda_snapshot_word_output|스냅샷 Word 초안 출력
bda_storage_object|파일·객체 보관
bda_study|시험·문서 작업 단위
bda_study_clinical|시험의 임상시험 식별 정보
bda_study_document|시험별 문서 초안·버전
bda_study_field|문서별 구조화 입력 값
bda_study_members|시험 접근 구성원
bda_study_organization|시험 기관 보존 값
bda_study_resource_set|시험 자원 선택 세트
bda_study_resource_use|시험 자원 사용·보존 값
bda_study_status|시험 상태 코드
bda_study_user|시험 담당자 보존 값
bda_template_asset|템플릿 부속 파일
bda_template_binding|템플릿 출력 위치 연결
bda_template_binding_group|동일 의미 필드 연결 그룹
bda_template_block|템플릿 문단·표 블록
bda_template_comment_batch|템플릿 주석 조사 배치
bda_template_comment_candidate|템플릿 주석 후보
bda_template_mapping_issue|템플릿 매핑 점검 문제
bda_template_marker_occurrence|템플릿 표식 발생 위치
bda_template_render_occurrence|렌더링 표식 위치 연결
bda_template_render_page|템플릿 렌더링 페이지
bda_template_render_snapshot|템플릿 렌더링 스냅샷
bda_template_section|템플릿 표지·목차
bda_template_section_field|템플릿 목차별 필드 연결
bda_template_status|템플릿 상태 코드
bda_unit|문서 단위 정의·코드 연결
bda_word_preview_box|Word 페이지 미리보기 좌표
bda_word_preview_target|Word 페이지 미리보기 대상
bda_word_program_comment|Word 작업본 주석 처리
bda_word_program_compile|Word 작업본 컴파일·SDT manifest
bda_word_program_config|Word 작업본 설정
bda_word_program_map|Word 작업본 표식 매핑
bda_word_program_rule|Word 작업본 치환·문안 규칙
management_lock|운영 관리 경합 잠금
signature_state_types|사용자 서명 상태 코드
system_access_logs|접속 이력
system_action_types|메뉴 동작 코드
system_codes|시스템 공통코드
system_menus|메뉴
system_notices|공지사항
system_role_types|시스템 역할 코드
user_invitations|사용자 초대·비밀번호 재설정 토큰
user_menu_action_permissions|사용자 메뉴별 동작 권한
user_signature_versions|사용자 자필 서명 이미지 버전
user_system_roles|사용자 시스템 역할
users|사용자
flyway_schema_history|Flyway 스키마 적용 이력
vw_bda_analysis_code_usage|분석 조건 코드 사용처 집계 뷰
'''
TN=dict(x.split('|',1) for x in table_names.strip().splitlines())
TOKENS={}
token_lines='''
action=동작 activation=활성화 active=활성 protocol=계획서 no=번호 actor=수행자 actual=실제 field=필드 key=키 reason=사유 status=상태 adapter=어댑터 address=주소 en=영문 ko=국문 after=변경후 before=변경전 hash=해시 json=JSON alias=별칭 path=경로 allow=허용 not=비 applicable=해당 paid=유료 partial=부분 allowed=허용 options=선택지 analysis=분석 assignment=배정 set=세트 end=종료 item=항목 revision=개정 id=ID kind=종류 start=시작 analyte=분석물질 name=명칭 anchor=앵커 apply=반영 approval=승인 sha256=SHA-256 policy=정책 approved=승인 at=일시 utc=UTC by=처리자 content=내용 profile=프로파일 approver=승인자 asset=자산 role=역할 assigned=배정 to=대상 attributes=속성 auth=인증 epoch=갱신세대 type=유형 author=작성자 authority=원천 backup=백업 mode=방식 base=기본 factor=환산계수 url=URL basis=기준 batch=배치 billing=과금 binding=연결 group=그룹 block=블록 box=상자 height=높이 width=너비 x=X y=Y byte=바이트 size=크기 candidate=후보 catalog=카탈로그 entry=항목 category=분류 change=변경 check=검증 checkpoint=체크포인트 checksum=체크섬 classification=분류 classified=분류 client=클라이언트 ip=IP clinical=임상시험 study=시험 code=코드 collection=컬렉션 comment=주석 text=텍스트 xml=XML object=객체 common=공통 compile=컴파일 compiled=컴파일결과 compiler=컴파일러 version=버전 completed=완료 concentration=농도 concomitant=병용 drug=약물 state=상태 condition=조건 expression=표현식 confirmed=확정 connect=연결 timeout=제한시간 ms=밀리초 connection=연결 consumed=소비 context=문맥 window=윈도 tokens=토큰 contract=계약 copy=사본 counts=건수 coverage=범위 created=등록 credential=인증정보 current=현재 dataset=데이터셋 default=기본값 definition=정의 count=건수 deleted=삭제 deletion=삭제 delivery=전달 department=부서 dependency=의존관계 snapshot=스냅샷 derived=파생 description=설명 design=설계 summary=요약 detector=탐지기 dimension=차원 discovered=발견 display=표시 number=번호 order=순서 docs=문서 document=문서 draft=초안 editable=편집가능 edited=편집 effective=유효 from=시작 email=이메일 enabled=사용여부 date=일자 engine=엔진 entered=입력 entity=개체 error=오류 message=메시지 event=이벤트 evidence=근거 execution=실행 time=시간 existing=기존 sdt=SDT expected=예상 value=값 experiment=실험 expires=만료 external=외부 transfer=전송 extractor=추출기 failed=실패 file=파일 finding=발견 fingerprint=지문 finished=종료 first=첫번째 fixed=고정 form=양식 format=형식 formula=계산식 generation=생성 test=시험 tested=시험 grammar=문법 valid=유효 heartbeat=생존확인 px=픽셀 hire=입사 history=이력 http=HTTP icon=아이콘 image=이미지 data=데이터 immutable=불변 allocation=할당 imported=가져오기 include=포함 in=내 input=입력 inserted=추가 inspection=조사 installed=설치 on=일시 rank=순위 inventory=인벤토리 invitation=초대 pending=대기 is=여부 resigned=퇴사 pinned=상단고정 popup=팝업 issue=문제 issued=발급 issues=문제들 job=작업 duty=직무 last=마지막 checked=확인 discovered=발견 sync=동기화 layer=계층 lease=점유 until=기한 legacy=기존 level=수준 lifecycle=수명주기 link=연결 location=위치 locations=위치들 locator=위치자 lock=잠금 locked=잠금 log=로그 lot=로트 manifest=매니페스트 map=매핑 mapping=매핑 scope=범위 masked=마스킹 preview=미리보기 matrix=생체매질 max=최대 output=출력 measured=측정 memo=메모 menu=메뉴 metadata=메타데이터 model=모델 models=모델들 added=추가 skipped=건너뜀 must=필수 password=비밀번호 na=해당없음 new=신규 newsletter=소식수신 nominal=명목 normalized=정규화 token=토큰 listed=등재 note=비고 notice=공지 notification=알림 observation=관측 observed=관측 occurred=발생 occurrence=발생위치 official=공식 release=발행 old=이전 open=열기 ordinal=순번 organization=기관 outline=목차 parent=상위 parser=파서 part=파트 payload=페이로드 schema=스키마 pdf=PDF phone=전화번호 physical=물리 planned=예정 verified=검증 position=직책 previous=이전 trial=시험선택 price=가격 pricing=가격정보 program=프로그램 progress=진행 project17=프로젝트연결 project=프로젝트 provider=공급자 availability=가용성 limit=한도 publication=게시 purpose=목적 qc=QC qualifier=한정자 quota=할당량 raw=원문 ast=구문트리 read=읽기 recorded=기록 reference=참조 manufacturer=제조사 org=기관 product=제품 registration=등록 origin=출처 remove=제거 working=작업본 render=렌더링 repeat=반복 report=보고서 request=요청 method=방식 requested=요청 required=필수 when=조건 reset=초기화 resignation=퇴사 resolution=해결 ref=참조 resolved=해결결과 resource=자원 response=응답 result=결과 retired=종료 review=검토 reviewed=검토 row=행 rule=규칙 run=실행 safety=안전 sample=검체 scan=조사 schedule=일정 semantics=의미 script=스크립트 tag=태그 second=두번째 section=목차 seed=초기등록 seen=확인 selection=선택 selector=선택조건 semantic=의미 cohort=동일의미군 service=서비스 services=서비스들 settings=설정 signature=서명 single=단일 formulation=제제 slot=슬롯 sort=정렬 source=원천 species=종 specimen=검체 sponsor=의뢰사 stability=안정성 temperature=온도 started=시작 storage=저장 story=문서파트 submitted=제출 success=성공 symbol=기호 syntax=문법 target=대상 task=업무 team=팀 template=템플릿 facility=분석기관 only=전용 thinking=추론 title=제목 trigger=트리거 ui=화면 unit=단위 updated=수정 usage=사용 use=사용 user=사용자 agent=에이전트 validation=검증 decimal=소수 validation=검증 verification=검증 verification=검증 website=웹사이트 word=Word worker=작업자 return=반환 output=출력
'''
for item in token_lines.split():
    k,v=item.split('=',1);TOKENS[k]=v
TOKENS.update({'assignees':'배정 인원','fields':'필드들','index':'인덱스','label':'표시명','owner':'담당','page':'페이지','pages':'페이지들','recipient':'수신자','roles':'역할들','states':'상태들','supported':'지원 여부','view':'조회'})
OV={
'user_name':'성명','user_id':'사용자 ID','password':'비밀번호 해시','role_code':'시스템·업무 역할 코드','email':'이메일 주소','must_change_password':'최초 로그인 비밀번호 변경 필요 여부','auth_epoch':'인증·권한 갱신 세대','department_code_id':'부서 공통코드 ID','position_code_id':'직책 공통코드 ID','grade_code_id':'직급 공통코드 ID','is_resigned':'퇴사 여부','job_duty':'담당 업무','team_name':'팀명','created_by':'등록자 ID','updated_by':'수정자 ID','deleted_by':'삭제자 ID','created_at':'등록 일시','created_at_utc':'등록 일시(UTC)','updated_at':'수정 일시','updated_at_utc':'수정 일시(UTC)','deleted_at':'논리 삭제 일시','row_revision':'동시 수정 방지 개정번호','draft_revision':'문서 초안 개정번호','field_key':'필드 의미 키','field_definition_id':'변하지 않는 필드 ID','immutable_allocation_key':'불변 필드 할당 키','authority_type':'값의 권위 원천 유형','authority_path':'의미상 원천 경로','physical_source_path':'물리 원천 경로','read_adapter_id':'원천 읽기 어댑터 ID','selector_json':'행·역할·속성 선택조건 JSON','na_allowed':'해당 없음 허용 여부','na_reason':'해당 없음 사유','required_value':'값 입력 필수 여부','editable':'직접 편집 허용 여부','dimension_code':'물리량 차원 코드','value_decimal':'소수형 입력 값','value_text':'문자형 입력 값','value_date':'날짜형 입력 값','value_state':'입력 값 상태','study_no':'시험·과제 표시번호','project_no':'프로젝트 번호','protocol_no':'계획서·문서 번호','project17_id':'현행 프로젝트 연결 ID','document_type':'문서 유형 코드','document_id':'문서 ID','template_id':'템플릿 버전 ID','snapshot_id':'문서 스냅샷 ID','approval_id':'승인 기록 ID','approval_sha256':'승인 정규화 묶음 SHA-256','approved_at_utc':'승인 UTC 문자열 시각','approved_by':'승인자 ID','approver_assignment_id':'승인자 프로젝트 역할 배정 ID','output_docx_sha256':'승인 시 생성 DOCX SHA-256','field_catalog_revision_ids':'참조 필드 카탈로그 개정 ID 목록','manifest_sha256':'SDT 매니페스트 SHA-256','review_event_id':'검토 이벤트 ID','analysis_start':'분석개시일(기존 투영 값)','experiment_start':'실험시작일(기존 투영 값)','experiment_end':'실험종료일(기존 투영 값)','analysis_end':'분석종료일(기존 투영 값)','planned_date':'예정일','actual_date':'실제일','sponsor_org_id':'의뢰사 기관 ID','test_facility_org_id':'분석기관 ID','reference_drug_manufacturer_org_id':'대조약 제조사 기관 ID','species_code_revision_id':'종 분석 조건 코드 개정 ID','matrix_code_revision_id':'생체매질 분석 조건 코드 개정 ID','validation_type_code_revision_id':'검증 유형 분석 조건 코드 개정 ID','organization_type':'기관 유형(S 의뢰사/B 분석기관)','organization_number':'기관 3자리 번호','organization_code':'유형·번호 결합 기관 코드','name_ko':'국문 명칭','name_en':'영문 명칭','display_name':'화면·문서 표시명','single_formulation_state':'단일제제 여부(미정 구분)','new_drug_state':'신약 여부(미정 시 보호)','concomitant_drug_state':'병용약물 여부(미정 구분)','stability_temperature':'안정성 평가 온도 선택','source_document_version_id':'원천 문서 버전 ID','source_snapshot_hash':'원천 스냅샷 해시','token_hash':'초대·재설정 토큰 해시','content_json':'보존 내용 JSON','payload_json':'문서 확장 입력 JSON','policy_json':'정책 고정 JSON','snapshot_json':'스냅샷 JSON','review_state':'검토 상태','scope_ref_id':'적용 범위 참조 ID','request_sha256':'요청 묶음 SHA-256','input_hash':'입력 묶음 해시','output_ko':'국문 출력 문구','output_en':'영문 출력 문구','base_factor':'기준 단위 환산계수','symbol':'단위 기호','value_type':'값 자료형','unit_code':'단위 코드','code_value':'코드 값','code_name':'코드 명칭','group_code':'코드 그룹','required_role':'메뉴 기본 요구 역할','action_code':'메뉴 동작 코드','menu_url':'메뉴 URL','is_pinned':'공지 목록 상단 고정 여부','is_popup':'대시보드 팝업 여부','invitation_pending':'초대 후 비밀번호 설정 대기 여부','is_active':'활성 여부','test_only':'시험 전용 여부','official_release_allowed':'공식 발행 허용 여부','allow_not_applicable':'해당 없음 허용 여부','binding_group_id':'동일 의미 연결 그룹 ID','binding_group_key':'동일 의미 연결 그룹 키','occurrence_id':'Word 표식 발생 위치 ID','raw_marker':'원문 표식 문자열','sdt_tag':'Word 콘텐츠 컨트롤 고유 태그','semantic_confirmed':'업무 의미 확인 여부','grammar_valid':'표식 문법 유효 여부','content_policy':'고정·입력·선택 내용 정책','source_context':'원천 화면·업무 문맥','previous_document_id':'이전 문서 버전 ID','previous_snapshot_hash':'이전 스냅샷 해시','current_revision_id':'현재 개정 ID','approved_revision_id':'과거 승인 개정 ID','storage_object_id':'저장 객체 ID','image_data':'서명 이미지 이진 데이터','byte_size':'바이트 크기','sha256':'객체 SHA-256','sql':'SQL','safety_code':'안전 판정 코드','open_key':'미종결 요청 중복 방지 키'
}
unknown=set()
def logical(col,tab=''):
    if tab=='bda_document_approval' and col=='review_event_id':return '승인 대상 검토요청(SUBMIT) 이벤트 ID'
    if tab in {'bda_document_resource','bda_document_resource_state','bda_study_resource_use'} and col=='role_code':return '선택 자원 역할 코드'
    if col in OV:return OV[col]
    xs=col.split('_');unknown.update(x for x in xs if x not in TOKENS)
    return ' '.join(TOKENS.get(x,x) for x in xs)

MIG=[]
for directory in ['src/main/resources/db/migration','src/main/java/db/migration']:
    for p in (ROOT/directory).glob('V*__*'):
        m=re.match(r'V(\d+)__(.+)\.(sql|java)$',p.name)
        if m:MIG.append((int(m[1]),p,m[2],m[3]))
MIG.sort();assert len(MIG)==51
introductions=collections.defaultdict(list)
for n,p,_,_ in MIG:
    s=p.read_text(encoding='utf-8-sig')
    for m in re.finditer(r'CREATE\s+TABLE\s+(?:IF\s+NOT\s+EXISTS\s+)?([a-z_][a-z0-9_]*)',s,re.I):
        introductions[m[1].lower()].append(f'V{n}: {p.relative_to(ROOT).as_posix()}:{s[:m.start()].count(chr(10))+1}')

put((Path(__file__).parent/'narrative.md').read_text(encoding='utf-8'))
put('\n<a id="schema"></a>\n\n## 8. 전체 테이블 정의서\n')
put('이 절은 **로컬 MariaDB에 직접 SELECT한 실제 물리 스키마**다. 업무 테이블 142개, Flyway 관리 테이블 1개, 뷰 1개를 모두 싣는다. 한글 논리명은 현행 물리명·코드·용도를 대조한 이 문서의 정의명이며, DB COMMENT와는 별도다. 실제 COMMENT도 함께 기록한다. 논리명은 업무 용어 최종 승인 전 검토할 수 있다.\n')
put('자료형·기본값·NULL·문자셋·collation·추가 속성·제약·인덱스는 실제 MariaDB 메타데이터를 사용했다. `—`는 메타데이터 NULL이다. SQL NULL 기본값은 문자열 `NULL`로 표시될 수 있다. auto_increment·생성식은 추가 속성에 표시한다. H2 정규화 자료형을 운영 DDL로 역변환하지 않았다. 조회 시각 이후 변경은 반영되지 않는다.\n')
table(['번호','물리 테이블명','한글 논리명','종류','컬럼 수'],[(i,f"[{t['table_name']}](#table-{t['table_name']})",TN[t['table_name']],t['table_type'],sum(c['table_name']==t['table_name'] for c in J['columns'])) for i,t in enumerate(J['tables'],1)])
CON={x['constraint_name']:x for x in J['constraints']}
KC=collections.defaultdict(list)
for c in J['key_columns']:KC[c['constraint_name']].append(c)
for v in KC.values():v.sort(key=lambda x:x['ordinal_position'])
FK={x['constraint_name']:x for x in J['fk_relations']}
CHECK={x['constraint_name']:x['check_clause'] for x in J['checks']}
IC=collections.defaultdict(list)
for c in J['index_columns']:IC[c['index_name']].append(c)
for v in IC.values():v.sort(key=lambda x:x['ordinal_position'])
def ccols(name):return ', '.join(x['column_name'] for x in KC.get(name,[]))
def fktext(name):
    r=FK[name];target=CON[r['unique_constraint_name']]['table_name']
    return f"({ccols(name)}) → {target}({ccols(r['unique_constraint_name'])}); UPDATE {r['update_rule']}; DELETE {r['delete_rule']}; MATCH {r['match_option']}"
def dtype(c):
    t=c['data_type'];n=c['character_maximum_length']
    if t=='CHARACTER VARYING':return f'VARCHAR({n})'
    if t=='CHARACTER':return f'CHAR({n})'
    if t in ['NUMERIC','DECIMAL']:return f"{t}({c['numeric_precision']},{c['numeric_scale']})"
    return t

for i,t in enumerate(J['tables'],1):
    name=t['table_name'];cs=[c for c in LIVE['columns'] if c['table_name']==name];cons=[c for c in LIVE['constraints'] if c['table_name']==name]
    put(f'<a id="table-{name}"></a>\n\n### 8.{i}. {TN[name]} — `{name}`\n')
    put('최초 정의 근거: '+(' / '.join(introductions.get(name,[])) or ('Flyway 엔진 관리' if name=='flyway_schema_history' else 'V14 사용처 집계 뷰'))+'\n')
    tm=next(x for x in LIVE['tables'] if x['table_name']==name)
    put('엔진: '+str(tm['engine'])+' / Collation: '+str(tm['table_collation'])+' / DB 테이블 COMMENT: '+esc(tm['table_comment'] or '없음')+'\n')
    def livekeys(con):return sorted([k for k in LIVE['key_columns'] if k['table_name']==name and k['constraint_name']==con['constraint_name']],key=lambda x:x['ordinal_position'])
    def livedef(con):
        ks=livekeys(con); cols=', '.join(x['column_name'] for x in ks)
        if con['constraint_type']=='FOREIGN KEY':
            r=next(x for x in LIVE['fk_relations'] if x['table_name']==name and x['constraint_name']==con['constraint_name'])
            return f"({cols}) → {r['referenced_table_name']}({', '.join(x['referenced_column_name'] for x in ks)}); UPDATE {r['update_rule']}; DELETE {r['delete_rule']}; MATCH {r['match_option']}"
        if con['constraint_type']=='CHECK':return next(x['check_clause'] for x in LIVE['checks'] if x['table_name']==name and x['constraint_name']==con['constraint_name'])
        return cols
    rows=[]
    for c in cs:
        keys=[]
        for con in cons:
            if c['column_name'] in [k['column_name'] for k in livekeys(con)]:
                typ=con['constraint_type'];keys.append('PK' if typ=='PRIMARY KEY' else 'UQ' if typ=='UNIQUE' else livedef(con) if typ=='FOREIGN KEY' else typ)
        extra=c['extra'] or ''
        if c['generation_expression']:extra+='; 생성식 '+c['generation_expression']
        if c['column_comment']:extra+='; DB COMMENT '+c['column_comment']
        if c['character_set_name']:extra+='; '+c['character_set_name']+'/'+str(c['collation_name'])
        rows.append([c['ordinal_position'],c['column_name'],logical(c['column_name'],name),c['column_type'],'예' if c['is_nullable']=='YES' else '아니오',c['column_default'],'; '.join(keys) or '—',extra or '—'])
    table(['순서','컬럼 물리명','컬럼 한글 논리명','MariaDB 실제 자료형','NULL 허용','기본값','키·관계','추가 속성·COMMENT·문자셋'],rows)
    if cons:
        table(['실제 MariaDB 제약 이름','종류','정의'],[(c['constraint_name'],c['constraint_type'],livedef(c)) for c in cons])
    idx=collections.defaultdict(list)
    for x in LIVE['indexes']:
        if x['table_name']==name:idx[x['index_name']].append(x)
    if idx:
        table(['실제 인덱스 이름','종류','고유 여부','컬럼·정렬·prefix'],[(k,v[0]['index_type'],'예' if v[0]['non_unique']==0 else '아니오',', '.join(str(c['column_name'])+' '+str(c['collation'])+(f" prefix {c['sub_part']}" if c['sub_part'] else '') for c in v)) for k,v in idx.items()])
    for v in LIVE['views']:
        if v['table_name']==name:put('뷰 정의(MariaDB 실제; SECURITY '+v['security_type']+'):\n\n```sql\n'+v['view_definition']+'\n```\n')

put('\n<a id="fields"></a>\n\n## 9. 실제 DB 필드 사전 전체 정의 — 206개\n')
put('아래는 실제 MariaDB의 필드 정의 메타데이터 전체다. 입력값·원자료는 포함하지 않는다. 최초·마지막 migration 번호는 격리 DB 초기 사전과 field_key가 일치하는 118개에만 병기한다. 나머지 88개는 초기 사전에 없는 실제 DB 추가 정의이며 등록 경로/시점은 이 조회만으로 확정할 수 없다. 안정 ID·원천 정보가 빈 필드는 누락을 숨기지 않고 —로 표시한다. JSON 경로 존재만으로 자동 매핑 확정하지 않는다.\n')
table(['자료형','실 DB 개수'],collections.Counter(x['value_type'] for x in LIVE['fields']).items())
for i,f in enumerate(LIVE['fields'],1):
    put(f"### 9.{i}. {f['label']} — `{f['field_key']}`\n")
    rows=[('초기 사전 최초 migration','V'+str(J['field_first_migration'][f['field_key']]) if f['field_key'] in J['field_first_migration'] else '초기 사전 외 실제 DB 추가 정의'),('초기 사전 마지막 변경 migration','V'+str(J['field_last_changed_migration'][f['field_key']]) if f['field_key'] in J['field_last_changed_migration'] else '미확인')]
    rows += [(logical(k),v) for k,v in f.items()]
    table(['속성','현재 초기 정의 값'],rows)
put('필드 사전 migration별 증감(변경 건수에는 신규 행을 포함):\n')
table(['V','추가','변경','누적 필드'],[(x['version'],x['added'],x['changed'],x['field_count']) for x in J['field_migration_counts'] if x['added'] or x['changed']])

put('\n<a id="source-rules"></a>\n\n## 10. 매핑 원천 규칙 전체 정의 — 40개\n')
put('근거: `TemplateSourceRules.all()`를 현재 소스에서 다시 컴파일하여 추출했다. 아래 FK 연결은 규칙의 값 조회 관계이며, 실제 DB FK 제약 존재 여부는 §8에서 확인한다. `markerAliases`는 허용 별칭이며 새로운 규칙을 자동 승인하는 근거가 아니다. 이 목록 밖의 필드는 필드 사전·원천 어댑터를 함께 보아야 한다.\n')
for i,r in enumerate(J['rules'],1):
    put(f"### 10.{i}. `{r['fieldKey']}`\n")
    table(['속성','정의'],[(k,v) for k,v in r.items()])

put('\n## 11. 트리거·불변 가드 전체 목록\n')
put('실 MariaDB 등록 트리거 **75개**의 이름·시점·이벤트·SQL 본문을 먼저 기록한다. SQL 본문은 스키마 메타데이터이며 원자료가 아니다. 정의 존재는 거부 시험 통과를 의미하지 않는다.\n')
for i,tr in enumerate(LIVE['triggers'],1):
    put(f"### 11.M{i}. `{tr['trigger_name']}` — {tr['event_object_table']} / {tr['action_timing']} {tr['event_manipulation']}\n\n```sql\n{tr['action_statement']}\n```\n")
put('비교용 H2 가드 74개 목록이다. MariaDB는 Java 클래스를 호출하지 않고 migration의 분기에서 생성하는 SIGNAL 기반 SQL 트리거를 사용한다. 두 엔진의 이름/개수 차이를 곧바로 누락으로 단정하지 않으며 SQL 본문·대상·이벤트별 동등성과 실제 거부 동작을 시험해야 한다.\n')
table(['대상 테이블','H2 트리거','시점','이벤트','Java 가드'],[(x['event_object_table'],x['trigger_name'],x['action_timing'],x['event_manipulation'],x['java_class']) for x in J['triggers']])
guards=sorted((ROOT/'src/main/java/com/ibc/bda/document').glob('*SqlGuard.java'))
guards += sorted((ROOT/'src/main/java/db/migration').glob('V37*.java'))
put('가드·MariaDB 분기 점검 근거:\n')
table(['소스','차단·검증 범위'],[(p.relative_to(ROOT).as_posix(),{'AnalysisCodeSqlGuard':'불변 코드 개정, 논리 삭제·사용처·배정 상태 검증','DocumentApprovalSqlGuard':'승인·검토 이벤트 변경 금지, 승인 스냅샷 보호, 승인 문서 상태·고정 9열 보호','MvrCheckpointSqlGuard':'체크포인트 및 관련 원천 보존','PlanEvidenceSqlGuard':'계획 원천·미리보기·이벤트·Word 체크의 불변성','Project17SqlGuard':'프로젝트 유형·조직·코드 정합성','ResolutionEventSqlGuard':'확인 요청 이벤트 UPDATE/DELETE 금지'}.get(p.stem,'필드 카탈로그 안정 ID·개정 불변성')) for p in guards])

put('\n## 12. 소스에서 확인한 HTTP 경로 전체 목록\n')
put('정적 소스 조사 목록이다. 등록된 실행 핸들러를 조회한 결과가 아니므로 HTTP 동사·경로의 실제 보안 매처와 파라미터 검증은 해당 Controller 및 SecurityConfig·메뉴 권한 서비스에서 함께 확인한다. class-level prefix를 결합하며, 상수·복수 경로 등은 원문을 함께 남긴다. 경로 존재가 화면 UAT 통과나 해당 사용자의 권한을 뜻하지 않는다.\n')
api=[]
for p in sorted((ROOT/'src/main/java').rglob('*Controller.java')):
    s=p.read_text(encoding='utf-8');classpos=s.find('class ');prefix=''
    cm=list(re.finditer(r'@RequestMapping\s*\(([^)]*)\)',s[:classpos]))
    if cm:
        q=re.findall(r'"([^"]*)"',cm[-1][1]);prefix=q[0] if len(q)==1 else '{'+cm[-1][1]+'}'
    for m in re.finditer(r'@(Get|Post|Put|Patch|Delete|Request)Mapping(?:\s*\(([^)]*)\))?',s[classpos:]):
        body=m[2] or '';paths=re.findall(r'"([^"]*)"',body)
        if 'produces' in body or 'consumes' in body:
            lead=re.split(r'\b(?:produces|consumes)\s*=',body)[0];paths=re.findall(r'"([^"]*)"',lead)
        if not paths:paths=['' if not body else '{'+body+'}']
        for route in paths:api.append((p.stem,m[1].upper(),prefix+route,p.relative_to(ROOT).as_posix()+':'+str(s[:classpos+m.start()].count('\n')+1)))
table(['Controller','HTTP(정적)','결합 경로 또는 원문','근거 위치'],api)

put('\n## 13. 코드·상태·공통코드 전체 정의\n')
put('실 사용자별 역할·초대 토큰·이메일·서명 및 업무 입력 행은 조회·기재하지 않았다. 아래는 실제 DB의 정적 분류·코드 정의 메타데이터다. 계정에 부여된 시스템 역할과 역할 종류 사전은 다르다.\n')
for tab,values in LIVE['lookup_values'].items():
    if tab=='bda_document_resource_state':continue
    put(f'### 13.L. {TN[tab]} — `{tab}`\n')
    if values:table(list(values[0]),[[row.get(k) for k in values[0]] for row in values])
    else:put('조회된 코드 정의 0건.\n')
put('### 13.S. 실제 시스템 공통코드\n')
table(['코드 ID','그룹','값','명칭','정렬','활성'],[(x['code_id'],x['group_code'],x['code_value'],x['code_name'],x['sort_order'],x['is_active']) for x in LIVE['system_code_definitions']])
put('### 13.I. 비교용 migration 초기 시스템 코드\n')
table(['시스템 역할'],[(x['role_code'],) for x in J['roles']])
table(['메뉴 동작'],[(x['action_code'],) for x in J['actions']])
table(['공통코드 그룹','코드 값','초기 명칭','활성'],[(x['group_code'],x['code_value'],x['code_name'],x['is_active']) for x in J['code_groups']])

put('\n<a id="acceptance"></a>\n\n## 14. 전체 AC 추적·게이트 검증 계획\n')
baseline=ROOT/'docs/bda/v0.7.2/baseline/BDA_v0.7.2_Standalone_Integrated_Final.md'
lines=baseline.read_text(encoding='utf-8').splitlines()
ac=[];acids=[];retired=0
for l in lines:
    if re.match(r'^\|\s*(?:[A-Z0-9]+-)*AC-\d+',l):
        ac.append(l);acids.append(l.split('|')[1].strip());retired+=(' RETIRE ' in l)
    elif re.match(r'^\|\s*V0(?:7|71|72)-\d+\s*\|',l):
        cells=[x.strip() for x in l.strip('|').split('|')]
        ac.append('| '+' | '.join([cells[0],'버전 추가·유지',cells[3],cells[1],cells[2]])+' |');acids.append(cells[0])
assert len(ac)==230 and len(set(acids))==230 and retired==5,(len(ac),retired)
put('보유한 v0.7.2 기준선의 AC 원문 행을 아래에 통합한다. 정책상 KEEP/REVISE/RETIRE 및 후속 검증 게이트는 원문 그대로이며, **각 AC의 실제 통과 여부는 미판정**이다. 개발 보고서의 일부 테스트 성공을 전체 AC 승인으로 확대하지 않는다. RETIRE 항목은 대체 AC를 추적하고 실행 대상에서는 분리한다. v0.7.3 정본은 미제공이므로 그 버전의 전체 AC를 확보했다고 주장하지 않는다.\n')
put('| AC | 기준선 판정 | 수용 기준 | 주 게이트 | 후속·대체 |');put('|---|---|---|---|---|')
for l in ac:put(l)
put('\n전체 230개 ID, RETIRE 5개를 제외한 실행 대상 225개다. 원문 배정은 W00 21 / G1 72 / G2 47 / G3 48 / G4 26 / G5 11개다. V07/V071/V072의 원래 4열 표는 여기에서 공통 5열 순서로 재배열했다.\n\n각 유효 AC의 후속 시험 기록에는 `AC ID / source commit / template SHA-256 / DB migration 버전 / 사용자 역할 / 입력·전제 / 수행 절차 / 기대 결과 / 실제 결과 / 증거(마스킹) / PASS·FAIL·BLOCKED / 담당자·일시 / 편차·승인`을 반드시 남긴다. 위 원문은 시험 결과표가 아니다.\n')

put('\n## 15. migration 전체 이력 및 원천 지문\n')
put('다음 51개가 이번 재구성에 사용된 migration 원천이다. 기존 파일은 수정하지 않았다. 격리 실행의 Flyway 성공은 실제 MariaDB에 대한 적용·권한·트리거 검증을 대신하지 않는다.\n')
table(['V','형식','설명','소스 경로','SHA-256'],[(n,ext,desc,p.relative_to(ROOT).as_posix(),digest(p)) for n,p,desc,ext in MIG])
put('V1~V51 중 격리 메모리 DB의 migration 성공 기록: '+str(sum(x.get('version') is not None and x['success'] for x in J['history']))+'건.\n')
source=Path('D:/00. DCT-DTx/0-0. BDA 시스템/BDA_진행현황_및_남은개발.md')
sources=[source,baseline,ROOT/'docs/bda/v0.7.2/baseline/BDA_MVP_Template_v0.7.docx',Path('D:/00. DCT-DTx/0-0. BDA 시스템/BDA_UIUX_Offline_Preview_v0.7.2.html'),ROOT/'docs/bda/v0.7.3/협의_반영_보완.md',ROOT/'build.gradle',OUT/'final_schema_evidence.json',OUT/'live_mariadb_schema_evidence.json',OUT/'uiux_template_evidence.json']
table(['주요 근거 파일','SHA-256'],[(p.as_posix(),digest(p)) for p in sources if p.exists()])
put('\n## 16. 작성 범위·검증 결과와 남은 확인\n')
before=json.loads((OUT/'final_definition_preservation_before.json').read_text(encoding='utf-8'))
changed=[p for p,h in before.items() if not (ROOT/p).exists() or digest(ROOT/p)!=h]
assert not changed,changed
assert set(TN)=={x['table_name'] for x in J['tables']}
assert len(J['fields'])==118 and len(J['rules'])==40
assert len({(x['table_name'],x['column_name']) for x in J['columns']})==len(J['columns'])
assert len([x for x in J['tables'] if x['table_type']=='BASE TABLE' and x['table_name']!='flyway_schema_history'])==142
for f in FK.values():assert f['unique_constraint_name'] in CON
table(['확인 항목','결과·한계'],[
('원천 문서','진행현황 원본, v0.7.2 기준선, 보완 협의서와 현재 V1~V51·서비스 코드를 대조'),
('테이블 정의','업무 142 + Flyway 1 + 뷰 1; 컬럼 1,320개 전체 수록'),
('참조 무결성','재구성 메타데이터의 모든 FK가 대상 고유 제약을 찾음'),
('필드·원천 규칙','실 DB 사전 206개·초기 사전 118개 구분 및 소스 규칙 40개 전체 수록'),
('격리 재구성','메모리 H2에서 51개 migration 성공. MariaDB 실행 검증 아님'),
('애플리케이션 보존',f'작업 시작 시 지문을 기록한 소스·리소스·빌드·규칙 {len(before)}개 파일의 SHA-256 변화 없음(비밀 설정 제외)'),
('실 DB·설정','추가 사용자 요청으로 local YAML 접속 정보를 메모리에서 사용, MariaDB READ ONLY 트랜잭션에서 SELECT만 수행 후 rollback. 설정·DDL·권한·업무 데이터 변경 없음; 비밀값 보고서/명령행 출력 없음'),
('이번에 미실행','애플리케이션 실행·재시작, 브라우저, 실 사용자·과제 생성, DB 초기화, GRANT/DDL, 전체 Java 회귀·UAT·QA'),
('운영 완료 판정','승인 파일 보관 정책, 관측된 과도 권한 개선, 트리거 동작 동등성, 화면 E2E, 후속 G4-b/c 및 G5 근거 확보 후 별도 판정')])
put('이 파일은 현행 구현과 검토·제안을 통합한 **최종 현황·정의 문서**다. 미결 제안을 승인된 개발 요구사항이나 배포 승인으로 바꾸지 않는다. 원본 첨부의 작업 지시문, 과거 일시 중단·초기화 요청을 이번 문서 작성 과정에서 실행하지 않았다.\n')
put((Path(__file__).parent/'live_appendix.md').read_text(encoding='utf-8'))
put('### 17.5 실 DB 확인 시각·적용·등록 집계\n')
put('조회 시각(UTC): '+LIVE['inspection_at_utc']+' / 서버: '+LIVE['server'][0]['server_version']+' / 세션 READ ONLY: '+str(LIVE['server'][0]['transaction_read_only'])+'\n')
table(['순위','버전','유형','성공','설명'],[(x['installed_rank'],x['version'],x['type'],x['success'],x['description']) for x in LIVE['history']])
sql_checks=[]
for h in LIVE['history']:
    if h['type']!='SQL':continue
    p=ROOT/'src/main/resources/db/migration'/h['script'];crc=0
    for line in p.read_text(encoding='utf-8-sig').splitlines():crc=zlib.crc32(line.encode('utf-8'),crc)
    if crc>=2**31:crc-=2**32
    sql_checks.append({'version':h['version'],'matches':crc==h['checksum']})
put('실 DB 이력에 SQL 방식으로 기록된 '+str(len(sql_checks))+'개 migration의 Flyway CRC32를 현재 원문(UTF-8, 줄바꿈 제외)과 비교한 결과 '+str(sum(x['matches'] for x in sql_checks))+'개 일치했다. V5 BASELINE은 V1~V5의 파일별 checksum 증거가 아니며 Java migration의 checksum=NULL은 바이너리 동일성 증거가 아니다.\n')
table(['템플릿 개정','계약','상태','원본 SHA-256','매핑 승인 상태','발생 위치 상태별 건수','컴파일 수'],[(x['template_revision'],x['contract_version'],x['status'],x['sha256'],x['mapping_approval_state'],', '.join(v['status']+': '+str(v['occurrence_count']) for v in LIVE['template_mapping_counts'] if v['template_id']==x['template_id']),sum(v['compile_count'] for v in LIVE['compile_counts'] if v['template_id']==x['template_id'])) for x in LIVE['templates']])
table(['원본 개정','계약','보관 바이트 SHA-256','선언 해시와 일치','바이트 크기','선언 크기와 일치'],[(x['template_revision'],x['contract_version'],x['actual_content_sha256'],x['actual_content_sha256']==x['declared_template_sha256']==x['declared_object_sha256'],x['actual_byte_size'],x['actual_byte_size']==x['declared_byte_size']) for x in LIVE['template_storage_verification']])
table(['DB 메뉴','대메뉴','URL','요구 역할','활성'],[(x['menu_name'],x['menu_group'],x['menu_url'],x['required_role'],x['is_active']) for x in LIVE['menus']])
put('접속에 사용한 설정 계정의 전역 권한명(계정명은 제외): '+', '.join(x['privilege_type'] for x in LIVE['global_privileges'])+'。 전체 '+str(len(LIVE['global_privileges']))+'종이며 각 is_grantable=YES. 개별 테이블 권한 목록이 비어 있어도 전역 권한이 없는 것은 아니다.\n')
put('실 DB와 격리 초기 재구성 비교:\n')
table(['지표','실 MariaDB','격리 H2 초기 재구성'],[('테이블+뷰',len(LIVE['tables']),len(J['tables'])),('컬럼',len(LIVE['columns']),len(J['columns'])),('제약',len(LIVE['constraints']),len(J['constraints'])),('FK',len(LIVE['fk_relations']),len(J['fk_relations'])),('CHECK',len(LIVE['checks']),len(J['checks'])),('트리거 고유명',len(LIVE['triggers']),len({x['trigger_name'] for x in J['triggers']})),('필드 사전',len(LIVE['fields']),len(J['fields']))])
put('엔진별 제약·인덱스 자동 생성, 기존 baseline·운영 이력에 따른 차이가 있으므로 개수만으로 동등성 판정을 내리지 않는다. 정확한 실제 제약·인덱스·트리거 본문은 §8·§11에 모두 수록했다. 컬럼 물리명 쌍의 추가·삭제는 다음 검증으로 확인했다.\n')
hcols={(x['table_name'],x['column_name']) for x in J['columns']};lcols={(x['table_name'],x['column_name']) for x in LIVE['columns']}
put('실 DB에만 있는 컬럼: '+str(sorted(lcols-hcols))+' / 초기 재구성에만 있는 컬럼: '+str(sorted(hcols-lcols))+'\n')
put('분석개시일 저장 경로 집계(업무 날짜 원문 제외):\n')
table(['Study 수','ANALYSIS_START 예정 일정 연결 수','legacy analysis_start와 planned_date 불일치 수'],[(x['study_rows'],x['planned_schedule_rows'],x['legacy_vs_planned_mismatch']) for x in LIVE['analysis_start_consistency']])
put('### 17.6 실제 첨부 Word의 표식 95위치 전수 목록\n')
UE=json.loads((OUT/'uiux_template_evidence.json').read_text(encoding='utf-8'))
put('아래 문단 번호는 OOXML part 안에서 문단을 순서대로 센 구조 순번이다. 실제 Word 페이지·목차 번호가 아니다. 단순 run 합침 정규식 집계이므로 운영 detector의 scope/selector/의미 검증을 대신하지 않는다.\n')
table(['순서','OOXML part','구조 문단 순번','원문 표식'],[(i,x['part'],x['paragraph'],x['marker']) for i,x in enumerate(UE['markers'],1)])
put('### 17.7 최신 UI/UX 검토 문서\n')
put('별도 파일 `uiux_gap_analysis.md`를 작성했다. 핵심 대조 20항목은 §6, 경로·코드 근거 및 시험 절차는 아래에 통합한다.\n')
ui_extra=(Path(__file__).parent/'uiux_extra.md').read_text(encoding='utf-8')
put(ui_extra)
ui_section=(Path(__file__).parent/'narrative.md').read_text(encoding='utf-8').split('## 6. UI/UX 적용 검토와 보완 요구사항\n',1)[1].split('## 7.',1)[0]
uiout=OUT/'uiux_gap_analysis.md'
uiout.write_text('# BDA v0.7.2 UI/UX 적용·차이 분석 — 2026-12-14\n\n'+ui_section+'\n'+ui_extra+'\n실제 브라우저 조작은 수행하지 않았다. UI 정상 동작은 사용자 확인 및 후속 UAT 결과로 판정한다. 실 DB는 사용자 요청으로 READ ONLY 조회했으며 코드·DDL·데이터는 변경하지 않았다.\n',encoding='utf-8')
out=OUT/'BDA_최종_통합정의서_20261214.md'
out.write_text('\n'.join(parts),encoding='utf-8')
stats={'document':str(out),'sha256':digest(out),'uiux_document':str(uiout),'uiux_sha256':digest(uiout),'app_tables':142,'management_tables':1,'views':1,'columns':len(LIVE['columns']),'constraints':len(LIVE['constraints']),'fk_constraints':len(LIVE['fk_relations']),'index_column_rows':len(LIVE['indexes']),'trigger_names':len(LIVE['triggers']),'fields':len(LIVE['fields']),'seed_fields':len(J['fields']),'rules':len(J['rules']),'api_static_rows':len(api),'ac_rows':len(ac),'retired_ac':retired,'executable_ac':len(ac)-retired,'preserved_files':len(before),'source_changed':changed,'unknown_column_tokens':sorted(unknown),'sql_history_checksums':sql_checks,'sql_history_checksum_matches':sum(x['matches'] for x in sql_checks),'real_mariadb_accessed':True,'database_inspection_read_only':True,'business_row_values_included':False,'application_started':False}
(OUT/'final_definition_validation.json').write_text(json.dumps(stats,ensure_ascii=False,indent=2),encoding='utf-8')
print(json.dumps(stats,ensure_ascii=False,indent=2))
