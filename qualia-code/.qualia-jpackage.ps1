$ErrorActionPreference = "Stop"
$ProjectRoot = "D:\Projects\qualia-code-master"
$TargetDir = "$ProjectRoot\qualia-code-desktop\target"
$Version = "0.2.0"
$DistDir = "$TargetDir\dist\$Version"
$InputDir = "$TargetDir\jpackage-input"

if (Test-Path $InputDir) { Remove-Item $InputDir -Recurse -Force }
New-Item -ItemType Directory -Path $InputDir | Out-Null
Copy-Item "$TargetDir\qualia-code-desktop-0.2.0.jar" -Destination $InputDir

$JPackage = "D:\env\jdk-17\bin\jpackage.exe"
$IconPath = "$ProjectRoot\qualia-code-desktop\packaging\app.ico"
$IconArg = @()
if (Test-Path $IconPath) { $IconArg = @("--icon", $IconPath) }

$attempt = 0
while ($attempt -lt 3) {
    $attempt++
    if (Test-Path $DistDir) { Remove-Item $DistDir -Recurse -Force -ErrorAction SilentlyContinue }
    New-Item -ItemType Directory -Path $DistDir -Force | Out-Null
    & $JPackage `
        --type app-image `
        --name "Qualia Code" `
        --app-version $Version `
        --input $InputDir `
        --main-jar qualia-code-desktop-0.2.0.jar `
        --main-class cn.lunarlanding.qualia.code.desktop.DesktopLauncher `
        --dest $DistDir `
        --java-options "-Dfile.encoding=UTF-8" `
        @IconArg
    if ($LASTEXITCODE -eq 0) { Write-Host "== OK on attempt $attempt"; exit 0 }
    Write-Host "== attempt $attempt failed (exit $LASTEXITCODE), retrying in 3s..."
    Start-Sleep -Seconds 3
}
throw "jpackage failed after $attempt attempts"
