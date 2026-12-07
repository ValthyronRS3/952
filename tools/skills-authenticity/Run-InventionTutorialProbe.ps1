$ErrorActionPreference='Stop'
$tutorialRoot=[IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..\..'))
$tutorialCp=(Get-Content -LiteralPath (Join-Path $PSScriptRoot 'snapshots\integration-42\runtime-classpath.txt') -Raw).Trim()
$tutorialOut=Join-Path $PSScriptRoot 'invention-tutorial-probe-classes'
New-Item -ItemType Directory -Force $tutorialOut | Out-Null
& 'C:\Program Files\Eclipse Adoptium\jdk-8.0.472.8-hotspot\bin\javac.exe' -encoding UTF-8 -cp $tutorialCp -d $tutorialOut (Join-Path $PSScriptRoot 'InventionTutorialProbe.java')
if($LASTEXITCODE -ne 0){throw 'Tutorial probe compile failed'}
& 'C:\Program Files\Eclipse Adoptium\jdk-25.0.1.8-hotspot\bin\java.exe' -Xmx1g -cp ($tutorialOut+';'+$tutorialCp) com.rs.game.player.client.InventionTutorialProbe (Join-Path $tutorialRoot 'cache') (Join-Path $tutorialRoot 'protocol-analysis\skills-authenticity-validation-20260929\invention-tutorial')
if($LASTEXITCODE -ne 0){throw 'Tutorial probe failed'}
