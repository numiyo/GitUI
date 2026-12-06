@echo off
chcp 65001 >nul
cd /d "%~dp0"

echo ============================================
echo   GitUI - build
echo ============================================

where javac >nul 2>nul
if errorlevel 1 (
    echo [ERROR] javac not found. Please install JDK 8+ and add it to PATH.
    pause
    exit /b 1
)

if not exist out mkdir out
if not exist lib (
    echo [ERROR] lib folder is missing.
    pause
    exit /b 1
)

dir /s /b src\*.java > sources.txt
javac -encoding UTF-8 -source 1.8 -target 1.8 -cp "lib/*" -d out @sources.txt
if errorlevel 1 (
    echo.
    echo [ERROR] Compilation failed. See javac output above.
    del sources.txt >nul 2>nul
    pause
    exit /b 1
)
del sources.txt >nul 2>nul

echo.
echo [OK] Classes written to out\
echo [OK] Start the app with: run.bat
echo [OK] Package as jar:  jar cfe GitUI.jar com.gitui.Main -C out .
pause
exit /b 0
