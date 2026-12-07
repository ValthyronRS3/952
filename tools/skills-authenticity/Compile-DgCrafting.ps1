$ErrorActionPreference='Stop'
$craftStage=Join-Path $PSScriptRoot 'dg-crafting-stage'
$craftOut=Join-Path $PSScriptRoot 'dg-crafting-classes'
$craftCp=(Get-Content -LiteralPath (Join-Path $PSScriptRoot 'snapshots\integration-38\runtime-classpath.txt') -Raw).Trim()
New-Item -ItemType Directory -Force -Path $craftOut | Out-Null
$craftFiles=@(Get-ChildItem -LiteralPath $craftStage -Filter '*.java' | ForEach-Object FullName)
$craftFiles+=Join-Path $PSScriptRoot '..\..\Valthyron952\game\com\rs\game\player\client\Native950DgSmithing.java'
& 'C:\Program Files\Eclipse Adoptium\jdk-8.0.472.8-hotspot\bin\javac.exe' -encoding windows-1252 -cp $craftCp -d $craftOut $craftFiles
if($LASTEXITCODE -ne 0){throw 'Daemonheim Crafting private compile failed'}
Copy-Item -LiteralPath (Join-Path $craftStage 'resources\native950') -Destination $craftOut -Recurse -Force
Copy-Item -LiteralPath (Join-Path $PSScriptRoot '..\..\Valthyron952\resources\native950\dg-smithing-950.json'),(Join-Path $PSScriptRoot '..\..\Valthyron952\resources\native950\dg-smithing-950.properties') -Destination (Join-Path $craftOut 'native950') -Force
($craftOut+';'+$craftCp) | Set-Content -LiteralPath (Join-Path $PSScriptRoot 'dg-crafting-classpath.txt') -Encoding ASCII
