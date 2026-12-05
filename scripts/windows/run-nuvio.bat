@echo off
REM Nuvio Windows Launcher
REM This batch file ensures Nuvio.exe runs from the correct directory with proper environment setup

setlocal enabledelayedexpansion

REM Get the directory where this batch file is located
set "SCRIPT_DIR=%~dp0"

REM If this is in a scripts subdirectory, go up one level to the app root
if exist "!SCRIPT_DIR!..\Nuvio.exe" (
    set "APP_DIR=!SCRIPT_DIR!.."
) else if exist "!SCRIPT_DIR!Nuvio.exe" (
    set "APP_DIR=!SCRIPT_DIR!"
) else (
    echo Error: Cannot find Nuvio.exe
    echo Please ensure this batch file is in the same directory as Nuvio.exe, or in a scripts subdirectory
    pause
    exit /b 1
)

REM Change to the application directory
cd /d "!APP_DIR!"

REM Run the application
echo Starting Nuvio...
start Nuvio.exe %*

endlocal
