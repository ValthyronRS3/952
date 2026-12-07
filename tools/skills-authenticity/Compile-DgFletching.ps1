$ErrorActionPreference='Stop'
$fletchStage=Join-Path $PSScriptRoot 'dg-fletching-stage'
$fletchOut=Join-Path $PSScriptRoot 'dg-fletching-classes'
$fletchCp=(Get-Content -LiteralPath (Join-Path $PSScriptRoot 'snapshots\integration-37b\runtime-classpath.txt') -Raw).Trim()
New-Item -ItemType Directory -Force -Path $fletchOut | Out-Null
$fletchFiles=@(Get-ChildItem -LiteralPath $fletchStage -Filter '*.java' | ForEach-Object FullName)
$fletchFiles+=Join-Path $PSScriptRoot '..\..\Valthyron952\game\com\rs\game\player\client\Native950CraftingFungal.java'
& 'C:\Program Files\Eclipse Adoptium\jdk-8.0.472.8-hotspot\bin\javac.exe' -encoding windows-1252 -cp $fletchCp -d $fletchOut $fletchFiles
if($LASTEXITCODE -ne 0){throw 'Daemonheim Fletching private compile failed'}
Copy-Item -LiteralPath (Join-Path $fletchStage 'resources\native950') -Destination $fletchOut -Recurse -Force
($fletchOut+';'+$fletchCp) | Set-Content -LiteralPath (Join-Path $PSScriptRoot 'dg-fletching-classpath.txt') -Encoding ASCII
