@echo off
REM 完整系统启动脚本 - Java后端 + AI微服务 + 前端

echo =========================================
echo   多模态图书馆管理系统
echo   Java后端 + AI微服务 + 前端
echo =========================================
echo.

REM 检查Redis
echo [1/4] 检查Redis服务...
tasklist /FI "IMAGENAME eq redis-server.exe" 2>NUL | find /I /N "redis-server.exe">NUL
if "%ERRORLEVEL%"=="0" (
    echo [√] Redis服务已运行
) else (
    echo [!] 警告: Redis未运行，缓存功能将不可用
    echo     如需使用缓存，请启动Redis
)

echo.
echo [2/4] 启动AI微服务（端口8001）...
start "AI Service" cmd /k "call start-ai-service.bat"

REM 等待AI服务启动
echo 等待AI服务启动（10秒）...
timeout /t 10 /nobreak > nul

echo.
echo [3/4] 启动Java后端（端口8080）...
start "Java Backend" cmd /k "cd backend-java && mvn spring-boot:run"

REM 等待后端启动
echo 等待后端启动（20秒）...
timeout /t 20 /nobreak > nul

echo.
echo [4/4] 启动前端（端口5173）...
start "Frontend" cmd /k "cd frontend && npm run dev"

echo.
echo =========================================
echo   启动完成！
echo.
echo   服务地址:
echo   - 前端:        http://localhost:5173
echo   - Java后端:    http://localhost:8080
echo   - AI微服务:    http://localhost:8001
echo.
echo   AI服务默认使用Mock模式
echo   如需使用真实AI功能，请配置:
echo   ai-service/.env 文件中的 OPENAI_API_KEY
echo =========================================
echo.
pause
