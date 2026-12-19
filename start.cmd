@echo off
rem Double-click launcher: starts the backend + frontend and opens the browser.
rem Uses run.ps1 under the hood; Ctrl+C in the window stops both servers.
setlocal
cd /d "%~dp0"

powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0run.ps1"
if errorlevel 1 pause
