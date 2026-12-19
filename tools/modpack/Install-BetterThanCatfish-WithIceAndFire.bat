@echo off
title Better Than Catfish playtest installer (with Ice and Fire)
cd /d "%~dp0"
echo.
echo  Better Than Catfish - playtest installer (with Ice and Fire)
echo  (log: %~dp0install-log.txt)
echo.
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0install.ps1" -IceAndFire
echo.
pause
