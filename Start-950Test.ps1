# Starts the complete950 gameplay profile; legacy feature arguments are compatibility-only.
param([switch]$NoWalk,[switch]$NoRibbon,[switch]$NoSettings,[switch]$NoRegions,
 [switch]$Collision,[switch]$Valthyron,[switch]$LumbridgeNpcs,[switch]$AllNpcs,[switch]$DevTools,[switch]$Minimal,[switch]$Vulkan,[switch]$OpenGL,
 [switch]$UnverifiedCacheBindings,
 [switch]$Walk,[switch]$Ribbon,[switch]$Settings,[switch]$Regions)
$ErrorActionPreference='Stop'
$root=[IO.Path]::GetFullPath($PSScriptRoot)
$recordPath=Join-Path $root 'logs\server.pid.json'
$running=$false
if (Test-Path -LiteralPath $recordPath) {
 $record=Get-Content -LiteralPath $recordPath -Raw | ConvertFrom-Json
 $process=Get-CimInstance Win32_Process -Filter "ProcessId = $($record.ProcessId)"
 $running=$null -ne $process -and $record.Workspace -eq $root -and $process.ExecutablePath -eq $record.JavaPath -and $process.CreationDate.ToUniversalTime().Ticks -eq ([datetime]$record.CreatedUtc).ToUniversalTime().Ticks -and $process.CommandLine.Contains($record.ClassPath)
}
if ($running) {
 # Never silently reuse a restricted server from an older launcher.
  foreach($required in @('-Dopennxt.950.walk=true','-Dopennxt.950.ribbon=true','-Dopennxt.950.settings=true','-Dopennxt.950.regions=true','-Dopennxt.950.collision=true','-Dvalthyron952.npcSpawns=true','-Dvalthyron952.lumbridgeOverlay=true','-Dvalthyron952.havenhythe=true','-Dvalthyron952.varrock=true','-Dvalthyron952.falador=true','-Dvalthyron952.edgeville=true','-Dvalthyron952.alkharid=true','-Dvalthyron952.ardougne=true','-Dvalthyron952.yanille=true','-Dvalthyron952.rellekka=true','-Dvalthyron952.taverley=true','-Dvalthyron952.cities=true','-Dvalthyron952.npcRegions= ','-Dvalthyron952.devTools=true','-Dvalthyron952.worldMap=true','-Dvalthyron952.fort.prebuilt=true')) {
  if (!$process.CommandLine.Contains($required)) { throw 'An older restricted server is running. Use Stop-950Test.cmd, then launch again to load all content.' }
 }
 if ($process.CommandLine.Contains('-Dvalthyron.native.verifyCache=false')) { throw 'The running server has cache verification disabled. Stop it and launch again.' }
 if (!$process.CommandLine.Contains('-Dopennxt.worldPopulationDir=')) { throw 'The running server was started before world 2 existed. Use Stop-950Test.cmd, then launch again.' }
}
$leaguesRecordPath=Join-Path $root 'logs\server-leagues.pid.json'
$leaguesRunning=$false
if (Test-Path -LiteralPath $leaguesRecordPath) {
 $leaguesRecord=Get-Content -LiteralPath $leaguesRecordPath -Raw | ConvertFrom-Json
 $leaguesProcess=Get-CimInstance Win32_Process -Filter "ProcessId = $($leaguesRecord.ProcessId)" -ErrorAction SilentlyContinue
 $leaguesRunning=$null -ne $leaguesProcess -and $leaguesRecord.Workspace -eq $root -and $leaguesProcess.ExecutablePath -eq $leaguesRecord.JavaPath -and $leaguesProcess.CreationDate.ToUniversalTime().Ticks -eq ([datetime]$leaguesRecord.CreatedUtc).ToUniversalTime().Ticks -and $leaguesProcess.CommandLine.Contains($leaguesRecord.ClassPath) -and $leaguesProcess.CommandLine.Contains('-Dvalthyron952.leagues=equilibrium')
}
if (!$running) { & (Join-Path $root 'Start-950Server.ps1') -ShowConsole }
elseif (!$leaguesRunning) { & (Join-Path $root 'Start-950Server.ps1') -ShowConsole -LeaguesOnly }
$ready=$false
# The living-world population is prepared before the frontend opens its sockets.
$startupDeadline=[DateTime]::UtcNow.AddMinutes(6)
while ([DateTime]::UtcNow -lt $startupDeadline) {
 try {
  $reply=(Invoke-WebRequest 'http://87.237.52.10:8950/jav_config.ws?binaryType=2' -UseBasicParsing -TimeoutSec 2).Content
  $leaguesReply=(Invoke-WebRequest 'http://31.214.141.202:8950/jav_config.ws?binaryType=2' -UseBasicParsing -TimeoutSec 2).Content
  if($reply -match '(?m)^server_version=950\s*$' -and $reply -match 'param=3=87\.237\.52\.10' -and $leaguesReply -match '(?m)^server_version=950\s*$' -and $leaguesReply -match 'param=3=31\.214\.141\.202') {$ready=$true;break}
 } catch {}
 Start-Sleep -Milliseconds 500
}
if (!$ready) {throw '950 server is not ready. Read the server console window.'}
# jav_config sends the cache handshake to port 443. Apache owns every other address on 443,
# so keep a forwarder on 31.214.141.202 and 87.237.52.10 and pass each to that world's game port.
$forwardRecord = Join-Path $root 'logs\ssl-forward.pid.json'
$forwardRunning = $false
if (Test-Path -LiteralPath $forwardRecord) {
  $forward = Get-Content -LiteralPath $forwardRecord -Raw | ConvertFrom-Json
  $forwardProcess = Get-CimInstance Win32_Process -Filter "ProcessId = $($forward.ProcessId)" -ErrorAction SilentlyContinue
  $forwardRunning = $null -ne $forwardProcess -and $forward.Workspace -eq $root -and $forwardProcess.CommandLine -like '*Forward-950SslPort.ps1*'
  if ($forwardRunning -and !(netstat -ano | Select-String '31\.214\.141\.202:443\s+0\.0\.0\.0:0\s+LISTENING')) {
    Stop-Process -Id $forward.ProcessId -Force
    $forwardRunning = $false
  }
}
if (!$forwardRunning) {
  Start-Process -FilePath powershell.exe -ArgumentList @('-NoProfile','-ExecutionPolicy','Bypass','-File',(Join-Path $root 'Forward-950SslPort.ps1')) -WindowStyle Hidden | Out-Null
  $forwardDeadline = [DateTime]::UtcNow.AddSeconds(15)
  while ([DateTime]::UtcNow -lt $forwardDeadline) {
    $world1 = @(netstat -ano | Select-String '31\.214\.141\.202:443\s+0\.0\.0\.0:0\s+LISTENING')
    $world2 = @(netstat -ano | Select-String '87\.237\.52\.10:443\s+0\.0\.0\.0:0\s+LISTENING')
    if ($world1.Count -and $world2.Count) { break }
    Start-Sleep -Milliseconds 200
  }
  if (!(netstat -ano | Select-String '31\.214\.141\.202:443\s+0\.0\.0\.0:0\s+LISTENING') -or !(netstat -ano | Select-String '87\.237\.52\.10:443\s+0\.0\.0\.0:0\s+LISTENING')) { throw 'The cache forwarder did not bind 31.214.141.202:443 and 87.237.52.10:443.' }
}
& (Join-Path $root 'Start-950Client.ps1') -Vulkan:$Vulkan -OpenGL:$OpenGL
