$ErrorActionPreference='Stop'
$rewardRoot=[IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..\..'))
$rewardStage=Join-Path $PSScriptRoot 'dg-reward-stage'
$rewardOut=Join-Path $PSScriptRoot 'dg-reward-classes'
$rewardCp=(Get-Content -LiteralPath (Join-Path $PSScriptRoot 'snapshots\integration-35\runtime-classpath.txt') -Raw).Trim()
New-Item -ItemType Directory -Force -Path $rewardOut | Out-Null
$rewardFiles=@(Get-ChildItem -LiteralPath $rewardStage -Filter '*.java' | Where-Object Name -NotLike '*Test.java' | ForEach-Object FullName)
& 'C:\Program Files\Eclipse Adoptium\jdk-8.0.472.8-hotspot\bin\javac.exe' -encoding windows-1252 -cp $rewardCp -d $rewardOut $rewardFiles
if($LASTEXITCODE -ne 0){throw 'Daemonheim reward math private compile failed'}
Copy-Item -LiteralPath (Join-Path $rewardStage 'resources\native950') -Destination $rewardOut -Recurse -Force
($rewardOut+';'+$rewardCp) | Set-Content -LiteralPath (Join-Path $PSScriptRoot 'dg-reward-classpath.txt') -Encoding ASCII
