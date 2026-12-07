param([ValidateSet('ui','journey')][string]$Group,[ValidatePattern('^release[0-9]+$')][string]$ReleaseName='release1')
$ErrorActionPreference='Stop'
$taskRoot=[IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../..'))
$release=Join-Path $PSScriptRoot $ReleaseName
$classpath=(Get-Content -LiteralPath (Join-Path $release 'runtime-classpath.txt') -Raw).Trim()
$frozen=Join-Path $release 'engine.jar'
$expected=(Get-Content -LiteralPath (Join-Path $release 'engine.sha256') -Raw).Trim()
if((Get-FileHash -LiteralPath $frozen -Algorithm SHA256).Hash -ne $expected){throw 'Frozen engine changed'}
$suites=if($Group -eq 'ui'){@('Native950TutorialAppearanceAcceptance','Native950TutorialGameModeAcceptance','Native950TutorialIslandTrackerAcceptance')}else{@('Native950TutorialIslandLessonsAcceptance','Native950TutorialIslandFlowAcceptance','Native950TutorialIslandDepartureAcceptance','Native950TutorialAdmissionAcceptance')}
if($Group -eq 'journey' -and [int]$ReleaseName.Substring(7) -ge 3){$suites+=@('Native950TutorialDoorAcceptance','Native950TutorialIslandPresentationAcceptance')}
$results=@()
foreach($suite in $suites){
 $log=Join-Path $release ($suite+'.log')
 $started=Get-Date
 $previousPreference=$ErrorActionPreference
 $ErrorActionPreference='Continue'
 try{
  & 'C:/Program Files/Eclipse Adoptium/jdk-25.0.1.8-hotspot/bin/java.exe' --enable-native-access=ALL-UNNAMED -Xmx2g ("-Dvalthyron952.data="+(Join-Path $taskRoot 'Valthyron952/data')) -cp $classpath ('com.rs.game.player.client.'+$suite) (Join-Path $taskRoot 'cache') (Join-Path $release 'admission-profiles') *> $log
  $exitCode=$LASTEXITCODE
 }finally{$ErrorActionPreference=$previousPreference}
 $pass=@(Select-String -LiteralPath $log -Pattern '^PASS').Line
 $results+=[pscustomobject]@{suite=$suite;exitCode=$exitCode;seconds=((Get-Date)-$started).TotalSeconds;pass=$pass;sha256=$expected}
 $results | ConvertTo-Json -Depth 4 | Set-Content -LiteralPath (Join-Path $release ($Group+'-results.json')) -Encoding UTF8
 if($exitCode -ne 0 -or !$pass){Get-Content -LiteralPath $log -Tail 35;throw ($suite+' failed')}
 Write-Output $pass
}
