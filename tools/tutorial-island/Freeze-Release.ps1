param([ValidatePattern('^release[0-9]+$')][string]$ReleaseName='release1',[switch]$BeforeDeployment)
$ErrorActionPreference='Stop'
$taskRoot=[IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../..'))
$release=Join-Path $PSScriptRoot $ReleaseName
if(Test-Path -LiteralPath (Join-Path $release 'engine.jar')){throw 'Release already frozen; do not replace tested artifacts'}
New-Item -ItemType Directory -Force -Path $release | Out-Null
$built=Join-Path $taskRoot 'Valthyron952/build/libs/valthyron-952-1.0-UNTRACKED.jar'
$deployed=Join-Path $taskRoot 'OpenNXT/runtime/lib/valthyron-952-1.0-UNTRACKED.jar'
if(!$BeforeDeployment -and (Get-FileHash -LiteralPath $built).Hash -ne (Get-FileHash -LiteralPath $deployed).Hash){throw 'Built and deployed jars differ'}
$frozen=Join-Path $release 'engine.jar'
Copy-Item -LiteralPath $built -Destination $frozen
$hash=(Get-FileHash -LiteralPath $frozen -Algorithm SHA256).Hash
$hash | Set-Content -LiteralPath (Join-Path $release 'engine.sha256') -Encoding ASCII
$dependencies=((Get-Content -LiteralPath (Join-Path $taskRoot 'Valthyron952/build/runtime-classpath.txt') -Raw).Trim() -split ';') | Where-Object {$_ -match '\.jar$'}
if($dependencies | Where-Object {$_ -match 'valthyron-952|engine\.jar'}){throw 'Unexpected competing engine in dependencies'}
(@($frozen)+@($dependencies) -join ';') | Set-Content -LiteralPath (Join-Path $release 'runtime-classpath.txt') -Encoding ASCII
Copy-Item -LiteralPath (Join-Path $taskRoot 'logs/build-valthyron952.log') -Destination (Join-Path $release 'gradle.log')
$tests=0;$failures=0;$errors=0;$skipped=0
Get-ChildItem -LiteralPath (Join-Path $taskRoot 'Valthyron952/build/test-results/test') -Filter 'TEST-*.xml' | ForEach-Object {
 [xml]$result=Get-Content -LiteralPath $_.FullName -Raw
 $tests += [int]$result.testsuite.tests
 $failures += [int]$result.testsuite.failures
 $errors += [int]$result.testsuite.errors
 $skipped += [int]$result.testsuite.skipped
}
if($failures -or $errors){throw 'Regression tests failed'}
[pscustomobject]@{sha256=$hash;frozenUtc=(Get-Date).ToUniversalTime().ToString('o');tests=$tests;failures=$failures;errors=$errors;skipped=$skipped} | ConvertTo-Json | Set-Content -LiteralPath (Join-Path $release 'release.json') -Encoding UTF8
Get-Content -LiteralPath (Join-Path $release 'release.json')
