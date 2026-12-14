@echo off
setlocal enableextensions enabledelayedexpansion

set "APP_PORT=8081"
set "FOUND="
set "LASTPID="

for /f "tokens=5" %%a in ('netstat -ano ^| findstr /C:":%APP_PORT% " ^| findstr /C:"LISTENING"') do (
  if not "%%a"=="!LASTPID!" (
    set "LASTPID=%%a"
    set "FOUND=1"
    echo [INFO] killing pid %%a on port %APP_PORT%
    taskkill /F /PID %%a >nul 2>&1
  )
)

if not defined FOUND (
  echo [INFO] no listener on port %APP_PORT%
  exit /b 2
)

echo [DONE] port %APP_PORT% released.
endlocal
