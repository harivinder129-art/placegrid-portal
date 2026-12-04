param(
    [string]$Profile = "dev"
)

$ErrorActionPreference = "Stop"
if (-not (Test-Path "$env:JAVA_HOME\bin\java.exe") -and (Test-Path "C:\Program Files\Java\jdk-26\bin\java.exe")) {
    $env:JAVA_HOME = "C:\Program Files\Java\jdk-26"
}

Write-Host "Starting PlaceGrid Backend (Spring profile: $Profile)..." -ForegroundColor Cyan
Set-Location "$PSScriptRoot\backend"
.\gradlew.bat bootRun --args="--spring.profiles.active=$Profile"
