$ErrorActionPreference='Stop'
$constructionRoot=[IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..\..'))
$constructionStage=Join-Path $PSScriptRoot 'dg-construction-stage'
$constructionOut=Join-Path $PSScriptRoot 'dg-construction-classes'
$constructionCp=(Get-Content -LiteralPath (Join-Path $PSScriptRoot 'snapshots\integration-41\runtime-classpath.txt') -Raw).Trim()
$farmStage=Join-Path $constructionRoot 'Valthyron952\temp\skills-authenticity-gathering\pass76stage'
$cookingStage=Join-Path $constructionRoot 'Valthyron952\temp\production-dgcook82-stage'
New-Item -ItemType Directory -Force $constructionOut | Out-Null
$constructionFiles=@(Get-ChildItem -LiteralPath $constructionStage -Filter '*.java' | ForEach-Object FullName)
$constructionFiles+=Join-Path $farmStage 'game\com\rs\game\player\client\Native950DgFarming.java'
$constructionFiles+=Join-Path $cookingStage 'Native950DgCooking.java'
$constructionFiles+=Join-Path $constructionRoot 'Valthyron952\game\com\rs\game\player\client\Native950CookingJuju.java'
& 'C:\Program Files\Eclipse Adoptium\jdk-8.0.472.8-hotspot\bin\javac.exe' -encoding windows-1252 -cp $constructionCp -d $constructionOut $constructionFiles
if($LASTEXITCODE -ne 0){throw 'Private Construction compile failed'}
New-Item -ItemType Directory -Force (Join-Path $constructionOut 'native950') | Out-Null
Copy-Item -LiteralPath (Join-Path $constructionStage 'native950\dg-construction-950.properties') -Destination (Join-Path $constructionOut 'native950') -Force
Copy-Item -LiteralPath (Join-Path $farmStage 'resources\native950\dg-farming-950.properties') -Destination (Join-Path $constructionOut 'native950') -Force
Copy-Item -LiteralPath (Join-Path $constructionRoot 'Valthyron952\resources\native950\cooking-juju-950.properties') -Destination (Join-Path $constructionOut 'native950') -Force
Get-ChildItem -LiteralPath (Join-Path $cookingStage 'resources\native950') -File | Copy-Item -Destination (Join-Path $constructionOut 'native950') -Force
($constructionOut+';'+$constructionCp) | Set-Content -LiteralPath (Join-Path $PSScriptRoot 'dg-construction-classpath.txt') -Encoding ASCII
