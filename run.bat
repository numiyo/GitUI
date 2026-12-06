@echo off
chcp 65001 >nul
cd /d "%~dp0"

if not exist out\com\gitui\Main.class (
    echo [INFO] Not compiled yet, running build.bat ...
    call build.bat
    if errorlevel 1 exit /b 1
)

java -Dfile.encoding=UTF-8 -cp "out;lib/*" com.gitui.Main
