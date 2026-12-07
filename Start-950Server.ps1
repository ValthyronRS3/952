[CmdletBinding()]
param(
 [string]$JavaPath = '',
 # The living-world population (about 450 simulated players in sixteen towns, from Lumbridge and the
 # GE to Prifddinas and Fort Forinthry). The two older fixed-job worker populations are still available on request.
 [bool]$LiveBots = $true,
 [double]$LiveBotsScale = 1.0,
 [bool]$LumbridgeBots = $false,
 [bool]$CityBots = $false,
 # Fort Forinthry starts fully rebuilt (every building at tier 3, all walls and gates) until the fort's
 # quest line exists. -FortPrebuilt:$false shows each player only what they have built themselves.
 [bool]$FortPrebuilt = $true,
 # Compatibility only: old shortcuts may still pass these switches. They no longer
 # enable/disable content or bypass cache verification. Every launch uses the full profile.
 [switch]$NoWalk,[switch]$NoRibbon,[switch]$NoSettings,[switch]$NoRegions,
 [switch]$Collision,[switch]$Minimal,[switch]$Valthyron,[switch]$LumbridgeNpcs,
 [switch]$AllNpcs,[switch]$DevTools,[switch]$UnverifiedCacheBindings,
 [switch]$Walk,[switch]$Ribbon,[switch]$Settings,[switch]$Regions,
 # Play keeps a console open so server output is visible while the process runs.
 [switch]$ShowConsole,
 # Accepted so an older "start the leagues world instead" shortcut still launches. Both worlds start together.
 [switch]$Leagues,
 # World 2 only. Used when world 1 is already running.
 [switch]$LeaguesOnly,
 # Local development: bind world 1 to 127.0.0.1 and world 2 to 127.0.0.2. Never edits the
 # committed live server.toml (87.237.52.10 / 31.214.141.202); both worlds use temp homes.
 [switch]$Development,
 # 952 keeps the 950 engine and lobby writers, and translates the wire. It requires cache 2779.
 [ValidateSet('950','952')]
 [string]$Revision = '950'
)
$ErrorActionPreference = 'Stop'
if (-not $JavaPath) { $JavaPath = (Join-Path $PSScriptRoot 'runtime\java25\bin\java.exe') }
$root = [IO.Path]::GetFullPath($PSScriptRoot)
$server = Join-Path $root 'OpenNXT'
$log = Join-Path $root 'logs'
$classPath = (Join-Path $root 'patches\classes')+';'+(Join-Path $server 'runtime\lib\*')
if ($Revision -eq '952') { $classPath = (Join-Path $root 'patches952\classes')+';'+$classPath }
$cacheHash = if ($Revision -eq '952') { '17A674F07B446ACB0A1495E7914D419559F63ADAC435523035561200B550654B' } else { 'F7F5E70C5F5CB95B05596805C21365FCDDC68F0F5577BFFC6B0423AD0A90E31B' }
$cacheName = if ($Revision -eq '952') { 'OpenRS2 cache 2779 (952.1)' } else { 'OpenRS2 cache 2721 (950.1)' }
$ports = @(80,8950,43650)
# Canonical host string in OpenNXT\data\config\server.toml. Live and development both rewrite from this.
$tomlSourceHost = '87.237.52.10'
$liveStandardHost = '87.237.52.10'
$liveLeaguesHost = '31.214.141.202'
$standardHost = if ($Development) { '127.0.0.1' } else { $liveStandardHost }
$leaguesHost = if ($Development) { '127.0.0.2' } else { $liveLeaguesHost }
$pidWorld1 = if ($Development) { 'server-dev.pid.json' } else { 'server.pid.json' }
$pidWorld2 = if ($Development) { 'server-dev-leagues.pid.json' } else { 'server-leagues.pid.json' }
$outWorld1 = if ($Development) { 'server-dev' } else { 'server' }
$outWorld2 = if ($Development) { 'server-dev-leagues' } else { 'server-leagues' }
if (!(Test-Path -LiteralPath $JavaPath) -or !(Test-Path -LiteralPath (Join-Path $root 'cache\255'))) { throw "Bundled Java or the cache is missing. Read README.md: download $cacheName (Flat file) and extract its cache folder here." }
$reference=Join-Path $root 'cache\255\12.dat'
if (!(Test-Path -LiteralPath $reference) -or (Get-FileHash -LiteralPath $reference -Algorithm SHA256).Hash -ne $cacheHash) {
 throw "Wrong or incomplete cache. This launch is paired with $cacheName. Extract its Flat file archive into this folder; see README.md."
}
function Test-950AddressBusy([string]$address) {
 $hits = @(Get-NetTCPConnection -State Listen -ErrorAction SilentlyContinue | Where-Object {$_.LocalPort -in $ports -and $_.LocalAddress -in @($address,'0.0.0.0','::')})
 if (!$hits.Count) { return }
 $owners = foreach ($group in ($hits | Group-Object OwningProcess)) {
  $owner = Get-CimInstance Win32_Process -Filter ("ProcessId = " + $group.Name) -ErrorAction SilentlyContinue
  $description = "PID $($group.Name)"
  if ($owner) {
   $description += " ($($owner.Name))"
   if ($owner.CommandLine -match '(?i)(?:^|\s)-cp\s+"([^";]+)') {
    $firstEntry = $Matches[1]
    if ($firstEntry -match '(?i)\\patches\\classes$') {
     $otherRoot = $firstEntry.Substring(0, $firstEntry.Length - '\patches\classes'.Length)
     $description += " from $otherRoot"
     $stopPath = Join-Path $otherRoot 'Stop.cmd'
     if (!(Test-Path -LiteralPath $stopPath)) { $stopPath = Join-Path $otherRoot 'Stop-950Test.cmd' }
     if (Test-Path -LiteralPath $stopPath) { $description += ". Close that copy using $stopPath" }
    }
   }
  }
  $description + ". Ports: " + (($group.Group.LocalPort | Sort-Object -Unique) -join ', ')
 }
 throw ("Another server is already using ${address}.`n" + ($owners -join "`n") + "`nThis folder's Stop.cmd only stops this copy. Stop the other copy, then run Play.cmd here.")
}
function Ensure-LoopbackAlias([string]$address) {
 if ($address -eq '127.0.0.1' -or $address -notlike '127.*') { return }
 if (Get-NetIPAddress -IPAddress $address -ErrorAction SilentlyContinue) { return }
 $loop = Get-NetIPInterface -AddressFamily IPv4 -ErrorAction SilentlyContinue |
  Where-Object { $_.InterfaceAlias -match 'Loopback' } | Select-Object -First 1
 if (!$loop) { throw "Cannot add ${address}: no Loopback interface found. Run as Administrator or add it with: netsh interface ipv4 add address `"Loopback Pseudo-Interface 1`" ${address} 255.0.0.0" }
 try {
  New-NetIPAddress -InterfaceIndex $loop.ifIndex -IPAddress $address -PrefixLength 8 -ErrorAction Stop | Out-Null
 } catch {
  throw "Cannot bind $address on the loopback interface (often needs Administrator). $($_.Exception.Message)"
 }
 Write-Host "950 added loopback alias $address."
}
function Ensure-LoopbackTls([string]$address) {
 # 127.0.0.1 is stored as the localhost certificate. Every other address uses a certificate named after itself.
 $certName = if ($address -eq '127.0.0.1') { 'localhost' } else { $address }
 $pfx = Join-Path $server "data\tls\$certName.pfx"
 if (Test-Path -LiteralPath $pfx) { return }
 $keytool = Join-Path (Split-Path -Parent $JavaPath) 'keytool.exe'
 if (!(Test-Path -LiteralPath $keytool)) { throw "A TLS certificate is required at $pfx, and keytool.exe is missing next to Java." }
 New-Item -ItemType Directory -Force -Path (Split-Path -Parent $pfx) | Out-Null
 & $keytool -genkeypair -alias loopback-test -keyalg RSA -keysize 2048 -sigalg SHA384withRSA -dname "CN=$certName, OU=950RevTest" -ext "SAN=dns:localhost,ip:$address" -validity 1825 -storetype PKCS12 -keystore $pfx -storepass opennxt-dev -keypass opennxt-dev -noprompt
 if ($LASTEXITCODE -ne 0 -or !(Test-Path -LiteralPath $pfx)) { throw "Failed to create the TLS certificate for $address at $pfx." }
 Write-Host "950 created $pfx so $address can bind TLS."
}
Ensure-LoopbackAlias $standardHost
if ($Revision -ne '952') { Ensure-LoopbackAlias $leaguesHost }
if (!$LeaguesOnly) { Test-950AddressBusy $standardHost; Ensure-LoopbackTls $standardHost }
if ($Revision -ne '952') { Test-950AddressBusy $leaguesHost }
$standardSaves = if ($Development) { Join-Path $root 'players\dev\modern950\players' } else { Join-Path $root 'players\modern950\players' }
$leagueSaves = if ($Development) { Join-Path $root 'players\dev\leagues\modern950\players' } else { Join-Path $root 'players\leagues\modern950\players' }
foreach($dir in @($log,(Join-Path $root 'temp'),(Join-Path $root 'server-home'),(Join-Path $root 'players'),$standardSaves,$leagueSaves)) { New-Item -ItemType Directory -Path $dir -Force | Out-Null }
# Copies OpenNXT data into a temp home and rewrites only that copy's server.toml to $bindHost.
# The committed OpenNXT\data\config\server.toml (live IPs) is never modified.
function Prepare-WorldHome([string]$bindHost, [string]$folderName) {
 Ensure-LoopbackTls $bindHost
 $worldRoot = Join-Path $root "temp\$folderName"
 $data = Join-Path $worldRoot 'data'
 $src = Join-Path $server 'data'
 New-Item -ItemType Directory -Force -Path $data | Out-Null
 Get-ChildItem -LiteralPath $src | ForEach-Object {
  if ($_.Name -eq 'config') { return }
  $dest = Join-Path $data $_.Name
  if (Test-Path -LiteralPath $dest) { return }
  if ($_.PSIsContainer) { New-Item -ItemType Junction -Path $dest -Target $_.FullName | Out-Null }
  else { Copy-Item -LiteralPath $_.FullName -Destination $dest }
 }
 $configDest = Join-Path $data 'config'
 if (Test-Path -LiteralPath $configDest) { Remove-Item -LiteralPath $configDest -Recurse -Force }
 Copy-Item -LiteralPath (Join-Path $src 'config') -Destination $configDest -Recurse
 $tomlPath = Join-Path $configDest 'server.toml'
 $utf8 = New-Object System.Text.UTF8Encoding $false
 [IO.File]::WriteAllText($tomlPath, [IO.File]::ReadAllText($tomlPath).Replace($tomlSourceHost, $bindHost), $utf8)
 return $worldRoot
}
function Prepare-LeaguesHome { return (Prepare-WorldHome $leaguesHost $(if ($Development) { 'dev-world2' } else { 'leagues-world' })) }
$values = @{
 OPENNXT_CACHE_PATH = Join-Path $root 'cache'
 OPENNXT_OFFLINE = '1'
 OPENNXT_GAME_BACKEND = 'valthyron952'
 # The handoff refuses any save path not ending in modern950/players, so a 947-era or legacy
 # save directory cannot be opened by mistake. The path is set again for each world below.
 OPENNXT_PLAYER_SAVE_PATH = $standardSaves
 OPENNXT_ENABLE_RETAIL_LOGGED_OUT_JS5_PASSTHROUGH = '0'
 OPENNXT_DISABLE_RETAIL_LOGGED_OUT_JS5_PROXY = '1'
 OPENNXT_ENABLE_RETAIL_RAW_CHECKSUM_PASSTHROUGH = '0'
 OPENNXT_DISABLE_CHECKSUM_OVERRIDE = '1'
 OPENNXT_DISABLE_HTTP_CHECKSUM_OVERRIDE = '1'
 OPENNXT_STARTUP_PROBE = '1'
}
$previous = @{}
try {
 foreach($key in $values.Keys) { $previous[$key]=[Environment]::GetEnvironmentVariable($key,'Process'); [Environment]::SetEnvironmentVariable($key,$values[$key],'Process') }
 # One complete, verified gameplay profile. No feature switches are required.
 # The living-world population refuses 950 ability-script pins on cache 2779 and that abort takes the whole process down.
 if ($Revision -eq '952') { $LiveBots = $false }
 $features = ' -Dopennxt.950.walk=true -Dopennxt.950.ribbon=true -Dopennxt.950.settings=true -Dopennxt.950.regions=true -Dopennxt.950.collision=true -Dvalthyron952.npcSpawns=true -Dvalthyron952.lumbridgeOverlay=true -Dvalthyron952.havenhythe=true -Dvalthyron952.varrock=true -Dvalthyron952.falador=true -Dvalthyron952.edgeville=true -Dvalthyron952.alkharid=true -Dvalthyron952.ardougne=true -Dvalthyron952.yanille=true -Dvalthyron952.rellekka=true -Dvalthyron952.taverley=true -Dvalthyron952.cities=true -Dvalthyron952.npcRegions= -Dvalthyron952.devTools=true -Dvalthyron952.worldMap=true -Dvalthyron.native.verifyCache=true'
 if ($Revision -eq '952') {
  # The 950 pins do not match cache 2779. Presence of the lobby and chat files is checked below.
  # Hash mismatches are reported at login instead of closing the client.
  $features = $features.Replace('-Dvalthyron.native.verifyCache=true','-Dvalthyron.native.verifyCache=false -Dvalthyron.wire952=true -Dopennxt.singleWorld=true')
  # The ribbon is on: its 950 pins are advisory here and Root952 maps the 1431 components that moved.
  # Start with -NoRibbon to turn it off again.
  if ($NoRibbon) { $features += ' -Dvalthyron952.ribbon=false' }
 }
 $dataRoot = Join-Path $root 'Valthyron952\data'
 if (!(Test-Path -LiteralPath (Join-Path $dataRoot 'npcs\spawns.json'))) {
   throw "The Valthyron backend needs its data root; $dataRoot has no npcs\spawns.json."
 }
 $features += ' "-Dvalthyron952.data=' + $dataRoot + '"'
 $serverSettings = Join-Path $root 'server-settings.properties'
 if (!(Test-Path -LiteralPath $serverSettings -PathType Leaf)) { throw 'server-settings.properties is missing.' }
 $features += ' "-Dvalthyron952.serverSettings=' + $serverSettings + '"'
 $features += ' -Dvalthyron952.bots.lumbridge=' + $LumbridgeBots.ToString().ToLowerInvariant()
 $features += ' -Dvalthyron952.bots.cities=' + $CityBots.ToString().ToLowerInvariant()
 $features += ' -Dvalthyron952.bots.live=' + $LiveBots.ToString().ToLowerInvariant()
 $features += ' -Dvalthyron952.bots.live.scale=' + $LiveBotsScale.ToString([Globalization.CultureInfo]::InvariantCulture)
 $features += ' -Dvalthyron952.fort.prebuilt=' + $FortPrebuilt.ToString().ToLowerInvariant()
 $features += ' "-Dopennxt.worldPopulationDir=' + $log + '"'
 if ($Development) {
  # Worlds950 world-list hosts must match the loopback binds or Play Now keeps the live IPs.
  $features += ' "-Dopennxt.world1.host=' + $standardHost + '"'
  if ($Revision -ne '952') { $features += ' "-Dopennxt.world2.host=' + $leaguesHost + '"' }
 }

 Write-Host '950 backend: Valthyron952'
 if ($Development) {
  if ($Revision -eq '952') {
   Write-Host "952 development world: 1 is the main game on 127.0.0.1. Leagues is not started."
  } else {
   Write-Host "950 development worlds: 1 is the main game ($standardHost). 2 is Leagues II: Equilibrium ($leaguesHost)."
   Write-Host "950 development does not bind or rewrite live IPs ($liveStandardHost / $liveLeaguesHost)."
  }
 } else {
  Write-Host "950 worlds: 2 is Leagues II: Equilibrium ($leaguesHost). 1 is the main game ($standardHost). Each world has its own address and its own characters."
 }
 Write-Host '950 content: all implemented gameplay, interfaces, collision, world regions, NPC spawns and local development commands'
 $argsText = '--enable-native-access=ALL-UNNAMED'+$features+' -Xmx4g -Dorg.slf4j.simpleLogger.log.com.opennxt.net.js5.Js5Session=warn -Dorg.slf4j.simpleLogger.log.com.opennxt.net.http.HttpRequestHandler=warn -Dorg.slf4j.simpleLogger.log.com.opennxt.net.http.endpoints.Js5MsEndpoint=warn "-Djava.io.tmpdir='+(Join-Path $root 'temp')+'" "-Duser.home='+(Join-Path $root 'server-home')+'" -cp "'+$classPath+'" com.rs.game.player.client.Native950LocalServer run-server --skip-http-file-verification'
 function Start-950Process([string]$Title, [string]$SavePath, [string]$JvmArgs, [string]$WorkingDirectory, [string]$PidFile, [string]$OutName) {
  [Environment]::SetEnvironmentVariable('OPENNXT_PLAYER_SAVE_PATH', $SavePath, 'Process')
  # JVM -D options have to precede the main class. Anything after run-server is an OpenNXT option and is rejected.
  $processArgs = $argsText.Replace('--enable-native-access=ALL-UNNAMED', '--enable-native-access=ALL-UNNAMED' + $JvmArgs)
  if ($ShowConsole) {
   # The console is a wrapper that stays open after the server stops, so the reason is still readable.
   $consoleScript = Join-Path $log "$OutName-console.cmd"
   $exitLog = Join-Path $log "$OutName-exit.log"
   $consoleLog = Join-Path $log "$OutName.console.log"
   $lines = @(
    '@echo off',
    ('title Valthyron ' + $Revision + ' server - ' + $Title),
    ('cd /d "' + $WorkingDirectory + '"'),
    # Everything shown in the window is also appended to a log, line by line as it arrives.
    ('"' + $JavaPath + '" ' + $processArgs.Replace('%','%%') + ' 2>&1 | powershell.exe -NoProfile -Command "$w=New-Object IO.StreamWriter(''' + $consoleLog + ''',$false); $w.AutoFlush=$true; while($null -ne ($l=[Console]::In.ReadLine())){[Console]::Out.WriteLine($l); $w.WriteLine((Get-Date -Format HH:mm:ss.fff)+'' ''+$l)}; $w.Close()"'),
    'echo.',
    'echo ==== The server stopped at %date% %time%. The output above says why. ====',
    ('echo %date% %time% server stopped>>"' + $exitLog + '"'),
    'pause'
   )
   [IO.File]::WriteAllLines($consoleScript, $lines, [Text.Encoding]::ASCII)
   $wrapper = Start-Process -FilePath $env:ComSpec -ArgumentList ('/c ""' + $consoleScript + '""') -WorkingDirectory $WorkingDirectory -PassThru
   $startedProc = $null
   $javaDeadline = [DateTime]::UtcNow.AddSeconds(20)
   while (!$startedProc -and [DateTime]::UtcNow -lt $javaDeadline) {
    $child = Get-CimInstance Win32_Process -Filter "ParentProcessId = $($wrapper.Id) AND Name = 'java.exe'" | Select-Object -First 1
    if ($child) { $startedProc = Get-Process -Id $child.ProcessId -ErrorAction SilentlyContinue } else { Start-Sleep -Milliseconds 200 }
   }
   if (!$startedProc) { throw "950 $Title did not start. Read its console window." }
  } else {
   $startedProc = Start-Process -FilePath $JavaPath -ArgumentList $processArgs -WorkingDirectory $WorkingDirectory -WindowStyle Hidden -PassThru -RedirectStandardOutput (Join-Path $log "$OutName.out.log") -RedirectStandardError (Join-Path $log "$OutName.err.log")
  }
  $procInfo = Get-CimInstance Win32_Process -Filter "ProcessId = $($startedProc.Id)"
  if (!$procInfo) { throw $(if ($ShowConsole) { "950 $Title exited. Read its console window." } else { "950 $Title exited. See logs/$OutName.err.log." }) }
  [pscustomobject]@{ProcessId=$startedProc.Id;Workspace=$root;CreatedUtc=$procInfo.CreationDate.ToUniversalTime().ToString('o');JavaPath=$JavaPath;ClassPath=$classPath;Development=[bool]$Development;StandardHost=$standardHost;LeaguesHost=$leaguesHost} | ConvertTo-Json | Set-Content -LiteralPath (Join-Path $log $PidFile) -Encoding UTF8
  Write-Host "950 $Title started: PID $($startedProc.Id)."
 }
 if ($Revision -eq '952') {
  $toolCp = (Join-Path $root 'build952\classes')+';'+(Join-Path $server 'runtime\lib\*')
  & $JavaPath --enable-native-access=ALL-UNNAMED -cp $toolCp com.rs.tools.Write952ClientConfig $root
  if ($LASTEXITCODE -ne 0) { throw 'Could not write the 952 client config. See the message above.' }
 }
 if (!$LeaguesOnly) {
  # Always validate the paired cache before login can reach the content.
  $previousPreference=$ErrorActionPreference
  $ErrorActionPreference='Continue'
  try {
    if ($Revision -eq '952') {
      $toolCp = (Join-Path $root 'build952\classes')+';'+(Join-Path $server 'runtime\lib\*')
      & $JavaPath --enable-native-access=ALL-UNNAMED -Xmx2g ("-Djava.io.tmpdir="+(Join-Path $root 'temp')) -cp $toolCp com.rs.tools.Cache952ContentCheck (Join-Path $root 'cache') *> (Join-Path $log 'cache-preflight.log')
    } else {
      & $JavaPath --enable-native-access=ALL-UNNAMED -Xmx2g ("-Djava.io.tmpdir="+(Join-Path $root 'temp')) ("-Dvalthyron952.data="+$dataRoot) -cp $classPath com.rs.tools.modern.Native950CachePreflight (Join-Path $root 'cache') *> (Join-Path $log 'cache-preflight.log')
    }
    $preflightExit=$LASTEXITCODE
  } finally { $ErrorActionPreference=$previousPreference }
  if ($preflightExit -ne 0) {
    Get-Content -LiteralPath (Join-Path $log 'cache-preflight.log') -Tail 14
    throw "$Revision cache check failed before server start. See logs/cache-preflight.log."
  }
  if ($Revision -eq '952') {
    Write-Host '952 cache 2779 is present. Lobby and game packets are translated from the 950 builders.'
    Write-Host 'Content script hashes are still the 950 pins, so login reports mismatches instead of refusing.'
  }
  # Live world 1 uses the committed OpenNXT tree. Development world 1 uses a rewritten temp home only.
  $world1Home = if ($Development) { Prepare-WorldHome $standardHost 'dev-world1' } else { $server }
  Start-950Process 'world 1' $standardSaves '' $world1Home $pidWorld1 $outWorld1
 }
 if ($Revision -ne '952') {
  $leaguesHome = Prepare-LeaguesHome
  Start-950Process 'world 2 (Leagues II: Equilibrium)' $leagueSaves ' -Dvalthyron952.leagues=equilibrium' $leaguesHome $pidWorld2 $outWorld2
 }
} finally { foreach($key in $previous.Keys) { [Environment]::SetEnvironmentVariable($key,$previous[$key],'Process') } }




