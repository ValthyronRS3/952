$ErrorActionPreference='Stop'
$taskRoot=[IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..\..'))
$taskStage=Join-Path $PSScriptRoot 'dg-tasks-stage'
$taskOutput=Join-Path $PSScriptRoot 'dg-tasks-classes'
$taskCp=(Get-Content -LiteralPath (Join-Path $PSScriptRoot 'snapshots\integration-34\runtime-classpath.txt') -Raw).Trim()
$taskCp=(Join-Path $taskRoot 'Valthyron952\temp\production-earned68-classes')+';'+$taskCp
New-Item -ItemType Directory -Force -Path $taskOutput | Out-Null
$taskFiles=@(Get-ChildItem -LiteralPath $taskStage -Filter '*.java' | ForEach-Object FullName)
& 'C:\Program Files\Eclipse Adoptium\jdk-8.0.472.8-hotspot\bin\javac.exe' -encoding windows-1252 -cp $taskCp -d $taskOutput $taskFiles
if($LASTEXITCODE -ne 0){throw 'Daemonheim tasks private compile failed'}
Copy-Item -LiteralPath (Join-Path $taskStage 'resources\native950') -Destination $taskOutput -Recurse -Force
($taskOutput+';'+$taskCp) | Set-Content -LiteralPath (Join-Path $PSScriptRoot 'dg-tasks-classpath.txt') -Encoding ASCII
