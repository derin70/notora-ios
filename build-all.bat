@echo off
setlocal
set "JAVA_HOME=%LOCALAPPDATA%\Programs\NotoraToolchain\jdk21"
set "GRADLE_BIN=%LOCALAPPDATA%\Programs\NotoraToolchain\gradle\bin\gradle.bat"
set "ANDROID_HOME=%LOCALAPPDATA%\Android\Sdk"
cd /d "%~dp0"
echo === Building Notora Windows Desktop (.exe) and Signed Release Android APK ===

if not exist "%GRADLE_BIN%" (
  echo ERROR: Gradle was not found at "%GRADLE_BIN%".
  exit /b 1
)
if not exist "%JAVA_HOME%\bin\java.exe" (
  echo ERROR: JDK was not found at "%JAVA_HOME%".
  exit /b 1
)

call "%GRADLE_BIN%" :composeApp:createDistributable :composeApp:assembleRelease
if errorlevel 1 (
  echo ERROR: Gradle build failed. Existing APK was not replaced.
  exit /b 1
)

if not exist "%~dp0composeApp\build\outputs\apk\release\composeApp-release.apk" (
  echo ERROR: Release APK was not created.
  exit /b 1
)
if not exist "%~dp0composeApp\build\compose\binaries\main\app\Notora\Notora.exe" (
  echo ERROR: Windows application was not created.
  exit /b 1
)

copy /Y "%~dp0composeApp\build\outputs\apk\release\composeApp-release.apk" "%~dp0Notora-Android.apk"
if errorlevel 1 (
  echo ERROR: Could not copy the release APK.
  exit /b 1
)

echo.
echo Windows EXE: %~dp0composeApp\build\compose\binaries\main\app\Notora\Notora.exe
echo Android APK: %~dp0Notora-Android.apk
echo Build completed successfully.
pause
