$ErrorActionPreference='Stop'
$tutorialStage=Join-Path $PSScriptRoot 'invention-tutorial-stage'
$tutorialOut=Join-Path $PSScriptRoot 'invention-tutorial-classes'
$tutorialCp=(Get-Content -LiteralPath (Join-Path $PSScriptRoot 'snapshots\integration-42\runtime-classpath.txt') -Raw).Trim()
$tutorialCp=[IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..\..\Valthyron952\temp\authenticity-support\throne76-classes'))+';'+$tutorialCp
$tutorialCp=(Get-Content -LiteralPath (Join-Path $PSScriptRoot '..\..\Valthyron952\temp\production-dgherblore84-final-cp.txt') -Raw).Trim()+';'+$tutorialCp
$tutorialCp+=';'+[IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..\..\Valthyron952\data\libs\lombok-edge.jar'))
New-Item -ItemType Directory -Force -Path $tutorialOut | Out-Null
New-Item -ItemType Directory -Force -Path (Join-Path $tutorialOut 'native950') | Out-Null
$tutorialFiles=@(Get-ChildItem -LiteralPath $tutorialStage -Filter '*.java' | ForEach-Object FullName)
& 'C:\Program Files\Eclipse Adoptium\jdk-8.0.472.8-hotspot\bin\javac.exe' -encoding windows-1252 -cp $tutorialCp -d $tutorialOut $tutorialFiles
if($LASTEXITCODE -ne 0){throw 'Private tutorial compile failed'}
Copy-Item -LiteralPath (Join-Path $tutorialStage 'native950\invention-tutorial-950.properties') -Destination (Join-Path $tutorialOut 'native950\invention-tutorial-950.properties') -Force
($tutorialOut+';'+$tutorialCp) | Set-Content -LiteralPath (Join-Path $PSScriptRoot 'invention-tutorial-classpath.txt') -Encoding ASCII
