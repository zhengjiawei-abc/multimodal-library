# 多模态智能图书馆管理系统

> 基于 **Java Spring Boot** + **Python AI微服务** + **Vue.js** 的现代化图书馆管理系统

## 🎯 项目简介

这是一个功能完整的图书馆管理系统，采用微服务架构，将业务逻辑和AI功能分离：

- **Java后端**: 处理所有业务逻辑（用户管理、图书管理、借还书等）
- **Python AI微服务**: 提供AI功能（NLP语义搜索、GPT-4o视觉识别）
- **Vue前端**: 现代化的用户界面

## ✨ 核心功能

### 业务功能
- ✅ 用户认证（注册、登录、JWT）
- ✅ 图书管理（增删改查）
- ✅ 借还书管理
- ✅ 热门图书排行榜（Redis缓存）
- ✅ 借阅记录查询

### AI功能
- ✅ NLP语义搜索（自然语言查询图书）
- ✅ GPT-4o视觉识别（拍照归还图书）
- ✅ Mock模式（无需API Key即可测试）

## 🏗️ 系统架构

```
┌─────────────────────────────────────────┐
│         前端 (Vue.js)                    │
│         http://localhost:5173            │
└────────────────┬────────────────────────┘
                 │
┌────────────────┴────────────────────────┐
│      Java后端 (Spring Boot)              │
│      http://localhost:8080               │
│  • 用户认证  • 图书管理  • 借还书       │
│  • Redis缓存  • SQLite数据库            │
└────────────────┬────────────────────────┘
                 │
┌────────────────┴────────────────────────┐
│      AI微服务 (Python FastAPI)          │
│      http://localhost:8001               │
│  • NLP搜索  • 视觉识别                  │
└─────────────────────────────────────────┘
```

## 🚀 快速开始

### 前置要求

- Java 17+
- Maven 3.6+
- Python 3.11+
- Node.js 16+
- Redis（可选，用于缓存）

### 一键启动（推荐）

```bash
# Windows
start-all-new.bat
```

这将自动启动：
1. AI微服务 (端口 8001)
2. Java后端 (端口 8080)
3. Vue前端 (端口 5173)

### 访问地址

- **前端界面**: http://localhost:5173
- **Java后端API**: http://localhost:8080
- **AI微服务**: http://localhost:8001 (仅后端调用)

### 默认账号

```
管理员:
用户名: admin
密码: admin123

读者:
用户名: reader
密码: reader123
```

## 📁 项目结构

```
multimodal-library/
├── backend-java/          # Java Spring Boot后端
│   ├── src/main/java/
│   │   └── com/library/
│   │       ├── controller/    # REST API控制器
│   │       ├── service/       # 业务逻辑
│   │       ├── repository/    # 数据访问
│   │       ├── model/         # 实体类
│   │       └── dto/           # 数据传输对象
│   └── pom.xml
│
├── ai-service/            # Python AI微服务
│   ├── main.py           # FastAPI应用
│   ├── requirements.txt  # Python依赖
│   └── .env.example      # 配置示例
│
├── frontend/             # Vue.js前端
│   ├── src/
│   │   ├── views/       # 页面组件
│   │   ├── components/  # 通用组件
│   │   └── api/         # API调用
│   └── package.json
│
├── library.db            # SQLite数据库
├── start-all-new.bat     # 完整启动脚本
├── start-java.bat        # Java后端启动
└── start-ai-service.bat  # AI服务启动
```

## 🔧 详细配置

### 1. Java后端配置

配置文件: `backend-java/src/main/resources/application.properties`

```properties
server.port=8080
spring.datasource.url=jdbc:sqlite:../library.db
spring.data.redis.host=127.0.0.1
spring.data.redis.port=6379
ai.service.url=http://localhost:8001
jwt.secret=your-secret-key
```

### 2. AI微服务配置

创建 `ai-service/.env`:

```bash
cd ai-service
cp .env.example .env
```

编辑 `.env`:

```
OPENAI_API_KEY=your-api-key-here  # 你的OpenAI API Key
OPENAI_VISION_MODEL=gpt-4o
AI_MOCK_MODE=true  # true=Mock模式，false=真实API
```

### 3. 前端配置

确保API地址指向Java后端（通常无需修改）:

```javascript
// frontend/src/config.js
const API_BASE_URL = 'http://localhost:8080'
```

## 📖 使用说明

### 图书管理

1. 登录系统（管理员账号）
2. 进入"图书管理"页面
3. 可以添加、编辑、删除图书

### 借还书

1. 登录系统（读者账号）
2. 浏览图书列表
3. 点击"借阅"按钮借书
4. 在"我的借阅"中查看借阅记录
5. 点击"归还"按钮还书

### NLP搜索

1. 在搜索框输入自然语言查询
2. 例如："江南文化相关的小说"
3. 系统会智能匹配相关图书

### 视觉识别归还

1. 进入"拍照归还"页面
2. 上传或拍摄图书封面照片
3. 系统自动识别书籍信息并归还

## 🛠️ 技术栈

### Java后端
- Spring Boot 3.2.0
- Spring Data JPA
- Spring Security
- Spring Data Redis
- SQLite
- JWT (jjwt 0.12.3)
- Lombok

### AI微服务
- FastAPI
- OpenAI API (GPT-4o Vision)
- Pydantic
- Uvicorn

### 前端
- Vue.js 3
- Vite
- Element Plus / Vuetify
- Axios

## 📚 文档

- [Java后端文档](backend-java/README.md)
- [AI微服务文档](ai-service/README.md)
- [重构完成报告](REFACTORING_COMPLETE.md)
- [API完整文档](JAVA_BACKEND_FINAL_REPORT.md)

## 🔒 安全说明

1. **JWT密钥**: 生产环境请修改 `jwt.secret`
2. **API Key**: 不要将OpenAI API Key提交到Git
3. **CORS**: 生产环境请配置具体的允许域名

## 🐳 Docker部署

### Java后端

```dockerfile
FROM openjdk:17-slim
COPY backend-java/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app.jar"]
```

### AI微服务

```dockerfile
FROM python:3.11-slim
WORKDIR /app
COPY ai-service/requirements.txt .
RUN pip install -r requirements.txt
COPY ai-service/ .
EXPOSE 8001
CMD ["python", "main.py"]
```

## 🤝 贡献

欢迎提交Issue和Pull Request！

## 📄 许可证

MIT License

## 👏 致谢

感谢所有开源项目的贡献者！

---

**最后更新**: 2026年6月27日  
**版本**: 2.0.0  
**架构**: Java + Python AI微服务 + Vue.js
