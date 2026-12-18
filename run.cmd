@echo off
setlocal
cd /d "%~dp0" || exit /b 1
set "ps=powershell.exe -NoProfile -ExecutionPolicy Bypass -File"
if /i "%~1"=="mall" goto mall
if /i "%~1"=="mp" goto mp
if "%~1"=="" goto mp
echo Usage: run.cmd mp [start^|stop^|build]  or  run.cmd mall [start^|stop^|build] [VM-IP]
exit /b 1

:mp
set "opt="
if /i "%~2"=="stop" set "opt=-Stop"
if /i "%~2"=="build" set "opt=-Build"
%ps% ".\run-mp.ps1" %opt%
exit /b %errorlevel%

:mall
cd hmall || exit /b 1
if /i "%~2"=="stop" goto stopmall
if not "%~3"=="" set "MIDDLEWARE_HOST=%~3"
set "opt="
if /i "%~2"=="build" set "opt=-Build"
%ps% ".\scripts\start-apps.ps1" %opt% || exit /b 1
%ps% ".\scripts\start-web.ps1" || exit /b 1
%ps% ".\scripts\start-sentinel.ps1"
exit /b %errorlevel%

:stopmall
%ps% ".\scripts\start-web.ps1" -Stop || exit /b 1
%ps% ".\scripts\start-apps.ps1" -Stop || exit /b 1
%ps% ".\scripts\start-sentinel.ps1" -Stop
exit /b %errorlevel%
