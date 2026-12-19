# Creates a desktop shortcut that starts AIO Downloader and opens it in the browser.
# Run once: powershell -ExecutionPolicy Bypass -File .\create-shortcut.ps1
$ErrorActionPreference = 'Stop'

$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$launcher = Join-Path $root 'start.cmd'
if (-not (Test-Path $launcher)) { throw 'start.cmd not found next to this script.' }

$desktop = [Environment]::GetFolderPath('Desktop')
$shortcutPath = Join-Path $desktop 'AIO Downloader.lnk'

$shell = New-Object -ComObject WScript.Shell
$shortcut = $shell.CreateShortcut($shortcutPath)
$shortcut.TargetPath = $launcher
$shortcut.WorkingDirectory = $root
$shortcut.Description = 'Start AIO Downloader and open it in the browser'
$shortcut.Save()

Write-Host "Desktop shortcut created: $shortcutPath" -ForegroundColor Green
