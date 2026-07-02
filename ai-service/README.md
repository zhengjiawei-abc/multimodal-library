# AI微服务

这是一个独立的AI微服务，专门处理AI相关功能，包括：
- NLP语义搜索
- GPT-4o Vision图书封面识别

## 架构说明

```
┌─────────────────┐
│   前端 (Vue)     │
└────────┬────────┘
         │
    ┌────┴──────────────┐
    │                   │
┌───▼──────────┐  ┌────▼────────┐
│ Java后端      │  │ AI微服务     │
│ (端口8080)    │  │ (端口8001)   │
│               │  │              │
│ - 业务逻辑    │  │ - NLP搜索    │
│ - 数据库操作  │◄─┤ - 视觉识别  │
│ - 用户认证    │  │              │
│ - 图书管理    │  └──────────────┘
│ - 借还书      │
└───────────────┘
```

## 功能

### 1. NLP语义搜索
- **端点**: `POST /api/ai/search`
- **功能**: 基于自然语言的图书搜索
- **调用方**: Java后端
- **模式**: Mock模式/OpenAI Embeddings

### 2. 视觉识别
- **端点**: `POST /api/ai/vision/recognize`
- **功能**: 识别图书封面，提取书名和作者
- **调用方**: Java后端
- **技术**: GPT-4o Vision API

## 快速开始

### 1. 安装依赖

```bash
cd ai-service
python -m venv venv
source venv/bin/activate  # Windows: venv\Scripts\activate
pip install -r requirements.txt
```

### 2. 配置

复制 `.env.example` 为 `.env` 并配置：

```bash
cp .env.example .env
```

编辑 `.env`:
```
OPENAI_API_KEY=your-actual-api-key
OPENAI_VISION_MODEL=gpt-4o
AI_MOCK_MODE=false  # true为Mock模式，false为实际调用OpenAI
```

### 3. 启动服务

**使用脚本（推荐）**:
```bash
# Windows
..\start-ai-service.bat

# Linux/Mac
chmod +x ../start-ai-service.sh
../start-ai-service.sh
```

**手动启动**:
```bash
python main.py
```

服务将在 `http://localhost:8001` 启动

### 4. 测试

访问 `http://localhost:8001` 查看服务信息

健康检查: `http://localhost:8001/health`

## API文档

### NLP搜索

```http
POST /api/ai/search
Content-Type: application/json

{
  "query": "江南文化相关的小说",
  "limit": 10
}

响应:
{
  "query": "江南文化相关的小说",
  "results": [
    {
      "title": "书名",
      "author": "作者",
      "score": 0.95
    }
  ],
  "count": 1
}
```

### 视觉识别

```http
POST /api/ai/vision/recognize
Content-Type: multipart/form-data

image: (图片文件)

响应:
{
  "title": "识别的书名",
  "author": "识别的作者",
  "confidence": 0.92
}
```

## Mock模式

当 `AI_MOCK_MODE=true` 或未配置OpenAI API Key时，服务运行在Mock模式：
- 返回示例数据
- 不调用OpenAI API
- 适合开发和测试

## 集成到Java后端

在Java后端中调用AI服务：

```java
@Service
public class AIServiceClient {
    private final RestTemplate restTemplate;
    private final String aiServiceUrl = "http://localhost:8001";
    
    public VisionResponse recognizeBookCover(MultipartFile image) {
        // 调用AI服务的视觉识别接口
        String url = aiServiceUrl + "/api/ai/vision/recognize";
        // ... 实现调用逻辑
    }
}
```

## 部署

### Docker部署

```dockerfile
FROM python:3.11-slim
WORKDIR /app
COPY requirements.txt .
RUN pip install -r requirements.txt
COPY . .
EXPOSE 8001
CMD ["python", "main.py"]
```

构建和运行:
```bash
docker build -t library-ai-service .
docker run -p 8001:8001 -e OPENAI_API_KEY=your-key library-ai-service
```

## 注意事项

1. **API Key安全**: 不要将OpenAI API Key提交到Git
2. **成本控制**: GPT-4o Vision调用有成本，建议添加限流
3. **错误处理**: 生产环境需要完善错误处理和重试机制
4. **日志**: 建议添加详细的日志记录

## 许可证

MIT
