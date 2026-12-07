$ErrorActionPreference='Stop'
$fixateRoot=[IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..\..'))
$fixateStage=Join-Path $PSScriptRoot 'fixate-ui-stage'
$fixateOutput=Join-Path $PSScriptRoot 'fixate-ui-classes'
$fixateCp=(Get-Content -LiteralPath (Join-Path $PSScriptRoot 'snapshots\integration-33\runtime-classpath.txt') -Raw).Trim()
$fixateCp=(Join-Path $fixateRoot 'Valthyron952\temp\production-moon66-classes')+';'+$fixateCp
$fixateCp=(Join-Path $fixateRoot 'Valthyron952\temp\skills-authenticity-gathering\pass64classes')+';'+$fixateCp
New-Item -ItemType Directory -Force -Path $fixateOutput | Out-Null
$fixateFiles=@(Get-ChildItem -LiteralPath $fixateStage -Filter '*.java' | ForEach-Object FullName)
& 'C:\Program Files\Eclipse Adoptium\jdk-8.0.472.8-hotspot\bin\javac.exe' -encoding windows-1252 -cp $fixateCp -d $fixateOutput $fixateFiles
if($LASTEXITCODE -ne 0){throw 'Fixate private compile failed'}
Copy-Item -LiteralPath (Join-Path $fixateStage 'resources\native950') -Destination $fixateOutput -Recurse -Force
($fixateOutput+';'+$fixateCp) | Set-Content -LiteralPath (Join-Path $PSScriptRoot 'fixate-ui-classpath.txt') -Encoding ASCII
