$ErrorActionPreference = 'Stop'
$root = Resolve-Path (Join-Path $PSScriptRoot '../..')
$binaries = Join-Path $root 'build/compose/binaries/main-release'
$packages = @(Get-ChildItem (Join-Path $binaries 'msi') -Filter '*.msi' -File)
if ($packages.Count -ne 1) { throw "Expected one Windows MSI, found $($packages.Count)." }
$directory = New-Item -ItemType Directory -Force (Join-Path $binaries 'exe')
$installer = Join-Path $directory.FullName ($packages[0].BaseName + '-Setup.exe')
$compiler = Join-Path $env:WINDIR 'Microsoft.NET/Framework64/v4.0.30319/csc.exe'
$icon = Join-Path $root 'src/main/resources/icons/app.ico'
$shutdownSource = Join-Path $PSScriptRoot 'RunningInstallation.cs'
$testDir = Join-Path $root 'build/windows-setup-test'
New-Item -ItemType Directory -Force $testDir | Out-Null
$test = Join-Path $testDir 'RunningInstallationTest.exe'

& $compiler /nologo /target:exe /platform:x64 "/out:$test" $shutdownSource (Join-Path $PSScriptRoot 'tests/RunningInstallationTest.cs')
if ($LASTEXITCODE -ne 0) { throw 'Windows setup shutdown test compilation failed.' }
& $test
if ($LASTEXITCODE -ne 0) { throw 'Windows setup shutdown test failed.' }

& $compiler /nologo /codepage:65001 /target:winexe /platform:x64 /optimize+ /reference:System.Windows.Forms.dll /reference:System.Drawing.dll "/win32icon:$icon" "/resource:$($packages[0].FullName),Payload.msi" "/out:$installer" (Join-Path $PSScriptRoot 'Setup.cs') $shutdownSource
if ($LASTEXITCODE -ne 0) { throw 'Windows setup compilation failed.' }
