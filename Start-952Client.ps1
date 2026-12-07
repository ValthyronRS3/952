param([switch]$Vulkan,[switch]$OpenGL)
$ErrorActionPreference='Stop'
$root=[IO.Path]::GetFullPath($PSScriptRoot)
. (Join-Path $root 'Client-LaunchLock.ps1')
$launchMutex=Enter-950ClientLock $root
try {
& (Join-Path $root 'Initialize-950Client.ps1') -Root $root -Revision 952 -Vulkan:$Vulkan -OpenGL:$OpenGL
if ($Vulkan -and $OpenGL) {throw 'Choose one renderer: -Vulkan or -OpenGL, not both.'}
$useVulkan = -not $OpenGL
if ($useVulkan) {
 $exe=Join-Path $root 'client\rs2client-952-vulkan.exe'
 $reportName='logs\client-isolation-952-vulkan.json'
 if (!(Test-Path -LiteralPath $exe) -or !(Test-Path -LiteralPath (Join-Path $root $reportName))) {
  Write-Warning 'Vulkan 952 client or its isolation report is missing; falling back to the OpenGL client.'
  $useVulkan=$false
 }
}
if (!$useVulkan) {
 $exe=Join-Path $root 'client\rs2client-952.exe'
 $reportName='logs\client-isolation-952.json'
}
Write-Host ('952 renderer: ' + $(if ($useVulkan) {'Vulkan'} else {'OpenGL'}))
$report=Get-Content -LiteralPath (Join-Path $root $reportName) -Raw | ConvertFrom-Json
if ($report.storage_root -ne (Join-Path $root 'client-state-952')) {throw '952 client folder moved: run Start-952Client.ps1 again.'}
if ((Get-FileHash -LiteralPath $exe -Algorithm SHA256).Hash -ne $report.isolated_sha256) {throw '952 client hash mismatch.'}
$exeName=[IO.Path]::GetFileName($exe)
$existing=@(Get-CimInstance Win32_Process -Filter "Name = '$exeName'" | Where-Object {$_.ExecutablePath -eq $exe})
if ($existing.Count) {Write-Host 'The 952 client is already open.'; return}
& (Join-Path $root 'Prepare-ClientCache.ps1') -ReferenceHash '17A674F07B446ACB0A1495E7914D419559F63ADAC435523035561200B550654B' -TableCount 46 -StateDir 'client-state-952'
# Log In is ignored until the client holds its whole-index set; copy it locally with a progress window.
& (Join-Path $root 'Prepare-952FullCache.ps1')
$configHost = '127.0.0.1'
$uri="http://${configHost}:8950/jav_config.ws?binaryType=2&baseConfigSource=patched&localRewrite=1&hostRewrite=0&lobbyHostRewrite=1&gameHostOverride=${configHost}&gamePortOverride=43650&contentRouteRewrite=0&worldUrlRewrite=0&codebaseRewrite=0&downloadMetadataSource=patched"
$config=(Invoke-WebRequest -Uri $uri -UseBasicParsing).Content
if ($config -notmatch '(?m)^server_version=952\s*$') {throw 'The local endpoint is not serving revision 952.'}
$oldTemp=$env:TEMP
$oldTmp=$env:TMP
# The client must not inherit launcher session variables: with any of them set it replaces the
# username/password page with a single-sign-on screen that the local server cannot satisfy.
$sessionNames=@('JX_SESSION_ID','JX_CHARACTER_ID','JX_DISPLAY_NAME','JX_ACCESS_TOKEN','JX_REFRESH_TOKEN')
$oldSession=@{}
foreach($key in $sessionNames){$oldSession[$key]=[Environment]::GetEnvironmentVariable($key,'Process')}
try {
 $env:TEMP=Join-Path $root 'temp'
 $env:TMP=$env:TEMP
 foreach($key in $sessionNames){[Environment]::SetEnvironmentVariable($key,$null,'Process')}
 $client=Start-Process -FilePath $exe -ArgumentList ('"'+$uri+'"') -WorkingDirectory (Join-Path $root 'client') -WindowStyle Maximized -PassThru
} finally {
 $env:TEMP=$oldTemp; $env:TMP=$oldTmp
 foreach($key in $oldSession.Keys){[Environment]::SetEnvironmentVariable($key,$oldSession[$key],'Process')}
}
$info=Get-CimInstance Win32_Process -Filter "ProcessId = $($client.Id)"
if (!$info) {throw '952 client exited immediately.'}
[pscustomobject]@{ProcessId=$client.Id;Workspace=$root;CreatedUtc=$info.CreationDate.ToUniversalTime().ToString('o');ExecutablePath=$exe;Development=$true;ConfigHost=$configHost} | ConvertTo-Json | Set-Content -LiteralPath (Join-Path $root 'logs\client-952.pid.json') -Encoding UTF8
Write-Host ("952 client started: PID {0} ({1}) via {2}." -f $client.Id, $(if ($useVulkan) {'Vulkan'} else {'OpenGL'}), $configHost)
} finally { $launchMutex.ReleaseMutex(); $launchMutex.Dispose() }
