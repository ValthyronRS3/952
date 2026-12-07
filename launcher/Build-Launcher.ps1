# Builds Valthyron.exe (the desktop launcher) from launcher\Valthyron.cs with the C# compiler that ships
# with Windows, and puts it on the desktop. The game folder this script lives in is compiled in as the
# default; Valthyron.launcher.txt beside the exe can override it (root=..., manifest=..., renderer=...).
param([string]$Out = (Join-Path ([Environment]::GetFolderPath('Desktop')) 'Valthyron.exe'))
$ErrorActionPreference='Stop'
$root=[IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..'))
$csc=Join-Path $env:WINDIR 'Microsoft.NET\Framework64\v4.0.30319\csc.exe'
if(!(Test-Path -LiteralPath $csc)){throw 'The .NET Framework C# compiler was not found.'}
$source=(Get-Content -LiteralPath (Join-Path $PSScriptRoot 'Valthyron.cs') -Raw).Replace('__DEFAULT_ROOT__',$root.TrimEnd('\'))
$generated=Join-Path $root 'temp\Valthyron.generated.cs'
New-Item -ItemType Directory -Force (Split-Path $generated) | Out-Null
[IO.File]::WriteAllText($generated,$source,(New-Object Text.UTF8Encoding($false)))
& $csc /nologo /target:winexe /optimize+ /platform:anycpu "/out:$Out" /r:System.dll /r:System.Drawing.dll /r:System.Windows.Forms.dll $generated
if($LASTEXITCODE -ne 0){throw 'Launcher build failed.'}
Write-Host "Built $Out"
