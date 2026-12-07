# The 952 client will not act on Log In until it holds these whole indexes. Left to itself it
# fetches them from the local server one group at a time (about 270,000 groups, well over half an
# hour) while the login screen sits there looking ready. This copies them straight from the local
# flat cache instead and shows a progress window. Runs once per cache; later launches skip it.
[CmdletBinding()]
param(
 [switch]$Force,
 [string]$ReferenceHash = '17A674F07B446ACB0A1495E7914D419559F63ADAC435523035561200B550654B',
 [string]$StateDir = 'client-state-952'
)
$ErrorActionPreference='Stop'
$root=[IO.Path]::GetFullPath($PSScriptRoot)
# Order the client itself fetches them in. 47 (models) and 8 (sprites) are kept as raw containers;
# 54 (mipped PNG textures) is stored as decoded pixels, the form the client's texture loader reads.
$indexes='67,5,1,41,47:raw,48,56,52,8:raw,54:pixels,53,55'
$destination=Join-Path $root ($StateDir+'\Jagex\RuneScape')
$markerPath=Join-Path $root ($StateDir+'\full-cache.json')
if(!$Force -and (Test-Path -LiteralPath $markerPath)){
 try {$marker=Get-Content -LiteralPath $markerPath -Raw|ConvertFrom-Json}catch{$marker=$null}
 if($marker -and $marker.format -eq 1 -and $marker.reference -eq $ReferenceHash -and $marker.indexes -eq $indexes){Write-Host 'Client game files are ready.';return}
}
$clients=@(Get-CimInstance Win32_Process -Filter "Name like 'rs2client-952%'" | Where-Object {$_.ExecutablePath -and $_.ExecutablePath.StartsWith((Join-Path $root 'client')+'\',[StringComparison]::OrdinalIgnoreCase)})
if($clients.Count){throw 'Close the 952 client before its game files are prepared.'}
$java=Join-Path $root 'runtime\java25\bin\java.exe'
$classPath=(Join-Path $root 'build952\classes')+';'+(Join-Path $root 'OpenNXT\runtime\lib\*')
if(!(Test-Path -LiteralPath (Join-Path $root 'build952\classes\com\rs\tools\Seed952ClientCache.class'))){throw 'build952\classes is missing Seed952ClientCache. Rebuild the 952 tools.'}
foreach($path in @((Join-Path $root 'temp'),(Join-Path $root 'logs'))){New-Item -ItemType Directory -Path $path -Force|Out-Null}
$logPath=Join-Path $root 'logs\prepare-952-full-cache.log'

Add-Type -AssemblyName System.Windows.Forms
Add-Type -AssemblyName System.Drawing
[Windows.Forms.Application]::EnableVisualStyles()
$form=New-Object Windows.Forms.Form
$form.Text='Valthyron 952 - preparing game files'
$form.ClientSize=New-Object Drawing.Size(520,170)
$form.StartPosition='CenterScreen'
$form.FormBorderStyle='FixedDialog'
$form.MaximizeBox=$false
$form.ControlBox=$false
$form.Font=New-Object Drawing.Font('Segoe UI',9.5)
$title=New-Object Windows.Forms.Label
$title.Text='Copying game files into the client (one time only)'
$title.Font=New-Object Drawing.Font('Segoe UI Semibold',11)
$title.SetBounds(18,14,484,24)
$status=New-Object Windows.Forms.Label
$status.Text='Checking what the client already has...'
$status.SetBounds(18,46,484,20)
$bar=New-Object Windows.Forms.ProgressBar
$bar.SetBounds(18,72,484,24)
$bar.Maximum=1000
$detail=New-Object Windows.Forms.Label
$detail.SetBounds(18,104,484,20)
$note=New-Object Windows.Forms.Label
$note.Text='The client opens by itself when this finishes. Progress is kept if you cancel.'
$note.ForeColor=[Drawing.SystemColors]::GrayText
$note.SetBounds(18,134,390,20)
$cancel=New-Object Windows.Forms.Button
$cancel.Text='Cancel'
$cancel.SetBounds(420,130,82,28)
$cancel.TabStop=$false
$script:cancelled=$false
$cancel.Add_Click({$script:cancelled=$true;$form.Close()})
$form.Controls.AddRange(@($title,$status,$bar,$detail,$note,$cancel))

$psi=New-Object Diagnostics.ProcessStartInfo
$psi.FileName=$java
$psi.Arguments='--enable-native-access=ALL-UNNAMED -Xmx4g "-Djava.io.tmpdir='+(Join-Path $root 'temp')+'" -cp "'+$classPath+'" com.rs.tools.Seed952ClientCache "'+(Join-Path $root 'cache')+'" "'+$destination+'" '+$indexes
$psi.UseShellExecute=$false
$psi.CreateNoWindow=$true
$psi.RedirectStandardOutput=$true
$psi.RedirectStandardError=$true
$script:seed=[Diagnostics.Process]::Start($psi)
$script:errors=$script:seed.StandardError.ReadToEndAsync()
$script:line=$script:seed.StandardOutput.ReadLineAsync()
$script:finished=$false
$script:started=[Diagnostics.Stopwatch]::StartNew()
$script:log=New-Object Collections.Generic.List[string]
$names=@{'47'='models';'8'='textures'}
$timer=New-Object Windows.Forms.Timer
$timer.Interval=100
$timer.Add_Tick({
 while($script:line.IsCompleted){
  $text=$script:line.Result
  if($null -eq $text){$script:finished=$true;$timer.Stop();$form.Close();return}
  if($text -match '^PROGRESS (\d+) (\d+) (\d+) (\d+) (\d+)$'){
   $done=[long]$Matches[4];$total=[long]$Matches[5]
   if($total -le 0){$status.Text='Nothing to copy.';$bar.Value=1000}
   elseif($Matches[1] -ne '0'){
    $label=if($names.ContainsKey($Matches[1])){$names[$Matches[1]]+' (index '+$Matches[1]+')'}else{'index '+$Matches[1]}
    $status.Text=('Copying {0}: {1:N0} of {2:N0} files' -f $label,[long]$Matches[2],[long]$Matches[3])
    $bar.Value=[int][Math]::Min(1000,[Math]::Floor(1000.0*$done/$total))
    $seconds=$script:started.Elapsed.TotalSeconds
    $left=if($done -gt 0){[TimeSpan]::FromSeconds($seconds*($total-$done)/$done)}else{[TimeSpan]::Zero}
    $detail.Text=('Overall: {0:N0} of {1:N0} files ({2:P0}) - about {3}:{4:00} left' -f $done,$total,($done/$total),[int][Math]::Floor($left.TotalMinutes),$left.Seconds)
   }
  } else {$script:log.Add($text)}
  $script:line=$script:seed.StandardOutput.ReadLineAsync()
 }
})
$form.Add_Shown({$timer.Start()})
$form.Add_FormClosing({ param($s,$e) $script:log.Add("closing reason=$($e.CloseReason) finished=$($script:finished) javaExited=$($script:seed.HasExited) cancelled=$($script:cancelled)"); if($script:cancelled -and !$script:finished -and !$script:seed.HasExited){ try{$script:seed.Kill()}catch{} } })
[void]$form.ShowDialog()
$timer.Dispose();$form.Dispose()
if(!$script:finished -and !$script:cancelled){
 # The window went away without Cancel being pressed; the copy carries on and reports here instead.
 Write-Host 'Copying game files into the client...'
 while($true){
  $text=$script:line.Result
  if($null -eq $text){$script:finished=$true;break}
  if($text -match '^PROGRESS (\d+) (\d+) (\d+) (\d+) (\d+)$'){ if($Matches[2] -eq $Matches[3] -and $Matches[1] -ne '0'){Write-Host ('  index {0} done ({1:N0} of {2:N0} files overall)' -f $Matches[1],[long]$Matches[4],[long]$Matches[5])} }
  else {$script:log.Add($text)}
  $script:line=$script:seed.StandardOutput.ReadLineAsync()
 }
}
$script:seed.WaitForExit()
$exitCode=$script:seed.ExitCode
$script:log.Add($script:errors.Result)
[IO.File]::WriteAllLines($logPath,$script:log,(New-Object Text.UTF8Encoding($false)))
$script:log.Add("finished=$($script:finished) exit=$exitCode")
[IO.File]::WriteAllLines($logPath,$script:log,(New-Object Text.UTF8Encoding($false)))
if(!$script:finished -or $exitCode -ne 0){throw 'Game file preparation did not finish. Run the launcher again to continue where it stopped. See logs\prepare-952-full-cache.log.'}
$marker=[ordered]@{format=1;reference=$ReferenceHash;indexes=$indexes;completedUtc=[datetime]::UtcNow.ToString('o')}
[IO.File]::WriteAllText($markerPath,($marker|ConvertTo-Json),(New-Object Text.UTF8Encoding($false)))
Write-Host 'Client game files are ready.'
