$ErrorActionPreference = "Stop"
Write-Host "Starting PlaceGrid Frontend (Vite dev server on http://localhost:5173)..." -ForegroundColor Cyan
Set-Location "$PSScriptRoot\frontend"
npm.cmd run dev
