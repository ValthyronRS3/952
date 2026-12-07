$ErrorActionPreference='Stop'
$bombRoot=[IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..\..'))
$bombCp=(Get-Content -LiteralPath (Join-Path $PSScriptRoot 'snapshots\integration-41\runtime-classpath.txt') -Raw).Trim()
$bombOut=Join-Path $PSScriptRoot 'calorie-bomb-probe-classes'
New-Item -ItemType Directory -Force $bombOut | Out-Null
& 'C:\Program Files\Eclipse Adoptium\jdk-8.0.472.8-hotspot\bin\javac.exe' -encoding UTF-8 -cp $bombCp -d $bombOut (Join-Path $PSScriptRoot 'CalorieBombProbe.java')
if($LASTEXITCODE -ne 0){throw 'Bomb probe compile failed'}
& 'C:\Program Files\Eclipse Adoptium\jdk-25.0.1.8-hotspot\bin\java.exe' -Xmx1g -cp ($bombOut+';'+$bombCp) com.rs.game.player.client.CalorieBombProbe (Join-Path $bombRoot 'cache') (Join-Path $bombRoot 'protocol-analysis\skills-authenticity-validation-20260929\calorie-bomb')
if($LASTEXITCODE -ne 0){throw 'Bomb probe failed'}
