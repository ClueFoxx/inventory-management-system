@echo off
REM ------------------------------------------------------------------
REM Builds the application and stages the deployment package.
REM
REM   1. checks that a JDK and Maven are available
REM   2. runs "mvn clean package", which compiles, runs the tests and
REM      produces target\inventory-management-system.jar
REM   3. copies that jar next to the run scripts in deployment\
REM
REM Works from any location: the project root is derived from this
REM script's own path, so there are no machine-specific paths here.
REM ------------------------------------------------------------------
setlocal
set "JAR_NAME=inventory-management-system.jar"
cd /d "%~dp0.."

echo == Checking the toolchain ==
where java >nul 2>nul
if errorlevel 1 (
    echo FAILED: java was not found on your PATH. Install JDK 17 or newer.
    exit /b 1
)
java -version 2>&1 | findstr /i "version"

where mvn >nul 2>nul
if errorlevel 1 (
    echo FAILED: mvn was not found on your PATH.
    echo         Maven is needed to build. Install it from https://maven.apache.org
    echo         or run scripts\run-from-source.bat, which builds with javac only.
    exit /b 1
)

echo.
echo == Building ^(compile + tests + package^) ==
REM "call" is required so control returns here after mvn.cmd finishes.
call mvn clean package
if errorlevel 1 (
    echo.
    echo BUILD FAILED - see the Maven output above.
    exit /b 1
)

if not exist "target\%JAR_NAME%" (
    echo BUILD FAILED - target\%JAR_NAME% was not produced.
    exit /b 1
)

echo.
echo == Staging the deployment package ==
if not exist "deployment" mkdir "deployment"
copy /y "target\%JAR_NAME%" "deployment\%JAR_NAME%" >nul

echo.
echo BUILD SUCCESS
echo   jar:        target\%JAR_NAME%
echo   deployment: deployment\ ^(jar, run scripts and README^)
echo   start it:   scripts\run.bat
endlocal
