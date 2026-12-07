$ErrorActionPreference = 'Stop'
$root = [IO.Path]::GetFullPath($PSScriptRoot)
$seed = Join-Path $root 'OpenNXT\data\clients\950\win64\patched\rs2client.exe'
$initializer = Join-Path $root 'Initialize-950Client.ps1'
$launcher = Join-Path $root 'player-client\ValthyronLauncher.cs'
$icon = Join-Path $root 'player-client\Valthyron.ico'
$out = Join-Path $root 'player-client\Valthyron.exe'
$csc = Join-Path $env:WINDIR 'Microsoft.NET\Framework64\v4.0.30319\csc.exe'
if (!(Test-Path -LiteralPath $seed)) { throw "OpenGL client seed is missing: $seed" }
if (!(Test-Path -LiteralPath $icon)) { throw "Valthyron icon is missing: $icon" }
if (!(Test-Path -LiteralPath $csc)) { throw "The .NET Framework compiler is missing: $csc" }
$text = [IO.File]::ReadAllText($initializer)
$start = $text.IndexOf('namespace Bundle950')
$end = $text.IndexOf("'@", $start)
if ($start -lt 0 -or $end -lt $start) { throw 'Could not find the client storage patcher in Initialize-950Client.ps1.' }
$patcher = Join-Path $root 'player-client\ClientStoragePatcher.cs'
$usings = @"
using System;
using System.Collections.Generic;
using System.IO;
using System.Security.Cryptography;
using System.Text;

"@
[IO.File]::WriteAllText($patcher, $usings + $text.Substring($start, $end - $start))
New-Item -ItemType Directory -Force -Path (Split-Path -Parent $out) | Out-Null
& $csc /nologo /target:winexe /optimize+ /reference:System.Windows.Forms.dll `
  /win32icon:$icon /resource:"$seed,Valthyron.ClientSeed" /resource:"$icon,Valthyron.Icon" /out:$out $patcher $launcher
if ($LASTEXITCODE -ne 0) { throw 'Player client compilation failed.' }
$prepare = Start-Process -FilePath $out -ArgumentList '--prepare-only' -Wait -PassThru -NoNewWindow -RedirectStandardOutput (Join-Path $root 'player-client\prepare.txt')
if ($prepare.ExitCode -ne 0) { throw 'The player client could not prepare its game executable.' }
$hash = (Get-Content -LiteralPath (Join-Path $root 'player-client\prepare.txt') -TotalCount 1).Trim()
Write-Host ("Player client ready: {0} ({1:N1} MB). Prepared game hash {2}." -f $out, ((Get-Item -LiteralPath $out).Length / 1MB), $hash)
