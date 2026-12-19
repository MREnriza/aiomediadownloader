# Starts the Spring Boot backend and the Vue dev server together.
# Usage: .\run.ps1        (or .\run.cmd from cmd / double-click)
# Press Ctrl+C to stop both.

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$backendDir = Join-Path $root 'backend'
$frontendDir = Join-Path $root 'frontend'

# ---- pre-flight checks ----------------------------------------------------
foreach ($tool in 'java', 'mvn', 'node', 'npm') {
    if (-not (Get-Command $tool -ErrorAction SilentlyContinue)) {
        Write-Error "'$tool' was not found on PATH. Install it and reopen the terminal."
        exit 1
    }
}
$optional = @{ 'yt-dlp' = 'yt-dlp.yt-dlp'; 'ffmpeg' = 'Gyan.FFmpeg' }
foreach ($tool in $optional.Keys) {
    if (-not (Get-Command $tool -ErrorAction SilentlyContinue)) {
        Write-Warning "'$tool' was not found on PATH - the app will start, but downloads will fail."
        Write-Warning "Install it with: winget install $($optional[$tool])"
    }
}
if (-not (Test-Path (Join-Path $frontendDir 'node_modules'))) {
    Write-Host 'Installing frontend dependencies...'
    Push-Location $frontendDir
    npm install
    Pop-Location
}

# ---- start both processes ------------------------------------------------
Write-Host 'Starting backend  -> http://localhost:8080'
$backend = Start-Process cmd.exe -ArgumentList '/c', 'mvn spring-boot:run' `
    -WorkingDirectory $backendDir -NoNewWindow -PassThru

Write-Host 'Starting frontend -> http://localhost:5173'
$frontend = Start-Process cmd.exe -ArgumentList '/c', 'npm run dev' `
    -WorkingDirectory $frontendDir -NoNewWindow -PassThru

Write-Host ''
Write-Host 'Both are running. Press Ctrl+C to stop everything.' -ForegroundColor Cyan

# ---- open the browser once the frontend responds --------------------------
$url = 'http://localhost:5173'
$deadline = (Get-Date).AddSeconds(90)
$opened = $false
while (-not $opened -and (Get-Date) -lt $deadline -and -not $backend.HasExited -and -not $frontend.HasExited) {
    Start-Sleep -Milliseconds 500
    try {
        $response = Invoke-WebRequest -Uri $url -UseBasicParsing -TimeoutSec 2
        if ($response.StatusCode -eq 200) {
            Start-Process $url
            $opened = $true
        }
    } catch { }
}
if (-not $opened) { Write-Warning "Could not open the browser automatically - go to $url" }

try {
    # Wait until either process exits (crash, port conflict, or manual stop).
    while (-not $backend.HasExited -and -not $frontend.HasExited) {
        Start-Sleep -Milliseconds 500
    }
    Write-Warning 'One of the processes exited - shutting the other one down.'
} finally {
    # /T kills the whole tree (cmd -> mvn -> java, cmd -> npm -> node).
    foreach ($proc in @($backend, $frontend)) {
        if ($proc -and -not $proc.HasExited) {
            & taskkill /PID $proc.Id /T /F 2>$null | Out-Null
        }
    }
}
