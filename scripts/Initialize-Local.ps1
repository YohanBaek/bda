param([string]$AdminId = 'admin', [Parameter(Mandatory=$true)][string]$AdminEmail)
$ErrorActionPreference = 'Stop'
$projectRoot = [System.IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..'))
function Read-Secret([string]$Prompt) {
    $secure = Read-Host $Prompt -AsSecureString
    return [System.Net.NetworkCredential]::new('', $secure).Password
}
$keys = @('BDA_MIGRATION_URL','BDA_MIGRATION_APPROVE_TARGET','BDA_MIGRATION_USER','BDA_MIGRATION_PASSWORD','BDA_DB_PASSWORD','BDA_BOOTSTRAP_USER','BDA_BOOTSTRAP_EMAIL','BDA_BOOTSTRAP_PASSWORD')
$previous = @{}
foreach($key in $keys) { $previous[$key] = [Environment]::GetEnvironmentVariable($key,'Process') }
Push-Location $projectRoot
try {
    $dbPath = (Join-Path $projectRoot 'data/bda').Replace('\','/')
    $env:BDA_MIGRATION_URL = "jdbc:h2:file:$dbPath;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_ON_EXIT=FALSE"
    $env:BDA_MIGRATION_APPROVE_TARGET = $env:BDA_MIGRATION_URL
    $env:BDA_MIGRATION_USER = 'schema_owner'
    $env:BDA_MIGRATION_PASSWORD = Read-Secret '스키마 관리용 비밀번호(보관 필요)'
    $env:BDA_DB_PASSWORD = Read-Secret '앱 실행용 bda 계정 비밀번호(보관 필요)'
    $env:BDA_BOOTSTRAP_USER = $AdminId
    $env:BDA_BOOTSTRAP_EMAIL = $AdminEmail
    $env:BDA_BOOTSTRAP_PASSWORD = Read-Secret '최초 관리자 임시 비밀번호(영문/숫자/특수문자, 12자 이상)'
    if([string]::IsNullOrWhiteSpace($env:BDA_MIGRATION_PASSWORD) -or [string]::IsNullOrWhiteSpace($env:BDA_DB_PASSWORD)) { throw '빈 DB 비밀번호는 사용할 수 없습니다.' }
    & .\gradlew.bat dbMigrate
    if($LASTEXITCODE -ne 0) { throw 'DB 초기화 실패' }
    & .\gradlew.bat bootstrapAdmin
    if($LASTEXITCODE -ne 0) { throw '최초 관리자 등록 실패. 이미 등록했다면 재등록하지 마세요.' }
    Write-Host '초기화 완료. Start-Local.ps1로 실행 후 임시 비밀번호를 변경하세요.'
} finally {
    foreach($key in $keys) { [Environment]::SetEnvironmentVariable($key,$previous[$key],'Process') }
    Pop-Location
}
