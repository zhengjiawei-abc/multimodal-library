# 部署指南

## 本地开发环境

### 前置要求

- Python 3.12+
- Redis（可选，用于缓存）
- Git

### 快速启动

```bash
# 克隆项目
git clone <repository-url>
cd multimodal-library

# Windows
start.bat

# Linux/Mac
chmod +x start.sh
./start.sh
```

---

## 生产环境部署

### 1. 服务器准备

```bash
# 更新系统
sudo apt update && sudo apt upgrade -y

# 安装 Python 3.12
sudo apt install python3.12 python3.12-venv python3-pip -y

# 安装 Redis
sudo apt install redis-server -y
sudo systemctl enable redis-server
sudo systemctl start redis-server
```

### 2. 部署应用

```bash
# 创建应用目录
sudo mkdir -p /opt/multimodal-library
sudo chown $USER:$USER /opt/multimodal-library
cd /opt/multimodal-library

# 克隆代码
git clone <repository-url> .

# 创建虚拟环境
python3.12 -m venv .venv
source .venv/bin/activate

# 安装依赖
pip install -r requirements.txt

# 配置环境变量
cp .env.example .env
nano .env
```

### 3. 配置生产环境变量

编辑 `/opt/multimodal-library/.env`：

```env
APP_NAME=Multimodal Library
ENVIRONMENT=production

# 数据库
DATABASE_URL=sqlite:////opt/multimodal-library/data/library.db

# Redis
REDIS_URL=redis://127.0.0.1:6379/0

# JWT 密钥（务必更改）
JWT_SECRET=your-super-secret-key-change-in-production

# OpenAI API
OPENAI_API_KEY=sk-your-production-key
OPENAI_VISION_MODEL=gpt-4o
AI_MOCK_MODE=false
```

### 4. 初始化数据库

```bash
cd /opt/multimodal-library
source .venv/bin/activate
PYTHONPATH=. python scripts/seed.py
```

### 5. 使用 Systemd 管理服务

创建 `/etc/systemd/system/multimodal-library.service`：

```ini
[Unit]
Description=Multimodal Library FastAPI Service
After=network.target redis-server.service

[Service]
Type=simple
User=www-data
Group=www-data
WorkingDirectory=/opt/multimodal-library
Environment="PATH=/opt/multimodal-library/.venv/bin"
ExecStart=/opt/multimodal-library/.venv/bin/uvicorn app.main:app --host 0.0.0.0 --port 8000 --workers 4
Restart=always
RestartSec=10

[Install]
WantedBy=multi-user.target
```

启动服务：

```bash
sudo systemctl daemon-reload
sudo systemctl enable multimodal-library
sudo systemctl start multimodal-library
sudo systemctl status multimodal-library
```

### 6. 配置 Nginx 反向代理

创建 `/etc/nginx/sites-available/multimodal-library`：

```nginx
server {
    listen 80;
    server_name your-domain.com;

    client_max_body_size 20M;

    location / {
        proxy_pass http://127.0.0.1:8000;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;

        # WebSocket support
        proxy_http_version 1.1;
        proxy_set_header Upgrade $http_upgrade;
        proxy_set_header Connection "upgrade";
    }
}
```

启用站点：

```bash
sudo ln -s /etc/nginx/sites-available/multimodal-library /etc/nginx/sites-enabled/
sudo nginx -t
sudo systemctl reload nginx
```

### 7. 配置 SSL（Let's Encrypt）

```bash
sudo apt install certbot python3-certbot-nginx -y
sudo certbot --nginx -d your-domain.com
```

---

## Docker 部署

### 1. 创建 Dockerfile

创建 `Dockerfile`：

```dockerfile
FROM python:3.12-slim

WORKDIR /app

# 安装系统依赖
RUN apt-get update && apt-get install -y \
    gcc \
    && rm -rf /var/lib/apt/lists/*

# 复制依赖文件
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

# 复制应用代码
COPY . .

# 初始化数据库
RUN PYTHONPATH=. python scripts/seed.py

# 暴露端口
EXPOSE 8000

# 启动命令
CMD ["uvicorn", "app.main:app", "--host", "0.0.0.0", "--port", "8000"]
```

### 2. 创建 docker-compose.yml

```yaml
version: '3.8'

services:
  app:
    build: .
    ports:
      - "8000:8000"
    environment:
      - DATABASE_URL=sqlite:////data/library.db
      - REDIS_URL=redis://redis:6379/0
      - JWT_SECRET=${JWT_SECRET}
      - OPENAI_API_KEY=${OPENAI_API_KEY}
      - AI_MOCK_MODE=false
    volumes:
      - ./data:/data
    depends_on:
      - redis
    restart: unless-stopped

  redis:
    image: redis:7-alpine
    ports:
      - "6379:6379"
    volumes:
      - redis_data:/data
    restart: unless-stopped

  gradio:
    build: .
    command: python gradio_app/demo.py
    ports:
      - "7860:7860"
    environment:
      - API_BASE=http://app:8000/api
    depends_on:
      - app
    restart: unless-stopped

volumes:
  redis_data:
```

### 3. 启动服务

```bash
# 构建镜像
docker-compose build

# 启动服务
docker-compose up -d

# 查看日志
docker-compose logs -f

# 停止服务
docker-compose down
```

---

## 性能优化

### 1. 使用 Gunicorn

```bash
pip install gunicorn

# 启动（4个worker进程）
gunicorn app.main:app -w 4 -k uvicorn.workers.UvicornWorker --bind 0.0.0.0:8000
```

### 2. Redis 配置优化

编辑 `/etc/redis/redis.conf`：

```conf
# 最大内存
maxmemory 256mb
maxmemory-policy allkeys-lru

# 持久化（可选关闭以提升性能）
save ""
```

### 3. 数据库优化

对于高并发场景，建议迁移到 PostgreSQL：

```python
# .env
DATABASE_URL=postgresql://user:password@localhost/library
```

安装驱动：
```bash
pip install psycopg2-binary
```

---

## 监控与日志

### 1. 应用日志

```bash
# systemd 日志
sudo journalctl -u multimodal-library -f

# Docker 日志
docker-compose logs -f app
```

### 2. 健康检查

```bash
# 定时检查服务健康
*/5 * * * * curl -f http://localhost:8000/health || systemctl restart multimodal-library
```

### 3. 性能监控

使用 Prometheus + Grafana 监控：

```bash
pip install prometheus-fastapi-instrumentator
```

在 `app/main.py` 中添加：

```python
from prometheus_fastapi_instrumentator import Instrumentator

app = FastAPI()
Instrumentator().instrument(app).expose(app)
```

---

## 备份策略

### 1. 数据库备份

```bash
#!/bin/bash
# backup.sh

BACKUP_DIR="/opt/backups/multimodal-library"
DATE=$(date +%Y%m%d_%H%M%S)

mkdir -p $BACKUP_DIR

# 备份 SQLite 数据库
cp /opt/multimodal-library/library.db $BACKUP_DIR/library_$DATE.db

# 保留最近30天的备份
find $BACKUP_DIR -name "library_*.db" -mtime +30 -delete
```

添加到 crontab：
```bash
0 2 * * * /opt/backups/backup.sh
```

### 2. 代码备份

```bash
# 使用 Git
cd /opt/multimodal-library
git add .
git commit -m "Backup $(date +%Y-%m-%d)"
git push
```

---

## 故障排查

### 常见问题

1. **服务无法启动**
   ```bash
   # 检查日志
   sudo journalctl -u multimodal-library -n 50

   # 检查端口占用
   sudo netstat -tlnp | grep 8000
   ```

2. **Redis 连接失败**
   ```bash
   # 检查 Redis 状态
   sudo systemctl status redis-server

   # 测试连接
   redis-cli ping
   ```

3. **数据库锁定**
   ```bash
   # SQLite 并发问题，考虑升级到 PostgreSQL
   ```

4. **内存不足**
   ```bash
   # 减少 worker 数量
   # 或增加服务器内存
   ```

---

## 安全建议

1. **更改默认密钥**
   - 修改 `.env` 中的 `JWT_SECRET`
   - 使用强密码策略

2. **限制 API 访问**
   - 配置防火墙规则
   - 使用 Nginx 限流

3. **HTTPS 强制**
   - 配置 SSL 证书
   - 强制 HTTPS 重定向

4. **定期更新**
   ```bash
   pip list --outdated
   pip install -U <package>
   ```

5. **环境隔离**
   - 生产环境禁用 `--reload`
   - 关闭调试模式

---

## 扩展阅读

- [FastAPI 部署文档](https://fastapi.tiangolo.com/deployment/)
- [Uvicorn 生产部署](https://www.uvicorn.org/deployment/)
- [Nginx 反向代理](https://nginx.org/en/docs/)
- [Docker 最佳实践](https://docs.docker.com/develop/dev-best-practices/)
