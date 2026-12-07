# Writes manifest.txt for the launcher's update check: one line per file, "<sha256> <size> <relative path>".
# Host the listed folders and manifest.txt on any static web server, then put
#     manifest=https://your-host/path/manifest.txt
# in Valthyron.launcher.txt beside Valthyron.exe. Only files whose size or hash differ are downloaded.
param(
 [string[]]$Folders = @('client','cache','OpenNXT\runtime','OpenNXT\data','patches','patches952','runtime','Valthyron952\data'),
 [string]$Out = ''
)
$ErrorActionPreference='Stop'
$root=[IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..'))
if(!$Out){$Out=Join-Path $root 'manifest.txt'}
$lines=New-Object Collections.Generic.List[string]
foreach($name in (Get-ChildItem -LiteralPath $root -File -Filter '*.ps1').Name){$Folders+=$name}
foreach($folder in $Folders){
 $path=Join-Path $root $folder
 if(!(Test-Path -LiteralPath $path)){continue}
 foreach($file in (Get-ChildItem -LiteralPath $path -Recurse -File -ErrorAction SilentlyContinue)){
  $relative=$file.FullName.Substring($root.Length+1).Replace('\','/')
  $hash=(Get-FileHash -LiteralPath $file.FullName -Algorithm SHA256).Hash.ToLowerInvariant()
  $lines.Add("$hash $($file.Length) $relative")
 }
}
[IO.File]::WriteAllLines($Out,$lines,(New-Object Text.UTF8Encoding($false)))
Write-Host "Wrote $($lines.Count) files to $Out"
