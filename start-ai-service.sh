#!/bin/bash
# AI微服务启动脚本

echo "========================================="
echo "  启动 AI 微服务"
echo "  端口: 8001"
echo "========================================="

cd ai-service

# 检查虚拟环境
if [ ! -d "venv" ]; then
    echo "创建虚拟环境..."
    python3 -m venv venv
fi

# 激活虚拟环境
source venv/bin/activate

# 安装依赖
echo "安装依赖..."
pip install -r requirements.txt

# 检查.env文件
if [ ! -f ".env" ]; then
    echo "警告: .env文件不存在，将使用Mock模式"
    cp .env.example .env
fi

# 启动服务
echo "启动AI微服务..."
python main.py
