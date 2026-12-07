[CmdletBinding()]
param([switch]$SkipBuild)
$ErrorActionPreference='Stop'
$layoutRoot=[IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..\..'))
$layoutProject=Join-Path $layoutRoot 'Valthyron952'
$layoutReports=Join-Path $layoutRoot 'protocol-analysis\layout-pass-validation-2026-09-29'
$layoutJava='C:\Program Files\Eclipse Adoptium\jdk-25.0.1.8-hotspot\bin\java.exe'
New-Item -ItemType Directory -Force -Path $layoutReports | Out-Null
if(-not $SkipBuild){
    & (Join-Path $layoutRoot 'Build-Valthyron952.ps1') -Tasks @('test','--tests','*Native950ActionsTest','--tests','*FeatureState*','--tests','*Settings*','--tests','*Native950Save*','writeRuntimeClasspath','jar')
    Copy-Item -LiteralPath (Join-Path $layoutRoot 'logs\build-valthyron952.log') -Destination (Join-Path $layoutReports 'build.log')
}
$layoutCp=(Get-Content -LiteralPath (Join-Path $layoutProject 'build\runtime-classpath.txt') -Raw).Trim()
# Exercise packaged resources/classes, not the isolated development overlay.
$layoutJar=Join-Path $layoutProject 'build\libs\valthyron-952-1.0-UNTRACKED.jar'
$layoutDependencies=($layoutCp -split ';' | Where-Object {$_ -notlike '*\build\classes\*' -and $_ -notlike '*\build\resources\*'}) -join ';'
$layoutCp="$layoutJar;$layoutDependencies"
Push-Location $layoutProject
try {
    foreach($layoutMain in @('com.rs.game.player.client.Native950InterfaceLayoutsAcceptance','com.rs.game.player.client.Native950InterfaceCameraSettingsAcceptance','com.rs.tools.modern.Native950CachePreflight')){
        $layoutLog=Join-Path $layoutReports (($layoutMain -split '\.')[-1]+'.log')
        $ErrorActionPreference='Continue'
        & $layoutJava -Xmx2g -cp $layoutCp $layoutMain (Join-Path $layoutRoot 'cache') *> $layoutLog
        $layoutExit=$LASTEXITCODE
        $ErrorActionPreference='Stop'
        if($layoutExit -ne 0){Get-Content -LiteralPath $layoutLog -Tail 25;throw "$layoutMain failed: $layoutExit"}
        Get-Content -LiteralPath $layoutLog -Tail 1
    }
} finally {Pop-Location}
& (Join-Path $PSScriptRoot 'Test-LayoutLogin.ps1') -JavaClasses (Join-Path $layoutProject 'build\classes\java\main')
