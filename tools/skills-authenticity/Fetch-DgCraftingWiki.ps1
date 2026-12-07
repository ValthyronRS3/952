$ErrorActionPreference='Stop'
$craftResearch=Join-Path $PSScriptRoot '..\..\protocol-analysis\skills-authenticity-validation-20260929\dg-crafting\items.json'
$craftItems=Get-Content -LiteralPath $craftResearch -Raw | ConvertFrom-Json
$craftTitles=@($craftItems | Select-Object -First 190 | ForEach-Object name)
$craftTitles+=@('Ensouled thread','Ensouled salve cloth','Ensouled spiritbloom cloth','Deathsalve robe top','Deathbloom robe top')
& node (Join-Path $PSScriptRoot 'fetch-wiki.cjs') @craftTitles
if($LASTEXITCODE -ne 0){throw 'Crafting Wiki fetch failed; inspect the last title before retrying'}
