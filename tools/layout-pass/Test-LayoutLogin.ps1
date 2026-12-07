param([string]$JavaClasses='Valthyron952/build/layout-pass-classes')
$ErrorActionPreference='Stop'
$layoutRoot=Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
Push-Location $layoutRoot
try {
    $layoutJava=(Resolve-Path -LiteralPath $JavaClasses).Path
    if (-not (Test-Path -LiteralPath (Join-Path $layoutJava 'com/rs/game/player/client/Native950InterfaceLayouts.class'))) {
        throw 'Compile the actual Native950InterfaceLayouts helper before running the login check.'
    }
    $layoutRuntime=(Get-Content -LiteralPath 'Valthyron952/build/runtime-classpath.txt' -Raw).Trim()
    $layoutJars=(Get-ChildItem -LiteralPath 'OpenNXT/runtime/lib' -Filter '*.jar' | ForEach-Object {$_.FullName}) -join ';'
    $layoutPatches=Join-Path $layoutRoot 'patches/classes'
    $layoutResources=Join-Path $layoutRoot 'Valthyron952/resources'
    $layoutCp="$layoutJava;$layoutResources;$layoutRuntime;$layoutPatches;$layoutJars"
    $layoutOutput=Join-Path $PSScriptRoot 'kotlin-classes'
    New-Item -ItemType Directory -Path $layoutOutput -Force | Out-Null
    $layoutFriend="-Xfriend-paths=$layoutPatches,"+(Join-Path $layoutRoot 'OpenNXT/runtime/lib/OpenNXT-1.0.0.jar')
    $layoutSources=@('Valthyron952Handoff.kt','LoginServerHandler.kt','Native950InterfaceBootstrap.kt','Native950Ribbon.kt','Native950RunOrb.kt') | ForEach-Object {Join-Path $layoutRoot "OpenNXT/src/main/kotlin/com/opennxt/net/login/$_"}
    $layoutSources+=Join-Path $PSScriptRoot 'LayoutLoginProbe.kt'
    $layoutOldPreference=$ErrorActionPreference
    $ErrorActionPreference='Continue'
    try {
        & 'C:/Program Files/Eclipse Adoptium/jdk-25.0.1.8-hotspot/bin/java.exe' -Xmx1g -cp 'compiler/lib/*;OpenNXT/runtime/lib/*' org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-stdlib -no-reflect -jvm-target 25 -module-name opennxt950 $layoutFriend -classpath $layoutCp -d $layoutOutput @layoutSources *> (Join-Path $PSScriptRoot 'kotlin-full-build.log')
        $layoutExit=$LASTEXITCODE
        if ($layoutExit -eq 0) {
            & 'C:/Program Files/Eclipse Adoptium/jdk-25.0.1.8-hotspot/bin/java.exe' -cp "$layoutOutput;$layoutCp" com.opennxt.net.login.LayoutLoginProbeKt *> (Join-Path $PSScriptRoot 'kotlin-probe.log')
            $layoutExit=$LASTEXITCODE
        }
    } finally { $ErrorActionPreference=$layoutOldPreference }
    if ($layoutExit -ne 0) {
        Get-Content -LiteralPath (Join-Path $PSScriptRoot 'kotlin-full-build.log') -Tail 30
        if(Test-Path -LiteralPath (Join-Path $PSScriptRoot 'kotlin-probe.log')) {Get-Content -LiteralPath (Join-Path $PSScriptRoot 'kotlin-probe.log') -Tail 15}
        throw "Layout login check failed: $layoutExit"
    }
    Get-Content -LiteralPath (Join-Path $PSScriptRoot 'kotlin-probe.log')
} finally { Pop-Location }
