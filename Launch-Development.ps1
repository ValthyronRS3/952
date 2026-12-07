param([switch]$OpenGL)
$ErrorActionPreference='Stop'
try {
 & (Join-Path $PSScriptRoot 'Start-952.ps1') -OpenGL:$OpenGL
 Write-Host '952 development client opened on 127.0.0.1. Leagues is not started. Enter a local username and disposable password, then Play Now.'
} catch {
 Write-Host $_.Exception.Message -ForegroundColor Red
 Write-Host 'Read README.md and the logs folder for help.'
 Read-Host 'Press Enter to close'
 exit 1
}
