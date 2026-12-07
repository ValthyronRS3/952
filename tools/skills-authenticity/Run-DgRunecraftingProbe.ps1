$ErrorActionPreference='Stop'
$probeRoot=[IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..\..'))
$probeCp=(Get-Content -LiteralPath (Join-Path $PSScriptRoot 'snapshots\integration-36b\runtime-classpath.txt') -Raw).Trim()
$probeOut=Join-Path $PSScriptRoot 'dg-runecrafting-probe-classes'
New-Item -ItemType Directory -Force -Path $probeOut | Out-Null
& 'C:\Program Files\Eclipse Adoptium\jdk-8.0.472.8-hotspot\bin\javac.exe' -encoding windows-1252 -cp $probeCp -d $probeOut (Join-Path $PSScriptRoot 'DgRunecraftingProbe.java')
if($LASTEXITCODE -ne 0){throw 'Probe compile failed'}
& 'C:\Program Files\Eclipse Adoptium\jdk-25.0.1.8-hotspot\bin\java.exe' -cp ($probeOut+';'+$probeCp) com.rs.game.player.client.DgRunecraftingProbe (Join-Path $probeRoot 'cache')
