# 多模态智能图书馆管理系统

这是一个面向图书馆业务场景的全栈 AI 应用项目。系统把传统图书管理、读者借阅服务、管理员运营管理和多模态 AI 能力结合在一起，用于展示 Java 后端、Vue 前端、Python AI 微服务以及模型 API 集成的完整工程能力。

## 项目定位

本项目不是单纯的图书增删改查系统，而是一个带有智能检索、图像识别归还、读者服务和管理员数据看板的综合管理平台。

读者可以在线浏览馆藏、借阅图书、查看借阅记录、管理预约和阅读计划，也可以通过自然语言提问查找书籍。管理员可以维护图书、用户和借阅流水，查看低库存、逾期、热门图书等运营数据，并导出管理报表。

## 核心功能

### 读者端

- 图书浏览、分类筛选、关键词搜索
- 图书详情查看、借阅、归还
- 我的借阅记录和当前借阅状态
- 图书预约、愿望单和阅读计划
- 自然语言智能检索，例如“推荐几本人工智能入门书”
- 拍照识别图书封面并辅助归还

### 管理员端

- 管理员仪表盘：图书总量、用户数量、借阅数量、逾期数量、低库存数量
- 图书管理：新增、编辑、删除、库存调整、低库存筛选、数据导出
- 用户管理：读者列表、用户新增、状态筛选、重置密码、资料查看、数据导出
- 借阅管理：借阅流水、逾期筛选、归还状态跟踪、数据导出
- 报表中心：馆藏、借阅、用户和库存维度的数据概览

### AI 能力

- RAG 智能问答：结合馆藏数据进行检索式问答
- 语义检索：支持自然语言查书，不局限于精确关键词
- 图像识别：调用视觉模型识别图书封面中的书名、作者等信息
- 环境变量模型配置：可从 `.env` 或系统环境变量读取模型 Key、Base URL 和模型名称
- Mock / Fast Response 模式：没有真实模型 Key 时仍可演示主要流程，有 Key 时可切换真实模型调用

## 技术架构

```text
Vue 3 前端
  |
  | HTTP / REST API
  v
Java Spring Boot 后端
  |-- 用户认证
  |-- 图书管理
  |-- 借阅管理
  |-- 管理员统计
  |
  | HTTP
  v
Python FastAPI AI 服务
  |-- RAG 问答
  |-- 语义检索
  |-- 图像识别
  |-- 模型 API 适配

SQLite / Redis
```

## 技术栈

| 模块 | 技术 |
| --- | --- |
| 前端 | Vue 3、Vite、Element Plus、Axios |
| 后端 | Java、Spring Boot、Spring Security、Spring Data JPA |
| AI 服务 | Python、FastAPI、OpenAI SDK、RAG 检索 |
| 数据存储 | SQLite、Redis |
| 认证 | JWT |
| 工程化 | Maven、npm、环境变量配置、批处理启动脚本 |

## 项目结构

```text
multimodal-library/
├─ frontend/             # Vue 3 前端项目
├─ backend-java/         # Java Spring Boot 后端服务
├─ ai-service/           # Python FastAPI AI 微服务
├─ docs/                 # 项目文档
├─ scripts/              # 辅助脚本
├─ library.db            # 本地 SQLite 数据库
├─ start-all-new.bat     # Windows 一键启动脚本
├─ start-java.bat        # Java 后端启动脚本
└─ start-ai-service.bat  # AI 服务启动脚本
```

## 快速启动

### 环境要求

- Java 17+
- Maven 3.6+
- Node.js 16+
- Python 3.11+

### Windows 一键启动

```bat
start-all-new.bat
```

启动后访问：

- 前端页面：http://localhost:5173
- Java 后端：http://localhost:8080
- AI 服务：http://localhost:8001

### 默认账号

```text
管理员账号：admin
管理员密码：admin123

读者账号：reader
读者密码：reader123
```

## AI 环境变量配置

AI 服务会优先从环境变量或 `.env` 文件中读取模型配置。常用配置如下：

```env
OPENAI_API_KEY=your-api-key
OPENAI_BASE_URL=https://api.openai.com/v1
OPENAI_CHAT_MODEL=gpt-4o-mini
OPENAI_VISION_MODEL=gpt-4o
AI_MOCK_MODE=false
RAG_FAST_RESPONSE=true
```

同时兼容以下 Key 名称：

```text
OPENAI_API_KEY
CODEX_API_KEY
MODEL_API_KEY
LLM_API_KEY
AI_API_KEY
ANTHROPIC_API_KEY
API_KEY
```

## 简历亮点

- 设计并实现 Java + Python + Vue 的多服务全栈架构
- 将传统图书馆业务与 RAG、语义检索、视觉识别等 AI 能力结合
- 完成读者端、管理员端、AI 服务和数据持久化的完整闭环
- 支持环境变量模型配置，便于本地演示、部署和模型切换
- 增加预约、阅读计划、报表、导出、低库存和逾期管理等业务功能，提升项目完整度

## 适用场景

这个项目适合作为 AI 应用开发、Java 后端开发、全栈开发或毕业设计作品展示。它能体现从前端交互、后端业务、数据库设计到 AI 服务集成的完整开发能力。
