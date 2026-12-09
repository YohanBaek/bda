param(
    [string]$SourceRoot='D:\WORKSPACE\crm\crm',
    [switch]$Apply,
    [switch]$Migrate,
    [switch]$BaselineVerifiedV5
)
$ErrorActionPreference='Stop'
if($Migrate -and -not $Apply){throw '-Migrate requires -Apply.'}
if($BaselineVerifiedV5 -and -not $Migrate){throw '-BaselineVerifiedV5 requires -Migrate and -Apply.'}
$resolvedSource=[IO.Path]::GetFullPath($SourceRoot)
if(-not (Test-Path -LiteralPath (Join-Path $resolvedSource 'application-local.yaml'))){throw 'CRM application-local.yaml was not found.'}
Push-Location ([IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..')))
try{
    $importArguments=@('importCrmAi',"-PcrmAiSourceRoot=$resolvedSource")
    if($Apply){$importArguments+='-PcrmAiApply=true'}
    if($Migrate){$importArguments+='-PcrmAiMigrate=true'}
    if($BaselineVerifiedV5){$importArguments+='-PcrmAiBaselineV5=true'}
    & .\gradlew.bat @importArguments
    if($LASTEXITCODE -ne 0){throw 'CRM AI import failed. Secret values are not logged.'}
}finally{Pop-Location}
