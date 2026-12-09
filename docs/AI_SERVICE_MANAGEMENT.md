# AI 서비스 및 모델 관리

CRM의 AI 서비스 관리 화면·Controller·동기화/생성 테스트 서비스·Provider 클라이언트·DTO 계약을 확인해 BDA에 구현했다. 명시적 이관 도구로 CRM의 AI 서비스·모델 데이터를 BDA DB에 복사할 수 있다. CRM 원본은 읽기 전용으로 유지하며 운영 중에는 별도 BDA DB를 사용한다. 화면은 기존 BDA 레이아웃과 권한 체계를 사용한다.

## 적용

실행 중인 BdaApplication을 종료하고 프로젝트 루트에서 스키마 변경 전용 계정으로 migration을 실행한다.

```powershell
.\scripts\Update-Database.ps1 -MigrationUser <스키마변경계정>
```

V5는 다음 6개 테이블과 메뉴를 추가한다. V6는 CRM 이관 이력·ID 매핑 테이블 2개와 모델 기본/메타데이터 필드를 추가한다. 기존 migration은 수정하지 않는다.

| 테이블 | 용도 |
| --- | --- |
| ba_ai_services | Provider/Adapter, 주소, 암호화 또는 환경변수 credential 참조, timeout, 상태·설정 revision |
| ba_ai_models | 서비스별 model ID 고유성, 발견 정보, 관리자 표시명·요금·활성·출력/JSON/Thinking 설정 |
| ba_ai_sync_jobs | 동기화/생성 테스트 작업, 요청자, 설정 revision, 상태, 집계·안전한 오류, 시각 |
| ba_ai_service_job_locks | 서비스별 단일 활성 작업 및 만료 lease |
| ba_ai_generation_tests | 모델 소속·설정 revision을 고정한 테스트 결과, 성공 응답 SHA-256 |
| ba_ai_model_policies | AI_TEST 기본 모델, 유료·요금 미확인 테스트 허용, 테스트 출력 제한 |

런타임 DB 계정이 테이블별 권한을 사용하면 새 6개 테이블의 SELECT/INSERT/UPDATE/DELETE 권한을 DB 관리자가 부여한다. 기존 bda 스키마 전체 권한이면 별도 추가가 필요하지 않다. H2 초기화 도구는 6개 테이블 권한을 처리한다. 감사 테이블의 UPDATE/DELETE 권한을 추가하지 않는다.

Eclipse에서 프로젝트 Refresh 후 **bda - BdaApplication**을 재실행한다. `application-local.yaml`은 자동 수정하지 않는다. 실제 이관은 아래 명시적 운영 명령으로만 실행한다.

## 메뉴와 권한

- 화면·API 경로: `/admin/ai-services`. CRM의 두 가지 경로 접두사를 BDA에서는 한 경로로 통일했다.
- SYSTEM_ADMIN은 기존 정책대로 자동 조회한다. 설정 저장·연결·동기화·생성 테스트는 `ai-services:WRITE`가 필요하다.
- V5는 기존 SYSTEM_ADMIN 중 사용자 관리 WRITE를 가진 운영 계정에 신규 AI 메뉴 WRITE를 부여한다.
- ADMIN은 권한 관리 화면에서 **AI 서비스 관리 VIEW+WRITE**를 부여받아 관리한다. VIEW만 있으면 조회만 가능하다. USER에 작업 권한을 주어도 역할 조건 때문에 접근할 수 없다.
- 모든 변경 POST는 CSRF 검사, 서버 권한 검사 및 감사 기록을 적용한다. 화면과 API 응답에서 credential 값을 제외한다.

## 첫 실행: 외부 호출 없는 MOCK 검증

1. 새 AI 서비스 등록에서 서비스 코드 `TEST_MOCK`, Provider/Adapter `MOCK`, 구분 `LOCAL`, Base URL `mock://local`, 인증 `NONE`을 입력한다. 서비스 활성은 해제하고 변경 사유를 입력한다.
2. **연결 설정 변경 시 저장 후 자동 동기화**를 선택해 저장하거나, 저장 후 **연결 확인 및 모델 동기화**를 누른다.
3. 발견된 `mock-text-v1` 모델의 설정을 열어 모델 활성을 선택하고 저장한다. 발견 모델의 최초 상태는 비활성이다.
4. 모델 설정 아래 테스트 호출 확인을 체크하고 **선택 모델 생성 테스트**를 실행한다. MOCK은 고정 응답으로 동작하며 외부 호출·과금이 없다.
5. 성공 후 서비스 설정에서 서비스 활성을 선택한다. 필요하면 모델을 AI_TEST 기본 모델로 지정한다.

## 실제 Provider 설정

| Provider/Adapter | 서비스 구분 | 기본 Base URL | 인증 |
| --- | --- | --- | --- |
| OLLAMA | LOCAL | http://192.168.2.121:11434 | NONE |
| OPENAI | EXTERNAL | https://api.openai.com/v1 | API_KEY |
| GEMINI | EXTERNAL | https://generativelanguage.googleapis.com/v1beta | API_KEY |
| ANTHROPIC | EXTERNAL | https://api.anthropic.com/v1 | API_KEY |
| OPENAI_COMPATIBLE | EXTERNAL | 서버에 허용된 호환 API Base URL | API_KEY |

기본 Ollama 주소는 CRM에서 확인한 사내 주소와 localhost/127.0.0.1의 11434 포트다. 실제 주소가 다르면 `BDA_AI_OLLAMA_URLS`에 정확한 Base URL을 쉼표로 구분해 추가한다. 호환 API는 `BDA_AI_COMPATIBLE_URLS`로 허용 목록을 설정하며 HTTPS만 허용한다. 기본 호환 URL은 Groq/OpenRouter/Mistral/DeepSeek의 API Base URL이다. 요청 리다이렉트는 따라가지 않는다. URL에 인증정보·query·fragment를 포함할 수 없다.

CRM과 동일하게 LOCAL(Ollama/MOCK)은 선행 연결·생성 테스트 없이 활성 상태로 저장할 수 있다. EXTERNAL은 연결·인증 및 모델 생성 테스트 후 활성화한다. 외부 검증 전 활성 요청은 설정을 비활성 상태로 저장하고 안내한다. 설정 변경 시 기존 검증 상태를 초기화하며 자동 동기화를 선택하면 새 설정으로 연결 확인을 진행한다. 외부 Provider 호출에는 외부 전송 허용이 필요하다. CRM 이관 시에는 원본의 활성·검증 상태를 그대로 보존한다.

서비스 등록·설정 변경에서 자동 동기화를 선택하면 실제 Provider에 모델 목록 조회를 요청한다. 실제 키를 설정한 뒤 해당 기능을 사용할 때 호출이 발생한다. 개발 검증은 MOCK/로컬 테스트 서버만 사용하며 운영 Provider를 호출하지 않는다.

## API Key

- 권장: `env:BDA_AI_OPENAI_KEY`처럼 환경변수 참조를 입력한다. 변수명은 영문 대문자·숫자·_를 사용한다. 값은 실행 프로세스의 환경변수 또는 Spring Environment에서 조회한다.
- CRM처럼 화면에 실제 API Key를 직접 입력해 저장할 수 있다. 별도 마스터 키 설정이 없으면 `data/secrets/ai-master.key`에 로컬 키를 자동 생성하고 AES-256-GCM으로 암호화한다. 키 파일은 실행 사용자만 접근하도록 제한하며 Git 추적 대상에서 제외한다. DB에는 API Key 평문을 저장하지 않는다.
- DB와 로컬 키 파일을 함께 백업한다. 실행 위치를 바꾸면 같은 키 파일을 `BDA_AI_MASTER_KEY_FILE`로 지정한다. `BDA_AI_MASTER_KEY`에 32바이트 키의 Base64 값을 설정하는 기존 운영 방식도 지원하며, 설정한 값이 있으면 파일보다 우선한다.
- 마스터 키를 바꾸면 이전 값으로 암호화한 credential을 읽을 수 없으므로 키 교체/재등록 절차가 필요하다. 환경변수 참조 방식에는 이 암호화 키가 필요하지 않다.
- 수정 시 공란은 기존 값 유지, 새 입력은 교체, **기존 Credential 삭제**는 명시적 삭제다. 교체·삭제 시 credential revision을 증가시킨다. 기존 키를 화면에 다시 채우지 않는다.
- 환경변수의 실제 키 값을 회전한 경우 같은 `env:...` 참조를 다시 입력해 저장하고 재검증한다. 프로세스 환경변수를 변경했다면 앱도 재시작한다.

공통 설정 예시(기존 `bda:` 아래 합치며 비밀값 자체는 소스에 저장하지 않는다):

```yaml
bda:
  ai:
    master-key: ${BDA_AI_MASTER_KEY:}
    master-key-file: ${BDA_AI_MASTER_KEY_FILE:./data/secrets/ai-master.key}
    ollama-urls: ${BDA_AI_OLLAMA_URLS:http://192.168.2.121:11434,http://localhost:11434,http://127.0.0.1:11434}
    compatible-urls: ${BDA_AI_COMPATIBLE_URLS:https://api.groq.com/openai/v1,https://openrouter.ai/api/v1,https://api.mistral.ai/v1,https://api.deepseek.com/v1}
```

## 모델 동기화와 생성 테스트

- 동기화는 설정을 snapshot으로 고정해 비동기로 실행한다. 웹 요청은 작업 ID를 반환하고 화면이 진행 상태를 조회한다. 네트워크 호출 동안 DB 트랜잭션/행 잠금을 유지하지 않는다.
- 같은 설정·같은 종류의 실행 요청은 진행 중인 작업을 재사용한다. 서비스별 DB lease로 단일 활성 작업을 보장한다. 설정 변경 후 자동 동기화를 선택하면 이전 작업을 STALE로 마감하고 새 설정의 작업을 시작한다.
- Provider 페이지를 최대 20개/모델 2,000개, 응답 2MiB 이내로 처리한다. 전체 모델을 정상 조회한 경우에만 반영한다. 빈 목록·부분 조회·인증 실패 시 기존 모델을 삭제하거나 전체 비활성화하지 않는다.
- 동기화는 관리자 표시명·활성·요금·JSON/Thinking·출력 설정·기본 모델 정책을 보존한다. 기존에 발견됐으나 완전한 새 목록에서 사라진 모델은 `UNAVAILABLE`로 표시한다. 모델과 과거 테스트/작업 기록은 보관한다.
- 목록 API가 미지원이면 모델을 수동 등록하고 개별 생성 테스트를 실행할 수 있다. 성공한 생성 테스트도 연결·인증 확인으로 인정한다.
- 고정 문장 `Reply with OK only.`로 텍스트 응답 여부를 검증한다. 실제 문서·과제·개인정보를 전송하지 않는다. 성공 응답 원문 대신 SHA-256을 보관한다.
- CRM 관리 화면처럼 비활성·요금 미확인 모델도 생성 가능 여부를 테스트할 수 있다. 모델 활성이나 요금 분류를 선행 조건으로 요구하지 않는다. 관리자 WRITE·CSRF·외부 전송 허용 및 테스트 호출 확인을 적용하며, 고정 문장과 8~128 토큰 출력 제한을 사용한다. 요금/쿼터에 따라 비용이 발생할 수 있다.
- JSON/Thinking 필드는 모델 관리 설정이며 고정 생성 테스트에서 해당 출력 형식이나 추론 기능까지 검증하는 것은 아니다. 뉴스레터 및 보고서 본문 생성은 포함하지 않는다.

## 상태 및 복구

QUEUED/RUNNING → SUCCEEDED 또는 FAILED/PARTIAL/EMPTY/AUTH_FAILED/UNSUPPORTED/RATE_LIMITED/POLICY_BLOCKED/STALE/INTERRUPTED를 기록한다. 설정·credential/model revision이 달라진 결과는 최신 상태에 덮어쓰지 않는다. 예외나 HTTP 오류 원문·API Key는 화면/감사 메시지에 남기지 않는다.

워커는 2개, 대기열은 20개다. 동기화 lease는 300초, 생성 테스트는 1,000초다. 만료 lease는 시작 시/60초 주기 복구에서 INTERRUPTED로 마감하며 관리자가 재시도한다. 프로세스 중단 후 즉시 실행을 재개하거나 무제한 자동 재시도를 수행하지 않는다.

## 확인한 공식 API 계약

- Ollama: [모델 목록](https://docs.ollama.com/api/tags), [생성](https://docs.ollama.com/api/generate)
- OpenAI: [모델 목록](https://developers.openai.com/api/reference/resources/models/methods/list), [Responses 생성](https://developers.openai.com/api/reference/resources/responses/methods/create)
- Gemini: [모델 목록](https://ai.google.dev/api/models), [generateContent](https://ai.google.dev/api/generate-content)
- Anthropic: [모델 목록](https://platform.claude.com/docs/en/api/models/list), [Messages](https://platform.claude.com/docs/en/api/http/messages)

어댑터 계약은 로컬 HTTP 테스트 서버에서 확인한다. 각 계정의 실제 API Key·네트워크·모델 접근 권한·요금은 운영에서 연결 확인/생성 테스트로 별도 확인해야 한다.

## CRM 기존 데이터 가져오기

```powershell
# 원본/대상 설정은 각 프로젝트 application-local.yaml에서 메모리로 읽는다. 비밀값은 출력하지 않는다.
.\scripts\Import-CrmAi.ps1
# V6 적용 후 이관: CRM SELECT만 수행, BDA 트랜잭션으로 등록
.\scripts\Import-CrmAi.ps1 -Apply -Migrate
```

기존 BDA가 수동 DDL로 만들어져 Flyway 이력이 없는 경우에는 `-Apply -Migrate -BaselineVerifiedV5`를 사용한다. V5 기준 테이블/컬럼/타입/PK/고유키/FK와 일치하는지 대조한 뒤에만 baseline 5를 등록하고 V6를 적용한다. 불일치 시 중단하며 자동으로 테이블을 재생성하지 않는다.

- 기본 CRM 경로는 D:/WORKSPACE/crm/crm이며 `-SourceRoot`로 지정할 수 있다. 실제 대상 DB가 bda인지 검사한다.
- 서비스는 service_code, 모델은 서비스/model_code 및 원본 ID 매핑으로 중복을 방지한다. 이미 이관했거나 BDA에 있는 항목의 편집값은 재이관으로 덮어쓰지 않는다. 활성 작업이 있으면 이관을 중단한다.
- 기존 BDA 서비스는 삭제하지 않는다. CRM의 서비스명·Provider/주소·활성/외부 전송·문서/요금 URL·timeout·검증 상태, 모델명·활성·서비스별 기본·요금·토큰/JSON/Thinking·메타데이터를 보존한다. 가용성 AVAILABLE/NOT_LISTED는 BDA의 LISTED/UNAVAILABLE로 대응한다.
- CRM 직접 API Key는 BDA 로컬 키로 암호화해 옮긴다. CRM 환경변수 참조가 이관 프로세스에서 해석되면 암호화하고, 해석되지 않으면 참조를 유지해 결과에 건수를 표시한다.
- 원본 job 실행 이력을 BDA 실행 이력으로 가장하지 않는다. 가져온 상태에는 CRM 이관 표시를 하며, 최신 상태는 관리자가 연결 확인으로 검사한다. 이관 중 실제 AI Provider 호출은 없다.
- 이관은 한 트랜잭션으로 처리하며 실패 시 서비스·모델·매핑·이력을 롤백한다. 커밋 후 원본과 대상의 핵심 설정 및 암호화한 credential이 일치하는지 값 노출 없이 대조한다.
