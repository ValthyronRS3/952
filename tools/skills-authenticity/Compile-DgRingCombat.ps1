$ErrorActionPreference='Stop'
$ringRoot=[IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..\..'))
$ringStage=Join-Path $PSScriptRoot 'dg-ring-combat-stage'
$ringOut=Join-Path $PSScriptRoot 'dg-ring-combat-classes'
$ringCp=(Get-Content -LiteralPath (Join-Path $PSScriptRoot 'snapshots\integration-39\runtime-classpath.txt') -Raw).Trim()
$ringFoundation=Join-Path $ringRoot 'Valthyron952\temp\production-ring78-classes'
New-Item -ItemType Directory -Force -Path $ringOut | Out-Null
$ringFiles=@(Get-ChildItem -LiteralPath $ringStage -Filter '*.java' | ForEach-Object FullName)
& 'C:\Program Files\Eclipse Adoptium\jdk-8.0.472.8-hotspot\bin\javac.exe' -encoding windows-1252 -cp ($ringFoundation+';'+$ringCp) -d $ringOut $ringFiles
if($LASTEXITCODE -ne 0){throw 'Private Ring combat compile failed'}
($ringOut+';'+$ringFoundation+';'+$ringCp) | Set-Content -LiteralPath (Join-Path $PSScriptRoot 'dg-ring-combat-classpath.txt') -Encoding ASCII
