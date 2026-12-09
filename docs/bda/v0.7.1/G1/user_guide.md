# 템플릿 구조 확인 사용 안내

Eclipse의 **bda - BdaApplication을 재시작한 뒤** 문서 자동화 관리 → 문서 템플릿 → BDA_MVP_Template_v0.7.docx(버전2) → **구조·검토 목록**을 연다. 실행 설정/port8180/application-local.yaml은 변경하지 않았다. 앱 재시작과 실제 화면 동작 확인은 사용자가 진행한다.

- 입력 표식: 원본95곳의 항목·출력 story·기존 입력영역/신규 생성 대상·위치 식별정보를 조회한다.
- 검색/표식 종류: 이름·출력 영역 등으로 찾고 단일 값/시약·기기 표의 열/복합 문안/문법 오류를 구분한다. 페이지당50건이다.
- 전체 목차:45개 구조와 목차별 표식 수를 확인한다. 5.3/7~12장도 목록에 있지만 입력/발행 완료를 의미하지 않는다.
- 문구 확인 목록:362개 후보 위치를 조회한다. 오류 확정 수가 아니며 자동 삭제/정적 승인하지 않는다. 업무 분류·사유·근거를 저장하는 절차는 다음 G1-2 범위다.
- 구조 다시 확인: 문서 템플릿 WRITE 권한 필요. 원본/결과가 같으면 데이터·개정·감사를 중복 추가하지 않는다. VIEW만 있으면 조회만 가능하다.

현재 템플릿은 DRAFT 검토 후보다. 실제 field ID·기관/담당자/일정 역할·코드 revision의 매핑 확정 및 업무 승인 전에는 작성/출력에 사용하지 않는다. Word 실제 페이지/좌표와 치환 결과 확인은 후속 G3 출력 검증에서 제공한다.

## 개발용 명시 실행

오프라인 원본 조사(기본값은 DB 미접속):

```powershell
.\gradlew.bat setupTemplateV071 '-PbdaV071Template=D:/00. DCT-DTx/0-0. BDA 시스템/BDA_MVP_Template_v0.7.docx'
```

등록은 추가로 bdaV071Apply=true, bdaConfirmLocal=true, bdaV071Actor의 승인된 운영 계정 ID가 모두 필요하다. 계정 비밀번호를 명령 인자/보고서에 넣지 않는다. localhost/bda 외에는 거부한다. 업무 승인은 하지 않는다.

로컬 과제 초기화는 `resetLocalProjectDrafts`의 기본값이 preview이다. 실제 apply에는 bdaLocalResetApply=true/bdaConfirmLocal=true/bdaResetNoBackup=true/운영 계정이 필요하다. **이번 초기화는 이미 완료됐으므로 화면 확인을 위해 다시 적용할 필요가 없다.** 일반 build/test/app startup에는 초기화가 연결되어 있지 않다.

기술 확인 경로: `/admin/document-templates/86cb7db4-8fc0-43c8-a94b-eeb4e2acd6df/structure`. template ID는 이번에 새로 생성한 기술 식별자이며 사용자/시험 원본값이 아니다.
