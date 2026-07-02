@echo off
REM AI微服务启动脚本

echo =========================================
echo   启动 AI 微服务
echo   端口: 8001
echo =========================================

cd ai-service

REM 检查虚拟环境
if not exist venv (
    echo 创建虚拟环境...
    python -m venv venv
)

REM 激活虚拟环境
call venv\Scripts\activate

REM 安装依赖
echo 安装依赖...
pip install -r requirements.txt

REM 检查.env文件
if not exist .env (
    echo 警告: .env文件不存在，将使用Mock模式
    copy .env.example .env
)

REM 启动服务
echo 启动AI微服务...
python main.py

pause
