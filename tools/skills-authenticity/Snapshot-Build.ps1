[CmdletBinding()]
param([Parameter(Mandatory=$true)][string] $Label)
$ErrorActionPreference='Stop'
if ($Label -notmatch '^[a-zA-Z0-9_-]+$') { throw 'Invalid snapshot label' }
$skillsRoot=[IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..\..'))
$skillsBuild=Join-Path $skillsRoot 'Valthyron952\build'
$skillsSnapshot=Join-Path $PSScriptRoot ('snapshots\'+$Label)
if (Test-Path -LiteralPath $skillsSnapshot) { throw 'Snapshot already exists; choose a fresh label' }
New-Item -ItemType Directory -Path $skillsSnapshot | Out-Null
$skillsJar=Join-Path $skillsSnapshot 'engine.jar'
& 'C:\Program Files\Eclipse Adoptium\jdk-8.0.472.8-hotspot\bin\jar.exe' cf $skillsJar -C (Join-Path $skillsBuild 'classes\java\main') . -C (Join-Path $skillsBuild 'resources\main') .
if ($LASTEXITCODE -ne 0) { throw 'Snapshot packaging failed' }
$skillsEntries=(Get-Content -LiteralPath (Join-Path $skillsBuild 'runtime-classpath.txt') -Raw).Trim() -split ';'
$skillsClasspath=@($skillsJar)+@($skillsEntries | Where-Object { $_ -notmatch '\\build\\(classes\\java\\main|resources\\main)$' })
($skillsClasspath -join ';') | Set-Content -LiteralPath (Join-Path $skillsSnapshot 'runtime-classpath.txt') -Encoding ASCII
(Get-FileHash -LiteralPath $skillsJar -Algorithm SHA256).Hash | Set-Content -LiteralPath (Join-Path $skillsSnapshot 'sha256.txt')
Write-Host "Snapshot: $skillsSnapshot"
