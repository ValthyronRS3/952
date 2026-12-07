$ErrorActionPreference='Stop'
$hunterStage=Join-Path $PSScriptRoot 'dg-hunter-stage'
$hunterOut=Join-Path $PSScriptRoot 'dg-hunter-classes'
$hunterCp=(Get-Content -LiteralPath (Join-Path $PSScriptRoot 'snapshots\integration-40\runtime-classpath.txt') -Raw).Trim()
New-Item -ItemType Directory -Force -Path $hunterOut | Out-Null
New-Item -ItemType Directory -Force -Path (Join-Path $hunterOut 'native950') | Out-Null
$hunterFiles=@(Get-ChildItem -LiteralPath $hunterStage -Filter '*.java' | ForEach-Object FullName)
& 'C:\Program Files\Eclipse Adoptium\jdk-8.0.472.8-hotspot\bin\javac.exe' -encoding windows-1252 -cp $hunterCp -d $hunterOut $hunterFiles
if($LASTEXITCODE -ne 0){throw 'Private Hunter compile failed'}
Copy-Item -LiteralPath (Join-Path $hunterStage 'native950\dg-hunter-950.properties') -Destination (Join-Path $hunterOut 'native950\dg-hunter-950.properties') -Force
($hunterOut+';'+$hunterCp) | Set-Content -LiteralPath (Join-Path $PSScriptRoot 'dg-hunter-classpath.txt') -Encoding ASCII
