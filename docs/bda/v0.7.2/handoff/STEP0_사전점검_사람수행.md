# STEP 0. 사전 점검 (사람이 수행 — Claude Code는 하지 않음)

대상: `D:\WORKSPACE\bda` (Codex 개발, GitHub 미등록, Eclipse 시험 중). PowerShell에서 이 폴더로 이동해 진행한다. 최상위 폴더 목록(`.gradle .settings backups bin build data design docs gradle outputs scripts src`)에는 `.git`이 보이지 않았다. 0-2에서 확인하고, 없으면 0-4에서 사람이 저장소를 만든다. 3번까지는 비파괴이며, 4번만 새 파일을 만든다.

## 0-1. Eclipse·실행 중 프로세스 정리
- Eclipse의 서버/Spring Boot 앱을 중지하고, Project > Build Automatically를 끈다. 저장하지 않은 편집은 저장한다.
- `gradlew --stop`으로 Gradle 데몬을 종료한다.
- Claude Code가 작업하는 동안 Eclipse에서 같은 파일을 편집하지 않는다.

## 0-2. 현재 상태 기록 (읽기 전용)
```powershell
cd D:\WORKSPACE\bda
Test-Path .git
git status --short          # .git이 있을 때만
git branch --show-current
git log --oneline -10
git remote -v
Get-Content .settings\org.eclipse.core.resources.prefs
Get-ChildItem -Force | Select-Object Name, LastWriteTime
```
`Test-Path .git`이 `False`이면 버전 이력이 없다. 이 경우 백업이 유일한 복구 수단이므로 0-3을 반드시 먼저 한다. 위 결과를 메모해 둔다. 상위 폴더 `D:\WORKSPACE`가 다른 저장소(CRM 등)의 하위인지도 `git -C D:\WORKSPACE rev-parse --show-toplevel`로 확인한다.

## 0-3. 비파괴 백업 (저장소 밖)
```powershell
$ts = Get-Date -Format yyyyMMdd_HHmm
New-Item -ItemType Directory -Force D:\WORKSPACE\_backup | Out-Null
robocopy D:\WORKSPACE\bda D:\WORKSPACE\_backup\bda_$ts /E /XD build .gradle bin backups outputs data /XF *.log
```
- robocopy 종료 코드 0~7은 성공이다. `data`, `outputs`, `backups`는 실데이터나 생성 문서가 있을 수 있고 용량도 커서 제외했다. 복구에 필요하면 보호된 위치에 따로 보관한다. 폴더 안의 `backups`는 기존 백업이므로 지우거나 옮기지 않는다.
- 개발 DB 백업(스키마+데이터)은 DBA 또는 본인이 따로 수행한다. Codex가 개발 DB에 DDL을 이미 적용했을 수 있다.
- W00-b용 스키마는 데이터 없이 뽑는다(읽기 전용 계정 권장, 비밀번호는 프롬프트로 입력, 운영 DB 금지):
```powershell
New-Item -ItemType Directory -Force D:\WORKSPACE\bda\docs\bda\v0.7.2\W00\input | Out-Null
mysqldump -h <host> -u <readonly_user> -p --no-data --routines --skip-add-drop-table <db_name> > D:\WORKSPACE\bda\docs\bda\v0.7.2\W00\input\schema_nodata.sql
```

## 0-4. 저장소 만들기 / 스냅샷 커밋 (사람이 수행)
`.git`이 없는 경우 (있으면 `git switch -c codex/wip-snapshot-$ts` 후 아래 add·commit만):
```powershell
cd D:\WORKSPACE\bda
git init -b main
```
`.gitignore`를 먼저 만든다(없거나 불충분하면). 최소 제안:
```
build/
bin/
.gradle/
data/
outputs/
backups/
*.log
application-*.properties
application-*.yml
.env
.env.*
```
`application.properties` 자체에 접속정보가 있으면 그 파일도 제외하거나 마스킹본으로 대체한다. 그다음:
```powershell
git status --short        # 커밋 대상 검토: data/outputs/backups/비밀 설정이 보이면 제외
git add -- src docs gradle design scripts build.gradle settings.gradle   # 실제 존재·검토한 항목만 나열
git commit -m "snapshot: Codex WIP before Claude Code handoff (unapproved baseline)"
```
- `git add -A`는 쓰지 않는다. `scripts/`에 접속정보가 있으면 그 파일을 먼저 확인한다.
- 이 커밋은 승인이 아니라 "인수 시점 기록"이다. 커밋 해시를 메모한다.

## 0-5. 기준선 배치와 해시 대조
이 패키지의 내용을 저장소 루트(`D:\WORKSPACE\bda`)에 복사한다. 이미 있는 `CLAUDE.md`, `.claude\settings.json`은 덮어쓰지 말고 병합한다. `docs` 아래 기존 파일과 겹치는지 확인한다.
```powershell
cd D:\WORKSPACE\bda\docs\bda\v0.7.2\baseline
Get-FileHash -Algorithm SHA256 * | Format-Table Hash, Path
Get-Content SHA256SUMS.txt
```
세 줄의 해시가 `SHA256SUMS.txt`와 같아야 한다.

## 0-6. 민감 설정 마스킹본
`application*.properties`/`yml`은 Claude Code가 읽지 못하도록 막아 두었다. 스택 확인에 필요하면 비밀번호·접속주소·토큰을 지운 복사본을 `docs\bda\v0.7.2\W00\input\application.masked.txt`로 둔다.

## 0-7. 작업 브랜치와 실행
```powershell
git switch -c claude/bda-w00
claude
```
- 실행 후 `/permissions`로 deny 목록이 적용됐는지 확인한다.
- Windows에서의 Claude Code 설치 요건(Git Bash 등)은 공식 문서를 확인한다. WSL이면 경로는 `/mnt/d/WORKSPACE/bda`이다.
- 각 W00 하위 단계는 새 세션에서 `prompts\W00-x_*.md` 내용을 붙여 넣어 시작한다.

## 0-8. 승인 기록은 사람이 작성
W00이 끝나면 `approval_record_TEMPLATE.md`를 복사해 사람이 채운다. Claude Code는 이 파일을 만들거나 채우지 않는다.
