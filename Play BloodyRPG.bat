@echo off
setlocal

powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\build-web.ps1" -Launch
if errorlevel 1 (
  echo.
  echo Check the build error above. If BloodyRPG is open, close it before building again.
  pause
  exit /b 1
)
