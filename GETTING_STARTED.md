# 项目启动指南

## 环境准备

### 1. 安装必要软件
- **JDK 17+**: [下载地址](https://adoptium.net/)
- **Maven 3.8+**: [下载地址](https://maven.apache.org/)
- **MySQL 8.0+**: [下载地址](https://dev.mysql.com/downloads/)
- **Redis 7.0+**: [下载地址](https://redis.io/download)
- **Python 3.10+**: [下载地址](https://www.python.org/)
- **Node.js 16+**: [下载地址](https://nodejs.org/)

## 快速启动

### 方式一：一键启动（推荐）

```bash
# Windows
start-all.bat
```

此脚本会依次启动：
1. Python 视觉识别服务 (端口 5000)
2. Java 后端服务 (端口 8080)
3. Vue3 前端 (端口 5173)

### 方式二：手动启动

#### 1. 配置数据库

```bash
# 创建数据库
mysql -u root -p

# 执行 SQL 脚本
mysql> source backend-java/src/main/resources/schema.sql
```

或直接导入：
```bash
mysql -u root -p < backend-java/src/main/resources/schema.sql
```

#### 2. 启动 Redis

```bash
# Windows (如果安装为服务)
redis-server

# Linux/Mac
redis-server
```

#### 3. 启动 Python 视觉识别服务

```bash
cd vision-service

# 创建虚拟环境（可选）
python -m venv venv
venv\Scripts\activate  # Windows
# source venv/bin/activate  # Linux/Mac

# 安装依赖
pip install -r requirements.txt

# 配置环境变量
copy .env.example .env
# 编辑 .env 文件，设置 OPENAI_API_KEY（或使用 Mock 模式）

# 启动服务
python app.py
```

访问: http://localhost:5000/health

#### 4. 启动 Java 后端服务

```bash
cd backend-java

# 配置数据库连接
# 编辑 src/main/resources/application.yml
# 修改 datasource.username 和 datasource.password

# 使用 Maven 启动
mvn clean spring-boot:run

# 或使用 IDE (IntelliJ IDEA / Eclipse)
# 直接运行 LibraryApplication.java
```

访问: http://localhost:8080/api/books

#### 5. 启动 Vue3 前端

```bash
cd frontend

# 安装依赖
npm install

# 启动开发服务器
npm run dev
```

访问: http://localhost:5173

## 访问地址

| 服务 | 地址 | 说明 |
|------|------|------|
| **前端界面** | http://localhost:5173 | Vue3 应用 |
| **Java 后端** | http://localhost:8080/api | Spring Boot API |
| **Python 服务** | http://localhost:5000 | 视觉识别服务 |
| **健康检查** | http://localhost:5000/health | Python 服务状态 |

## 配置说明

### 1. MySQL 配置

编辑 `backend-java/src/main/resources/application.yml`:

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/library
    username: root
    password: your_password  # 修改为你的密码
```

### 2. Redis 配置

默认配置:
```yaml
spring:
  data:
    redis:
      host: localhost
      port: 6379
```

如需修改，编辑 `application.yml` 中的 Redis 配置。

### 3. Python 服务配置

编辑 `vision-service/.env`:

```env
# 使用真实 API
OPENAI_API_KEY=sk-your-key-here
AI_MOCK_MODE=false

# 或使用 Mock 模式（不调用真实 API）
AI_MOCK_MODE=true
```

### 4. 前端 API 配置

编辑 `frontend/vite.config.js` 中的代理配置:

```js
proxy: {
  '/api': {
    target: 'http://127.0.0.1:8080',  // Java 后端地址
    changeOrigin: true
  }
}
```

## 测试接口

### 1. 测试 Java 后端

```bash
# 获取所有图书
curl http://localhost:8080/api/books

# 获取热门图书 Top10
curl http://localhost:8080/api/books/top10

# 自然语言检索
curl "http://localhost:8080/api/search?q=江南文化的小说"
```

### 2. 测试 Python 服务

```bash
# 健康检查
curl http://localhost:5000/health

# 测试图像识别（需要准备测试图片）
curl -X POST -F "image=@test.jpg" http://localhost:5000/recognize
```

## 常见问题

### 1. 端口被占用

如果端口被占用，可以修改配置：

- **Java 后端**: 修改 `application.yml` 中的 `server.port`
- **Python 服务**: 修改 `.env` 中的 `PORT`
- **Vue3 前端**: 修改 `vite.config.js` 中的 `server.port`

### 2. MySQL 连接失败

检查：
- MySQL 服务是否启动
- 数据库名称、用户名、密码是否正确
- 防火墙是否阻止连接

### 3. Redis 连接失败

检查：
- Redis 服务是否启动
- 端口 6379 是否被占用

### 4. Python 依赖安装失败

尝试：
```bash
pip install -r requirements.txt -i https://pypi.tuna.tsinghua.edu.cn/simple
```

### 5. 前端启动失败

尝试：
```bash
# 清除 node_modules
rm -rf node_modules
rm package-lock.json

# 重新安装
npm install
```

## 开发建议

### 1. IDE 推荐
- **Java**: IntelliJ IDEA Ultimate
- **Python**: PyCharm / VS Code
- **前端**: VS Code + Volar 插件

### 2. 数据库工具
- Navicat / DataGrip / MySQL Workbench

### 3. API 测试工具
- Postman / Apifox / Insomnia

## 下一步

1. ✅ 浏览前端界面，测试核心功能
2. ✅ 查看 API 文档（计划集成 Swagger）
3. ✅ 阅读 `PROJECT_SUMMARY.md` 了解技术细节
4. ✅ 查看 `RESUME_CONTENT.md` 获取简历素材

---

**有问题？** 请查看项目 README.md 或提交 Issue
