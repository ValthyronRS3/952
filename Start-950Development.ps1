# Starts only the local development worlds and the client that joins them.
# World 1 is 127.0.0.1. World 2 (Leagues) is 127.0.0.2. Live addresses are never bound.
param([switch]$Vulkan,[switch]$OpenGL)
$ErrorActionPreference='Stop'
$root=[IO.Path]::GetFullPath($PSScriptRoot)
$devWorld1='127.0.0.1'
$devWorld2='127.0.0.2'
$recordPath=Join-Path $root 'logs\server-dev.pid.json'
$running=$false
if (Test-Path -LiteralPath $recordPath) {
 $record=Get-Content -LiteralPath $recordPath -Raw | ConvertFrom-Json
 $process=Get-CimInstance Win32_Process -Filter "ProcessId = $($record.ProcessId)" -ErrorAction SilentlyContinue
 $running=$null -ne $process -and $record.Workspace -eq $root -and $process.ExecutablePath -eq $record.JavaPath -and $process.CreationDate.ToUniversalTime().Ticks -eq ([datetime]$record.CreatedUtc).ToUniversalTime().Ticks -and $process.CommandLine.Contains($record.ClassPath)
}
if ($running) {
 foreach($required in @('-Dopennxt.950.walk=true','-Dopennxt.950.ribbon=true','-Dopennxt.950.settings=true','-Dopennxt.950.regions=true','-Dopennxt.950.collision=true','-Dvalthyron952.npcSpawns=true','-Dvalthyron952.lumbridgeOverlay=true','-Dvalthyron952.havenhythe=true','-Dvalthyron952.varrock=true','-Dvalthyron952.falador=true','-Dvalthyron952.edgeville=true','-Dvalthyron952.alkharid=true','-Dvalthyron952.ardougne=true','-Dvalthyron952.yanille=true','-Dvalthyron952.rellekka=true','-Dvalthyron952.taverley=true','-Dvalthyron952.cities=true','-Dvalthyron952.npcRegions= ','-Dvalthyron952.devTools=true','-Dvalthyron952.worldMap=true','-Dvalthyron952.fort.prebuilt=true','-Dopennxt.world1.host=127.0.0.1','-Dopennxt.world2.host=127.0.0.2')) {
  if (!$process.CommandLine.Contains($required)) { throw 'An older development server is running. Use Stop.cmd, then run Play-Development.cmd again.' }
 }
 if ($process.CommandLine.Contains('-Dvalthyron.native.verifyCache=false')) { throw 'The running development server has cache verification disabled. Use Stop.cmd, then run Play-Development.cmd again.' }
 if ($process.CommandLine.Contains('87.237.52.10') -or $process.CommandLine.Contains('31.214.141.202')) { throw 'The development server record includes a live address. Use Stop.cmd, then run Play-Development.cmd again.' }
}
$leaguesRecordPath=Join-Path $root 'logs\server-dev-leagues.pid.json'
$leaguesRunning=$false
if (Test-Path -LiteralPath $leaguesRecordPath) {
 $leaguesRecord=Get-Content -LiteralPath $leaguesRecordPath -Raw | ConvertFrom-Json
 $leaguesProcess=Get-CimInstance Win32_Process -Filter "ProcessId = $($leaguesRecord.ProcessId)" -ErrorAction SilentlyContinue
 $leaguesRunning=$null -ne $leaguesProcess -and $leaguesRecord.Workspace -eq $root -and $leaguesProcess.ExecutablePath -eq $leaguesRecord.JavaPath -and $leaguesProcess.CreationDate.ToUniversalTime().Ticks -eq ([datetime]$leaguesRecord.CreatedUtc).ToUniversalTime().Ticks -and $leaguesProcess.CommandLine.Contains($leaguesRecord.ClassPath) -and $leaguesProcess.CommandLine.Contains('-Dvalthyron952.leagues=equilibrium') -and $leaguesProcess.CommandLine.Contains('-Dopennxt.world1.host=127.0.0.1') -and $leaguesProcess.CommandLine.Contains('-Dopennxt.world2.host=127.0.0.2')
}
if (!$running) { & (Join-Path $root 'Start-950Server.ps1') -ShowConsole -Development }
elseif (!$leaguesRunning) { & (Join-Path $root 'Start-950Server.ps1') -ShowConsole -Development -LeaguesOnly }
$ready=$false
$startupDeadline=[DateTime]::UtcNow.AddMinutes(6)
while ([DateTime]::UtcNow -lt $startupDeadline) {
 try {
  $reply=(Invoke-WebRequest "http://${devWorld1}:8950/jav_config.ws?binaryType=2" -UseBasicParsing -TimeoutSec 2).Content
  $leaguesReply=(Invoke-WebRequest "http://${devWorld2}:8950/jav_config.ws?binaryType=2" -UseBasicParsing -TimeoutSec 2).Content
  if($reply -match '(?m)^server_version=950\s*$' -and $reply -match 'param=3=127\.0\.0\.1' -and $leaguesReply -match '(?m)^server_version=950\s*$' -and $leaguesReply -match 'param=3=127\.0\.0\.2') {$ready=$true;break}
 } catch {}
 Start-Sleep -Milliseconds 500
}
if (!$ready) {throw 'The development server is not ready. Read the development server console. Live servers were not started.'}
# The client cache handshake uses port 443. Forward only the development addresses.
$forwardRecord = Join-Path $root 'logs\ssl-forward-dev.pid.json'
$forwardRunning = $false
if (Test-Path -LiteralPath $forwardRecord) {
  $forward = Get-Content -LiteralPath $forwardRecord -Raw | ConvertFrom-Json
  $forwardProcess = Get-CimInstance Win32_Process -Filter "ProcessId = $($forward.ProcessId)" -ErrorAction SilentlyContinue
  $forwardRunning = $null -ne $forwardProcess -and $forward.Workspace -eq $root -and $forwardProcess.CommandLine -like '*Forward-950SslPort.ps1*' -and $forwardProcess.CommandLine -like '*127.0.0.1*' -and $forwardProcess.CommandLine -like '*127.0.0.2*'
  if ($forwardRunning -and !(netstat -ano | Select-String '127\.0\.0\.1:443\s+0\.0\.0\.0:0\s+LISTENING')) {
    Stop-Process -Id $forward.ProcessId -Force
    $forwardRunning = $false
  }
}
if (!$forwardRunning) {
  Start-Process -FilePath powershell.exe -ArgumentList @('-NoProfile','-ExecutionPolicy','Bypass','-File',(Join-Path $root 'Forward-950SslPort.ps1'),'-World1Host',$devWorld1,'-World2Host',$devWorld2,'-RecordName','ssl-forward-dev.pid.json') -WindowStyle Hidden | Out-Null
  $forwardDeadline = [DateTime]::UtcNow.AddSeconds(15)
  while ([DateTime]::UtcNow -lt $forwardDeadline) {
    $world1 = @(netstat -ano | Select-String '127\.0\.0\.1:443\s+0\.0\.0\.0:0\s+LISTENING')
    $world2 = @(netstat -ano | Select-String '127\.0\.0\.2:443\s+0\.0\.0\.0:0\s+LISTENING')
    if ($world1.Count -and $world2.Count) { break }
    Start-Sleep -Milliseconds 200
  }
  if (!(netstat -ano | Select-String '127\.0\.0\.1:443\s+0\.0\.0\.0:0\s+LISTENING') -or !(netstat -ano | Select-String '127\.0\.0\.2:443\s+0\.0\.0\.0:0\s+LISTENING')) { throw 'The development cache forwarder did not bind 127.0.0.1:443 and 127.0.0.2:443. Live servers were not started.' }
}
& (Join-Path $root 'Start-950Client.ps1') -Development -Vulkan:$Vulkan -OpenGL:$OpenGL
