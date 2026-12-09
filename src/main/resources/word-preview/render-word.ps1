param(
 [Parameter(Mandatory=$true)][string]$InputPath,
 [Parameter(Mandatory=$true)][string]$OutputPdf,
 [Parameter(Mandatory=$true)][string]$ManifestPath,
 [Parameter(Mandatory=$true)][string]$GeometryPath,
 [Parameter(Mandatory=$true)][string]$OwnerPath
)
$ErrorActionPreference='Stop'
$utf8=[Text.UTF8Encoding]::new($false)
$word=$null;$document=$null;$owned=$false;$mutex=$null;$locked=$false;$phase='initial';$oldLinks=$null;$oldFields=$null
try {
 $mutex=[Threading.Mutex]::new($false,'Local\BDA_WordPreviewRenderer')
 $locked=$mutex.WaitOne([TimeSpan]::FromSeconds(40))
 if(!$locked){throw 'WORD_PREVIEW_BUSY'}
 $before=@(Get-Process WINWORD -ErrorAction SilentlyContinue | Select-Object -ExpandProperty Id)
 $phase='word-instance'
 $word=New-Object -ComObject Word.Application
 $created=@(Get-Process WINWORD -ErrorAction SilentlyContinue | Where-Object {$before -notcontains $_.Id})
 if($created.Count -ne 1 -or $word.Documents.Count -ne 0){throw 'WORD_PREVIEW_EXISTING_SESSION'}
 $wordPid=$created[0].Id
 $owned=$true
 $owner=Get-Process -Id $wordPid
 [IO.File]::WriteAllText($OwnerPath,(@{pid=[int]$wordPid;startedEpochMs=[long](($owner.StartTime.ToUniversalTime()-[datetime]'1970-01-01').TotalMilliseconds)}|ConvertTo-Json -Compress),$utf8)
 $word.Visible=$false;$word.DisplayAlerts=0;$word.AutomationSecurity=3
 $oldLinks=$word.Options.UpdateLinksAtOpen;$oldFields=$word.Options.UpdateFieldsAtPrint
 $word.Options.UpdateLinksAtOpen=$false;$word.Options.UpdateFieldsAtPrint=$false
 $manifest=[IO.File]::ReadAllText($ManifestPath,$utf8)|ConvertFrom-Json
 $phase='open'
 $document=$word.Documents.Open($InputPath,$false,$true,$false)
 $phase='layout'
 $document.Activate();$document.Repaginate()
 $window=$word.ActiveWindow;$window.View.Type=3;$window.View.Zoom.Percentage=100
 # Export the complete document without changing fields, links, source text or approval state.
 $phase='export'
 $document.ExportAsFixedFormat($OutputPdf,17,$false,0,0,1,1,0,$false,$false,0,$false,$false,$false)
 $result=@{engine='WORD_NATIVE_PDF_V1';wordVersion=[string]$word.Version;pages=[int]$document.ComputeStatistics(2)}
 [IO.File]::WriteAllText($GeometryPath,($result|ConvertTo-Json -Depth 12 -Compress),$utf8)
 Write-Output ('WORD_PREVIEW_READY pages='+$result.pages)
}catch{
 [Console]::Error.WriteLine('WORD_PREVIEW_RENDER_FAILED phase='+$phase+' code='+$_.Exception.HResult+' '+$_.Exception.Message);exit 1
}finally{
 if($null -ne $document){try{$document.Close(0)}catch{}}
 if($owned -and $null -ne $word){try{if($null -ne $oldLinks){$word.Options.UpdateLinksAtOpen=$oldLinks};if($null -ne $oldFields){$word.Options.UpdateFieldsAtPrint=$oldFields}}catch{};try{$word.Quit(0)}catch{}}
 if($null -ne $word){[void][Runtime.InteropServices.Marshal]::FinalReleaseComObject($word)}
 if($locked){$mutex.ReleaseMutex()};if($null -ne $mutex){$mutex.Dispose()}
}
