param([switch]$Vulkan,[switch]$OpenGL)
$ErrorActionPreference='Stop'
$root=[IO.Path]::GetFullPath($PSScriptRoot)
. (Join-Path $root 'Client-LaunchLock.ps1')
$launchMutex=Enter-950ClientLock $root
try {
 & (Join-Path $root 'Initialize-950Client.ps1') -Root $root -Vulkan:$Vulkan -OpenGL:$OpenGL
 if ($Vulkan -and $OpenGL) { throw 'Choose one renderer: -Vulkan or -OpenGL, not both.' }
 $useVulkan = -not $OpenGL
 if ($useVulkan) {
  $exe=Join-Path $root 'client\rs2client-vulkan.exe'
  $reportName='logs\client-isolation-vulkan.json'
  if (!(Test-Path -LiteralPath $exe) -or !(Test-Path -LiteralPath (Join-Path $root $reportName))) {
   Write-Warning 'Vulkan client or its isolation report is missing; falling back to the OpenGL client.'
   $useVulkan=$false
  }
 }
 if (!$useVulkan) {
  $exe=Join-Path $root 'client\rs2client.exe'
  $reportName='logs\client-isolation.json'
 }
 $report=Get-Content -LiteralPath (Join-Path $root $reportName) -Raw | ConvertFrom-Json
 if ($report.storage_root -ne (Join-Path $root 'client-state')) { throw 'Client storage does not match this folder. Run Client.cmd again from the extracted folder.' }
 if ((Get-FileHash -LiteralPath $exe -Algorithm SHA256).Hash -ne $report.isolated_sha256) { throw 'Client hash mismatch. Run Client.cmd again from the extracted folder.' }
 $exeName=[IO.Path]::GetFileName($exe)
 $existing=@(Get-CimInstance Win32_Process -Filter "Name = '$exeName'" | Where-Object { $_.ExecutablePath -eq $exe })
 if ($existing.Count) { Write-Host 'The client is already open.'; return }
 New-Item -ItemType Directory -Force -Path (Join-Path $root 'client-state\Jagex\RuneScape') | Out-Null
 # No local cache archive. The client creates its databases here and fills them from the server.
 $uri='http://31.214.141.202:8950/jav_config.ws?binaryType=2&baseConfigSource=patched&localRewrite=1&hostRewrite=0&lobbyHostRewrite=1&gameHostOverride=31.214.141.202&gamePortOverride=43650&contentRouteRewrite=0&worldUrlRewrite=0&codebaseRewrite=0&downloadMetadataSource=patched'
 try {
  $config=(Invoke-WebRequest -Uri $uri -UseBasicParsing -TimeoutSec 8).Content
  if ($config -notmatch '(?m)^server_version=950\s*$') { throw 'The server did not return a revision 950 client config.' }
 } catch {
  throw "Cannot reach the game server at 31.214.141.202. Start the server first. The cache is downloaded from that server after the client opens. $($_.Exception.Message)"
 }
 $oldTemp=$env:TEMP
 $oldTmp=$env:TMP
 try {
  $env:TEMP=Join-Path $root 'temp'
  $env:TMP=$env:TEMP
  New-Item -ItemType Directory -Force -Path $env:TEMP | Out-Null
  $client=Start-Process -FilePath $exe -ArgumentList ('"'+$uri+'"') -WorkingDirectory (Join-Path $root 'client') -WindowStyle Maximized -PassThru
 } finally { $env:TEMP=$oldTemp; $env:TMP=$oldTmp }
 $info=Get-CimInstance Win32_Process -Filter "ProcessId = $($client.Id)"
 if (!$info) { throw 'The client exited immediately.' }
 Write-Host ("Client started: PID {0}. Cache files download from the server into client-state." -f $client.Id)
} catch {
 Write-Host $_.Exception.Message -ForegroundColor Red
 Read-Host 'Press Enter to close'
 exit 1
} finally { $launchMutex.ReleaseMutex(); $launchMutex.Dispose() }
