param(
    [ValidateSet("dev", "mysql")]
    [string]$Profile = "dev"
)

$Root = Split-Path -Parent $MyInvocation.MyCommand.Path
$BackendJar = Join-Path $Root "backend\target\recruitflow-backend-1.0.0.jar"
$FrontendDir = Join-Path $Root "frontend"
$JavaExe = if ($env:JAVA_HOME) {
    Join-Path $env:JAVA_HOME "bin\java.exe"
} else {
    (Get-Command java.exe -ErrorAction SilentlyContinue).Source
}

Write-Host "Starting RecruitFlow AI (Profile: $Profile)..." -ForegroundColor Cyan

if (-not $JavaExe -or -not (Test-Path $JavaExe)) {
    throw "Java 25 is required. Install a JDK 25 and set JAVA_HOME before starting RecruitFlow."
}

$JavaVersionOutput = (& $JavaExe -version 2>&1 | Out-String)
if ($JavaVersionOutput -notmatch 'version\s+"?(?<major>\d+)') {
    throw "Unable to determine Java version from '$JavaExe'."
}
if ([int]$Matches["major"] -ne 25) {
    throw "RecruitFlow requires Java 25 LTS; '$JavaExe' is Java $($Matches['major']). Set JAVA_HOME to a JDK 25 installation."
}

if (-not (Test-Path $BackendJar)) {
    Write-Host "Building backend JAR..." -ForegroundColor Yellow
    Push-Location (Join-Path $Root "backend")
    & (Join-Path $Root ".tools\apache-maven-3.9.9\bin\mvn.cmd") package -DskipTests
    Pop-Location
}

$env:SPRING_PROFILES_ACTIVE = $Profile
Start-Process -FilePath $JavaExe -ArgumentList "-jar", "`"$BackendJar`"", "--spring.profiles.active=$Profile" -WorkingDirectory (Join-Path $Root "backend") -NoNewWindow
Write-Host "Backend starting on http://localhost:8080" -ForegroundColor Green

Push-Location $FrontendDir
Write-Host "Starting Frontend on http://localhost:5173 ..." -ForegroundColor Green
npm.cmd run dev -- --host 127.0.0.1 --port 5173
Pop-Location
