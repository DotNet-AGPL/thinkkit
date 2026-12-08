@echo off
chcp 65001 >nul
REM ===========================================
REM ThinkKit - 全量打包（Java + .NET，前端只构建一次）
REM   1) 构建前端一次   -> vue-app\dist
REM   2) Java 打包      -> deploy_out_java
REM   3) .NET 打包      -> deploy_out_dotnet
REM   4) 汇总镜像       -> deploy_out_all\java, deploy_out_all\dotnet
REM
REM 用法：
REM   build-all.bat               前端 + 两套后端
REM   build-all.bat --no-vue      跳过前端构建（复用已有 dist）
REM ===========================================

setlocal enabledelayedexpansion

set "ROOT=%~dp0"
set "ROOT=%ROOT:~0,-1%"
set "APP_DIR=%ROOT%\vue-app"
set "DIST=%APP_DIR%\dist"
set "OUT_ALL=%ROOT%\deploy_out_all"
set "JAVA_OUT=%ROOT%\deploy_out_java"
set "DOTNET_OUT=%ROOT%\deploy_out_dotnet"
set "FILES_BACKUP=%TEMP%\thinkkit_all_files_backup"

set "DO_VUE=1"
if /i "%~1"=="--no-vue" set "DO_VUE=0"

echo =====================================
echo ThinkKit - Full Build (Java + .NET)
echo =====================================

REM ---------- [0/5] 环境检查 ----------
REM JDK 版本：构建目标是 Java 21（class 65），低版本会在编译阶段报晦涩错误
set "JAVA_MAJOR="
for /f "tokens=3" %%v in ('java -version 2^>^&1 ^| findstr /i "version"') do (
    if not defined JAVA_MAJOR (
        for /f "tokens=1 delims=." %%m in ("%%~v") do set "JAVA_MAJOR=%%m"
    )
)
if not defined JAVA_MAJOR (
    echo   [ERROR] java not found in PATH ^(JDK 21+ required^)
    exit /b 1
)
if !JAVA_MAJOR! LSS 21 (
    echo   [ERROR] JDK 21+ required, found: !JAVA_MAJOR!
    exit /b 1
)
where npm >nul 2>nul
if errorlevel 1 (
    echo   [ERROR] npm not found in PATH
    exit /b 1
)
where mvn >nul 2>nul
if errorlevel 1 (
    echo   [ERROR] mvn not found in PATH
    exit /b 1
)
where dotnet >nul 2>nul
if errorlevel 1 (
    echo   [ERROR] dotnet not found in PATH
    exit /b 1
)

REM ---------- [1/5] 构建前端（只做一次） ----------
if "%DO_VUE%"=="1" (
    echo [1/5] Building frontend...
    if not exist "%APP_DIR%\node_modules" (
        echo   [INFO] node_modules missing, running npm install...
        pushd "%APP_DIR%"
        call npm install
        if errorlevel 1 (
            echo   [ERROR] npm install failed
            popd
            exit /b 1
        )
        popd
    )
    pushd "%APP_DIR%"
    call npm run build
    if errorlevel 1 (
        echo   [ERROR] npm run build failed
        popd
        exit /b 1
    )
    popd
) else (
    echo [1/5] Frontend build skipped ^(--no-vue^)
)

if not exist "%DIST%\index.html" (
    echo   [ERROR] frontend dist not found: %DIST%
    exit /b 1
)

REM ---------- [2/5] Java 打包 ----------
echo [2/5] Building Java...
call "%ROOT%\build-java-vue.bat" --no-vue
if errorlevel 1 (
    echo   [ERROR] Java build failed
    exit /b 1
)

REM ---------- [3/5] .NET 打包 ----------
echo [3/5] Building .NET...
call "%ROOT%\build-dotnet-vue.bat" --no-vue
if errorlevel 1 (
    echo   [ERROR] .NET build failed
    exit /b 1
)

REM ---------- [4/5] 汇总目录 ----------
echo [4/5] Mirroring to deploy_out_all...
if exist "%FILES_BACKUP%" rmdir /s /q "%FILES_BACKUP%" 2>nul
if exist "%OUT_ALL%\dotnet\WebApi\wwwroot\files" (
    move "%OUT_ALL%\dotnet\WebApi\wwwroot\files" "%FILES_BACKUP%" >nul
    echo   [INFO] backed up uploads: deploy_out_all\dotnet\WebApi\wwwroot\files
)
if exist "%OUT_ALL%" rmdir /s /q "%OUT_ALL%" 2>nul
if exist "%OUT_ALL%" (
    echo   [ERROR] cannot remove dir ^(file in use?^): %OUT_ALL%
    exit /b 1
)
mkdir "%OUT_ALL%\java" 2>nul
mkdir "%OUT_ALL%\dotnet" 2>nul

xcopy /s /e /y /q "%JAVA_OUT%\*" "%OUT_ALL%\java\" >nul
if errorlevel 1 (
    echo   [ERROR] mirror Java failed
    exit /b 1
)
xcopy /s /e /y /q "%DOTNET_OUT%\*" "%OUT_ALL%\dotnet\" >nul
if errorlevel 1 (
    echo   [ERROR] mirror .NET failed
    exit /b 1
)

if exist "%FILES_BACKUP%" (
    move "%FILES_BACKUP%" "%OUT_ALL%\dotnet\WebApi\wwwroot\files" >nul
    echo   [INFO] restored uploads: deploy_out_all\dotnet\WebApi\wwwroot\files
)

REM ---------- [5/5] 校验 ----------
echo [5/5] Verifying...
call :CheckFile "%OUT_ALL%\java\thinkkit-1.0.0.jar" "deploy_out_all\java\thinkkit-1.0.0.jar"
call :CheckFile "%OUT_ALL%\java\wwwroot\static\index.html" "deploy_out_all\java\wwwroot\static\index.html"
call :CheckFile "%OUT_ALL%\dotnet\WebApi\WebApi.exe" "deploy_out_all\dotnet\WebApi\WebApi.exe"
call :CheckFile "%OUT_ALL%\dotnet\WebApi\wwwroot\static\index.html" "deploy_out_all\dotnet\WebApi\wwwroot\static\index.html"

echo =====================================
echo Full build complete: %OUT_ALL%
echo   - java\        (jar + wwwroot\static)
echo   - dotnet\WebApi (exe + wwwroot\static)
echo ---------------------------------------------------------------
echo Run:
echo   Java  : cd deploy_out_all\java ^&^& java -jar thinkkit-1.0.0.jar --spring.profiles.active=dev
echo   .NET  : deploy_out_all\dotnet\WebApi\WebApi.exe --urls http://0.0.0.0:5000
echo =====================================
endlocal & exit /b 0


REM ---------- helper ----------
:CheckFile
if exist "%~1" (
    echo   [OK] %~2
) else (
    echo   [ERROR] %~2 missing - %~1
    exit /b 1
)
exit /b 0
