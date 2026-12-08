@echo off
chcp 65001 >nul
REM ===========================================
REM ThinkKit - .NET 后端 + Vue 前端 打包
REM   1) 构建前端（可跳过）      -> vue-app\dist
REM   2) 发布 WebApi (win-x64)  -> deploy_out_dotnet\WebApi
REM   3) 前端产物复制到          -> WebApi\wwwroot\static
REM   4) 保留已有上传目录        -> WebApi\wwwroot\files
REM
REM 用法：
REM   build-dotnet-vue.bat               构建前端 + 发布
REM   build-dotnet-vue.bat --no-vue      跳过前端构建（复用已有 dist）
REM ===========================================

setlocal enabledelayedexpansion

set "ROOT=%~dp0"
set "ROOT=%ROOT:~0,-1%"
set "APP_DIR=%ROOT%\vue-app"
set "DIST=%APP_DIR%\dist"
set "SERVER_PROJ=%ROOT%\dotnet-service\src\Presentation\WebApi\WebApi.csproj"
set "OUT=%ROOT%\deploy_out_dotnet"
set "SERVER_OUT=%OUT%\WebApi"
set "WWW_STATIC=%SERVER_OUT%\wwwroot\static"
set "WWW_FILES=%SERVER_OUT%\wwwroot\files"
set "FILES_BACKUP=%TEMP%\thinkkit_dotnet_files_backup"

set "DO_VUE=1"
if /i "%~1"=="--no-vue" set "DO_VUE=0"

echo =====================================
echo ThinkKit - .NET + Vue Build
echo =====================================

REM ---------- [0/5] 环境检查 ----------
where dotnet >nul 2>nul
if errorlevel 1 (
    echo   [ERROR] dotnet not found in PATH
    exit /b 1
)
if "%DO_VUE%"=="1" (
    where npm >nul 2>nul
    if errorlevel 1 (
        echo   [ERROR] npm not found in PATH
        exit /b 1
    )
)
if not exist "%SERVER_PROJ%" (
    echo   [ERROR] WebApi project not found: %SERVER_PROJ%
    exit /b 1
)

REM ---------- [1/5] 清理输出（保留上传目录） ----------
echo [1/5] Cleaning output dir...
if exist "%FILES_BACKUP%" rmdir /s /q "%FILES_BACKUP%" 2>nul
if exist "%WWW_FILES%" (
    move "%WWW_FILES%" "%FILES_BACKUP%" >nul
    echo   [INFO] backed up uploads: wwwroot\files
)
if exist "%OUT%" rmdir /s /q "%OUT%" 2>nul
if exist "%OUT%" (
    echo   [ERROR] cannot remove output dir ^(file in use?^): %OUT%
    exit /b 1
)
mkdir "%OUT%" 2>nul

REM ---------- [2/5] 构建前端 ----------
if "%DO_VUE%"=="1" (
    echo [2/5] Building frontend...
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
    echo [2/5] Frontend build skipped ^(--no-vue^)
)

if not exist "%DIST%\index.html" (
    echo   [ERROR] frontend dist not found: %DIST%
    exit /b 1
)

REM ---------- [3/5] 发布 WebApi ----------
echo [3/5] Publishing WebApi (win-x64)...
dotnet publish "%SERVER_PROJ%" -c Release -r win-x64 --self-contained true -p:PublishSingleFile=false -p:PublishTrimmed=false -o "%SERVER_OUT%" --nologo
if errorlevel 1 (
    echo   [ERROR] WebApi publish failed
    exit /b 1
)
echo   [OK] %SERVER_OUT%

REM ---------- [4/5] 复制前端产物 ----------
echo [4/5] Copying frontend into wwwroot\static...
if exist "%WWW_STATIC%" rmdir /s /q "%WWW_STATIC%" 2>nul
mkdir "%WWW_STATIC%" 2>nul
xcopy /s /e /y /q "%DIST%\*" "%WWW_STATIC%\" >nul
if errorlevel 1 (
    echo   [ERROR] copy frontend failed
    exit /b 1
)

if exist "%FILES_BACKUP%" (
    move "%FILES_BACKUP%" "%WWW_FILES%" >nul
    echo   [INFO] restored uploads: wwwroot\files
) else (
    mkdir "%WWW_FILES%" 2>nul
)

REM ---------- [5/5] 校验 ----------
echo [5/5] Verifying...
call :CheckFile "%SERVER_OUT%\WebApi.exe" "WebApi.exe"
call :CheckFile "%SERVER_OUT%\appsettings.json" "WebApi\appsettings.json"
call :CheckFile "%WWW_STATIC%\index.html" "WebApi\wwwroot\static\index.html"

echo =====================================
echo .NET build complete: %OUT%
echo   - WebApi\WebApi.exe
echo   - WebApi\wwwroot\static\
echo ---------------------------------------------------------------
echo Run:
echo   deploy_out_dotnet\WebApi\WebApi.exe --urls http://0.0.0.0:5000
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
