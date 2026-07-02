@echo off
chcp 65001 > nul
echo ========================================
echo   多模态智能图书馆 - 启动脚本
echo ========================================
echo.

REM 检查Node.js
where node >nul 2>&1
if %errorlevel% neq 0 (
    echo [错误] 未检测到 Node.js，请先安装 Node.js
    echo 下载地址: https://nodejs.org/
    pause
    exit /b 1
)

echo [1/4] 检查依赖...
cd frontend
if not exist "node_modules\" (
    echo [2/4] 安装依赖包...
    call npm install
) else (
    echo [2/4] 依赖包已存在
)

echo [3/4] 启动前端开发服务器...
echo.
echo ========================================
echo   前端服务启动中...
echo   访问地址: http://localhost:5173
echo ========================================
echo.

call npm run dev
