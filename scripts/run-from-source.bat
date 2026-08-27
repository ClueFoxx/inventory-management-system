@echo off
REM ------------------------------------------------------------------
REM Compiles the application into out\ and starts it (no Maven required).
REM Arguments are forwarded to the program, e.g.  run-from-source.bat --seed
REM
REM -sourcepath lets javac pull in every class Main depends on, so the
REM whole project builds from this one command.
REM ------------------------------------------------------------------
setlocal
cd /d "%~dp0.."

where javac >nul 2>nul
if errorlevel 1 (
    echo javac was not found on your PATH. Install a JDK ^(8 or newer^) and try again.
    exit /b 1
)

echo Compiling...
javac -d out -sourcepath src\main\java src\main\java\com\library\Main.java
if errorlevel 1 (
    echo Compilation failed.
    exit /b 1
)

echo Starting the Library Book Inventory...
java -cp out com.library.Main %*
endlocal
