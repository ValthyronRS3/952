[CmdletBinding()]
param(
    [string] $CachePath = (Join-Path $PSScriptRoot 'cache'),
    [string] $OutputPath = (Join-Path $PSScriptRoot 'dumps\definitions'),
    [string] $JavaHome = '',
    [string] $Python = 'python',
    [switch] $EngineOnly
)

# Full read-only definition dump of the 950 cache into dumps\definitions.
# Does not build, deploy or start the engine, and never writes to the cache.
#   tools\cachedump950\DumpEngineDefs950.java  items, npcs, objects, sequences, bas (engine decoders)
#   tools\cachedump950\dump950_configs.py      enums, structs, params, varbits, vars, inventories,
#                                              spotanims, dbtables, dbrows, quests, interfaces, clientscripts
# -EngineOnly uses bundled Java without Python or external research readers.
# Full export additionally needs Python, NATIVE947_TOOLS (the directory containing
# inspect_native947_interface_slots.py) and CS2_OPCODES (the opcodes-950.tsv file).
$ErrorActionPreference = 'Stop'
$root = [IO.Path]::GetFullPath($PSScriptRoot)
if (-not $JavaHome) { $JavaHome = Join-Path $root 'runtime\java25' }
$jar = Join-Path $root 'OpenNXT\runtime\lib\valthyron-952-1.0-UNTRACKED.jar'
$libs = Join-Path $root 'OpenNXT\runtime\lib\*'
$tool = Join-Path $root 'tools\cachedump950'
$classes = Join-Path $tool 'classes'
$java = Join-Path $JavaHome 'bin\java.exe'
$javac = Join-Path $JavaHome 'bin\javac.exe'
if (!(Test-Path -LiteralPath $jar)) { throw "Packaged engine not found: $jar" }
if (!(Test-Path -LiteralPath $javac)) { throw "JDK not found: $JavaHome" }
if (-not $EngineOnly) {
    if (-not $env:NATIVE947_TOOLS -or !(Test-Path -LiteralPath (Join-Path $env:NATIVE947_TOOLS 'inspect_native947_interface_slots.py') -PathType Leaf)) {
        throw 'Full definition export needs the optional reference reader. Set NATIVE947_TOOLS to its directory, or use -EngineOnly for the bundled Java export.'
    }
    if (-not $env:CS2_OPCODES -or !(Test-Path -LiteralPath $env:CS2_OPCODES -PathType Leaf)) {
        throw 'Full definition export needs the optional opcode table. Set CS2_OPCODES to opcodes-950.tsv, or use -EngineOnly.'
    }
    if (-not (Get-Command $Python -ErrorAction SilentlyContinue)) { throw "Python not found: $Python. Supply -Python or use -EngineOnly." }
}
New-Item -ItemType Directory -Path $classes, $OutputPath -Force | Out-Null
$previousPreference = $ErrorActionPreference
$ErrorActionPreference = 'Continue'
try {
    & $javac -encoding UTF-8 -nowarn -cp "$jar;$libs" -d $classes (Join-Path $tool 'DumpEngineDefs950.java')
    if ($LASTEXITCODE -ne 0) { throw 'Engine definition dumper compilation failed.' }
    & $java --enable-native-access=ALL-UNNAMED -Xmx4g -cp "$classes;$jar;$libs" com.rs.cache.loaders.DumpEngineDefs950 $CachePath $OutputPath
    if ($LASTEXITCODE -ne 0) { throw 'Engine definition dump failed; see dump-report-engine.json.' }
    if (-not $EngineOnly) {
        & $Python (Join-Path $tool 'dump950_configs.py') --cache $CachePath --out $OutputPath
        if ($LASTEXITCODE -ne 0) { throw 'Config/interface/clientscript dump failed; see dump-report-configs.json.' }
    }
} finally { $ErrorActionPreference = $previousPreference }
Write-Host "Definitions written to: $OutputPath"
