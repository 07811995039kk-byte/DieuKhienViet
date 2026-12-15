@echo off
setlocal enabledelayedexpansion
chcp 65001 >nul

echo ============================================================
echo   DIEU KHIEN VIET (Xiaomi 14 IR Remote) - TU DONG BUILD APK
echo ============================================================
echo.

cd /d "%~dp0"

REM 1. Check Java (JDK 17+)
where java >nul 2>&1
if errorlevel 1 (
    if defined JAVA_HOME (
        set "PATH=%JAVA_HOME%\bin;%PATH%"
    ) else if exist "C:\Program Files\Android\Android Studio\jbr\bin\java.exe" (
        set "JAVA_HOME=C:\Program Files\Android\Android Studio\jbr"
        set "PATH=%JAVA_HOME%\bin;%PATH%"
    )
)

where java >nul 2>&1
if errorlevel 1 (
    echo [LOI] Khong tim thay Java JDK 17+.
    echo Hay cai Android Studio hoac JDK 17 ^(Eclipse Temurin 17^) roi chay lai.
    pause
    exit /b 1
)

REM 2. Check Android SDK
if not defined ANDROID_HOME (
    if defined ANDROID_SDK_ROOT (
        set "ANDROID_HOME=%ANDROID_SDK_ROOT%"
    ) else if exist "%LOCALAPPDATA%\Android\Sdk" (
        set "ANDROID_HOME=%LOCALAPPDATA%\Android\Sdk"
    ) else if exist "C:\Android\Sdk" (
        set "ANDROID_HOME=C:\Android\Sdk"
    )
)

if not defined ANDROID_HOME (
    echo [LOI] Khong tim thay Android SDK ^(ANDROID_HOME^).
    echo Cach nhanh nhat: Mo thu muc nay bang Android Studio, hoac dung GitHub Actions trong .github\workflows\build-apk.yml
    pause
    exit /b 1
)

set "SDK_FORWARD=%ANDROID_HOME:\=/%"
echo sdk.dir=%SDK_FORWARD%> local.properties
echo [OK] ANDROID_HOME = %ANDROID_HOME%

REM 3. Find or auto-download Gradle 8.9
set "GRADLE_CMD="
where gradle >nul 2>&1
if not errorlevel 1 (
    set "GRADLE_CMD=gradle"
) else if exist "%~dp0.gradle-dist\gradle-8.9\bin\gradle.bat" (
    set "GRADLE_CMD=%~dp0.gradle-dist\gradle-8.9\bin\gradle.bat"
) else (
    echo [INFO] Dang tai Gradle 8.9 ^(chi tai 1 lan duy nhat^)...
    if not exist "%~dp0.gradle-dist" mkdir "%~dp0.gradle-dist"
    curl.exe -L -o "%~dp0.gradle-dist\gradle-8.9-bin.zip" "https://services.gradle.org/distributions/gradle-8.9-bin.zip"
    if errorlevel 1 (
        echo [LOI] Khong tai duoc Gradle 8.9. Kiem tra ket noi mang.
        pause
        exit /b 1
    )
    tar.exe -xf "%~dp0.gradle-dist\gradle-8.9-bin.zip" -C "%~dp0.gradle-dist"
    set "GRADLE_CMD=%~dp0.gradle-dist\gradle-8.9\bin\gradle.bat"
)

echo [INFO] Dang chay Unit Test va bien dich file .APK...
call "%GRADLE_CMD%" testDebugUnitTest assembleDebug
if errorlevel 1 (
    echo [LOI] Bien dich that bai! Xem chi tiet loi o tren.
    pause
    exit /b 1
)

if exist "app\build\outputs\apk\debug\app-debug.apk" (
    copy /Y "app\build\outputs\apk\debug\app-debug.apk" "DieuKhienViet-Xiaomi14.apk" >nul
    echo.
    echo ============================================================
    echo   THANH CONG! File APK da duoc tao tai:
    echo   %~dp0DieuKhienViet-Xiaomi14.apk
    echo   Hay chep file nay sang Xiaomi 14 de cai dat ngay!
    echo ============================================================
) else (
    echo [LOI] Khong tim thay file app-debug.apk sau khi build.
)

pause
