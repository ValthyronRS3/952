$ErrorActionPreference='Stop'
$craftRoot=[IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..\..'))
$craftStage=Join-Path $PSScriptRoot 'dg-runecrafting-stage'
$craftOut=Join-Path $PSScriptRoot 'dg-runecrafting-classes'
$craftCp=(Get-Content -LiteralPath (Join-Path $PSScriptRoot 'snapshots\integration-36b\runtime-classpath.txt') -Raw).Trim()
New-Item -ItemType Directory -Force -Path $craftOut | Out-Null
$craftFiles=@(Get-ChildItem -LiteralPath $craftStage -Filter '*.java' | ForEach-Object FullName)
& 'C:\Program Files\Eclipse Adoptium\jdk-8.0.472.8-hotspot\bin\javac.exe' -encoding windows-1252 -cp $craftCp -d $craftOut $craftFiles
if($LASTEXITCODE -ne 0){throw 'Daemonheim Runecrafting private compile failed'}
Copy-Item -LiteralPath (Join-Path $craftStage 'resources\native950') -Destination $craftOut -Recurse -Force
($craftOut+';'+$craftCp) | Set-Content -LiteralPath (Join-Path $PSScriptRoot 'dg-runecrafting-classpath.txt') -Encoding ASCII
