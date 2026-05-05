$ErrorActionPreference = "Stop"

$projectDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$targetDir = Join-Path $projectDir "target"
$distDir = Join-Path $projectDir "dist"
$stagingDir = Join-Path $targetDir "staging"
$jarName = "java-api-viewer-1.0.0.jar"

$mvnCmd = $null
$mvnCandidates = @(
    (Get-Command mvn -ErrorAction SilentlyContinue).Source,
    "c:\tools\apache-maven-3.9.6\bin\mvn.cmd",
    "C:\Program Files\Apache\Maven\bin\mvn.cmd",
    "$env:M2_HOME\bin\mvn.cmd",
    "$env:MAVEN_HOME\bin\mvn.cmd"
)
foreach ($candidate in $mvnCandidates) {
    if ($candidate -and (Test-Path $candidate)) {
        $mvnCmd = $candidate
        break
    }
}
if (-not $mvnCmd) {
    Write-Host "ERROR: Maven (mvn) not found. Install Maven or set M2_HOME." -ForegroundColor Red
    exit 1
}

$javaHome = $env:JAVA_HOME
if (-not $javaHome) {
    $javaHome = (Get-Command java -ErrorAction SilentlyContinue).Source | Split-Path | Split-Path
}
if (-not $javaHome -or -not (Test-Path "$javaHome\bin\jpackage.exe")) {
    Write-Host "ERROR: jpackage.exe not found. Set JAVA_HOME to JDK 17+ path." -ForegroundColor Red
    exit 1
}

Write-Host "=== Step 1: Maven package ===" -ForegroundColor Cyan
Write-Host "Maven: $mvnCmd"
Write-Host "JDK:   $javaHome"
Set-Location $projectDir
& $mvnCmd clean package -q
if ($LASTEXITCODE -ne 0) {
    Write-Host "ERROR: Maven build failed" -ForegroundColor Red
    exit 1
}

Write-Host "=== Step 2: Prepare staging directory ===" -ForegroundColor Cyan
if (Test-Path $stagingDir) { Remove-Item $stagingDir -Recurse -Force }
New-Item -ItemType Directory -Path $stagingDir | Out-Null
Copy-Item (Join-Path $targetDir $jarName) $stagingDir

Write-Host "=== Step 3: jpackage app-image ===" -ForegroundColor Cyan
if (Test-Path $distDir) { Remove-Item $distDir -Recurse -Force }

& "$javaHome\bin\jpackage.exe" `
    --type app-image `
    --name "JavaAPIViewer" `
    --input $stagingDir `
    --main-jar $jarName `
    --main-class "com.javaapi.viewer.Main" `
    --dest $distDir `
    --app-version "1.0.0" `
    --vendor "cloud_code" `
    --description "Java API Multi-Version Documentation Browser" `
    --java-options "--add-opens javafx.graphics/javafx.scene=ALL-UNNAMED" `
    --java-options "--add-opens javafx.controls/javafx.scene.control=ALL-UNNAMED" `
    --java-options "--add-opens javafx.web/javafx.scene.web=ALL-UNNAMED"

if ($LASTEXITCODE -ne 0) {
    Write-Host "ERROR: jpackage failed" -ForegroundColor Red
    exit 1
}

$totalSize = "{0:N2} MB" -f ((Get-ChildItem "$distDir\JavaAPIViewer" -Recurse | Measure-Object -Property Length -Sum).Sum / 1MB)
Write-Host ""
Write-Host "=== Build complete! ===" -ForegroundColor Green
Write-Host "Output: $distDir\JavaAPIViewer\JavaAPIViewer.exe"
Write-Host "Total size: $totalSize"
