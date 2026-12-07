$ErrorActionPreference='Stop'
$invStage=Join-Path $PSScriptRoot 'invention-disassemble-stage'
$invOut=Join-Path $PSScriptRoot 'invention-disassemble-classes'
$invCp=(Get-Content -LiteralPath (Join-Path $PSScriptRoot 'snapshots\integration-35b\runtime-classpath.txt') -Raw).Trim()
New-Item -ItemType Directory -Force -Path $invOut | Out-Null
$invFiles=@(Get-ChildItem -LiteralPath $invStage -Filter '*.java' | ForEach-Object FullName)
& 'C:\Program Files\Eclipse Adoptium\jdk-8.0.472.8-hotspot\bin\javac.exe' -encoding windows-1252 -cp $invCp -d $invOut $invFiles
if($LASTEXITCODE -ne 0){throw 'Invention disassembly private compile failed'}
Copy-Item -LiteralPath (Join-Path $invStage 'resources\native950') -Destination $invOut -Recurse -Force
($invOut+';'+$invCp) | Set-Content -LiteralPath (Join-Path $PSScriptRoot 'invention-disassemble-classpath.txt') -Encoding ASCII
