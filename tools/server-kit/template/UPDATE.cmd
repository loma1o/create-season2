@echo off
cd /d "%~dp0"
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0server.ps1" -Action Update
set "FRIENDS_EXIT=%ERRORLEVEL%"
pause
exit /b %FRIENDS_EXIT%
