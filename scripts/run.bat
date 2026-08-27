@echo off
REM ------------------------------------------------------------------
REM Starts the packaged application.
REM
REM Looks for the jar in the usual places, in order:
REM   1. next to this script          (deployment package)
REM   2. ..\deployment\               (staged by build.bat)
REM   3. ..\target\                   (straight after a Maven build)
REM
REM Arguments are forwarded, e.g.  run.bat --seed
REM ------------------------------------------------------------------
setlocal
set "JAR_NAME=inventory-management-system.jar"

where java >nul 2>nul
if errorlevel 1 (
    echo java was not found on your PATH. Install a Java 17+ runtime and try again.
    exit /b 1
)

set "JAR="
if exist "%~dp0%JAR_NAME%" set "JAR=%~dp0%JAR_NAME%"
if not defined JAR if exist "%~dp0..\deployment\%JAR_NAME%" set "JAR=%~dp0..\deployment\%JAR_NAME%"
if not defined JAR if exist "%~dp0..\target\%JAR_NAME%" set "JAR=%~dp0..\target\%JAR_NAME%"

if not defined JAR (
    echo Could not find %JAR_NAME%.
    echo Build it first:  scripts\build.bat
    exit /b 1
)

echo Starting %JAR_NAME% ...
java -jar "%JAR%" %*
endlocal
