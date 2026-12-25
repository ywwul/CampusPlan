@echo off
rem 只显示输出结果

setlocal
chcp 65001 >nul
rem 控制台代码切换到utf-8

cd /d "%~dp0"
rem 切换到脚本所在目录

where javac >nul 2>nul
if errorlevel 1 if defined JAVA_HOME set "PATH=%JAVA_HOME%\bin;%PATH%"

where javac >nul 2>nul
rem 再次检查
if errorlevel 1 (
    echo 未找到 javac。请安装 JDK 17 或以上版本，并把 JDK 的 bin 目录加入 PATH。
    pause
    exit /b 1
    rem 退出脚本
)

if not exist out mkdir out
rem 如果out不存在就创建
if exist sources.txt del sources.txt
rem 存在就删除
dir /s /b src\*.java > sources.txt
rem 递归列出src目录下的所有.java文件，只输出完整路径

javac -encoding UTF-8 -d out @sources.txt
rem 编译为UTF-8的.class输出到out目录
if errorlevel 1 (
    echo.
    rem 换行
    echo 编译失败，请检查上面的错误信息。
    pause
    exit /b 1
)

java -cp out com.campusplan.Main
rem 运行主类
endlocal
rem 结束局部变量作用域
