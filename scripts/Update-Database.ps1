param(
    [string]$Url = 'jdbc:mariadb://localhost:3306/bda',
    [Parameter(Mandatory=$true)][string]$MigrationUser,
    [ValidatePattern('^\d{0,4}$')][string]$Target = ''
)
$ErrorActionPreference = 'Stop'
if($Url -notmatch '^jdbc:mariadb://[^/]+/bda(?:\?.*)?$') { throw '이 스크립트는 bda MariaDB 스키마 전용입니다.' }
$keys = @('BDA_MIGRATION_URL','BDA_MIGRATION_APPROVE_TARGET','BDA_MIGRATION_USER','BDA_MIGRATION_PASSWORD','BDA_MIGRATION_TARGET')
$previous = @{}
foreach($key in $keys){$previous[$key]=[Environment]::GetEnvironmentVariable($key,'Process')}
Push-Location ([IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..')))
try {
    $env:BDA_MIGRATION_URL=$Url
    $env:BDA_MIGRATION_APPROVE_TARGET=$Url
    $env:BDA_MIGRATION_USER=$MigrationUser
    $env:BDA_MIGRATION_TARGET=$Target
    if($Target){Write-Host "migration 상한 버전: $Target (이후 버전은 적용하지 않음)"}
    $secret=Read-Host "bda migration 계정 비밀번호" -AsSecureString
    $env:BDA_MIGRATION_PASSWORD=[Net.NetworkCredential]::new('', $secret).Password
    & .\gradlew.bat dbMigrate
    if($LASTEXITCODE -ne 0){throw 'Migration 실패. 기존 스키마와 Flyway 이력을 확인하세요. 자동 baseline은 수행하지 않습니다.'}
    Write-Host 'bda schema migration 완료. Eclipse에서 Refresh/Clean 후 앱을 재실행하세요.'
}finally{
    foreach($key in $keys){[Environment]::SetEnvironmentVariable($key,$previous[$key],'Process')}
    Pop-Location
}
