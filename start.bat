@echo off
setlocal enableextensions
cd /d "%~dp0"

set "APP_JAR=target\hayes-admin.jar"
set "APP_PORT=8081"
set "JAVA_BIN=D:\System\JDK21\bin\java.exe"

if not exist "%JAVA_BIN%" set "JAVA_BIN=java"

if not exist "%APP_JAR%" (
  echo [FAIL] %APP_JAR% not found.
  echo        Build first: mvn -q clean package -DskipTests
  exit /b 1
)

netstat -ano | findstr /C:":%APP_PORT% " | findstr /C:"LISTENING" >nul 2>&1
if not errorlevel 1 (
  echo [SKIP] port %APP_PORT% is already listening, not starting again.
  exit /b 3
)

if not exist logs mkdir logs

echo [INFO] java  : %JAVA_BIN%
echo [INFO] jar   : %APP_JAR%
echo [INFO] port  : %APP_PORT%  (command line arg overrides SERVER__PORT env)
echo [INFO] log   : logs\start.log
echo [INFO] check : http://127.0.0.1:%APP_PORT%/api/_ping
echo.

"%JAVA_BIN%" -jar "%APP_JAR%" --server.port=%APP_PORT%

echo.
echo [INFO] process exited, code=%ERRORLEVEL%
endlocal
