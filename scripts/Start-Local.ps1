$ErrorActionPreference = 'Stop'
$projectRoot = [System.IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..'))
$oldUrl = $env:BDA_DB_URL
$oldUser = $env:BDA_DB_USER
$oldProfiles = $env:SPRING_PROFILES_ACTIVE
$oldPassword = $env:BDA_DB_PASSWORD
Push-Location $projectRoot
try {
    $dbPath = (Join-Path $projectRoot 'data/bda').Replace('\','/')
    if(-not (Test-Path -LiteralPath ($dbPath + '.mv.db'))) { throw '먼저 Initialize-Local.ps1로 신규 DB를 초기화하세요.' }
    $env:BDA_DB_URL = "jdbc:h2:file:$dbPath;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_ON_EXIT=FALSE;IFEXISTS=TRUE"
    $env:BDA_DB_USER = 'bda'
    $env:SPRING_PROFILES_ACTIVE = 'h2'
    $secure = Read-Host '앱 실행용 bda 계정 비밀번호' -AsSecureString
    $env:BDA_DB_PASSWORD = [System.Net.NetworkCredential]::new('', $secure).Password
    & .\gradlew.bat bootRun
    if($LASTEXITCODE -ne 0) { throw '앱 실행 실패' }
} finally {
    $env:BDA_DB_URL = $oldUrl
    $env:BDA_DB_USER = $oldUser
    $env:BDA_DB_PASSWORD = $oldPassword
    $env:SPRING_PROFILES_ACTIVE = $oldProfiles
    Pop-Location
}

