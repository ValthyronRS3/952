[CmdletBinding()]
param()
$ErrorActionPreference = 'Stop'
$taskRoot = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..\..'))
$taskResource = Join-Path $taskRoot 'Valthyron952\resources\native950\npc-transcripts-950.tsv'
$taskReports = Join-Path $taskRoot 'protocol-analysis\npc-dialogue-validation-2026-09-29'
New-Item -ItemType Directory -Force -Path $taskReports | Out-Null
$taskRows = @(Get-Content -LiteralPath $taskResource | Where-Object { $_ -and -not $_.StartsWith('#') } | ForEach-Object {
    $parts = $_ -split "`t"
    [pscustomobject]@{ Key=$parts[0]; Node=[int]$parts[1]; Speaker=$parts[2]; Text=$parts[3]; Guard=if($parts.Length -gt 5){$parts[5]}else{''} }
})
$taskCensus = @($taskRows | Group-Object Key | ForEach-Object {
    $rows = $_.Group
    [pscustomobject]@{
        Conversation=$_.Name
        IdentityKey=$_.Name.StartsWith('id:')
        Rows=$rows.Count
        Nodes=@($rows.Node | Sort-Object -Unique).Count
        SpeechRows=@($rows | Where-Object { $_.Speaker -notin @('*','?','!') }).Count
        Options=@($rows | Where-Object Speaker -eq '*').Count
        Actions=@($rows | Where-Object Speaker -eq '!').Count
        GuardedRows=@($rows | Where-Object Guard -ne '').Count
    }
} | Sort-Object Conversation)
$taskCensus | Export-Csv -LiteralPath (Join-Path $taskReports 'catalogue.tsv') -Delimiter "`t" -NoTypeInformation -Encoding UTF8
$taskPairs = @($taskRows | ForEach-Object {
    $row = $_
    [regex]::Matches($row.Text, '\[[^\[\]/]+/[^\[\]/]+\]') | ForEach-Object {
        [pscustomobject]@{Conversation=$row.Key; Node=$row.Node; Speaker=$row.Speaker; Alternative=$_.Value}
    }
})
$taskPairs | Export-Csv -LiteralPath (Join-Path $taskReports 'slash-alternatives.tsv') -Delimiter "`t" -NoTypeInformation -Encoding UTF8
$taskSummary = [ordered]@{
    CacheTarget='OpenRS2 2721 / build 950.1'
    CatalogueSha256=(Get-FileHash -LiteralPath $taskResource -Algorithm SHA256).Hash.ToLowerInvariant()
    Conversations=$taskCensus.Count
    IdentityKeyed=@($taskCensus | Where-Object IdentityKey).Count
    Branching=@($taskCensus | Where-Object Options -gt 0).Count
    Guarded=@($taskCensus | Where-Object GuardedRows -gt 0).Count
    Rows=$taskRows.Count
    SlashAlternativeRows=$taskPairs.Count
    DistinctSlashAlternatives=@($taskPairs.Alternative | Sort-Object -Unique).Count
    Scope='Structural census of the shipped catalogue. Counts do not assert live ownership, complete quest coverage or a fresh Wiki verification of every transcript.'
}
$taskSummary | ConvertTo-Json | Set-Content -LiteralPath (Join-Path $taskReports 'catalogue-summary.json') -Encoding UTF8
$taskSummary | ConvertTo-Json
