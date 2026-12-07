param([string]$JavaHome='')
$ErrorActionPreference='Stop'
# Marker so a VPS copy can be verified: the old script failed on kotlinc stderr at lines with "$kotlinc[0]".
Write-Host 'Build-950Lobby: stderr-safe launcher (2026-11-02)'
# PowerShell 7+ can treat native stderr as errors even when redirected. Disable that for this script.
if (Test-Path variable:PSNativeCommandUseErrorActionPreference) {
  $PSNativeCommandUseErrorActionPreference = $false
}
if (-not $JavaHome) { $JavaHome = (Join-Path $PSScriptRoot 'runtime\java25') }
$root=$PSScriptRoot
$java=Join-Path $JavaHome 'bin\java.exe'
if (!(Test-Path -LiteralPath $java)) { throw "JDK not found at $java" }
$runtime=Join-Path $root 'OpenNXT\runtime\lib'
$jars=@(Get-ChildItem -LiteralPath $runtime -Filter '*.jar' | ForEach-Object {$_.FullName})
$classpath=($jars + (Join-Path $root 'patches\classes')) -join ';'
$compiler=(Join-Path $root 'compiler\lib\*')+';'+(Join-Path $runtime '*')
$sourceBase=Join-Path $root 'OpenNXT\src\main\kotlin\com\opennxt'
$sources=@('model\lobby\LobbyPlayer.kt','model\world\WorldPlayer.kt','model\world\Native950WorldBootstrap.kt','model\world\Collision950.kt','model\worldlist\Worlds950.kt','model\entity\player\appearance\PlayerModel.kt','net\game\PacketRegistry.kt','net\game\pipeline\GamePacketFraming.kt','net\login\Valthyron952Handoff.kt','net\login\LoginHandoffStore.kt','net\login\Native950CacheContent.kt','net\login\Native950InterfaceBootstrap.kt','net\login\Native950Ribbon.kt','net\login\Native950RunOrb.kt','net\login\LoginServerDecoder.kt','net\login\LoginServerHandler.kt') | ForEach-Object {Join-Path $sourceBase $_}
# Js5MsEndpoint lives in the original jar and calls this class's internal methods by their
# OpenNXT module names. Compiling it as opennxt950 renames those methods and the cache download crashes.
$javConfigSource=Join-Path $sourceBase 'net\http\endpoints\JavConfigWsEndpoint.kt'
$logPath=Join-Path $root 'logs\build-950-lobby.log'
$outDir=Join-Path $root 'patches\classes'
New-Item -ItemType Directory -Path (Split-Path -Parent $logPath) -Force | Out-Null
New-Item -ItemType Directory -Path $outDir -Force | Out-Null

# Kotlin/JDK always write Unsafe deprecation + unchecked-cast warnings to stderr. Under
# ErrorActionPreference Stop, PowerShell turns that into a terminating RemoteException even with
# *> redirection. Launch via .NET ProcessStartInfo so stderr never enters PowerShell's error stream.
# Compiler args go through a Kotlin @argfile so the Windows CreateProcess command-line limit is not hit.
function Write-KotlinArgFile([string]$Path, [string[]]$CompilerArgs) {
  $lines = New-Object System.Collections.Generic.List[string]
  foreach ($arg in $CompilerArgs) {
    if ($arg -match '[\s"]') {
      [void]$lines.Add('"' + ($arg -replace '\\','\\' -replace '"','\"') + '"')
    } else {
      [void]$lines.Add($arg)
    }
  }
  [IO.File]::WriteAllLines($Path, $lines)
}

function Invoke-Kotlinc([string[]]$CompilerArgs, [string]$LogPath, [switch]$Append) {
  $argFile = Join-Path $env:TEMP ("kotlinc-950-" + [guid]::NewGuid().ToString('N') + ".args")
  $stdoutFile = Join-Path $env:TEMP ("kotlinc-950-" + [guid]::NewGuid().ToString('N') + ".out")
  $stderrFile = Join-Path $env:TEMP ("kotlinc-950-" + [guid]::NewGuid().ToString('N') + ".err")
  try {
    Write-KotlinArgFile -Path $argFile -CompilerArgs $CompilerArgs
    $psi = New-Object System.Diagnostics.ProcessStartInfo
    $psi.FileName = $java
    # @argfile path must not be quoted as a single token that includes the @, or kotlinc misses it.
    $psi.Arguments = '-Xmx2g -cp "' + $compiler + '" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler @"' + $argFile + '"'
    $psi.UseShellExecute = $false
    $psi.RedirectStandardOutput = $true
    $psi.RedirectStandardError = $true
    $psi.CreateNoWindow = $true
    $psi.WorkingDirectory = $root
    $proc = New-Object System.Diagnostics.Process
    $proc.StartInfo = $psi
    [void]$proc.Start()
    # Async reads avoid the classic stdout/stderr deadlock with WaitForExit.
    $outTask = $proc.StandardOutput.ReadToEndAsync()
    $errTask = $proc.StandardError.ReadToEndAsync()
    $proc.WaitForExit()
    $text = $outTask.Result + $errTask.Result
    if ($Append -and (Test-Path -LiteralPath $LogPath)) {
      [IO.File]::AppendAllText($LogPath, $text)
    } else {
      [IO.File]::WriteAllText($LogPath, $text)
    }
    return [int]$proc.ExitCode
  } finally {
    Remove-Item -LiteralPath $argFile,$stdoutFile,$stderrFile -Force -ErrorAction SilentlyContinue
  }
}

$friend = '-Xfriend-paths=' + (Join-Path $runtime 'OpenNXT-1.0.0.jar')
$common = @(
  '-no-stdlib', '-no-reflect', '-jvm-target', '25',
  '-module-name', 'opennxt950', $friend,
  '-classpath', $classpath, '-d', $outDir
)
$code = Invoke-Kotlinc -CompilerArgs ($common + $sources + @((Join-Path $root 'tools\Verify950.kt'))) -LogPath $logPath
if ($code -eq 0) {
  $javConfigArgs = @(
    '-no-stdlib', '-no-reflect', '-jvm-target', '25',
    '-module-name', 'OpenNXT', $friend,
    '-classpath', $classpath, '-d', $outDir, $javConfigSource
  )
  $code = Invoke-Kotlinc -CompilerArgs $javConfigArgs -LogPath $logPath -Append
}
if ($code -ne 0) {
  Write-Host "Lobby compile failed (exit $code). Last log lines:"
  if (Test-Path -LiteralPath $logPath) { Get-Content -LiteralPath $logPath -Tail 40 }
  throw "950override compilation failed (exit $code); see $logPath"
}
Write-Host '950 lobby overrides compiled.'
