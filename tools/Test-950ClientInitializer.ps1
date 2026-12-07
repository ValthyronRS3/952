#requires -Version 5.1
<#! Run against a known-good reference tree; all writes remain under WorkDirectory. !#>
[CmdletBinding()]
param(
    [Parameter(Mandatory=$true)][string]$ReferenceRoot,
    [string]$Initializer,
    [string]$WorkDirectory
)
$ErrorActionPreference = 'Stop'
if (-not $Initializer) { $Initializer = Join-Path (Split-Path -Parent $PSScriptRoot) 'Initialize-950Client.ps1' }
if (-not $WorkDirectory) { $WorkDirectory = Join-Path $PSScriptRoot ('v' + [Guid]::NewGuid().ToString('N').Substring(0,6)) }
$ReferenceRoot = [IO.Path]::GetFullPath($ReferenceRoot)
$WorkDirectory = [IO.Path]::GetFullPath($WorkDirectory)
if ([IO.Directory]::Exists($WorkDirectory)) { throw "Validation requires a new work directory: $WorkDirectory" }
[IO.Directory]::CreateDirectory($WorkDirectory) | Out-Null
$fixture = Join-Path $WorkDirectory 'first'
$checks = New-Object 'System.Collections.Generic.List[object]'
function Assert-950 {
    param([bool]$Condition, [string]$Name, [string]$Detail)
    if (-not $Condition) { throw "FAILED: $Name -- $Detail" }
    $checks.Add([pscustomobject]@{name=$Name; passed=$true; detail=$Detail})
}
function Hash-950File([string]$Path) { return (Get-FileHash -LiteralPath $Path -Algorithm SHA256).Hash.ToLowerInvariant() }
$variants = @(
    [pscustomobject]@{Name='OpenGL'; Seed='win64'; Vulkan=$false; Exe='rs2client.exe'; Report='client-isolation.json'; Expected='9ce771772b86d3bd1524a6c79bc7cdbecbe9d2c52b8be62a73d2d00255617696'},
    [pscustomobject]@{Name='Vulkan'; Seed='bt10'; Vulkan=$true; Exe='rs2client-vulkan.exe'; Report='client-isolation-vulkan.json'; Expected='a03942a9be4825ff499a834f159a285400b271c9a3cab5f51b8c4df7bd5322df'}
)
foreach ($variant in $variants) {
    $relative = 'OpenNXT\data\clients\950\' + $variant.Seed + '\patched\rs2client.exe'
    $seedTarget = Join-Path $fixture $relative
    [IO.Directory]::CreateDirectory([IO.Path]::GetDirectoryName($seedTarget)) | Out-Null
    [IO.File]::Copy((Join-Path $ReferenceRoot $relative), $seedTarget)
}
& $Initializer -Root $fixture
Add-Type -TypeDefinition @'
namespace Bundle950 {
    public static class ValidationBytesV1 {
        public static int Differences(byte[] left, byte[] right) {
            int count=System.Math.Abs(left.Length-right.Length);
            int length=System.Math.Min(left.Length,right.Length);
            for (int i=0; i<length; i++) if (left[i]!=right[i]) count++;
            return count;
        }
    }
}
'@
foreach ($variant in $variants) {
    $seed = Join-Path $ReferenceRoot ('OpenNXT\data\clients\950\' + $variant.Seed + '\patched\rs2client.exe')
    $knownPath = Join-Path $ReferenceRoot ('client\' + $variant.Exe)
    $known = [IO.File]::ReadAllBytes($knownPath)
    $produced = [Bundle950.ClientStoragePatcherV1]::Build([IO.File]::ReadAllBytes($seed), (Join-Path $ReferenceRoot 'client-state'), $variant.Vulkan)
    Assert-950 ($produced.Bytes.Length -eq $known.Length) ($variant.Name + ' reference length') ($known.Length.ToString() + ' bytes')
    $differences = [Bundle950.ValidationBytesV1]::Differences($produced.Bytes, $known)
    Assert-950 ($differences -eq 0) ($variant.Name + ' reference byte comparison') ('Differing bytes: ' + $differences)
    Assert-950 ($produced.OutputHash -eq (Hash-950File $knownPath)) ($variant.Name + ' reference SHA-256') $produced.OutputHash
    if ($ReferenceRoot -ceq 'C:\Users\developer\Desktop\950RevTest') {
        Assert-950 ($produced.OutputHash -eq $variant.Expected) ($variant.Name + ' audited known-good SHA-256') $variant.Expected
    }
}
$before = @{}
foreach ($variant in $variants) {
    foreach ($relative in @(('client\' + $variant.Exe), ('logs\' + $variant.Report))) {
        $file = Join-Path $fixture $relative
        $before[$relative] = [pscustomobject]@{Hash=(Hash-950File $file); Timestamp=([IO.File]::GetLastWriteTimeUtc($file))}
    }
}
& $Initializer -Root $fixture
foreach ($relative in $before.Keys) {
    $file = Join-Path $fixture $relative
    Assert-950 (((Hash-950File $file) -eq $before[$relative].Hash) -and ([IO.File]::GetLastWriteTimeUtc($file) -eq $before[$relative].Timestamp)) ('Idempotent ' + $relative) 'Contents and last-write timestamp preserved.'
}
# Rename only the exact fixture created by this run, after confirming both paths are inside WorkDirectory.
$moved = Join-Path $WorkDirectory ('move ' + [char]0x00e9)
$boundary = $WorkDirectory.TrimEnd('\') + '\'
foreach ($candidate in @($fixture, $moved)) {
    if (-not ([IO.Path]::GetFullPath($candidate)).StartsWith($boundary, [StringComparison]::OrdinalIgnoreCase)) {
        throw 'Validation move escaped the work directory.'
    }
}
Move-Item -LiteralPath $fixture -Destination $moved
& $Initializer -Root $moved
foreach ($variant in $variants) {
    $output = Join-Path $moved ('client\' + $variant.Exe)
    $reportPath = Join-Path $moved ('logs\' + $variant.Report)
    $report = [IO.File]::ReadAllText($reportPath) | ConvertFrom-Json
    $seed = Join-Path $moved ('OpenNXT\data\clients\950\' + $variant.Seed + '\patched\rs2client.exe')
    $expected = [Bundle950.ClientStoragePatcherV1]::Build([IO.File]::ReadAllBytes($seed), (Join-Path $moved 'client-state'), $variant.Vulkan)
    Assert-950 ($report.storage_root -ceq (Join-Path $moved 'client-state')) ($variant.Name + ' moved report path') $report.storage_root
    Assert-950 (((Hash-950File $output) -eq $expected.OutputHash) -and ($report.isolated_sha256 -eq $expected.OutputHash)) ($variant.Name + ' moved binary hash') $expected.OutputHash
    Assert-950 ($expected.OutputHash -ne $before[('client\' + $variant.Exe)].Hash) ($variant.Name + ' moved binary changed') 'Embedded path changed after relocation; spaces and Unicode preserved.'
    $embedded = [Text.Encoding]::Unicode.GetString($expected.Bytes, [Convert]::ToInt32($expected.PathFile.Substring(2),16), ((Join-Path $moved 'client-state').Length+1)*2)
    Assert-950 ($embedded -ceq ((Join-Path $moved 'client-state') + [char]0)) ($variant.Name + ' embedded UTF-16 path') $report.storage_root
}
$glSeed = Join-Path $moved 'OpenNXT\data\clients\950\win64\patched\rs2client.exe'
$goodSeed = [IO.File]::ReadAllBytes($glSeed)
$longRejected = $false
try { [Bundle950.ClientStoragePatcherV1]::Build($goodSeed, ('C:\' + ('a' * 257)), $false) | Out-Null }
catch { $longRejected = $_.Exception.ToString().Contains('259-character limit') }
Assert-950 $longRejected 'Oversized SHGetFolderPathW buffer rejected' '260 UTF-16 code units cannot fit with the NUL terminator.'
$outBefore = @{}
foreach ($variant in $variants) {
    foreach ($relative in @(('client\' + $variant.Exe), ('logs\' + $variant.Report))) { $outBefore[$relative] = Hash-950File (Join-Path $moved $relative) }
}
$badSeed = [byte[]]$goodSeed.Clone()
$badSeed[0] = $badSeed[0] -bxor 1
$badRejected = $false
try {
    [IO.File]::WriteAllBytes($glSeed, $badSeed)
    try { & $Initializer -Root $moved }
    catch { $badRejected = $_.Exception.ToString().Contains('seed SHA-256') }
} finally { [IO.File]::WriteAllBytes($glSeed, $goodSeed) }
Assert-950 $badRejected 'Modified seed rejected' 'SHA-256 mismatch rejected before writing any client output.'
foreach ($relative in $outBefore.Keys) {
    Assert-950 ((Hash-950File (Join-Path $moved $relative)) -eq $outBefore[$relative]) ('Invalid seed preserves ' + $relative) 'Existing output unchanged.'
}
# At maximum permitted buffer length, construction must either fit verified zero
# padding or fail with the explicit no-slack diagnostic; no disk output is involved.
foreach ($variant in $variants) {
    $seed = [IO.File]::ReadAllBytes((Join-Path $moved ('OpenNXT\data\clients\950\' + $variant.Seed + '\patched\rs2client.exe')))
    $slackSafe = $false
    try {
        $maxResult = [Bundle950.ClientStoragePatcherV1]::Build($seed, ('C:\' + ('b' * 256)), $variant.Vulkan)
        $slackSafe = $maxResult.Bytes.Length -eq $seed.Length
        $slackDetail = '259-character path fits section padding; executable length unchanged.'
    } catch {
        $slackSafe = $_.Exception.ToString().Contains('enough zero padding')
        $slackDetail = '259-character path rejected because readable section padding is insufficient.'
    }
    Assert-950 $slackSafe ($variant.Name + ' section capacity guard') $slackDetail
}
$summary = [ordered]@{passed=$true; check_count=$checks.Count; reference_root=$ReferenceRoot; work_directory=$WorkDirectory; checks=$checks.ToArray()}
$summaryPath = Join-Path $WorkDirectory 'validation-results.json'
[IO.File]::WriteAllText($summaryPath, ($summary | ConvertTo-Json -Depth 6), (New-Object Text.UTF8Encoding($false)))
Write-Host ("Passed {0} checks. Results: {1}" -f $checks.Count, $summaryPath)
