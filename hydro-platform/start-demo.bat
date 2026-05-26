@echo off
chcp 65001 >nul
title 氢储运管理平台 - 演示启动
cd /d "%~dp0"

echo.
echo   ╔══════════════════════════════════╗
echo   ║   氢储运智能管理平台 V2.0        ║
echo   ║   演示环境启动中...               ║
echo   ╚══════════════════════════════════╝
echo.

:: ─── 1. 查找或安装 JDK 17 ────────────────────
set JDK_DIR=%~dp0jdk17
set JAVA_EXE=%JDK_DIR%\bin\java.exe

:: 先查系统 JDK
set SYSTEM_JAVA=
for /f "tokens=*" %%i in ('where java 2^>nul') do set SYSTEM_JAVA=%%i

if defined SYSTEM_JAVA (
    for /f "tokens=3" %%v in ('java -version 2^>^&1 ^| findstr /i "version"') do set JDK_RAW=%%v
    if defined JDK_RAW (
        for /f "tokens=1 delims=." %%n in ("%JDK_RAW:~1,-1%") do set JDK_VER=%%n
        if !JDK_VER! GEQ 17 (
            echo   [√] 系统 JDK !JDK_VER! 已就绪
            set JAVA_EXE=java
            goto :check_maven
        )
    )
)

:: 系统没有，检查自带的便携版
if exist "%JAVA_EXE%" (
    echo   [√] 内置 JDK 17 已就绪
    goto :check_maven
)

:: 自动下载 JDK 17
echo   [!] 未检测到 JDK 17，正在自动下载（约 180MB，仅首次）...
echo.
set JDK_ZIP=%~dp0jdk17.zip
set JDK_URL=https://api.adoptium.net/v3/binary/latest/17/ga/windows/x64/jdk/hotspot/normal/eclipse

powershell -Command "& {[Net.ServicePointManager]::SecurityProtocol=[Net.SecurityProtocolType]::Tls12; $ProgressPreference='Continue'; Invoke-WebRequest -Uri '%JDK_URL%' -OutFile '%JDK_ZIP%'}"

if not exist "%JDK_ZIP%" (
    echo   [错误] 下载失败，请检查网络后重试
    pause
    exit /b 1
)

echo.
echo   正在解压 JDK 17 ...
powershell -Command "& {Expand-Archive -Path '%JDK_ZIP%' -DestinationPath '%~dp0_jdk_temp' -Force}"
del /q "%JDK_ZIP%" 2>nul

:: 解压后的目录名不确定，找到并重命名
for /d %%d in ("%~dp0_jdk_temp\*") do (
    move "%%d" "%JDK_DIR%" >nul 2>&1
)
rmdir /s /q "%~dp0_jdk_temp" 2>nul

if exist "%JAVA_EXE%" (
    echo   [√] JDK 17 安装完成
) else (
    echo   [错误] JDK 安装失败，请手动安装后重试
    pause
    exit /b 1
)

:: ─── 2. Maven Wrapper ─────────────────────────
:check_maven
set MVN_CMD=%~dp0mvnw.cmd
if not exist "%MVN_CMD%" (
    echo   [错误] 未找到 mvnw.cmd，请确认项目文件完整
    pause
    exit /b 1
)
echo   使用内置 Maven Wrapper

:: ─── 3. 设置 JAVA_HOME ────────────────────────
if "%JAVA_EXE%" NEQ "java" (
    for %%i in ("%JAVA_EXE%") do set JAVA_HOME=%%~dpi..
    set PATH=%JAVA_HOME%\bin;%PATH%
)

echo.
:: ─── 4. 检查 Node.js（Web 前端可选）───────────
set WEB_DIR=%~dp0..\hydro-admin
set START_WEB=0
where npm >nul 2>&1
if %ERRORLEVEL% EQU 0 (
    if exist "%WEB_DIR%\package.json" (
        set START_WEB=1
        echo   [√] Web 前端已就绪
    )
)
if %START_WEB% EQU 0 (
    echo   [!] 未检测到 Node.js 或 Web 前端项目，跳过 Web 端启动
)

echo.
echo   ─────────────────────────────────
echo   正在编译启动（首次需下载依赖）...
echo   后端 API:  http://localhost:8080
if %START_WEB% EQU 1 echo   Web 管理端: http://localhost:5173
echo   App 端:     请连接模拟器/真机
echo   停止: 关闭此窗口 或 Ctrl+C
echo   ─────────────────────────────────
echo.

:: ─── 5. 启动 Web 前端（后台窗口）──────────────
if %START_WEB% EQU 1 (
    start "氢储运-Web管理端" cmd /c "cd /d %WEB_DIR% && npm install --silent && npm run dev"
)

:: ─── 6. 启动后端 ─────────────────────────────
call "%MVN_CMD%" spring-boot:run -pl hydro-application -Dspring-boot.run.profiles=demo -DskipTests -Dspring-boot.run.jvmArguments="-Xms512m -Xmx1024m"
pause
