@echo off
setlocal
set "EXE=%~dp0composeApp\build\compose\binaries\main\app\Notora\Notora.exe"
if exist "%EXE%" (
    start "" "%EXE%"
    exit /b 0
)
set "JAVA_HOME=%LOCALAPPDATA%\Programs\NotoraToolchain\jdk21"
set "GRADLE_BIN=%LOCALAPPDATA%\Programs\NotoraToolchain\gradle\bin\gradle.bat"
set "ANDROID_HOME=%LOCALAPPDATA%\Android\Sdk"
cd /d "%~dp0"
call "%GRADLE_BIN%" :composeApp:run
