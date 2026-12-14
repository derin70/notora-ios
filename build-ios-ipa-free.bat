@echo off
chcp 65001 >nul
setlocal
cd /d "%~dp0"

set "PATH=%LOCALAPPDATA%\Microsoft\WinGet\Packages\GitHub.cli_Microsoft.Winget.Source_8wekyb3d8bbwe\bin;C:\Program Files\Git\cmd;%PATH%"
set "GH=%LOCALAPPDATA%\Microsoft\WinGet\Packages\GitHub.cli_Microsoft.Winget.Source_8wekyb3d8bbwe\bin\gh.exe"
if not exist "%GH%" set "GH=gh"

echo ========================================================
echo   NOTORA - UCRETSIZ (0 TL) iOS .IPA DERLEME ^& KURULUM
echo ========================================================
echo.
echo [1/4] GitHub hesabi kontrol ediliyor...
"%GH%" auth status >nul 2>&1
if errorlevel 1 (
    echo.
    echo ASAGIDA 8 HANELI BIR KOD CIKACAK ^(ornek: ABCD-1234^).
    echo 1. O kodu kopyala.
    echo 2. ENTER tusuna bas ^(tarayicida github.com/login/device acilacak^).
    echo 3. Tarayicida kodu yapistirip ucretsiz GitHub hesabinla onayla.
    echo.
    "%GH%" auth login -h github.com -p https -s workflow -w
    if errorlevel 1 (
        echo.
        echo GitHub girisi tamamlanamadi.
        pause
        exit /b 1
    )
)
"%GH%" auth setup-git >nul 2>&1

echo.
echo [2/4] GitHub deposu kontrol ediliyor ve kod gonderiliyor...
git remote get-url origin >nul 2>&1
if errorlevel 1 (
    "%GH%" repo create notora-ios --public --source=. --remote=origin --push
    if errorlevel 1 (
        echo Depo olusturulamadi ^(eger notora-ios zaten varsa asagidaki hataya bak^).
        pause
        exit /b 1
    )
) else (
    git add .
    git commit -m "Update Notora for iOS IPA build" >nul 2>&1
    git push -u origin main
    if errorlevel 1 (
        echo Kod gonderilirken hata olustu.
        pause
        exit /b 1
    )
)

echo.
echo [3/4] Ucretsiz Apple macOS-15 sunucusunda Notora-iOS.ipa derleniyor ^(yaklasik 6-9 dk^)...
timeout /t 6 /nobreak >nul
set "RUN_ID="
for /f "delims=" %%i in ('gh run list --workflow=build-ios-ipa.yml --limit 1 --json databaseId -q ".[0].databaseId"') do set "RUN_ID=%%i"
if "%RUN_ID%"=="" (
    "%GH%" workflow run build-ios-ipa.yml
    timeout /t 6 /nobreak >nul
    for /f "delims=" %%i in ('gh run list --workflow=build-ios-ipa.yml --limit 1 --json databaseId -q ".[0].databaseId"') do set "RUN_ID=%%i"
)
echo Takip edilen derleme ID: %RUN_ID%
"%GH%" run watch %RUN_ID% --exit-status
if errorlevel 1 (
    echo.
    echo Derleme hatasi olustu! Hata logu asagida:
    "%GH%" run view %RUN_ID% --log-failed
    pause
    exit /b 1
)

echo.
echo [4/4] Notora-iOS.ipa indiriliyor...
if exist "Notora-iOS.ipa" del /f /q "Notora-iOS.ipa"
"%GH%" run download %RUN_ID% -n Notora-iOS-IPA -D .
if exist "Notora-iOS.ipa" (
    echo.
    echo BASARILI! Notora-iOS.ipa hazir: %cd%\Notora-iOS.ipa
    echo Sideloadly aciliyor... iPhone'unu USB ile baglayip Notora-iOS.ipa'yi surukleyip Start'a bas!
    start "" "%LOCALAPPDATA%\Sideloadly\sideloadly.exe"
) else (
    echo IPA indirilemedi, GitHub Actions sayfasindan manuel indirebilirsin.
)
pause
