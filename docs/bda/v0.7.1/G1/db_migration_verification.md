# G1-1 로컬 DB 적용·초기화 검증

2026-12-08. 사용자 추가 지시 “실 DB 변경·초기화도 진행해줘”, “local DB”를 로컬 bda G1 실행 범위로 적용했다. W00 읽기 제한을 소급 변경한 것이 아니다. 관리자 설정을 사용한 이번 작업은 새로 요청된 로컬 변경 작업이다. 외부/운영 호스트·다른 catalog는 CLI에서 거부한다.

## 적용 결과

- MariaDB11.4.2 / local bda. 실제 최종 migration **V46** 적용, 자동 baseline/repair/clean 없음.
- V44: 기존 template/occurrence/mapping_issue에 계약·조사·SDT/fingerprint·분류 메타데이터 추가. 기존 reset 기록에 backup_mode 추가와 backup_sha256 nullable; 무백업이면 hash NULL을 강제하며 가짜 hash 미기록.
- V45: 기존 mapping 상태 사전에 UNMAPPED/REVIEW_REQUIRED/AUTO_CONFIRMED/DEFERRED 추가. 기존 PROPOSED/CONFIRMED 유지. 기존 데이터의 상태 자동 변경 없음.
- V46: 기존 occurrence CHECK2개를 legacy+canonical 상태 호환 제약으로 교체. CONFIRMED/AUTO_CONFIRMED에 binding group 필요; 미검토를 승인 상태로 승격하지 않음.
- 기존 V1~V43 migration 소스는 수정하지 않았다. 새로운 중복 마스터 테이블을 만들지 않았다.

## 초기화와 보존

초기화는 한 번만 적용했다. Project/Study를 root로 FK별 실제 대상 키를 계산해 연결된 초안·선택/일정/담당자·시험 snapshot/output·과제 field audit 참조를 삭제했다. 무관한 코드/기관/자재·사용자·권한·메뉴·독립 AI·일반 감사 기록과 템플릿 원본은 보존했다. 공유 object는 다른 참조가 남으면 유지하고 초기화 대상에서 발생한 미참조 파생 object만 삭제했다. 임시 키 목록은 삭제 연산용 세션 임시 테이블이며 복구용 원본 데이터 복사본이 아니다.

`local_reset_result.json`: 적용 APPLIED, 보호 대상28개 테이블의 서버 계산 CHECKSUM 동일, DELETE guard3개 복원, FK 비활성화0, 복구용 데이터 백업0. 기존 reset 감사에는 NONE_USER_REQUEST/NULL backup hash로 실제 기술 실행을 기록했다. 코드 검토 사건이 참조되는 초기화는 도구에서 거부하며, 이번 대상에는 해당 사건0이었다. 일반 ba_audit_events는 유지하고 과제와 연결된 field delta/impact만 제거했다.

최종 root: **{'bda_project': 0, 'bda_study': 0, 'bda_study_document': 0}**. FK 제약 **374개**를 anti-join으로 확인해 고아 참조 제약0. 기존 trigger66개의 본문이 사전 metadata와 동일하다. FK checks=1. 기존 V35의 미사용 표3개는 이미 없어 추가 DROP하지 않았다. 그 밖의 빈 표를 미사용이라고 추측해 삭제하지 않았다.

## 트랜잭션 한계와 시험

삭제 DML은 자체 transaction이고 SQL/비검사 예외 및 사후 검증 실패 시 rollback한다. 임시 키를 제외한 사용자 데이터 백업은 만들지 않는다. DELETE guard DDL은 DML transaction 전후에 분리하고 원본 SHOW CREATE 정의를 메모리로 유지해 복원한다. MariaDB DDL의 implicit commit 때문에 migration/trigger DDL 전체가 하나의 rollback 단위라는 주장을 하지 않는다. 임시 CREATE와 일반 DDL의 차이는 [MariaDB implicit commit 문서](https://mariadb.com/docs/server/reference/sql-statements/transactions/sql-statements-that-cause-an-implicit-commit), 서버 계산 체크섬의 SELECT/EXTENDED 의미는 [CHECKSUM TABLE 문서](https://mariadb.com/docs/server/reference/sql-statements/table-statements/checksum-table)를 참고했다.

H2 합성 시험: 공유 Blob 보존·self-reference 삭제 순서·미승인/비검토 문서 차단·알 수 없는 child 차단·SQL 및 runtime 예외 rollback·코드 검토 이력 보호·로컬 target guard·기존 backup 증거/상태 제약 호환. 실제 로컬 DB에서는 삭제를 반복해 검증하지 않았고 사전 preview/한 번의 apply/사후 읽기 검증으로 확인했다. migration은 이미 적용되어 재개 시 Flyway validate 후 필요한 새 버전만 적용해야 한다.

BACKUP_REFERENCE는 과거 기록의 참조값 보존이며 백업 파일 실재·복구 가능성을 이번에 검증했다는 뜻이 아니다. 새 초기화는 NONE_USER_REQUEST/NULL로 명확히 구분했다.
