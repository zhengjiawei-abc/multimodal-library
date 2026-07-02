@echo off
REM Java后端启动脚本

echo =========================================
echo   启动 Java 后端服务
echo =========================================

cd backend-java

REM 检查Maven是否安装
where mvn >nul 2>nul
if %ERRORLEVEL% NEQ 0 (
    echo 错误: Maven未安装，请先安装Maven
    exit /b 1
)

REM 编译并启动
echo 正在编译项目...
call mvn clean package -DskipTests

echo 正在启动服务...
java -jar target\multimodal-library-1.0.0.jar

pause
