@echo off
REM ------------------------------------------------------------------
REM Starts the Library Inventory Management System.
REM
REM Everything this package needs is in this folder. Arguments are
REM passed on to the application, for example:  run.bat --seed
REM ------------------------------------------------------------------
setlocal
cd /d "%~dp0"
set "JAR_NAME=inventory-management-system.jar"

where java >nul 2>nul
if errorlevel 1 (
    echo java was not found on your PATH.
    echo Install a Java 17 ^(or newer^) runtime, then run this script again.
    exit /b 1
)

if not exist "%JAR_NAME%" (
    echo %JAR_NAME% is missing from this folder.
    echo Copy it in from the build, or rebuild with scripts\build.bat in the project.
    exit /b 1
)

java -jar "%JAR_NAME%" %*
endlocal
