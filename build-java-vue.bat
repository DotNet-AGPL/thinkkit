@echo off
chcp 65001 >nul
REM ===========================================
REM ThinkKit - Java 后端 + Vue 前端 打包
REM   1) 构建前端（可跳过）      -> vue-app\dist
REM   2) 构建 Java 后端         -> java-service\target
REM   3) 复制前端产物到 jar 同级 -> java-service\target\wwwroot\static
REM   4) 整理发布目录            -> deploy_out_java
REM
REM 用法：
REM   build-java-vue.bat                 构建前端 + 后端
REM   build-java-vue.bat --no-vue        跳过前端构建（复用已有 dist）
REM ===========================================

setlocal enabledelayedexpansion

set "ROOT=%~dp0"
set "ROOT=%ROOT:~0,-1%"
set "APP_DIR=%ROOT%\vue-app"
set "DIST=%APP_DIR%\dist"
set "SERVICE_DIR=%ROOT%\java-service"
set "DEPLOY_DIR=%ROOT%\deploy_out_java"
set "JAR=%SERVICE_DIR%\target\thinkkit-1.0.0.jar"
set "STATIC_SRC=%SERVICE_DIR%\target\wwwroot\static"

set "DO_VUE=1"
if /i "%~1"=="--no-vue" set "DO_VUE=0"

echo =====================================
echo ThinkKit - Java + Vue Build
echo =====================================

REM ---------- [0/4] 环境检查 ----------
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
where mvn >nul 2>nul
if errorlevel 1 (
    echo   [ERROR] mvn not found in PATH
    exit /b 1
)
if "%DO_VUE%"=="1" (
    where npm >nul 2>nul
    if errorlevel 1 (
        echo   [ERROR] npm not found in PATH
        exit /b 1
    )
)

REM ---------- [1/4] 构建前端 ----------
if "%DO_VUE%"=="1" (
    echo [1/4] Building frontend...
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
    echo [1/4] Frontend build skipped ^(--no-vue^)
)

if not exist "%DIST%\index.html" (
    echo   [ERROR] frontend dist not found: %DIST%
    exit /b 1
)

REM ---------- [2/4] 构建后端 ----------
echo [2/4] Building backend...
pushd "%SERVICE_DIR%"
call mvn package -Dmaven.test.skip=true
if errorlevel 1 (
    echo   [ERROR] maven package failed
    popd
    exit /b 1
)
popd

if not exist "%JAR%" (
    echo   [ERROR] jar not found: %JAR%
    exit /b 1
)

REM ---------- [3/4] 复制静态资源 ----------
echo [3/4] Copying static resources...
if exist "%STATIC_SRC%" rmdir /s /q "%STATIC_SRC%"
mkdir "%STATIC_SRC%" 2>nul
xcopy /s /e /y /q "%DIST%\*" "%STATIC_SRC%\" >nul
if errorlevel 1 (
    echo   [ERROR] copy static resources failed
    exit /b 1
)

REM ---------- [4/4] 整理发布目录 ----------
echo [4/4] Organizing deploy dir...
if exist "%DEPLOY_DIR%" rmdir /s /q "%DEPLOY_DIR%"
mkdir "%DEPLOY_DIR%" 2>nul
if not exist "%DEPLOY_DIR%" (
    echo   [ERROR] cannot create deploy dir: %DEPLOY_DIR%
    exit /b 1
)

copy /y "%JAR%" "%DEPLOY_DIR%\" >nul
xcopy /s /e /y /q "%STATIC_SRC%\*" "%DEPLOY_DIR%\wwwroot\static\" >nul
if errorlevel 1 (
    echo   [ERROR] organize deploy dir failed
    exit /b 1
)

echo =====================================
echo Java build complete: %DEPLOY_DIR%
echo   - thinkkit-1.0.0.jar
echo   - wwwroot/static/
echo ---------------------------------------------------------------
echo Run:
echo   cd deploy_out_java
echo   java -jar thinkkit-1.0.0.jar --spring.profiles.active=dev
echo   Prod: set APP_SQLITE_PATH / JWT_SECRET env vars before running java (NOT -D after -jar)
echo   URL:  http://^<host^>:8080/static/
echo =====================================
endlocal & exit /b 0
