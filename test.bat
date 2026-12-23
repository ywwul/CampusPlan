@echo off
setlocal
chcp 65001 >nul
cd /d "%~dp0"

where javac >nul 2>nul
if errorlevel 1 if defined JAVA_HOME set "PATH=%JAVA_HOME%\bin;%PATH%"

where javac >nul 2>nul
if errorlevel 1 (
    echo 未找到 javac。请安装 JDK 17 或以上版本，并把 JDK 的 bin 目录加入 PATH。
    pause
    exit /b 1
)

if not exist out mkdir out
if not exist test-out mkdir test-out
if exist sources.txt del sources.txt
dir /s /b src\*.java > sources.txt
javac -encoding UTF-8 -d out @sources.txt
if errorlevel 1 (
    echo.
    echo 主程序编译失败。
    pause
    exit /b 1
)

if exist test-sources.txt del test-sources.txt
dir /s /b test\*.java > test-sources.txt
javac -encoding UTF-8 -cp out -d test-out @test-sources.txt
if errorlevel 1 (
    echo.
    echo 测试代码编译失败。
    pause
    exit /b 1
)

java -cp "out;test-out" com.campusplan.ServiceSmokeTest
if errorlevel 1 (
    echo.
    echo 服务层测试失败。
    pause
    exit /b 1
)

java "-Djava.awt.headless=true" -cp "out;test-out" com.campusplan.UiPanelSmokeTest
if errorlevel 1 (
    echo.
    echo 界面面板测试失败。
    pause
    exit /b 1
)

java -cp "out;test-out" com.campusplan.MainFrameSmokeTest
if errorlevel 1 (
    echo.
    echo 主窗口测试失败。
    pause
    exit /b 1
)

pause
endlocal
