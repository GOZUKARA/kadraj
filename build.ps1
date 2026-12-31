param([ValidateSet('Debug','Release')][string]$Type = 'Debug')
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
if (-not (Get-Command java -ErrorAction SilentlyContinue)) { throw 'JDK 17 bulunamadi.' }
if (-not $env:ANDROID_HOME -and -not (Test-Path local.properties)) { throw 'ANDROID_HOME veya local.properties gerekli.' }
$gradle = if (Test-Path gradlew.bat) { '.\gradlew.bat' } elseif (Get-Command gradle -ErrorAction SilentlyContinue) { 'gradle' } else { throw 'Gradle 8.13 bulunamadi.' }
& $gradle "assemble$Type"
if ($LASTEXITCODE -ne 0) { throw 'Derleme basarisiz. Yukaridaki hataya bakin.' }
New-Item -ItemType Directory -Force dist | Out-Null
$apk = Get-ChildItem "app\build\outputs\apk\$($Type.ToLower())\*.apk" | Select-Object -First 1
Copy-Item $apk.FullName dist\
Write-Host "APK: dist\$($apk.Name)"
