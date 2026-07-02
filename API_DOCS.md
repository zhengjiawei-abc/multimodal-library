# API 文档

## 基础信息

- **Base URL**: `http://127.0.0.1:8000`
- **API Prefix**: `/api`
- **认证方式**: JWT Bearer Token

## 健康检查

### GET /health

检查服务健康状态

**响应示例**:
```json
{
  "status": "ok",
  "app": "Multimodal Library"
}
```

---

## 认证模块 (/api/auth)

### POST /api/auth/login

用户登录

**请求体**:
```json
{
  "username": "demo",
  "password": "demo123"
}
```

**响应示例**:
```json
{
  "access_token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "token_type": "bearer",
  "user_id": 1,
  "username": "demo",
  "role": "reader"
}
```

### POST /api/auth/register

用户注册

**请求体**:
```json
{
  "username": "newuser",
  "password": "password123",
  "role": "reader"
}
```

### POST /api/auth/forgot-password

重置密码（演示环境）

**请求体**:
```json
{
  "username": "demo",
  "new_password": "newpass123"
}
```

### GET /api/auth/me

获取当前用户信息

**请求头**:
```
Authorization: Bearer <token>
```

---

## 图书模块 (/api/books)

### GET /api/books

获取图书列表

**查询参数**:
- `limit` (int, default=50): 返回数量
- `offset` (int, default=0): 偏移量

**响应示例**:
```json
[
  {
    "id": 1,
    "isbn": "978-demo-001",
    "title": "江南文化小说选读",
    "author": "示例作者",
    "category": "文学",
    "summary": "收录江南地域文化...",
    "cover_url": null,
    "total_copies": 5,
    "available_copies": 4,
    "borrow_count": 1
  }
]
```

### POST /api/books

新增图书

**请求体**:
```json
{
  "isbn": "978-demo-009",
  "title": "新书标题",
  "author": "作者名",
  "category": "分类",
  "summary": "图书摘要",
  "total_copies": 3
}
```

### GET /api/books/top10

获取热门图书 Top10（Redis缓存）

**响应示例**:
```json
[
  {
    "id": 1,
    "title": "江南文化小说选读",
    "author": "示例作者",
    "category": "文学",
    "borrow_count": 5,
    "available_copies": 4
  }
]
```

---

## 借阅模块 (/api/borrow)

### POST /api/borrow

借书

**请求体**:
```json
{
  "user_id": 1,
  "book_id": 2
}
```

**响应示例**:
```json
{
  "id": 10,
  "user_id": 1,
  "book_id": 2,
  "status": "borrowed",
  "borrowed_at": "2026-06-27T10:30:00",
  "returned_at": null
}
```

### POST /api/borrow/return

还书

**请求体**:
```json
{
  "user_id": 1,
  "book_id": 2
}
```

---

## 搜索模块 (/api/search)

### GET /api/search

自然语言图书检索（LangChain）

**查询参数**:
- `q` (string, required): 搜索查询
- `limit` (int, default=10): 返回数量

**示例**:
```
GET /api/search?q=我想看江南文化的小说&limit=5
```

**响应示例**:
```json
[
  {
    "id": 1,
    "title": "江南文化小说选读",
    "author": "示例作者",
    "category": "文学",
    "summary": "收录江南地域文化...",
    "score": 5.5
  }
]
```

---

## 视觉识别模块 (/api/vision)

### POST /api/vision/cover-return

上传图书封面，识别并自动归还（GPT-4o Vision）

**请求类型**: `multipart/form-data`

**参数**:
- `user_id` (int): 用户ID
- `image` (file): 封面图片文件

**响应示例**:
```json
{
  "title": "江南文化小说选读",
  "author": "示例作者",
  "confidence": 0.92,
  "matched_book_id": 1,
  "matched_title": "江南文化小说选读",
  "returned": true,
  "message": "归还成功。"
}
```

---

## 管理员模块 (/api/admin)

### GET /api/admin/stats

获取系统统计数据

**响应示例**:
```json
{
  "total_books": 8,
  "total_stock": 32,
  "available_stock": 30,
  "users": 3,
  "active_borrows": 2,
  "returned": 15
}
```

### GET /api/admin/users

获取用户列表

**响应示例**:
```json
[
  {
    "id": 1,
    "username": "demo",
    "role": "reader",
    "active_borrows": 1
  }
]
```

### GET /api/admin/borrow-records

获取借阅流水

**查询参数**:
- `limit` (int, default=50): 返回数量

### PATCH /api/admin/books/{book_id}/stock

调整图书库存

**请求体**:
```json
{
  "total_copies": 10,
  "available_copies": 8
}
```

### GET /api/admin/recommendations

获取智能推荐（基于用户借阅历史）

**查询参数**:
- `user_id` (int, default=1): 用户ID

**响应示例**:
```json
[
  {
    "id": 5,
    "title": "中国古镇文化地图",
    "author": "陈溪",
    "category": "人文",
    "reason": "根据用户最近借阅的 文学 类图书推荐"
  }
]
```

---

## 错误响应

所有API在出错时返回标准HTTP错误码和错误详情：

**400 Bad Request**:
```json
{
  "detail": "No available copies"
}
```

**401 Unauthorized**:
```json
{
  "detail": "Invalid token"
}
```

**404 Not Found**:
```json
{
  "detail": "Book not found"
}
```

---

## Mock 模式

默认配置下 `AI_MOCK_MODE=true`，系统使用模拟数据：
- 搜索功能使用简单的关键词匹配和评分算法
- 封面识别固定返回"江南文化小说选读"

要启用真实的 GPT-4o Vision API，请在 `.env` 中配置：
```env
OPENAI_API_KEY=sk-...
AI_MOCK_MODE=false
```
