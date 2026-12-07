[CmdletBinding()]
param()
$ErrorActionPreference = 'Stop'
$deployRoot = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..\..'))
$deployBackup = Join-Path $deployRoot 'backups\authenticity-20261001\deployment-seventh'
$deployBuilt = Join-Path $deployRoot 'Valthyron952\build\libs\valthyron-952-1.0-UNTRACKED.jar'
$deployTarget = Join-Path $deployRoot 'OpenNXT\runtime\lib\valthyron-952-1.0-UNTRACKED.jar'
$deployRecordPath = Join-Path $deployRoot 'logs\server.pid.json'
if (!(Test-Path -LiteralPath $deployBuilt -PathType Leaf)) { throw 'Verified build jar is missing.' }
if (Test-Path -LiteralPath $deployBackup) { throw 'Deployment backup already exists; inspect before repeating deployment.' }
$deployRecord = Get-Content -LiteralPath $deployRecordPath -Raw | ConvertFrom-Json
$deployProcess = Get-CimInstance Win32_Process -Filter "ProcessId = $($deployRecord.ProcessId)"
if (!$deployProcess) { throw 'Recorded server is absent; inspect before deployment.' }
if ($deployRecord.Workspace -ne $deployRoot -or $deployProcess.CreationDate.ToUniversalTime().Ticks -ne ([datetime]$deployRecord.CreatedUtc).ToUniversalTime().Ticks -or $deployProcess.ExecutablePath -ne $deployRecord.JavaPath -or !$deployProcess.CommandLine.Contains($deployRecord.ClassPath)) { throw 'Exact server identity check failed.' }
$deployConnections = @(Get-NetTCPConnection -OwningProcess $deployRecord.ProcessId -ErrorAction Stop | Where-Object {$_.State -ne 'Listen'})
if ($deployConnections.Count) { throw 'Server has connections; deployment left pending without stopping it.' }
New-Item -ItemType Directory -Path $deployBackup | Out-Null
Copy-Item -LiteralPath $deployTarget -Destination (Join-Path $deployBackup 'valthyron-952-1.0-UNTRACKED.jar')
Copy-Item -LiteralPath (Join-Path $deployRoot 'patches\classes') -Destination (Join-Path $deployBackup 'classes') -Recurse
foreach ($deployName in @('server.pid.json','server.out.log','server.err.log','cache-preflight.log')) {
    Copy-Item -LiteralPath (Join-Path $deployRoot ('logs\'+$deployName)) -Destination (Join-Path $deployBackup $deployName)
}
# Recheck immediately before stopping only the recorded workspace server. The client is untouched.
$deployConnections = @(Get-NetTCPConnection -OwningProcess $deployRecord.ProcessId -ErrorAction Stop | Where-Object {$_.State -ne 'Listen'})
if ($deployConnections.Count) { throw 'A connection arrived; server left running and deployment pending.' }
Stop-Process -Id $deployRecord.ProcessId -ErrorAction Stop
Copy-Item -LiteralPath $deployBuilt -Destination $deployTarget -Force
& (Join-Path $deployRoot 'Build-950Lobby.ps1')
& (Join-Path $deployRoot 'Start-950Server.ps1')
Get-FileHash -LiteralPath $deployBuilt,$deployTarget -Algorithm SHA256 | ConvertTo-Json | Set-Content -LiteralPath (Join-Path $PSScriptRoot 'deployment-seventh-hashes.json')



