# 多模态图书馆管理系统 - Java后端

## 🎯 项目概述

本项目是一个完整的Java Spring Boot后端实现，用于替代原有的Python FastAPI后端。采用现代化的微服务架构，提供图书馆管理的所有核心功能。

## ✨ 核心功能

### 已实现功能 ✅

1. **用户认证模块**
   - 用户注册和登录
   - JWT Token认证
   - BCrypt密码加密
   - 密码重置功能
   - 用户信息查询

2. **图书管理模块**
   - 图书增删改查（CRUD）
   - 热门图书排行榜（Top 10）
   - Redis缓存支持
   - 图书分类查询
   - ISBN查询

3. **借还书模块**
   - 图书借阅（库存检查）
   - 图书归还（库存更新）
   - 借阅记录管理
   - 用户借阅历史
   - 事务管理保证数据一致性

4. **缓存模块**
   - Redis集成
   - 热门数据缓存
   - 自动缓存失效
   - JSON序列化支持

### 待实现功能 ⚠️

1. **NLP搜索模块**
   - 框架已搭建（SearchController, SearchService）
   - 需要集成OpenAI或其他NLP服务
   - 语义搜索功能

2. **视觉识别模块**
   - 框架已搭建（VisionController, VisionService）
   - 需要集成图像识别服务
   - 书籍封面识别和归还

## 🏗️ 技术架构

### 技术栈

- **框架**: Spring Boot 3.2.0
- **Java版本**: Java 17
- **数据访问**: Spring Data JPA
- **数据库**: SQLite
- **缓存**: Redis (Spring Data Redis)
- **安全**: Spring Security + JWT (jjwt 0.12.3)
- **构建工具**: Maven
- **工具库**: Lombok, WebFlux

### 架构设计

```
┌─────────────────────────────────────────────────────┐
│                   前端 (Vue.js)                      │
└──────────────────────┬──────────────────────────────┘
                       │ HTTP/REST
┌──────────────────────┴──────────────────────────────┐
│              Controller 层 (REST API)                │
│  AuthController | BookController | BorrowController  │
└──────────────────────┬──────────────────────────────┘
                       │
┌──────────────────────┴──────────────────────────────┐
│                  Service 层 (业务逻辑)                │
│    AuthService | BookService | BorrowService         │
└─────────────┬────────────────────────┬───────────────┘
              │                        │
    ┌─────────┴─────────┐    ┌────────┴─────────┐
    │  Repository 层     │    │   CacheService   │
    │  (数据访问)         │    │     (Redis)      │
    └─────────┬─────────┘    └──────────────────┘
              │
    ┌─────────┴─────────┐
    │   SQLite 数据库    │
    └───────────────────┘
```

### 目录结构

```
backend-java/
├── src/
│   ├── main/
│   │   ├── java/com/library/
│   │   │   ├── LibraryApplication.java      # 应用入口
│   │   │   ├── config/                      # 配置类
│   │   │   │   ├── RedisConfig.java
│   │   │   │   └── SecurityConfig.java
│   │   │   ├── controller/                  # REST控制器
│   │   │   │   ├── AuthController.java
│   │   │   │   ├── BookController.java
│   │   │   │   ├── BorrowController.java
│   │   │   │   ├── SearchController.java
│   │   │   │   └── VisionController.java
│   │   │   ├── service/                     # 业务逻辑
│   │   │   │   ├── AuthService.java
│   │   │   │   ├── BookService.java
│   │   │   │   ├── BorrowService.java
│   │   │   │   ├── CacheService.java
│   │   │   │   ├── SearchService.java
│   │   │   │   └── VisionService.java
│   │   │   ├── repository/                  # 数据访问
│   │   │   │   ├── BookRepository.java
│   │   │   │   ├── UserRepository.java
│   │   │   │   └── BorrowRecordRepository.java
│   │   │   ├── model/                       # 实体类
│   │   │   │   ├── Book.java
│   │   │   │   ├── User.java
│   │   │   │   └── BorrowRecord.java
│   │   │   └── dto/                         # 数据传输对象
│   │   │       ├── BookDTO.java
│   │   │       ├── auth/
│   │   │       │   ├── LoginRequest.java
│   │   │       │   ├── RegisterRequest.java
│   │   │       │   ├── TokenResponse.java
│   │   │       │   ├── UserProfile.java
│   │   │       │   ├── ForgotPasswordRequest.java
│   │   │       │   └── MessageResponse.java
│   │   │       └── borrow/
│   │   │           ├── BorrowRequest.java
│   │   │           └── ReturnRequest.java
│   │   └── resources/
│   │       └── application.properties       # 配置文件
│   └── test/                                # 测试代码
├── pom.xml                                  # Maven配置
└── README.md
```

## 🚀 快速开始

### 前置要求

- Java 17 或更高版本
- Maven 3.6+
- Redis（可选，用于缓存功能）
- SQLite数据库文件（与Python后端共享）

### 安装步骤

1. **克隆项目**
```bash
cd multimodal-library
```

2. **编译项目**
```bash
cd backend-java
mvn clean package -DskipTests
```

3. **配置数据库**
   - 确保项目根目录存在 `library.db` 文件
   - 或运行Python后端初始化数据库

4. **启动Redis**（可选）
```bash
redis-server
```

5. **启动应用**

**方式1: 使用Maven**
```bash
mvn spring-boot:run
```

**方式2: 使用JAR**
```bash
java -jar target/multimodal-library-1.0.0.jar
```

**方式3: 使用启动脚本**
```bash
# Windows
cd ..
start-java.bat

# Linux/Mac
chmod +x start-java.sh
./start-java.sh
```

### 验证安装

访问 http://localhost:8080 确认服务启动成功。

## 📖 API文档

### 认证相关

#### 用户登录
```http
POST /auth/login
Content-Type: application/json

{
  "username": "admin",
  "password": "password"
}

Response:
{
  "accessToken": "eyJhbGciOiJIUzI1NiIs...",
  "userId": 1,
  "username": "admin",
  "role": "admin"
}
```

#### 用户注册
```http
POST /auth/register
Content-Type: application/json

{
  "username": "newuser",
  "password": "password123",
  "role": "reader"
}
```

#### 获取当前用户
```http
GET /auth/me
Authorization: Bearer {token}
```

### 图书管理

#### 获取所有图书
```http
GET /books
```

#### 获取热门图书Top10
```http
GET /books/top10
```

#### 获取图书详情
```http
GET /books/{id}
```

#### 创建图书
```http
POST /books
Content-Type: application/json

{
  "isbn": "978-3-16-148410-0",
  "title": "Spring Boot实战",
  "author": "张三",
  "category": "技术",
  "summary": "深入浅出讲解Spring Boot",
  "totalCopies": 5,
  "availableCopies": 5
}
```

#### 更新图书
```http
PUT /books/{id}
Content-Type: application/json

{
  "title": "Spring Boot实战（第2版）",
  "totalCopies": 10
}
```

### 借还书管理

#### 借书
```http
POST /borrow
Content-Type: application/json

{
  "userId": 1,
  "bookId": 1
}
```

#### 还书
```http
POST /borrow/return
Content-Type: application/json

{
  "userId": 1,
  "bookId": 1
}
```

#### 获取用户借阅记录
```http
GET /borrow/user/{userId}
```

#### 获取图书借阅记录
```http
GET /borrow/book/{bookId}
```

## ⚙️ 配置说明

### application.properties

```properties
# 应用名称
spring.application.name=Multimodal Library Management System

# 服务端口
server.port=8080

# 数据库配置
spring.datasource.url=jdbc:sqlite:../library.db
spring.datasource.driver-class-name=org.sqlite.JDBC
spring.jpa.database-platform=org.hibernate.community.dialect.SQLiteDialect
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=false

# Redis配置
spring.data.redis.host=127.0.0.1
spring.data.redis.port=6379
spring.data.redis.database=0

# JWT配置
jwt.secret=change-me-in-production-please-use-a-long-secret-key
jwt.expiration=28800000  # 8小时

# 文件上传配置
spring.servlet.multipart.max-file-size=10MB
spring.servlet.multipart.max-request-size=10MB

# OpenAI配置（可选）
openai.api.key=${OPENAI_API_KEY:}
openai.vision.model=gpt-4o
ai.mock.mode=true

# 日志配置
logging.level.com.library=INFO
```

### 环境变量

可以通过环境变量覆盖配置：

```bash
export SPRING_DATA_REDIS_HOST=localhost
export SPRING_DATA_REDIS_PORT=6379
export JWT_SECRET=your-secret-key
export OPENAI_API_KEY=your-openai-key
```

## 🔧 开发指南

### 添加新功能

1. **创建实体类** (model/)
2. **创建Repository接口** (repository/)
3. **创建DTO类** (dto/)
4. **创建Service类** (service/)
5. **创建Controller类** (controller/)

### 代码规范

- 使用Lombok简化代码
- 遵循RESTful API设计原则
- 使用@Transactional管理事务
- 合理使用缓存
- 添加适当的注释

### 测试

```bash
# 运行所有测试
mvn test

# 运行指定测试类
mvn test -Dtest=BookServiceTest
```

## 📊 性能优化

1. **缓存策略**
   - 热门图书使用Redis缓存（2小时过期）
   - 缓存自动失效机制

2. **数据库优化**
   - 使用JPA懒加载
   - 合理使用索引
   - 批量操作优化

3. **并发处理**
   - 事务隔离级别控制
   - 乐观锁防止并发冲突

## 🐛 常见问题

### 1. Redis连接失败
确保Redis服务已启动：
```bash
redis-server
```

### 2. 数据库文件不存在
运行Python后端初始化数据库，或手动创建SQLite数据库。

### 3. 端口被占用
修改 `application.properties` 中的 `server.port`。

### 4. Maven依赖下载慢
配置Maven国内镜像：
```xml
<mirror>
  <id>aliyun</id>
  <mirrorOf>central</mirrorOf>
  <url>https://maven.aliyun.com/repository/public</url>
</mirror>
```

## 📝 与Python后端的对比

| 特性 | Python (FastAPI) | Java (Spring Boot) |
|-----|------------------|-------------------|
| 端口 | 8000 | 8080 |
| 启动时间 | ~2秒 | ~5-10秒 |
| 运行时性能 | 中等 | 高 |
| 内存占用 | ~50MB | ~200MB |
| 类型安全 | 动态类型 | 静态类型 |
| 生态系统 | AI/ML友好 | 企业级 |
| 开发效率 | 快 | 中等 |
| 维护性 | 良好 | 优秀 |

## 🚦 部署建议

### 开发环境
```bash
mvn spring-boot:run
```

### 生产环境
```bash
# 构建
mvn clean package -DskipTests

# 运行
java -jar -Dspring.profiles.active=prod target/multimodal-library-1.0.0.jar
```

### Docker部署
```dockerfile
FROM openjdk:17-slim
COPY target/multimodal-library-1.0.0.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app.jar"]
```

## 📚 相关文档

- [Spring Boot官方文档](https://spring.io/projects/spring-boot)
- [Spring Data JPA](https://spring.io/projects/spring-data-jpa)
- [Spring Security](https://spring.io/projects/spring-security)
- [Redis](https://redis.io/documentation)

## 📄 许可证

MIT License

## 👥 贡献者

欢迎贡献代码！

---

**最后更新**: 2026年6月27日
