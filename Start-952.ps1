# Local 952 development: world 1 on 127.0.0.1 only. Leagues is not started.
# -NoConsole: the desktop launcher starts the server without its console window.
param([switch]$Vulkan,[switch]$OpenGL,[switch]$NoConsole)
$ErrorActionPreference='Stop'
$root=[IO.Path]::GetFullPath($PSScriptRoot)
$recordPath=Join-Path $root 'logs\server-dev.pid.json'
$running=$false
if (Test-Path -LiteralPath $recordPath) {
 $record=Get-Content -LiteralPath $recordPath -Raw | ConvertFrom-Json
 $process=Get-CimInstance Win32_Process -Filter "ProcessId = $($record.ProcessId)" -ErrorAction SilentlyContinue
 $running=$null -ne $process -and $record.Workspace -eq $root -and $process.CommandLine -and $process.CommandLine.Contains('-Dvalthyron.wire952=true') -and $process.CommandLine.Contains('-Dopennxt.singleWorld=true')
}
# server-console.on beside this script keeps the server's console window even when the launcher asks for none.
$showConsole = (!$NoConsole) -or (Test-Path -LiteralPath (Join-Path $root 'server-console.on'))
if (!$running) { & (Join-Path $root 'Start-950Server.ps1') -Revision 952 -Development -ShowConsole:$showConsole }
$ready=$false
$startupDeadline=[DateTime]::UtcNow.AddMinutes(6)
while ([DateTime]::UtcNow -lt $startupDeadline) {
 try {
  $reply=(Invoke-WebRequest 'http://127.0.0.1:8950/jav_config.ws?binaryType=2' -UseBasicParsing -TimeoutSec 2).Content
  if($reply -match '(?m)^server_version=952\s*$') {$ready=$true;break}
 } catch {}
 Start-Sleep -Seconds 2
}
if (!$ready) { throw 'The 952 server did not serve revision 952 on 127.0.0.1. See logs\server-dev.err.log.' }
$forwardRecord = Join-Path $root 'logs\ssl-forward-dev.pid.json'
$forwardRunning = $false
if (Test-Path -LiteralPath $forwardRecord) {
  $forward = Get-Content -LiteralPath $forwardRecord -Raw | ConvertFrom-Json
  $forwardProcess = Get-CimInstance Win32_Process -Filter "ProcessId = $($forward.ProcessId)" -ErrorAction SilentlyContinue
  $forwardRunning = $null -ne $forwardProcess -and $forward.Workspace -eq $root -and $forwardProcess.CommandLine -like '*Forward-950SslPort.ps1*' -and $forwardProcess.CommandLine -like '*127.0.0.1*' -and $forwardProcess.CommandLine -notlike '*31.214.141.202*' -and $forwardProcess.CommandLine -notlike '*127.0.0.2*'
  if ($forwardProcess -and -not $forwardRunning) { Stop-Process -Id $forward.ProcessId -Force -ErrorAction SilentlyContinue }
}
if (!$forwardRunning) {
  Get-CimInstance Win32_Process -Filter "Name = 'powershell.exe'" | Where-Object { $_.CommandLine -like '*Forward-950SslPort.ps1*' -and ($_.CommandLine -like '*31.214.141.202*' -or $_.CommandLine -like '*127.0.0.2*') } | ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
  Start-Process -FilePath powershell.exe -ArgumentList @('-NoProfile','-ExecutionPolicy','Bypass','-File',(Join-Path $root 'Forward-950SslPort.ps1'),'-World1Host','127.0.0.1','-World2Host','none','-RecordName','ssl-forward-dev.pid.json') -WindowStyle Hidden | Out-Null
  $forwardDeadline = [DateTime]::UtcNow.AddSeconds(15)
  while ([DateTime]::UtcNow -lt $forwardDeadline) {
    if (netstat -ano | Select-String '127\.0\.0\.1:443\s+0\.0\.0\.0:0\s+LISTENING') { break }
    Start-Sleep -Milliseconds 200
  }
}
& (Join-Path $root 'Start-952Client.ps1') -Vulkan:$Vulkan -OpenGL:$OpenGL
Write-Host 'Client opened. Enter a local username and disposable password, then Play Now.'
