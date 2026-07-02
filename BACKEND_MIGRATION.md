# 项目更新说明

## 🎉 新增Java后端

项目现已支持Java后端，可以替代Python FastAPI后端。

### 两种后端对比

| 特性 | Python后端 | Java后端 |
|-----|-----------|---------|
| 框架 | FastAPI | Spring Boot 3.2 |
| 端口 | 8000 | 8080 |
| 语言 | Python 3.11+ | Java 17+ |
| ORM | SQLAlchemy | Spring Data JPA |
| 启动脚本 | start.bat / start.sh | start-java.bat / start-java.sh |
| 数据库 | SQLite (library.db) | SQLite (共享同一个) |

### 如何使用Java后端

#### 1. 前提条件
- 安装 Java 17 或更高版本
- 安装 Maven 3.6+
- Redis服务（用于缓存）

#### 2. 启动Java后端

Windows:
```bash
start-java.bat
```

Linux/Mac:
```bash
chmod +x start-java.sh
./start-java.sh
```

#### 3. 修改前端配置

将前端API请求地址从 `http://localhost:8000` 改为 `http://localhost:8080`

### 功能完整性

✅ **已实现的功能**:
- 用户认证（登录、注册、JWT）
- 图书管理（CRUD）
- 借还书管理
- Redis缓存
- 热门图书排行

⚠️ **需要实现的功能**:
- NLP搜索（需要集成OpenAI API）
- 视觉识别（书籍封面识别）

### 详细文档

查看 [backend-java/README.md](backend-java/README.md) 了解更多信息。

---

## 原有的Python后端

Python后端功能完整，继续正常工作。

### 启动Python后端

Windows:
```bash
start.bat
```

Linux/Mac:
```bash
chmod +x start.sh
./start.sh
```

### 同时运行两个后端

可以同时启动Python后端（8000端口）和Java后端（8080端口）进行测试和对比。两个后端共享同一个SQLite数据库，数据完全同步。

### 选择建议

- **生产环境**: 推荐使用Java后端（性能更好、类型安全）
- **开发测试**: Python后端更灵活，启动更快
- **全功能**: 如需完整的NLP和视觉识别功能，暂时使用Python后端

---

**注意**: 两个后端可以共存，选择适合你项目需求的后端即可。
